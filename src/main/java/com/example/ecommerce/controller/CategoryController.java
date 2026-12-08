package com.example.ecommerce.controller;

import com.example.ecommerce.common.Result;
import com.example.ecommerce.dto.response.CategoryVO;
import com.example.ecommerce.service.ProductService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 商品分类接口，公开访问。
 */
@RestController
@RequestMapping("/api/categories")
@RequiredArgsConstructor
@Tag(name = "分类", description = "商品分类列表")
public class CategoryController {

    private final ProductService productService;

    /**
     * 查询全部分类。
     *
     * @return 分类列表
     */
    @GetMapping
    @Operation(summary = "分类列表", description = "按 sort 升序返回全部分类")
    public Result<List<CategoryVO>> list() {
        return Result.ok(productService.listCategories());
    }
}
