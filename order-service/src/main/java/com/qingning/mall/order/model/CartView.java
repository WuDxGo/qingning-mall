package com.qingning.mall.order.model;

import java.math.BigDecimal;
import java.util.List;

public record CartView(List<CartItem> items, int totalQuantity, BigDecimal selectedAmount, boolean allSelected) {
}
