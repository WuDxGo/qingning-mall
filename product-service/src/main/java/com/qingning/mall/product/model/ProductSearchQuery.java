package com.qingning.mall.product.model;

import java.math.BigDecimal;

public record ProductSearchQuery(
        String keyword,
        Long categoryId,
        String sort,
        BigDecimal minPrice,
        BigDecimal maxPrice,
        int page,
        int size) {
}
