package com.example.ecommerce.service.impl;

import com.example.ecommerce.common.BusinessException;
import com.example.ecommerce.common.ResultCode;
import com.example.ecommerce.common.constant.OrderStatus;
import com.example.ecommerce.common.constant.ProductStatus;
import com.example.ecommerce.dto.request.ProductSaveRequest;
import com.example.ecommerce.entity.Order;
import com.example.ecommerce.entity.Product;
import com.example.ecommerce.mapper.CategoryMapper;
import com.example.ecommerce.mapper.OrderItemMapper;
import com.example.ecommerce.mapper.OrderMapper;
import com.example.ecommerce.mapper.ProductMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 后台服务测试：商品上下架与订单状态流转（架构文档 §3.3 / §7.5）。
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("AdminServiceImpl 后台管理")
class AdminServiceImplTest {

    @Mock
    private ProductMapper productMapper;

    @Mock
    private CategoryMapper categoryMapper;

    @Mock
    private OrderMapper orderMapper;

    @Mock
    private OrderItemMapper orderItemMapper;

    private AdminServiceImpl adminService;

    @BeforeEach
    void setUp() {
        adminService = new AdminServiceImpl(productMapper, categoryMapper, orderMapper, orderItemMapper);
    }

    private static Product product(Integer status) {
        return Product.builder().id(1L).name("商品").price(new BigDecimal("10.00"))
                .stock(10).categoryId(1L).status(status).build();
    }

    private static Order order(String status) {
        return Order.builder().id(10L).userId(1L).status(status)
                .totalAmount(new BigDecimal("10.00")).build();
    }

    @Test
    @DisplayName("createProduct 新建商品默认上架并返回主键")
    void createProductDefaultsOnSale() {
        ProductSaveRequest request = ProductSaveRequest.builder()
                .name("新商品").description("描述").price(new BigDecimal("19.90"))
                .stock(100).categoryId(1L).image("img.png").build();

        adminService.createProduct(request);

        ArgumentCaptor<Product> captor = ArgumentCaptor.forClass(Product.class);
        verify(productMapper).insert(captor.capture());
        assertEquals(ProductStatus.ON_SALE, captor.getValue().getStatus());
        assertEquals("新商品", captor.getValue().getName());
    }

    @Test
    @DisplayName("商品上下架：0/1 均可写入，商品不存在抛 404")
    void updateProductStatus() {
        when(productMapper.selectById(1L)).thenReturn(product(ProductStatus.ON_SALE));
        adminService.updateProductStatus(1L, ProductStatus.OFF_SALE);
        ArgumentCaptor<Product> captor = ArgumentCaptor.forClass(Product.class);
        verify(productMapper).updateById(captor.capture());
        assertEquals(ProductStatus.OFF_SALE, captor.getValue().getStatus());
        assertNotNull(captor.getValue().getUpdateTime());

        when(productMapper.selectById(99L)).thenReturn(null);
        assertEquals(ResultCode.NOT_FOUND,
                assertThrows(BusinessException.class, () -> adminService.updateProductStatus(99L, 1)).getCode());
    }

    @Test
    @DisplayName("updateOrderStatus：PENDING_PAY→PAID 自动补写 payTime")
    void updateOrderStatusToPaidFillsPayTime() {
        when(orderMapper.selectById(10L)).thenReturn(order(OrderStatus.PENDING_PAY.getValue()));
        when(orderMapper.updateStatus(anyLong(), anyString(), anyString(), any())).thenReturn(1);

        adminService.updateOrderStatus(10L, OrderStatus.PAID.getValue());

        verify(orderMapper).updateStatus(eq(10L), eq(OrderStatus.PAID.getValue()),
                eq(OrderStatus.PENDING_PAY.getValue()), any(LocalDateTime.class));
    }

    @Test
    @DisplayName("updateOrderStatus：PAID→SHIPPED 保留原 payTime")
    void updateOrderStatusToShippedKeepsPayTime() {
        LocalDateTime payTime = LocalDateTime.now().minusHours(1);
        Order paidOrder = order(OrderStatus.PAID.getValue());
        paidOrder.setPayTime(payTime);
        when(orderMapper.selectById(10L)).thenReturn(paidOrder);
        when(orderMapper.updateStatus(anyLong(), anyString(), anyString(), any())).thenReturn(1);

        adminService.updateOrderStatus(10L, OrderStatus.SHIPPED.getValue());

        verify(orderMapper).updateStatus(10L, OrderStatus.SHIPPED.getValue(),
                OrderStatus.PAID.getValue(), payTime);
    }

    @Test
    @DisplayName("updateOrderStatus：非法流转/未知状态抛 4104，订单不存在抛 404")
    void updateOrderStatusRejectsInvalidInputs() {
        when(orderMapper.selectById(10L)).thenReturn(order(OrderStatus.SHIPPED.getValue()));
        assertEquals(ResultCode.ORDER_STATUS_INVALID,
                assertThrows(BusinessException.class,
                        () -> adminService.updateOrderStatus(10L, OrderStatus.PENDING_PAY.getValue())).getCode());

        assertEquals(ResultCode.ORDER_STATUS_INVALID,
                assertThrows(BusinessException.class,
                        () -> adminService.updateOrderStatus(10L, "UNKNOWN_STATUS")).getCode());

        when(orderMapper.selectById(99L)).thenReturn(null);
        assertEquals(ResultCode.NOT_FOUND,
                assertThrows(BusinessException.class,
                        () -> adminService.updateOrderStatus(99L, OrderStatus.PAID.getValue())).getCode());

        verify(orderMapper, never()).updateStatus(anyLong(), anyString(), anyString(), any());
    }

    @Test
    @DisplayName("updateOrderStatus：并发更新影响行数为 0 抛 4104")
    void updateOrderStatusConcurrentFailure() {
        when(orderMapper.selectById(10L)).thenReturn(order(OrderStatus.PENDING_PAY.getValue()));
        when(orderMapper.updateStatus(anyLong(), anyString(), anyString(), any())).thenReturn(0);

        assertEquals(ResultCode.ORDER_STATUS_INVALID,
                assertThrows(BusinessException.class,
                        () -> adminService.updateOrderStatus(10L, OrderStatus.PAID.getValue())).getCode());
    }

    @Test
    @DisplayName("updateOrderStatus 声明事务注解")
    void updateOrderStatusIsTransactional() throws Exception {
        assertNotNull(AdminServiceImpl.class.getMethod("updateOrderStatus", Long.class, String.class)
                .getAnnotation(org.springframework.transaction.annotation.Transactional.class));
    }
}
