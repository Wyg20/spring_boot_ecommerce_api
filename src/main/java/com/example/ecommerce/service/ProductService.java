package com.example.ecommerce.service;

import com.example.ecommerce.common.PageResult;
import com.example.ecommerce.dto.response.CategoryVO;
import com.example.ecommerce.dto.response.ProductVO;

import java.util.List;

/**
 * 商品与分类查询服务。
 */
public interface ProductService {

    /**
     * 分页查询上架商品。
     *
     * @param categoryId 分类 ID，为 null 时查全部
     * @param pageNum    页码，从 1 开始
     * @param pageSize   每页条数
     * @return 分页结果
     */
    PageResult<ProductVO> list(Long categoryId, Integer pageNum, Integer pageSize);

    /**
     * 查询商品详情，仅上架商品可见。
     *
     * @param id 商品 ID
     * @return 商品详情
     */
    ProductVO getById(Long id);

    /**
     * 按关键词搜索上架商品。
     *
     * @param keyword  关键词
     * @param pageNum  页码
     * @param pageSize 每页条数
     * @return 分页结果
     */
    PageResult<ProductVO> search(String keyword, Integer pageNum, Integer pageSize);

    /**
     * 查询全部分类，按 sort 升序。
     *
     * @return 分类列表
     */
    List<CategoryVO> listCategories();
}
