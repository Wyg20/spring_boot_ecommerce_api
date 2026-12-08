package com.example.ecommerce.service;

import com.example.ecommerce.common.PageResult;
import com.example.ecommerce.dto.request.ProductSaveRequest;
import com.example.ecommerce.dto.response.OrderVO;
import com.example.ecommerce.dto.response.ProductVO;

/**
 * 后台商品与订单管理服务。
 */
public interface AdminService {

    /**
     * 新增商品。
     *
     * @param req 商品保存请求
     * @return 新商品 ID
     */
    Long createProduct(ProductSaveRequest req);

    /**
     * 编辑商品。
     *
     * @param id  商品 ID
     * @param req 商品保存请求
     */
    void updateProduct(Long id, ProductSaveRequest req);

    /**
     * 删除商品。
     *
     * @param id 商品 ID
     */
    void deleteProduct(Long id);

    /**
     * 商品上下架。
     *
     * @param id     商品 ID
     * @param status 1 上架 / 0 下架
     */
    void updateProductStatus(Long id, Integer status);

    /**
     * 后台商品列表（含下架商品）。
     *
     * @param pageNum  页码
     * @param pageSize 每页条数
     * @return 分页结果
     */
    PageResult<ProductVO> listProducts(Integer pageNum, Integer pageSize);

    /**
     * 后台订单多条件查询。
     *
     * @param status   订单状态，可为空
     * @param userId   用户 ID，可为空
     * @param orderNo  订单号，可为空
     * @param pageNum  页码
     * @param pageSize 每页条数
     * @return 分页结果
     */
    PageResult<OrderVO> listOrders(String status, Long userId, String orderNo,
                                   Integer pageNum, Integer pageSize);

    /**
     * 按状态机更新订单状态。
     *
     * @param orderId 订单 ID
     * @param status  目标状态
     */
    void updateOrderStatus(Long orderId, String status);
}
