package com.example.ecommerce.controller;

import com.example.ecommerce.common.PageResult;
import com.example.ecommerce.common.Result;
import com.example.ecommerce.dto.request.OrderStatusRequest;
import com.example.ecommerce.dto.request.ProductSaveRequest;
import com.example.ecommerce.dto.request.ProductStatusRequest;
import com.example.ecommerce.dto.response.OrderVO;
import com.example.ecommerce.dto.response.ProductVO;
import com.example.ecommerce.service.AdminService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 后台管理接口，仅 ADMIN 角色可访问。
 */
@RestController
@RequestMapping("/api/admin")
@RequiredArgsConstructor
@Tag(name = "后台管理", description = "商品管理与订单管理，仅 ADMIN 角色")
public class AdminController {

    private final AdminService adminService;

    /**
     * 新增商品。
     *
     * @param req 商品保存请求
     * @return 新商品 ID
     */
    @PostMapping("/products")
    @Operation(summary = "新增商品", description = "默认上架状态")
    public Result<Long> createProduct(@Valid @RequestBody ProductSaveRequest req) {
        return Result.ok(adminService.createProduct(req));
    }

    /**
     * 编辑商品。
     *
     * @param id  商品 ID
     * @param req 商品保存请求
     * @return 空数据成功响应
     */
    @PutMapping("/products/{id}")
    @Operation(summary = "编辑商品")
    public Result<Void> updateProduct(@PathVariable("id") Long id,
                                      @Valid @RequestBody ProductSaveRequest req) {
        adminService.updateProduct(id, req);
        return Result.ok();
    }

    /**
     * 删除商品。
     *
     * @param id 商品 ID
     * @return 空数据成功响应
     */
    @DeleteMapping("/products/{id}")
    @Operation(summary = "删除商品")
    public Result<Void> deleteProduct(@PathVariable("id") Long id) {
        adminService.deleteProduct(id);
        return Result.ok();
    }

    /**
     * 商品上下架。
     *
     * @param id  商品 ID
     * @param req 状态请求
     * @return 空数据成功响应
     */
    @PutMapping("/products/{id}/status")
    @Operation(summary = "商品上下架", description = "status：1 上架 / 0 下架")
    public Result<Void> updateStatus(@PathVariable("id") Long id,
                                     @Valid @RequestBody ProductStatusRequest req) {
        adminService.updateProductStatus(id, req.getStatus());
        return Result.ok();
    }

    /**
     * 后台商品列表，含下架商品。
     *
     * @param pageNum  页码
     * @param pageSize 每页条数
     * @return 商品分页结果
     */
    @GetMapping("/products")
    @Operation(summary = "后台商品列表")
    public Result<PageResult<ProductVO>> listProducts(
            @RequestParam(value = "pageNum", defaultValue = "1") Integer pageNum,
            @RequestParam(value = "pageSize", defaultValue = "10") Integer pageSize) {
        return Result.ok(adminService.listProducts(pageNum, pageSize));
    }

    /**
     * 后台订单多条件查询。
     *
     * @param status   订单状态
     * @param userId   用户 ID
     * @param orderNo  订单号
     * @param pageNum  页码
     * @param pageSize 每页条数
     * @return 订单分页结果
     */
    @GetMapping("/orders")
    @Operation(summary = "后台订单列表", description = "支持按状态、用户 ID、订单号筛选")
    public Result<PageResult<OrderVO>> listOrders(
            @RequestParam(value = "status", required = false) String status,
            @RequestParam(value = "userId", required = false) Long userId,
            @RequestParam(value = "orderNo", required = false) String orderNo,
            @RequestParam(value = "pageNum", defaultValue = "1") Integer pageNum,
            @RequestParam(value = "pageSize", defaultValue = "10") Integer pageSize) {
        return Result.ok(adminService.listOrders(status, userId, orderNo, pageNum, pageSize));
    }

    /**
     * 后台更新订单状态，按状态机校验。
     *
     * @param id  订单 ID
     * @param req 状态请求
     * @return 空数据成功响应
     */
    @PutMapping("/orders/{id}/status")
    @Operation(summary = "更新订单状态", description = "仅允许 PENDING_PAY→PAID/CANCELLED、PAID→SHIPPED、SHIPPED→COMPLETED")
    public Result<Void> updateOrderStatus(@PathVariable("id") Long id,
                                          @Valid @RequestBody OrderStatusRequest req) {
        adminService.updateOrderStatus(id, req.getStatus());
        return Result.ok();
    }
}
