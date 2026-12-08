package com.example.ecommerce.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.example.ecommerce.entity.OrderItem;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 订单明细数据访问层。
 */
@Mapper
public interface OrderItemMapper extends BaseMapper<OrderItem> {

    /**
     * 批量插入订单明细，使用 MyBatis 动态 SQL，无需 XML 映射文件。
     *
     * @param list 订单明细列表
     * @return 插入行数
     */
    @Insert("<script>" +
            "INSERT INTO t_order_item (order_id, product_id, product_name, price, quantity) VALUES " +
            "<foreach collection='list' item='item' separator=','>" +
            "(#{item.orderId}, #{item.productId}, #{item.productName}, #{item.price}, #{item.quantity})" +
            "</foreach>" +
            "</script>")
    int batchInsert(@Param("list") List<OrderItem> list);
}
