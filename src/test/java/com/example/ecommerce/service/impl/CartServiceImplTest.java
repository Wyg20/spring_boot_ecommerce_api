package com.example.ecommerce.service.impl;

import com.example.ecommerce.common.BusinessException;
import com.example.ecommerce.common.RedisKey;
import com.example.ecommerce.common.ResultCode;
import com.example.ecommerce.common.constant.ProductStatus;
import com.example.ecommerce.dto.request.CartItemRequest;
import com.example.ecommerce.dto.response.CartItemVO;
import com.example.ecommerce.dto.response.CartVO;
import com.example.ecommerce.entity.Product;
import com.example.ecommerce.mapper.ProductMapper;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.redis.core.HashOperations;
import org.springframework.data.redis.core.StringRedisTemplate;

import java.math.BigDecimal;
import java.time.Duration;
import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/**
 * 购物车服务单元测试（架构文档 §4.4 / §7.4）。
 * 用 Mockito 隔离 Redis 与 MySQL，全部测试可离线运行。
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("CartServiceImpl 购物车")
class CartServiceImplTest {

    private static final Long USER_ID = 7L;
    private static final String CART_KEY = "cart:7";

    @Mock
    private StringRedisTemplate redisTemplate;

    @Mock
    private HashOperations<String, Object, Object> hashOperations;

    @Mock
    private ProductMapper productMapper;

    @InjectMocks
    private CartServiceImpl cartService;

    private static Product product(Long id, String name, String price, int stock, Integer status) {
        return Product.builder()
                .id(id)
                .name(name)
                .price(new BigDecimal(price))
                .stock(stock)
                .status(status)
                .categoryId(1L)
                .image("https://example.com/" + id + ".png")
                .build();
    }

    @Test
    @DisplayName("加入购物车：写入 cart:{userId} Hash 并刷新 30 天 TTL")
    void addWritesHashWithThirtyDayTtl() {
        // Arrange
        when(productMapper.selectById(1L)).thenReturn(product(1L, "耳机", "299.00", 10, ProductStatus.ON_SALE));
        when(redisTemplate.opsForHash()).thenReturn(hashOperations);
        when(hashOperations.get(CART_KEY, "1")).thenReturn("2");

        // Act
        cartService.add(USER_ID, CartItemRequest.builder().productId(1L).quantity(3).build());

        // Assert
        verify(hashOperations).put(CART_KEY, "1", "5");
        verify(redisTemplate).expire(CART_KEY, Duration.ofSeconds(30L * 24 * 60 * 60));
    }

    @Test
    @DisplayName("加入购物车：首次加入从 0 起算")
    void addFirstItemStartsFromZero() {
        when(productMapper.selectById(2L)).thenReturn(product(2L, "手表", "899.00", 5, ProductStatus.ON_SALE));
        when(redisTemplate.opsForHash()).thenReturn(hashOperations);
        when(hashOperations.get(CART_KEY, "2")).thenReturn(null);

        cartService.add(USER_ID, CartItemRequest.builder().productId(2L).quantity(2).build());

        verify(hashOperations).put(CART_KEY, "2", "2");
        verify(redisTemplate).expire(CART_KEY, Duration.ofSeconds(RedisKey.CART_TTL_SECONDS));
    }

    @Test
    @DisplayName("加入购物车：商品不存在抛 404")
    void addMissingProductThrowsNotFound() {
        when(productMapper.selectById(99L)).thenReturn(null);

        BusinessException exception = assertThrows(BusinessException.class,
                () -> cartService.add(USER_ID, CartItemRequest.builder().productId(99L).quantity(1).build()));

        assertEquals(ResultCode.NOT_FOUND, exception.getCode());
        verifyNoInteractions(redisTemplate);
    }

    @Test
    @DisplayName("加入购物车：商品下架抛 4101 且不写 Redis")
    void addOffSaleProductThrows4101() {
        when(productMapper.selectById(1L)).thenReturn(product(1L, "下架商品", "10.00", 100, ProductStatus.OFF_SALE));

        BusinessException exception = assertThrows(BusinessException.class,
                () -> cartService.add(USER_ID, CartItemRequest.builder().productId(1L).quantity(1).build()));

        assertEquals(ResultCode.PRODUCT_OFF_SALE, exception.getCode());
        verifyNoInteractions(redisTemplate);
    }

    @Test
    @DisplayName("加入购物车：库存不足抛 4102 且不写 Redis")
    void addOverStockThrows4102() {
        when(productMapper.selectById(1L)).thenReturn(product(1L, "耳机", "299.00", 2, ProductStatus.ON_SALE));
        when(redisTemplate.opsForHash()).thenReturn(hashOperations);
        when(hashOperations.get(CART_KEY, "1")).thenReturn("1");

        BusinessException exception = assertThrows(BusinessException.class,
                () -> cartService.add(USER_ID, CartItemRequest.builder().productId(1L).quantity(3).build()));

        assertEquals(ResultCode.STOCK_NOT_ENOUGH, exception.getCode());
        verify(hashOperations, never()).put(anyString(), any(), any());
        verify(redisTemplate, never()).expire(anyString(), any(Duration.class));
    }

    @Test
    @DisplayName("查看购物车：小计与合计计算正确（含数量求和）")
    void getCartComputesSubtotalsAndTotal() {
        Map<Object, Object> entries = new LinkedHashMap<>();
        entries.put("1", "2");
        entries.put("9", "3");
        when(redisTemplate.opsForHash()).thenReturn(hashOperations);
        when(hashOperations.entries(CART_KEY)).thenReturn(entries);
        when(productMapper.selectBatchIds(anyList())).thenReturn(Arrays.asList(
                product(1L, "耳机", "299.00", 100, ProductStatus.ON_SALE),
                product(9L, "手账本", "39.90", 250, ProductStatus.ON_SALE)));

        CartVO cart = cartService.getCart(USER_ID);

        assertEquals(2, cart.getItems().size());
        assertEquals(Integer.valueOf(5), cart.getTotalQuantity());
        assertEquals(0, new BigDecimal("717.70").compareTo(cart.getTotalAmount()));
        CartItemVO first = cart.getItems().get(0);
        assertEquals(1L, first.getProductId());
        assertEquals(0, new BigDecimal("598.00").compareTo(first.getSubtotal()));
        assertEquals(2, first.getQuantity());
        assertEquals(100, first.getStock());
        CartItemVO second = cart.getItems().get(1);
        assertEquals(0, new BigDecimal("119.70").compareTo(second.getSubtotal()));
    }

    @Test
    @DisplayName("查看购物车：空购物车返回空列表与 0 合计")
    void getCartEmpty() {
        when(redisTemplate.opsForHash()).thenReturn(hashOperations);
        when(hashOperations.entries(CART_KEY)).thenReturn(Collections.emptyMap());

        CartVO cart = cartService.getCart(USER_ID);

        assertTrue(cart.getItems().isEmpty());
        assertEquals(Integer.valueOf(0), cart.getTotalQuantity());
        assertEquals(0, BigDecimal.ZERO.compareTo(cart.getTotalAmount()));
    }

    @Test
    @DisplayName("查看购物车：过滤下架商品、脏字段与非正数数量")
    void getItemsFiltersInvalidEntries() {
        Map<Object, Object> entries = new LinkedHashMap<>();
        entries.put("1", "2");           // 正常上架
        entries.put("2", "1");           // 已下架
        entries.put("not-a-number", "1"); // 脏 field
        entries.put("3", "0");           // 数量非法
        when(redisTemplate.opsForHash()).thenReturn(hashOperations);
        when(hashOperations.entries(CART_KEY)).thenReturn(entries);
        when(productMapper.selectBatchIds(anyList())).thenReturn(Arrays.asList(
                product(1L, "耳机", "299.00", 100, ProductStatus.ON_SALE),
                product(2L, "下架商品", "10.00", 100, ProductStatus.OFF_SALE),
                product(3L, "零数量", "5.00", 100, ProductStatus.ON_SALE)));

        List<CartItemVO> items = cartService.getItems(USER_ID);

        assertEquals(1, items.size());
        assertEquals(1L, items.get(0).getProductId());
        assertEquals(0, new BigDecimal("598.00").compareTo(items.get(0).getSubtotal()));
    }

    @Test
    @DisplayName("修改数量：合法数量写入并刷新 TTL")
    void updateQuantityWritesAndRefreshesTtl() {
        when(productMapper.selectById(1L)).thenReturn(product(1L, "耳机", "299.00", 10, ProductStatus.ON_SALE));
        when(redisTemplate.opsForHash()).thenReturn(hashOperations);

        cartService.updateQuantity(USER_ID, 1L, 5);

        verify(hashOperations).put(CART_KEY, "1", "5");
        verify(redisTemplate).expire(CART_KEY, Duration.ofSeconds(RedisKey.CART_TTL_SECONDS));
    }

    @Test
    @DisplayName("修改数量：下架商品抛 4101；超出库存抛 4102")
    void updateQuantityRejectsInvalidInputs() {
        when(productMapper.selectById(1L)).thenReturn(product(1L, "下架", "10.00", 100, ProductStatus.OFF_SALE));
        assertEquals(ResultCode.PRODUCT_OFF_SALE, assertThrows(BusinessException.class,
                () -> cartService.updateQuantity(USER_ID, 1L, 1)).getCode());

        when(productMapper.selectById(1L)).thenReturn(product(1L, "耳机", "299.00", 3, ProductStatus.ON_SALE));
        assertEquals(ResultCode.STOCK_NOT_ENOUGH, assertThrows(BusinessException.class,
                () -> cartService.updateQuantity(USER_ID, 1L, 4)).getCode());
        verify(hashOperations, never()).put(anyString(), any(), any());
    }

    @Test
    @DisplayName("删除单项与清空购物车调用正确的 Redis 操作")
    void removeAndClearUseCorrectKeys() {
        when(redisTemplate.opsForHash()).thenReturn(hashOperations);

        cartService.remove(USER_ID, 1L);
        cartService.clear(USER_ID);

        verify(hashOperations).delete(CART_KEY, "1");
        verify(redisTemplate).delete(CART_KEY);
    }
}
