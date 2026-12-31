package com.qingning.mall.product.model;

import java.math.BigDecimal;
import java.util.List;

public record ProductDetail(
        long id,
        long categoryId,
        String categoryName,
        String title,
        String subtitle,
        BigDecimal price,
        BigDecimal originalPrice,
        int sales,
        int stock,
        List<String> images,
        List<String> tags,
        String shopName,
        String shopLocation,
        List<ProductAttribute> attributes,
        List<Sku> skus,
        List<String> services,
        String detailText,
        List<String> detailImages,
        List<Review> reviews,
        List<ProductSummary> recommend) {
}
