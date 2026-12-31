package com.qingning.mall.order.model;

import java.math.BigDecimal;

public record OrderSummary(
        String id,
        OrderStatus status,
        String statusText,
        BigDecimal payAmount,
        int itemCount,
        String firstTitle,
        String firstImage,
        String createdAt) {
}
