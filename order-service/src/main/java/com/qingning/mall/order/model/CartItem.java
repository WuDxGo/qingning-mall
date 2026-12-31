package com.qingning.mall.order.model;

import java.math.BigDecimal;

public record CartItem(
        long id,
        long productId,
        long skuId,
        String title,
        String spec,
        String image,
        BigDecimal price,
        int quantity,
        boolean selected,
        BigDecimal subtotal) {

    public static CartItem of(long id, long productId, long skuId, String title, String spec, String image,
                              BigDecimal price, int quantity, boolean selected) {
        return new CartItem(id, productId, skuId, title, spec, image, price, quantity, selected,
                price.multiply(BigDecimal.valueOf(quantity)));
    }
}
