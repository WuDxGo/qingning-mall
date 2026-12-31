package com.qingning.mall.common.api;

import java.util.List;

/**
 * 分页结果。totalPages 由 total 与 size 推导，避免调用方各自计算。
 */
public record PageResult<T>(List<T> items, long total, int page, int size, long totalPages) {

    public static <T> PageResult<T> of(List<T> items, long total, int page, int size) {
        long totalPages = size <= 0 ? 0 : (total + size - 1) / size;
        return new PageResult<>(List.copyOf(items), total, page, size, totalPages);
    }
}
