package com.qingning.mall.order.client;

import com.qingning.mall.order.config.FeignConfig;
import com.qingning.mall.order.model.StockChangeRequest;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;

@FeignClient(name = "product-service", url = "${mall.services.product-url}", configuration = FeignConfig.class)
public interface ProductClient {

    @GetMapping("/api/products/{id}")
    ProductSnapshot getProduct(@PathVariable("id") long id);

    @PostMapping("/api/products/{id}/stock/decrease")
    void decreaseStock(@PathVariable("id") long productId, @RequestBody StockChangeRequest request);

    @PostMapping("/api/products/{id}/stock/increase")
    void increaseStock(@PathVariable("id") long productId, @RequestBody StockChangeRequest request);
}
