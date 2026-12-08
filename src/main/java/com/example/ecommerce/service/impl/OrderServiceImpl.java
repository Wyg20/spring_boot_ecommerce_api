package com.example.ecommerce.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.example.ecommerce.common.BusinessException;
import com.example.ecommerce.common.PageResult;
import com.example.ecommerce.common.RedisKey;
import com.example.ecommerce.common.ResultCode;
import com.example.ecommerce.common.constant.OrderStatus;
import com.example.ecommerce.common.constant.ProductStatus;
import com.example.ecommerce.dto.response.CartItemVO;
import com.example.ecommerce.dto.response.OrderItemVO;
import com.example.ecommerce.dto.response.OrderVO;
import com.example.ecommerce.entity.Order;
import com.example.ecommerce.entity.OrderItem;
import com.example.ecommerce.entity.Product;
import com.example.ecommerce.mapper.OrderItemMapper;
import com.example.ecommerce.mapper.OrderMapper;
import com.example.ecommerce.mapper.ProductMapper;
import com.example.ecommerce.service.CartService;
import com.example.ecommerce.service.OrderService;
import com.example.ecommerce.util.OrderNoGenerator;
import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 订单服务实现：购物车结算、原子扣库存、状态机流转与归属校验。
 */
@Service
@RequiredArgsConstructor
public class OrderServiceImpl implements OrderService {

    private static final int DEFAULT_PAGE_SIZE = 10;
    private static final int MAX_PAGE_SIZE = 50;

    private final OrderMapper orderMapper;
    private final OrderItemMapper orderItemMapper;
    private final ProductMapper productMapper;
    private final CartService cartService;
    private final OrderNoGenerator orderNoGenerator;
    private final StringRedisTemplate redisTemplate;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public OrderVO create(Long userId) {
        // 先读取 Redis 原始购物车：即使商品已下架被购物车展示层过滤，结算时也必须给出 4101
        Map<Object, Object> rawCart = redisTemplate.opsForHash().entries(RedisKey.cartKey(userId));
        if (rawCart == null || rawCart.isEmpty()) {
            throw new BusinessException(ResultCode.CART_EMPTY);
        }
        for (Object field : rawCart.keySet()) {
            Long productId;
            try {
                productId = Long.valueOf(field.toString());
            } catch (NumberFormatException exception) {
                continue;
            }
            Product product = productMapper.selectById(productId);
            if (product == null) {
                throw new BusinessException(ResultCode.NOT_FOUND, "商品不存在");
            }
            if (!ProductStatus.isOnSale(product.getStatus())) {
                throw new BusinessException(ResultCode.PRODUCT_OFF_SALE);
            }
        }

        List<CartItemVO> cartItems = cartService.getItems(userId);
        if (cartItems == null || cartItems.isEmpty()) {
            throw new BusinessException(ResultCode.CART_EMPTY);
        }

        BigDecimal totalAmount = BigDecimal.ZERO;
        List<OrderItem> orderItems = new ArrayList<>();
        // 原子条件扣减库存：影响行数为 0 立即抛异常，事务回滚已扣减的库存
        for (CartItemVO item : cartItems) {
            int affected = productMapper.deductStock(item.getProductId(), item.getQuantity());
            if (affected == 0) {
                throw new BusinessException(ResultCode.STOCK_NOT_ENOUGH);
            }
            Product snapshotProduct = productMapper.selectById(item.getProductId());
            BigDecimal price = snapshotProduct.getPrice();
            totalAmount = totalAmount.add(price.multiply(BigDecimal.valueOf(item.getQuantity())));
            orderItems.add(OrderItem.builder()
                    .productId(item.getProductId())
                    .productName(snapshotProduct.getName())
                    .price(price)
                    .quantity(item.getQuantity())
                    .build());
        }

        LocalDateTime now = LocalDateTime.now();
        Order order = Order.builder()
                .orderNo(orderNoGenerator.next())
                .userId(userId)
                .totalAmount(totalAmount)
                .status(OrderStatus.PENDING_PAY.getValue())
                .createTime(now)
                .updateTime(now)
                .build();
        orderMapper.insert(order);

        for (OrderItem item : orderItems) {
            item.setOrderId(order.getId());
        }
        orderItemMapper.batchInsert(orderItems);

        // 下单成功后清空购物车
        redisTemplate.delete(RedisKey.cartKey(userId));
        return buildOrderVO(order, orderItems);
    }

    @Override
    public PageResult<OrderVO> listMine(Long userId, Integer pageNum, Integer pageSize) {
        LambdaQueryWrapper<Order> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(Order::getUserId, userId);
        wrapper.orderByDesc(Order::getCreateTime).orderByDesc(Order::getId);
        Page<Order> page = orderMapper.selectPage(newPage(pageNum, pageSize), wrapper);
        return PageResult.of(page.convert(order -> buildOrderVO(order, loadItems(order.getId()))));
    }

    @Override
    public OrderVO detail(Long userId, Long orderId) {
        Order order = requireOwnedOrder(userId, orderId);
        return buildOrderVO(order, loadItems(order.getId()));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void pay(Long userId, Long orderId) {
        Order order = requireOwnedOrder(userId, orderId);
        if (!OrderStatus.canTransition(order.getStatus(), OrderStatus.PAID.getValue())) {
            throw new BusinessException(ResultCode.ORDER_STATUS_INVALID);
        }
        int affected = orderMapper.updateStatus(
                order.getId(), OrderStatus.PAID.getValue(), order.getStatus(), LocalDateTime.now());
        if (affected == 0) {
            throw new BusinessException(ResultCode.ORDER_STATUS_INVALID, "订单状态已变化，请稍后重试");
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void cancel(Long userId, Long orderId) {
        Order order = requireOwnedOrder(userId, orderId);
        if (!OrderStatus.canTransition(order.getStatus(), OrderStatus.CANCELLED.getValue())) {
            throw new BusinessException(ResultCode.ORDER_STATUS_INVALID);
        }
        int affected = orderMapper.updateStatus(
                order.getId(), OrderStatus.CANCELLED.getValue(), order.getStatus(), null);
        if (affected == 0) {
            throw new BusinessException(ResultCode.ORDER_STATUS_INVALID, "订单状态已变化，请稍后重试");
        }
    }

    /**
     * 查询订单并校验归属，非本人订单返回 403。
     *
     * @param userId  当前用户 ID
     * @param orderId 订单 ID
     * @return 订单实体
     */
    private Order requireOwnedOrder(Long userId, Long orderId) {
        Order order = orderMapper.selectById(orderId);
        if (order == null) {
            throw new BusinessException(ResultCode.NOT_FOUND, "订单不存在");
        }
        if (!userId.equals(order.getUserId())) {
            throw new BusinessException(ResultCode.FORBIDDEN, "无权访问该订单");
        }
        return order;
    }

    /**
     * 查询订单明细。
     *
     * @param orderId 订单 ID
     * @return 明细列表
     */
    private List<OrderItem> loadItems(Long orderId) {
        List<OrderItem> items = orderItemMapper.selectList(
                new LambdaQueryWrapper<OrderItem>()
                        .eq(OrderItem::getOrderId, orderId)
                        .orderByAsc(OrderItem::getId));
        return items == null ? Collections.emptyList() : items;
    }

    /**
     * 订单实体转 VO，含中文状态描述。
     *
     * @param order 订单实体
     * @param items 订单明细
     * @return 订单响应
     */
    private OrderVO buildOrderVO(Order order, List<OrderItem> items) {
        List<OrderItemVO> itemVOs = items == null ? Collections.emptyList() : items.stream()
                .map(item -> OrderItemVO.builder()
                        .productId(item.getProductId())
                        .productName(item.getProductName())
                        .price(item.getPrice())
                        .quantity(item.getQuantity())
                        .build())
                .collect(Collectors.toList());
        return OrderVO.builder()
                .id(order.getId())
                .orderNo(order.getOrderNo())
                .totalAmount(order.getTotalAmount())
                .status(order.getStatus())
                .statusDesc(OrderStatus.getDesc(order.getStatus()))
                .payTime(order.getPayTime())
                .createTime(order.getCreateTime())
                .items(itemVOs)
                .build();
    }

    /**
     * 构造规范化分页对象。
     *
     * @param pageNum  页码
     * @param pageSize 每页条数
     * @return MyBatis-Plus 分页对象
     */
    private Page<Order> newPage(Integer pageNum, Integer pageSize) {
        int current = pageNum == null || pageNum < 1 ? 1 : pageNum;
        int size = pageSize == null || pageSize < 1 ? DEFAULT_PAGE_SIZE : Math.min(pageSize, MAX_PAGE_SIZE);
        return new Page<>(current, size);
    }
}
