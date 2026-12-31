package com.qingning.mall.order.model;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.List;

/**
 * 两种结算来源二选一：从购物车结算传 cartItemIds，立即购买传 items。
 */
public record CreateOrderRequest(
        @Size(max = 50, message = "一次最多结算 50 件商品") List<Long> cartItemIds,
        @Valid @Size(max = 50, message = "一次最多结算 50 件商品") List<OrderItemRequest> items,
        @NotNull(message = "请选择收货地址") Long addressId,
        @Size(max = 200, message = "备注不能超过 200 个字符") String remark) {

    public record OrderItemRequest(
            @NotNull(message = "请选择商品") Long productId,
            @NotNull(message = "请选择商品规格") Long skuId,
            @NotNull(message = "请填写购买数量") @jakarta.validation.constraints.Min(value = 1, message = "购买数量至少为 1")
            @jakarta.validation.constraints.Max(value = 999, message = "购买数量最多为 999") Integer quantity) {
    }
}
