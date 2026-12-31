package com.qingning.mall.product.model;

import java.math.BigDecimal;

public record Sku(long id, long productId, String specName, String specValue, BigDecimal price, int stock, String image) {
}
