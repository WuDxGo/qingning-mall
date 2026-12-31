package com.qingning.mall.order.model;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record AddressRequest(
        @NotBlank(message = "请填写收货人") @Size(max = 30, message = "收货人不能超过 30 个字符") String receiver,
        @NotBlank(message = "请填写手机号") @Pattern(regexp = "^1[3-9]\\d{9}$", message = "手机号格式不正确") String phone,
        @NotBlank(message = "请选择省份") @Size(max = 30, message = "省份不能超过 30 个字符") String province,
        @NotBlank(message = "请选择城市") @Size(max = 30, message = "城市不能超过 30 个字符") String city,
        @NotBlank(message = "请选择区县") @Size(max = 30, message = "区县不能超过 30 个字符") String district,
        @NotBlank(message = "请填写详细地址") @Size(max = 200, message = "详细地址不能超过 200 个字符") String detail,
        @Size(max = 10, message = "地址标签不能超过 10 个字符") String tag,
        Boolean isDefault) {
}
