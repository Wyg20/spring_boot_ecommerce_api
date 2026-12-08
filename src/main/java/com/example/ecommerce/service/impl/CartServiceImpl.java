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
import com.example.ecommerce.service.CartService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 购物车服务实现：Redis Hash 存储，商品信息实时回查 MySQL。
 */
@Service
@RequiredArgsConstructor
public class CartServiceImpl implements CartService {

    private final StringRedisTemplate redisTemplate;
    private final ProductMapper productMapper;

    @Override
    public void add(Long userId, CartItemRequest req) {
        Product product = productMapper.selectById(req.getProductId());
        if (product == null) {
            throw new BusinessException(ResultCode.NOT_FOUND, "商品不存在");
        }
        if (!ProductStatus.isOnSale(product.getStatus())) {
            throw new BusinessException(ResultCode.PRODUCT_OFF_SALE);
        }
        String key = RedisKey.cartKey(userId);
        String field = String.valueOf(req.getProductId());
        Object rawQuantity = redisTemplate.opsForHash().get(key, field);
        int oldQuantity = parseQuantity(rawQuantity);
        int newQuantity = oldQuantity + req.getQuantity();
        if (newQuantity > product.getStock()) {
            throw new BusinessException(ResultCode.STOCK_NOT_ENOUGH);
        }
        redisTemplate.opsForHash().put(key, field, String.valueOf(newQuantity));
        refreshTtl(key);
    }

    @Override
    public CartVO getCart(Long userId) {
        List<CartItemVO> items = getItems(userId);
        int totalQuantity = items.stream()
                .mapToInt(CartItemVO::getQuantity)
                .sum();
        BigDecimal totalAmount = items.stream()
                .map(CartItemVO::getSubtotal)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        return CartVO.builder()
                .items(items)
                .totalQuantity(totalQuantity)
                .totalAmount(totalAmount)
                .build();
    }

    @Override
    public void updateQuantity(Long userId, Long productId, Integer quantity) {
        Product product = productMapper.selectById(productId);
        if (product == null) {
            throw new BusinessException(ResultCode.NOT_FOUND, "商品不存在");
        }
        if (!ProductStatus.isOnSale(product.getStatus())) {
            throw new BusinessException(ResultCode.PRODUCT_OFF_SALE);
        }
        if (quantity > product.getStock()) {
            throw new BusinessException(ResultCode.STOCK_NOT_ENOUGH);
        }
        String key = RedisKey.cartKey(userId);
        redisTemplate.opsForHash().put(key, String.valueOf(productId), String.valueOf(quantity));
        refreshTtl(key);
    }

    @Override
    public void remove(Long userId, Long productId) {
        redisTemplate.opsForHash().delete(RedisKey.cartKey(userId), String.valueOf(productId));
    }

    @Override
    public void clear(Long userId) {
        redisTemplate.delete(RedisKey.cartKey(userId));
    }

    @Override
    public List<CartItemVO> getItems(Long userId) {
        Map<Object, Object> entries = redisTemplate.opsForHash().entries(RedisKey.cartKey(userId));
        if (entries == null || entries.isEmpty()) {
            return Collections.emptyList();
        }
        List<Long> productIds = new ArrayList<>();
        for (Object field : entries.keySet()) {
            try {
                productIds.add(Long.valueOf(field.toString()));
            } catch (NumberFormatException exception) {
                // 脏数据字段直接忽略，不影响其他购物车条目
            }
        }
        if (productIds.isEmpty()) {
            return Collections.emptyList();
        }
        List<Product> products = productMapper.selectBatchIds(productIds);
        if (products == null || products.isEmpty()) {
            return Collections.emptyList();
        }
        Map<Long, Product> productMap = products.stream()
                .filter(Objects::nonNull)
                .collect(Collectors.toMap(Product::getId, Function.identity(), (left, right) -> left));

        List<CartItemVO> result = new ArrayList<>();
        for (Map.Entry<Object, Object> entry : entries.entrySet()) {
            Long productId;
            try {
                productId = Long.valueOf(entry.getKey().toString());
            } catch (NumberFormatException exception) {
                continue;
            }
            Product product = productMap.get(productId);
            if (product == null || !ProductStatus.isOnSale(product.getStatus())) {
                continue;
            }
            int quantity = parseQuantity(entry.getValue());
            if (quantity <= 0) {
                continue;
            }
            result.add(CartItemVO.builder()
                    .productId(product.getId())
                    .productName(product.getName())
                    .price(product.getPrice())
                    .quantity(quantity)
                    .subtotal(product.getPrice().multiply(BigDecimal.valueOf(quantity)))
                    .image(product.getImage())
                    .stock(product.getStock())
                    .build());
        }
        return result;
    }

    /**
     * 刷新购物车 30 天 TTL。
     *
     * @param key 购物车 Redis Key
     */
    private void refreshTtl(String key) {
        redisTemplate.expire(key, Duration.ofSeconds(RedisKey.CART_TTL_SECONDS));
    }

    /**
     * 安全解析 Redis 中保存的数量字符串。
     *
     * @param raw Redis 原始值
     * @return 数量，解析失败返回 0
     */
    private int parseQuantity(Object raw) {
        if (raw == null) {
            return 0;
        }
        try {
            return Integer.parseInt(raw.toString());
        } catch (NumberFormatException exception) {
            return 0;
        }
    }
}
