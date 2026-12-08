package com.example.ecommerce.controller;

import com.example.ecommerce.common.PageResult;
import com.example.ecommerce.common.Result;
import com.example.ecommerce.dto.response.OrderVO;
import com.example.ecommerce.security.UserPrincipal;
import com.example.ecommerce.service.OrderService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 买家订单接口，需登录访问，仅能操作本人订单。
 */
@RestController
@RequestMapping("/api/orders")
@RequiredArgsConstructor
@Tag(name = "订单", description = "下单、订单列表/详情、模拟支付与取消")
public class OrderController {

    private final OrderService orderService;

    /**
     * 结算整个购物车创建订单。
     *
     * @param principal 当前用户
     * @return 新建订单详情
     */
    @PostMapping
    @Operation(summary = "创建订单", description = "原子扣减库存，成功后清空购物车")
    public Result<OrderVO> create(@AuthenticationPrincipal UserPrincipal principal) {
        return Result.ok(orderService.create(principal.getId()));
    }

    /**
     * 我的订单列表。
     *
     * @param principal 当前用户
     * @param pageNum   页码
     * @param pageSize  每页条数
     * @return 订单分页结果
     */
    @GetMapping
    @Operation(summary = "我的订单列表")
    public Result<PageResult<OrderVO>> list(@AuthenticationPrincipal UserPrincipal principal,
                                           @RequestParam(value = "pageNum", defaultValue = "1") Integer pageNum,
                                           @RequestParam(value = "pageSize", defaultValue = "10") Integer pageSize) {
        return Result.ok(orderService.listMine(principal.getId(), pageNum, pageSize));
    }

    /**
     * 订单详情。
     *
     * @param principal 当前用户
     * @param id        订单 ID
     * @return 订单详情
     */
    @GetMapping("/{id}")
    @Operation(summary = "订单详情", description = "非本人订单返回 403")
    public Result<OrderVO> detail(@AuthenticationPrincipal UserPrincipal principal,
                                  @PathVariable("id") Long id) {
        return Result.ok(orderService.detail(principal.getId(), id));
    }

    /**
     * 模拟支付。
     *
     * @param principal 当前用户
     * @param id        订单 ID
     * @return 成功响应
     */
    @PostMapping("/{id}/pay")
    @Operation(summary = "模拟支付", description = "PENDING_PAY → PAID，记录支付时间")
    public Result<Void> pay(@AuthenticationPrincipal UserPrincipal principal,
                            @PathVariable("id") Long id) {
        orderService.pay(principal.getId(), id);
        Result<Void> result = Result.ok();
        result.setMessage("支付成功");
        return result;
    }

    /**
     * 取消订单。
     *
     * @param principal 当前用户
     * @param id        订单 ID
     * @return 成功响应
     */
    @PostMapping("/{id}/cancel")
    @Operation(summary = "取消订单", description = "仅 PENDING_PAY 状态可取消")
    public Result<Void> cancel(@AuthenticationPrincipal UserPrincipal principal,
                               @PathVariable("id") Long id) {
        orderService.cancel(principal.getId(), id);
        Result<Void> result = Result.ok();
        result.setMessage("取消成功");
        return result;
    }
}
