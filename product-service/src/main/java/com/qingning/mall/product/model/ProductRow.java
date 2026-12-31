package com.qingning.mall.product.model;

import java.math.BigDecimal;

/**
 * 与 product 表一行对应的内部读取模型，由仓储转换为对外的详情模型。
 */
public record ProductRow(
        long id,
        long categoryId,
        String title,
        String subtitle,
        BigDecimal price,
        BigDecimal originalPrice,
        int sales,
        int stock,
        String mainImage,
        String images,
        String tags,
        String shopName,
        String shopLocation,
        String attributes,
        String detailImages,
        String detailText,
        String services) {
}
