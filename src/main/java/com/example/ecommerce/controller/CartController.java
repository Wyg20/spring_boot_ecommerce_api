package com.example.ecommerce.controller;

import com.example.ecommerce.common.Result;
import com.example.ecommerce.dto.request.CartItemRequest;
import com.example.ecommerce.dto.response.CartVO;
import com.example.ecommerce.security.UserPrincipal;
import com.example.ecommerce.service.CartService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.validation.annotation.Validated;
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
 * 购物车接口，数据存于 Redis，需登录访问。
 */
@RestController
@RequestMapping("/api/cart")
@RequiredArgsConstructor
@Validated
@Tag(name = "购物车", description = "Redis Hash 购物车操作")
public class CartController {

    private final CartService cartService;

    /**
     * 查看购物车。
     *
     * @param principal 当前用户
     * @return 购物车内容
     */
    @GetMapping
    @Operation(summary = "查看购物车", description = "含商品最新价格、小计与合计")
    public Result<CartVO> list(@AuthenticationPrincipal UserPrincipal principal) {
        return Result.ok(cartService.getCart(principal.getId()));
    }

    /**
     * 加入购物车。
     *
     * @param principal 当前用户
     * @param req       加入请求
     * @return 空数据成功响应
     */
    @PostMapping("/items")
    @Operation(summary = "加入购物车", description = "同商品数量累加，超过库存返回 4102")
    public Result<Void> add(@AuthenticationPrincipal UserPrincipal principal,
                            @Valid @RequestBody CartItemRequest req) {
        cartService.add(principal.getId(), req);
        return Result.ok();
    }

    /**
     * 修改购物车商品数量。
     *
     * @param principal 当前用户
     * @param productId 商品 ID
     * @param quantity  新数量，1-999
     * @return 空数据成功响应
     */
    @PutMapping("/items/{productId}")
    @Operation(summary = "修改购物车数量")
    public Result<Void> update(@AuthenticationPrincipal UserPrincipal principal,
                               @PathVariable("productId") Long productId,
                               @RequestParam("quantity") @Min(1) @Max(999) Integer quantity) {
        cartService.updateQuantity(principal.getId(), productId, quantity);
        return Result.ok();
    }

    /**
     * 删除购物车商品。
     *
     * @param principal 当前用户
     * @param productId 商品 ID
     * @return 空数据成功响应
     */
    @DeleteMapping("/items/{productId}")
    @Operation(summary = "删除购物车商品")
    public Result<Void> remove(@AuthenticationPrincipal UserPrincipal principal,
                               @PathVariable("productId") Long productId) {
        cartService.remove(principal.getId(), productId);
        return Result.ok();
    }

    /**
     * 清空购物车。
     *
     * @param principal 当前用户
     * @return 空数据成功响应
     */
    @DeleteMapping
    @Operation(summary = "清空购物车")
    public Result<Void> clear(@AuthenticationPrincipal UserPrincipal principal) {
        cartService.clear(principal.getId());
        return Result.ok();
    }
}
