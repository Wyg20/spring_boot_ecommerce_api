package com.example.ecommerce.controller;

import com.example.ecommerce.common.PageResult;
import com.example.ecommerce.common.Result;
import com.example.ecommerce.dto.response.ProductVO;
import com.example.ecommerce.service.ProductService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 商品浏览接口，公开访问，仅可见上架商品。
 */
@RestController
@RequestMapping("/api/products")
@RequiredArgsConstructor
@Tag(name = "商品", description = "商品列表、详情、分类筛选与搜索")
public class ProductController {

    private final ProductService productService;

    /**
     * 分页查询上架商品。
     *
     * @param categoryId 分类 ID，可选
     * @param pageNum    页码，默认 1
     * @param pageSize   每页条数，默认 10，最大 50
     * @return 商品分页结果
     */
    @GetMapping
    @Operation(summary = "商品列表")
    public Result<PageResult<ProductVO>> list(
            @RequestParam(value = "categoryId", required = false) Long categoryId,
            @RequestParam(value = "pageNum", defaultValue = "1") Integer pageNum,
            @RequestParam(value = "pageSize", defaultValue = "10") Integer pageSize) {
        return Result.ok(productService.list(categoryId, pageNum, pageSize));
    }

    /**
     * 关键词搜索商品。
     *
     * @param keyword  关键词
     * @param pageNum  页码
     * @param pageSize 每页条数
     * @return 商品分页结果
     */
    @GetMapping("/search")
    @Operation(summary = "商品搜索", description = "按商品名称或描述模糊匹配")
    public Result<PageResult<ProductVO>> search(
            @RequestParam(value = "keyword", defaultValue = "") String keyword,
            @RequestParam(value = "pageNum", defaultValue = "1") Integer pageNum,
            @RequestParam(value = "pageSize", defaultValue = "10") Integer pageSize) {
        return Result.ok(productService.search(keyword, pageNum, pageSize));
    }

    /**
     * 按分类查询上架商品。
     *
     * @param categoryId 分类 ID
     * @param pageNum    页码
     * @param pageSize   每页条数
     * @return 商品分页结果
     */
    @GetMapping("/category/{categoryId}")
    @Operation(summary = "按分类查询商品")
    public Result<PageResult<ProductVO>> byCategory(
            @PathVariable("categoryId") Long categoryId,
            @RequestParam(value = "pageNum", defaultValue = "1") Integer pageNum,
            @RequestParam(value = "pageSize", defaultValue = "10") Integer pageSize) {
        return Result.ok(productService.list(categoryId, pageNum, pageSize));
    }

    /**
     * 商品详情。
     *
     * @param id 商品 ID
     * @return 商品详情
     */
    @GetMapping("/{id}")
    @Operation(summary = "商品详情")
    public Result<ProductVO> detail(@PathVariable("id") Long id) {
        return Result.ok(productService.getById(id));
    }
}
