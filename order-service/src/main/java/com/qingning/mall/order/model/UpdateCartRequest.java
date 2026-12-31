package com.qingning.mall.order.model;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;

public record UpdateCartRequest(
        @Min(value = 1, message = "购买数量至少为 1") @Max(value = 999, message = "购买数量最多为 999") Integer quantity,
        Boolean selected) {
}
