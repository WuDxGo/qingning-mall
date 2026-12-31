package com.qingning.mall.order.client;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.math.BigDecimal;
import java.util.List;

/**
 * 下单时只需要商品的价格与库存信息，其余字段由反序列化忽略。
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record ProductSnapshot(long id, String title, BigDecimal price, int stock, List<String> images, List<SkuSnapshot> skus) {

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record SkuSnapshot(long id, long productId, String specName, String specValue, BigDecimal price, int stock, String image) {
    }
}
