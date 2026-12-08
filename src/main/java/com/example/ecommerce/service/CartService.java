package com.example.ecommerce.service;

import com.example.ecommerce.dto.request.CartItemRequest;
import com.example.ecommerce.dto.response.CartItemVO;
import com.example.ecommerce.dto.response.CartVO;

import java.util.List;

/**
 * 购物车服务，数据存储在 Redis Hash。
 */
public interface CartService {

    /**
     * 加入购物车，数量累加且不超过库存。
     *
     * @param userId 用户 ID
     * @param req    加入请求
     */
    void add(Long userId, CartItemRequest req);

    /**
     * 查看购物车，含商品最新信息、小计与合计。
     *
     * @param userId 用户 ID
     * @return 购物车
     */
    CartVO getCart(Long userId);

    /**
     * 修改购物车商品数量。
     *
     * @param userId    用户 ID
     * @param productId 商品 ID
     * @param quantity  新数量
     */
    void updateQuantity(Long userId, Long productId, Integer quantity);

    /**
     * 删除购物车中的某个商品。
     *
     * @param userId    用户 ID
     * @param productId 商品 ID
     */
    void remove(Long userId, Long productId);

    /**
     * 清空购物车。
     *
     * @param userId 用户 ID
     */
    void clear(Long userId);

    /**
     * 读取购物车条目，供订单结算使用。
     *
     * @param userId 用户 ID
     * @return 购物车条目列表
     */
    List<CartItemVO> getItems(Long userId);
}
