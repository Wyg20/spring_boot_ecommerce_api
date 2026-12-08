package com.example.ecommerce.common;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Collections;
import java.util.List;

/**
 * 分页响应封装，字段与 MyBatis-Plus {@link Page} 保持一致。
 *
 * @param <T> 记录类型
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PageResult<T> {

    /** 总记录数。 */
    private long total;

    /** 总页数。 */
    private long pages;

    /** 当前页码。 */
    private long current;

    /** 每页条数。 */
    private long size;

    /** 当前页记录。 */
    private List<T> records;

    /**
     * 由 MyBatis-Plus 分页对象转换。
     *
     * @param page MyBatis-Plus 分页结果
     * @param <T>  记录类型
     * @return 分页响应
     */
    public static <T> PageResult<T> of(IPage<T> page) {
        if (page == null) {
            return new PageResult<>(0L, 0L, 1L, 10L, Collections.emptyList());
        }
        return new PageResult<>(
                page.getTotal(),
                page.getPages(),
                page.getCurrent(),
                page.getSize(),
                page.getRecords() == null ? Collections.emptyList() : page.getRecords());
    }

    /**
     * 由显式分页参数构造。
     *
     * @param total   总记录数
     * @param pages   总页数
     * @param current 当前页码
     * @param size    每页条数
     * @param records 当前页记录
     * @param <T>     记录类型
     * @return 分页响应
     */
    public static <T> PageResult<T> of(long total, long pages, long current, long size, List<T> records) {
        return new PageResult<>(total, pages, current, size,
                records == null ? Collections.emptyList() : records);
    }
}
