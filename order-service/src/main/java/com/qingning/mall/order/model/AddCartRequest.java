package com.qingning.mall.order.model;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

public record AddCartRequest(
        @NotNull(message = "请选择商品") Long productId,
        @NotNull(message = "请选择商品规格") Long skuId,
        @NotNull(message = "请填写购买数量") @Min(value = 1, message = "购买数量至少为 1") @Max(value = 999, message = "购买数量最多为 999") Integer quantity) {
}
