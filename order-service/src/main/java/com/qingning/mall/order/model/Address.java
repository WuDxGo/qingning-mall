package com.qingning.mall.order.model;

public record Address(
        long id,
        String receiver,
        String phone,
        String province,
        String city,
        String district,
        String detail,
        String tag,
        boolean isDefault) {

    public String fullAddress() {
        return province + city + district + detail;
    }
}
