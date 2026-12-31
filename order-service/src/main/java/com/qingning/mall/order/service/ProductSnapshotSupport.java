package com.qingning.mall.order.service;

import com.qingning.mall.common.web.BusinessException;
import com.qingning.mall.order.client.ProductSnapshot;

import java.util.List;

/**
 * 购物车与下单共用：从商品快照中取出指定规格并生成展示用的规格、图片文本。
 */
final class ProductSnapshotSupport {

    private ProductSnapshotSupport() {
    }

    static ProductSnapshot.SkuSnapshot requireSku(ProductSnapshot product, long skuId) {
        List<ProductSnapshot.SkuSnapshot> skus = product.skus() == null ? List.of() : product.skus();
        return skus.stream()
                .filter(sku -> sku.id() == skuId && sku.productId() == product.id())
                .findFirst()
                .orElseThrow(() -> BusinessException.badRequest("请选择有效的商品规格"));
    }

    static String specOf(ProductSnapshot.SkuSnapshot sku) {
        String value = sku.specValue() == null ? "" : sku.specValue().trim();
        String name = sku.specName() == null ? "" : sku.specName().trim();
        if (name.isEmpty()) {
            return value;
        }
        return name + ": " + value;
    }

    static String imageOf(ProductSnapshot.SkuSnapshot sku, ProductSnapshot product) {
        if (sku.image() != null && !sku.image().isBlank()) {
            return sku.image();
        }
        if (product.images() == null || product.images().isEmpty()) {
            return "";
        }
        return product.images().getFirst();
    }
}
