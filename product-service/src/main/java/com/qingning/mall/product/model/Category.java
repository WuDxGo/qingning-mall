package com.qingning.mall.product.model;

public record Category(long id, long parentId, String name, String icon, int sort) {
}
