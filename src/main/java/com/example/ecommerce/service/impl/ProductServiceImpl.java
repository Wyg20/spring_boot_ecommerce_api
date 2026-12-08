package com.example.ecommerce.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.example.ecommerce.common.BusinessException;
import com.example.ecommerce.common.PageResult;
import com.example.ecommerce.common.ResultCode;
import com.example.ecommerce.common.constant.ProductStatus;
import com.example.ecommerce.dto.response.CategoryVO;
import com.example.ecommerce.dto.response.ProductVO;
import com.example.ecommerce.entity.Category;
import com.example.ecommerce.entity.Product;
import com.example.ecommerce.mapper.CategoryMapper;
import com.example.ecommerce.mapper.ProductMapper;
import com.example.ecommerce.service.ProductService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.util.Collections;
import java.util.List;
import java.util.stream.Collectors;

/**
 * 商品与分类查询服务实现。
 */
@Service
@RequiredArgsConstructor
public class ProductServiceImpl implements ProductService {

    private static final int DEFAULT_PAGE_SIZE = 10;
    private static final int MAX_PAGE_SIZE = 50;

    private final ProductMapper productMapper;
    private final CategoryMapper categoryMapper;

    @Override
    public PageResult<ProductVO> list(Long categoryId, Integer pageNum, Integer pageSize) {
        LambdaQueryWrapper<Product> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(Product::getStatus, ProductStatus.ON_SALE);
        wrapper.eq(categoryId != null, Product::getCategoryId, categoryId);
        wrapper.orderByDesc(Product::getCreateTime).orderByAsc(Product::getId);
        Page<Product> page = productMapper.selectPage(newPage(pageNum, pageSize), wrapper);
        return PageResult.of(page.convert(this::toVO));
    }

    @Override
    public ProductVO getById(Long id) {
        Product product = productMapper.selectById(id);
        if (product == null || !ProductStatus.isOnSale(product.getStatus())) {
            throw new BusinessException(ResultCode.NOT_FOUND, "商品不存在或已下架");
        }
        return toVO(product);
    }

    @Override
    public PageResult<ProductVO> search(String keyword, Integer pageNum, Integer pageSize) {
        LambdaQueryWrapper<Product> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(Product::getStatus, ProductStatus.ON_SALE);
        if (StringUtils.hasText(keyword)) {
            String trimmed = keyword.trim();
            wrapper.and(nested -> nested
                    .like(Product::getName, trimmed)
                    .or()
                    .like(Product::getDescription, trimmed));
        }
        wrapper.orderByDesc(Product::getCreateTime).orderByAsc(Product::getId);
        Page<Product> page = productMapper.selectPage(newPage(pageNum, pageSize), wrapper);
        return PageResult.of(page.convert(this::toVO));
    }

    @Override
    public List<CategoryVO> listCategories() {
        List<Category> categories = categoryMapper.selectList(
                new LambdaQueryWrapper<Category>().orderByAsc(Category::getSort).orderByAsc(Category::getId));
        if (categories == null || categories.isEmpty()) {
            return Collections.emptyList();
        }
        return categories.stream()
                .map(category -> CategoryVO.builder()
                        .id(category.getId())
                        .name(category.getName())
                        .parentId(category.getParentId())
                        .sort(category.getSort())
                        .build())
                .collect(Collectors.toList());
    }

    /**
     * 商品实体转 VO，并回填分类名称。
     *
     * @param product 商品实体
     * @return 商品响应
     */
    private ProductVO toVO(Product product) {
        String categoryName = null;
        if (product.getCategoryId() != null) {
            Category category = categoryMapper.selectById(product.getCategoryId());
            if (category != null) {
                categoryName = category.getName();
            }
        }
        return ProductVO.builder()
                .id(product.getId())
                .name(product.getName())
                .description(product.getDescription())
                .price(product.getPrice())
                .stock(product.getStock())
                .categoryId(product.getCategoryId())
                .categoryName(categoryName)
                .status(product.getStatus())
                .image(product.getImage())
                .createTime(product.getCreateTime())
                .build();
    }

    /**
     * 构造规范化分页对象。
     *
     * @param pageNum  页码
     * @param pageSize 每页条数
     * @return MyBatis-Plus 分页对象
     */
    private Page<Product> newPage(Integer pageNum, Integer pageSize) {
        int current = pageNum == null || pageNum < 1 ? 1 : pageNum;
        int size = pageSize == null || pageSize < 1 ? DEFAULT_PAGE_SIZE : Math.min(pageSize, MAX_PAGE_SIZE);
        return new Page<>(current, size);
    }
}
