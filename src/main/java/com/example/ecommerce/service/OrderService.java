package com.example.ecommerce.service;

import com.example.ecommerce.common.PageResult;
import com.example.ecommerce.dto.response.OrderVO;

/**
 * 订单服务。
 */
public interface OrderService {

    /**
     * 结算整个购物车创建订单，原子扣减库存。
     *
     * @param userId 用户 ID
     * @return 订单详情
     */
    OrderVO create(Long userId);

    /**
     * 查询我的订单列表。
     *
     * @param userId   用户 ID
     * @param pageNum  页码
     * @param pageSize 每页条数
     * @return 分页结果
     */
    PageResult<OrderVO> listMine(Long userId, Integer pageNum, Integer pageSize);

    /**
     * 查询订单详情，非本人订单返回 403。
     *
     * @param userId  用户 ID
     * @param orderId 订单 ID
     * @return 订单详情
     */
    OrderVO detail(Long userId, Long orderId);

    /**
     * 模拟支付：PENDING_PAY → PAID。
     *
     * @param userId  用户 ID
     * @param orderId 订单 ID
     */
    void pay(Long userId, Long orderId);

    /**
     * 取消订单：PENDING_PAY → CANCELLED。
     *
     * @param userId  用户 ID
     * @param orderId 订单 ID
     */
    void cancel(Long userId, Long orderId);
}
