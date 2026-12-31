package com.qingning.mall.order.model;

import java.math.BigDecimal;

public record OrderItem(
        long id,
        long productId,
        long skuId,
        String title,
        String spec,
        String image,
        BigDecimal price,
        int quantity,
        BigDecimal subtotal) {
}
