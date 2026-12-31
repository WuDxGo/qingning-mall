package com.qingning.mall.order.model;

public record StockChangeRequest(Long skuId, Integer quantity) {
}
