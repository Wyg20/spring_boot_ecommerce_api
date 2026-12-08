package com.example.ecommerce.service.impl;

import com.example.ecommerce.common.BusinessException;
import com.example.ecommerce.common.RedisKey;
import com.example.ecommerce.common.ResultCode;
import com.example.ecommerce.common.constant.OrderStatus;
import com.example.ecommerce.common.constant.ProductStatus;
import com.example.ecommerce.dto.response.CartItemVO;
import com.example.ecommerce.dto.response.OrderVO;
import com.example.ecommerce.entity.Order;
import com.example.ecommerce.entity.OrderItem;
import com.example.ecommerce.entity.Product;
import com.example.ecommerce.mapper.OrderItemMapper;
import com.example.ecommerce.mapper.OrderMapper;
import com.example.ecommerce.mapper.ProductMapper;
import com.example.ecommerce.service.CartService;
import com.example.ecommerce.util.OrderNoGenerator;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.redis.core.HashOperations;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/**
 * 订单服务单元测试，重点覆盖下单防超卖原子扣减、状态机与归属校验（架构文档 §4.2 / §4.3）。
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("OrderServiceImpl 订单")
class OrderServiceImplTest {

    private static final Long USER_ID = 1L;
    private static final String CART_KEY = "cart:1";

    @Mock
    private OrderMapper orderMapper;

    @Mock
    private OrderItemMapper orderItemMapper;

    @Mock
    private ProductMapper productMapper;

    @Mock
    private CartService cartService;

    @Mock
    private OrderNoGenerator orderNoGenerator;

    @Mock
    private StringRedisTemplate redisTemplate;

    @Mock
    private HashOperations<String, Object, Object> hashOperations;

    @InjectMocks
    private OrderServiceImpl orderService;

    private static Product product(Long id, String name, String price, Integer status) {
        return Product.builder()
                .id(id).name(name).price(new BigDecimal(price)).stock(100)
                .status(status).categoryId(1L).build();
    }

    private static CartItemVO cartItem(Long productId, String price, int quantity) {
        return CartItemVO.builder()
                .productId(productId)
                .productName("快照-" + productId)
                .price(new BigDecimal(price))
                .quantity(quantity)
                .subtotal(new BigDecimal(price).multiply(BigDecimal.valueOf(quantity)))
                .build();
    }

    private static Order order(Long id, Long userId, String status) {
        return Order.builder()
                .id(id).userId(userId).status(status)
                .orderNo("20260101120000000001")
                .totalAmount(new BigDecimal("299.00"))
                .createTime(LocalDateTime.now()).build();
    }

    private void mockRawCart(Map<Object, Object> entries) {
        when(redisTemplate.opsForHash()).thenReturn(hashOperations);
        when(hashOperations.entries(CART_KEY)).thenReturn(entries);
    }

    @Test
    @DisplayName("create-①：购物车为空抛 4103，不访问任何 Mapper")
    void createEmptyCartThrows4103() {
        mockRawCart(Collections.emptyMap());

        BusinessException exception = assertThrows(BusinessException.class, () -> orderService.create(USER_ID));

        assertEquals(ResultCode.CART_EMPTY, exception.getCode());
        verifyNoInteractions(orderMapper, orderItemMapper, productMapper, cartService);
        verify(redisTemplate, never()).delete(anyString());
    }

    @Test
    @DisplayName("create-②：购物车含下架商品抛 4101，不扣库存不建单")
    void createOffSaleProductThrows4101() {
        Map<Object, Object> rawCart = new LinkedHashMap<>();
        rawCart.put("1", "2");
        mockRawCart(rawCart);
        when(productMapper.selectById(1L)).thenReturn(product(1L, "下架商品", "10.00", ProductStatus.OFF_SALE));

        BusinessException exception = assertThrows(BusinessException.class, () -> orderService.create(USER_ID));

        assertEquals(ResultCode.PRODUCT_OFF_SALE, exception.getCode());
        verify(productMapper, never()).deductStock(anyLong(), any());
        verify(orderMapper, never()).insert(any(Order.class));
        verify(redisTemplate, never()).delete(anyString());
    }

    @Test
    @DisplayName("create-③：deductStock 返回 0 抛 4102，不产生订单/明细且不清购物车")
    void createStockNotEnoughThrows4102AndCreatesNothing() {
        Map<Object, Object> rawCart = new LinkedHashMap<>();
        rawCart.put("1", "2");
        mockRawCart(rawCart);
        when(productMapper.selectById(1L)).thenReturn(product(1L, "耳机", "299.00", ProductStatus.ON_SALE));
        when(cartService.getItems(USER_ID)).thenReturn(Collections.singletonList(cartItem(1L, "299.00", 2)));
        when(productMapper.deductStock(1L, 2)).thenReturn(0);

        BusinessException exception = assertThrows(BusinessException.class, () -> orderService.create(USER_ID));

        assertEquals(ResultCode.STOCK_NOT_ENOUGH, exception.getCode());
        verify(productMapper).deductStock(1L, 2);
        verify(orderMapper, never()).insert(any(Order.class));
        verify(orderItemMapper, never()).batchInsert(anyList());
        verify(orderNoGenerator, never()).next();
        verify(redisTemplate, never()).delete(anyString());
    }

    @Test
    @DisplayName("create-④：正常路径原子扣库存、写订单与明细快照、清空购物车")
    @SuppressWarnings("unchecked")
    void createHappyPathPersistsOrderAndClearsCart() {
        Map<Object, Object> rawCart = new LinkedHashMap<>();
        rawCart.put("1", "2");
        rawCart.put("9", "1");
        mockRawCart(rawCart);
        when(productMapper.selectById(1L)).thenReturn(product(1L, "耳机", "299.00", ProductStatus.ON_SALE));
        when(productMapper.selectById(9L)).thenReturn(product(9L, "手账本", "39.90", ProductStatus.ON_SALE));
        when(cartService.getItems(USER_ID)).thenReturn(Arrays.asList(
                cartItem(1L, "299.00", 2), cartItem(9L, "39.90", 1)));
        when(productMapper.deductStock(1L, 2)).thenReturn(1);
        when(productMapper.deductStock(9L, 1)).thenReturn(1);
        when(orderNoGenerator.next()).thenReturn("20260101120000000042");
        // MyBatis-Plus 真实 insert 会回填自增主键，这里用 Answer 模拟
        doAnswer(invocation -> {
            Order saved = invocation.getArgument(0);
            saved.setId(1000L);
            return 1;
        }).when(orderMapper).insert(any(Order.class));
        when(orderItemMapper.batchInsert(anyList())).thenReturn(2);

        OrderVO result = orderService.create(USER_ID);

        // 扣减：每个购物车项一次原子条件更新
        verify(productMapper).deductStock(1L, 2);
        verify(productMapper).deductStock(9L, 1);
        verify(productMapper, times(4)).selectById(anyLong()); // 每项预校验 + 快照各一次

        // 订单落库字段
        ArgumentCaptor<Order> orderCaptor = ArgumentCaptor.forClass(Order.class);
        verify(orderMapper).insert(orderCaptor.capture());
        Order savedOrder = orderCaptor.getValue();
        assertEquals(USER_ID, savedOrder.getUserId());
        assertEquals("20260101120000000042", savedOrder.getOrderNo());
        assertEquals(OrderStatus.PENDING_PAY.getValue(), savedOrder.getStatus());
        assertEquals(0, new BigDecimal("637.90").compareTo(savedOrder.getTotalAmount()));
        assertNotNull(savedOrder.getCreateTime());

        // 明细快照与 orderId 回填
        ArgumentCaptor<List<OrderItem>> itemsCaptor = ArgumentCaptor.forClass(List.class);
        verify(orderItemMapper).batchInsert(itemsCaptor.capture());
        List<OrderItem> savedItems = itemsCaptor.getValue();
        assertEquals(2, savedItems.size());
        assertEquals(1000L, savedItems.get(0).getOrderId());
        assertEquals(1000L, savedItems.get(1).getOrderId());
        assertEquals("耳机", savedItems.get(0).getProductName());
        assertEquals(0, new BigDecimal("299.00").compareTo(savedItems.get(0).getPrice()));

        // 购物车清理与返回值
        verify(redisTemplate).delete(CART_KEY);
        assertEquals(1000L, result.getId());
        assertEquals("PENDING_PAY", result.getStatus());
        assertEquals("待支付", result.getStatusDesc());
        assertEquals(2, result.getItems().size());
        assertEquals(0, new BigDecimal("637.90").compareTo(result.getTotalAmount()));
    }

    @Test
    @DisplayName("create：cartService.getItems 返回空时抛 4103（展示层过滤掉全部商品）")
    void createThrows4103WhenAllItemsFilteredOut() {
        Map<Object, Object> rawCart = new LinkedHashMap<>();
        rawCart.put("1", "2");
        mockRawCart(rawCart);
        when(productMapper.selectById(1L)).thenReturn(product(1L, "耳机", "299.00", ProductStatus.ON_SALE));
        when(cartService.getItems(USER_ID)).thenReturn(Collections.emptyList());

        BusinessException exception = assertThrows(BusinessException.class, () -> orderService.create(USER_ID));

        assertEquals(ResultCode.CART_EMPTY, exception.getCode());
        verify(productMapper, never()).deductStock(anyLong(), any());
    }

    @Test
    @DisplayName("create 方法声明 @Transactional(rollbackFor = Exception.class)")
    void createIsTransactional() throws Exception {
        Transactional annotation = OrderServiceImpl.class
                .getMethod("create", Long.class)
                .getAnnotation(Transactional.class);

        assertNotNull(annotation, "create 必须声明事务，否则扣减库存失败时无法回滚");
        assertTrue(Arrays.asList(annotation.rollbackFor()).contains(Exception.class));
    }

    @Test
    @DisplayName("detail：非本人订单抛 403")
    void detailOfOthersOrderThrows403() {
        when(orderMapper.selectById(10L)).thenReturn(order(10L, 999L, OrderStatus.PAID.getValue()));

        BusinessException exception = assertThrows(BusinessException.class, () -> orderService.detail(USER_ID, 10L));

        assertEquals(ResultCode.FORBIDDEN, exception.getCode());
    }

    @Test
    @DisplayName("detail：订单不存在抛 404")
    void detailOfMissingOrderThrows404() {
        when(orderMapper.selectById(10L)).thenReturn(null);

        BusinessException exception = assertThrows(BusinessException.class, () -> orderService.detail(USER_ID, 10L));

        assertEquals(ResultCode.NOT_FOUND, exception.getCode());
    }

    @Test
    @DisplayName("pay：非本人订单抛 403，不执行状态更新")
    void payOthersOrderThrows403() {
        when(orderMapper.selectById(10L)).thenReturn(order(10L, 999L, OrderStatus.PENDING_PAY.getValue()));

        BusinessException exception = assertThrows(BusinessException.class, () -> orderService.pay(USER_ID, 10L));

        assertEquals(ResultCode.FORBIDDEN, exception.getCode());
        verify(orderMapper, never()).updateStatus(anyLong(), anyString(), anyString(), any());
    }

    @Test
    @DisplayName("pay：非 PENDING_PAY 状态抛 4104")
    void payInvalidStatusThrows4104() {
        when(orderMapper.selectById(10L)).thenReturn(order(10L, USER_ID, OrderStatus.PAID.getValue()));

        BusinessException exception = assertThrows(BusinessException.class, () -> orderService.pay(USER_ID, 10L));

        assertEquals(ResultCode.ORDER_STATUS_INVALID, exception.getCode());
        verify(orderMapper, never()).updateStatus(anyLong(), anyString(), anyString(), any());
    }

    @Test
    @DisplayName("pay：合法流转调用乐观 updateStatus 并写入支付时间")
    void paySuccessUpdatesStatusWithPayTime() {
        when(orderMapper.selectById(10L)).thenReturn(order(10L, USER_ID, OrderStatus.PENDING_PAY.getValue()));
        when(orderMapper.updateStatus(anyLong(), anyString(), anyString(), any())).thenReturn(1);

        orderService.pay(USER_ID, 10L);

        verify(orderMapper).updateStatus(eq(10L), eq(OrderStatus.PAID.getValue()),
                eq(OrderStatus.PENDING_PAY.getValue()), any(LocalDateTime.class));
    }

    @Test
    @DisplayName("pay：并发重复支付导致影响行数为 0 时抛 4104")
    void payConcurrentUpdateThrows4104() {
        when(orderMapper.selectById(10L)).thenReturn(order(10L, USER_ID, OrderStatus.PENDING_PAY.getValue()));
        when(orderMapper.updateStatus(anyLong(), anyString(), anyString(), any())).thenReturn(0);

        BusinessException exception = assertThrows(BusinessException.class, () -> orderService.pay(USER_ID, 10L));

        assertEquals(ResultCode.ORDER_STATUS_INVALID, exception.getCode());
    }

    @Test
    @DisplayName("cancel：仅 PENDING_PAY 可取消；PAID 取消抛 4104")
    void cancelHonoursStateMachine() {
        when(orderMapper.selectById(10L)).thenReturn(order(10L, USER_ID, OrderStatus.PAID.getValue()));
        assertEquals(ResultCode.ORDER_STATUS_INVALID,
                assertThrows(BusinessException.class, () -> orderService.cancel(USER_ID, 10L)).getCode());

        when(orderMapper.selectById(11L)).thenReturn(order(11L, USER_ID, OrderStatus.PENDING_PAY.getValue()));
        when(orderMapper.updateStatus(anyLong(), anyString(), anyString(), any())).thenReturn(1);
        orderService.cancel(USER_ID, 11L);
        verify(orderMapper).updateStatus(11L, OrderStatus.CANCELLED.getValue(),
                OrderStatus.PENDING_PAY.getValue(), null);
    }

    @Test
    @DisplayName("Redis Key 常量与购物车前缀一致")
    void redisKeyConstantIsShared() {
        assertEquals("cart:1", RedisKey.cartKey(USER_ID));
        assertEquals(2_592_000L, RedisKey.CART_TTL_SECONDS);
    }
}
