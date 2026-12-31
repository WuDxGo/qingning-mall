package com.qingning.mall.order.model;

public record OrderCounts(
        long pendingPayment,
        long pendingShipment,
        long pendingReceipt,
        long completed,
        long canceled,
        long all) {
}
