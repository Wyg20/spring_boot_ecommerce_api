package com.example.ecommerce.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.example.ecommerce.entity.Product;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Update;

/**
 * 商品数据访问层。
 */
@Mapper
public interface ProductMapper extends BaseMapper<Product> {

    /**
     * 原子条件扣减库存，防止并发超卖。
     *
     * <p>仅当商品上架且库存充足时更新成功；影响行数为 0 即视为库存不足或商品下架。</p>
     *
     * @param id  商品 ID
     * @param qty 扣减数量
     * @return 影响行数（1 成功 / 0 失败）
     */
    @Update("UPDATE t_product SET stock = stock - #{qty}, update_time = NOW() " +
            "WHERE id = #{id} AND status = 1 AND stock >= #{qty}")
    int deductStock(@Param("id") Long id, @Param("qty") Integer qty);
}
