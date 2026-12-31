package com.qingning.mall.product.model;

import java.math.BigDecimal;
import java.util.List;

public record ProductSummary(
        long id,
        String title,
        String subtitle,
        BigDecimal price,
        BigDecimal originalPrice,
        int sales,
        String image,
        List<String> tags,
        String shopName,
        String location) {
}
