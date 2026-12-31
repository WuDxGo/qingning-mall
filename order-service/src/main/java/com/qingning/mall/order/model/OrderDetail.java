package com.qingning.mall.order.model;

import java.math.BigDecimal;
import java.util.List;

public record OrderDetail(
        String id,
        OrderStatus status,
        String statusText,
        BigDecimal totalAmount,
        BigDecimal freight,
        BigDecimal payAmount,
        String receiver,
        String phone,
        String address,
        String remark,
        String createdAt,
        String paidAt,
        String shippedAt,
        String finishedAt,
        String canceledAt,
        List<OrderItem> items) {
}
