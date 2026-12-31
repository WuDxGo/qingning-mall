package com.qingning.mall.product.model;

public record Review(long id, String userName, int rating, String content, String spec, String createdAt) {
}
