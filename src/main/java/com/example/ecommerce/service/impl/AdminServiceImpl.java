package com.example.ecommerce.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.example.ecommerce.common.BusinessException;
import com.example.ecommerce.common.PageResult;
import com.example.ecommerce.common.ResultCode;
import com.example.ecommerce.common.constant.OrderStatus;
import com.example.ecommerce.common.constant.ProductStatus;
import com.example.ecommerce.dto.request.ProductSaveRequest;
import com.example.ecommerce.dto.response.OrderItemVO;
import com.example.ecommerce.dto.response.OrderVO;
import com.example.ecommerce.dto.response.ProductVO;
import com.example.ecommerce.entity.Category;
import com.example.ecommerce.entity.Order;
import com.example.ecommerce.entity.OrderItem;
import com.example.ecommerce.entity.Product;
import com.example.ecommerce.mapper.CategoryMapper;
import com.example.ecommerce.mapper.OrderItemMapper;
import com.example.ecommerce.mapper.OrderMapper;
import com.example.ecommerce.mapper.ProductMapper;
import com.example.ecommerce.service.AdminService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.util.Collections;
import java.util.List;
import java.util.stream.Collectors;

/**
 * 后台商品与订单管理服务实现。
 */
@Service
@RequiredArgsConstructor
public class AdminServiceImpl implements AdminService {

    private static final int DEFAULT_PAGE_SIZE = 10;
    private static final int MAX_PAGE_SIZE = 50;

    private final ProductMapper productMapper;
    private final CategoryMapper categoryMapper;
    private final OrderMapper orderMapper;
    private final OrderItemMapper orderItemMapper;

    @Override
    public Long createProduct(ProductSaveRequest req) {
        LocalDateTime now = LocalDateTime.now();
        Product product = Product.builder()
                .name(req.getName())
                .description(req.getDescription())
                .price(req.getPrice())
                .stock(req.getStock())
                .categoryId(req.getCategoryId())
                .status(ProductStatus.ON_SALE)
                .image(req.getImage())
                .createTime(now)
                .updateTime(now)
                .build();
        productMapper.insert(product);
        return product.getId();
    }

    @Override
    public void updateProduct(Long id, ProductSaveRequest req) {
        Product product = requireProduct(id);
        product.setName(req.getName());
        product.setDescription(req.getDescription());
        product.setPrice(req.getPrice());
        product.setStock(req.getStock());
        product.setCategoryId(req.getCategoryId());
        product.setImage(req.getImage());
        product.setUpdateTime(LocalDateTime.now());
        productMapper.updateById(product);
    }

    @Override
    public void deleteProduct(Long id) {
        requireProduct(id);
        productMapper.deleteById(id);
    }

    @Override
    public void updateProductStatus(Long id, Integer status) {
        Product product = requireProduct(id);
        product.setStatus(status);
        product.setUpdateTime(LocalDateTime.now());
        productMapper.updateById(product);
    }

    @Override
    public PageResult<ProductVO> listProducts(Integer pageNum, Integer pageSize) {
        LambdaQueryWrapper<Product> wrapper = new LambdaQueryWrapper<>();
        wrapper.orderByDesc(Product::getCreateTime).orderByAsc(Product::getId);
        Page<Product> page = productMapper.selectPage(newPage(pageNum, pageSize), wrapper);
        return PageResult.of(page.convert(this::toProductVO));
    }

    @Override
    public PageResult<OrderVO> listOrders(String status, Long userId, String orderNo,
                                          Integer pageNum, Integer pageSize) {
        LambdaQueryWrapper<Order> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(StringUtils.hasText(status), Order::getStatus, status);
        wrapper.eq(userId != null, Order::getUserId, userId);
        wrapper.eq(StringUtils.hasText(orderNo), Order::getOrderNo, orderNo);
        wrapper.orderByDesc(Order::getCreateTime).orderByDesc(Order::getId);
        Page<Order> page = orderMapper.selectPage(newPage(pageNum, pageSize), wrapper);
        return PageResult.of(page.convert(order -> toOrderVO(order, loadItems(order.getId()))));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void updateOrderStatus(Long orderId, String status) {
        OrderStatus target = OrderStatus.fromValue(status);
        if (target == null) {
            throw new BusinessException(ResultCode.ORDER_STATUS_INVALID, "未知订单状态");
        }
        Order order = orderMapper.selectById(orderId);
        if (order == null) {
            throw new BusinessException(ResultCode.NOT_FOUND, "订单不存在");
        }
        if (!OrderStatus.canTransition(order.getStatus(), target.getValue())) {
            throw new BusinessException(ResultCode.ORDER_STATUS_INVALID);
        }
        LocalDateTime payTime = order.getPayTime();
        if (target == OrderStatus.PAID && payTime == null) {
            payTime = LocalDateTime.now();
        }
        int affected = orderMapper.updateStatus(orderId, target.getValue(), order.getStatus(), payTime);
        if (affected == 0) {
            throw new BusinessException(ResultCode.ORDER_STATUS_INVALID, "订单状态已变化，请稍后重试");
        }
    }

    /**
     * 查询商品，不存在则抛 404。
     *
     * @param id 商品 ID
     * @return 商品实体
     */
    private Product requireProduct(Long id) {
        Product product = productMapper.selectById(id);
        if (product == null) {
            throw new BusinessException(ResultCode.NOT_FOUND, "商品不存在");
        }
        return product;
    }

    /**
     * 商品实体转 VO，回填分类名称。
     *
     * @param product 商品实体
     * @return 商品响应
     */
    private ProductVO toProductVO(Product product) {
        String categoryName = null;
        if (product.getCategoryId() != null) {
            Category category = categoryMapper.selectById(product.getCategoryId());
            if (category != null) {
                categoryName = category.getName();
            }
        }
        return ProductVO.builder()
                .id(product.getId())
                .name(product.getName())
                .description(product.getDescription())
                .price(product.getPrice())
                .stock(product.getStock())
                .categoryId(product.getCategoryId())
                .categoryName(categoryName)
                .status(product.getStatus())
                .image(product.getImage())
                .createTime(product.getCreateTime())
                .build();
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
     * 订单实体转 VO。
     *
     * @param order 订单实体
     * @param items 订单明细
     * @return 订单响应
     */
    private OrderVO toOrderVO(Order order, List<OrderItem> items) {
        List<OrderItemVO> itemVOs = items.stream()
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
    private <T> Page<T> newPage(Integer pageNum, Integer pageSize) {
        int current = pageNum == null || pageNum < 1 ? 1 : pageNum;
        int size = pageSize == null || pageSize < 1 ? DEFAULT_PAGE_SIZE : Math.min(pageSize, MAX_PAGE_SIZE);
        return new Page<>(current, size);
    }
}
