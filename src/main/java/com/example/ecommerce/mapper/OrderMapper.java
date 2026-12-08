package com.example.ecommerce.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.example.ecommerce.entity.Order;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Update;

import java.time.LocalDateTime;

/**
 * 订单数据访问层。
 */
@Mapper
public interface OrderMapper extends BaseMapper<Order> {

    /**
     * 乐观条件更新订单状态：仅当当前状态等于期望状态时更新成功。
     *
     * @param id      订单 ID
     * @param status  目标状态
     * @param expect  期望的当前状态
     * @param payTime 支付时间（非支付流转时传原值或 null）
     * @return 影响行数（1 成功 / 0 状态已变化）
     */
    @Update("UPDATE t_order SET status = #{status}, pay_time = #{payTime}, update_time = NOW() " +
            "WHERE id = #{id} AND status = #{expect}")
    int updateStatus(@Param("id") Long id,
                     @Param("status") String status,
                     @Param("expect") String expect,
                     @Param("payTime") LocalDateTime payTime);
}
