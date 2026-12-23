package com.thunisoft.course.common;

import lombok.Data;

import java.util.List;

/** 分页响应：{offset, limit, total, data} */
@Data
public class PageResult<T> {
    private int offset;
    private int limit;
    private long total;
    private List<T> data;

    public static <T> PageResult<T> of(int offset, int limit, long total, List<T> data) {
        PageResult<T> r = new PageResult<>();
        r.offset = offset;
        r.limit = limit;
        r.total = total;
        r.data = data == null ? java.util.Collections.emptyList() : data;
        return r;
    }
}
