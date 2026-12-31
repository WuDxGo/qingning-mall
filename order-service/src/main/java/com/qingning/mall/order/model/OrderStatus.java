package com.qingning.mall.order.model;

import com.qingning.mall.common.web.BusinessException;

import java.util.Arrays;

public enum OrderStatus {

    PENDING_PAYMENT("待付款"),
    PENDING_SHIPMENT("待发货"),
    PENDING_RECEIPT("待收货"),
    COMPLETED("已完成"),
    CANCELED("已取消");

    private final String label;

    OrderStatus(String label) {
        this.label = label;
    }

    public String label() {
        return label;
    }

    public static OrderStatus parse(String value) {
        return Arrays.stream(values())
                .filter(status -> status.name().equals(value))
                .findFirst()
                .orElseThrow(() -> BusinessException.badRequest("订单状态不正确"));
    }
}
