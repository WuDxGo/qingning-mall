package com.qingning.mall.order.model;

import jakarta.validation.constraints.NotNull;

public record SelectAllRequest(@NotNull(message = "请选择是否全选") Boolean selected) {
}
