package com.qingning.mall.product.model;

import java.util.List;

public record HomeView(
        List<Banner> banners,
        List<Category> categories,
        List<HotKeyword> hotKeywords,
        List<ProductSummary> featured,
        List<ProductSummary> hotSales) {
}
