package com.qingning.mall.order.model;

import java.math.BigDecimal;

/**
 * 与 orders 表一行对应的内部读取模型。
 */
public record OrderRow(
        String id,
        String userId,
        OrderStatus status,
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
        String canceledAt) {
}
