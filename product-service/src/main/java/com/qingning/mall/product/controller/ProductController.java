package com.qingning.mall.product.controller;

import com.qingning.mall.common.api.PageResult;
import com.qingning.mall.product.model.Category;
import com.qingning.mall.product.model.HomeView;
import com.qingning.mall.product.model.ProductDetail;
import com.qingning.mall.product.model.ProductSearchQuery;
import com.qingning.mall.product.model.ProductSummary;
import com.qingning.mall.product.model.StockChangeRequest;
import com.qingning.mall.product.service.ProductService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigDecimal;
import java.util.List;

@RestController
@RequestMapping("/api")
public class ProductController {

    private final ProductService productService;

    public ProductController(ProductService productService) {
        this.productService = productService;
    }

    @GetMapping("/home")
    public HomeView home() {
        return productService.getHome();
    }

    @GetMapping("/categories")
    public List<Category> categories() {
        return productService.getCategories();
    }

    @GetMapping("/products")
    public PageResult<ProductSummary> search(
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) Long categoryId,
            @RequestParam(required = false) String sort,
            @RequestParam(required = false) BigDecimal minPrice,
            @RequestParam(required = false) BigDecimal maxPrice,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "20") int size) {
        return productService.search(new ProductSearchQuery(keyword, categoryId, sort, minPrice, maxPrice, page, size));
    }

    @GetMapping("/products/{id}")
    public ProductDetail detail(@PathVariable long id) {
        return productService.getDetail(id);
    }

    @PostMapping("/products/{id}/stock/decrease")
    public void decreaseStock(@PathVariable long id, @RequestBody StockChangeRequest request) {
        productService.decreaseStock(id, request);
    }

    @PostMapping("/products/{id}/stock/increase")
    public void increaseStock(@PathVariable long id, @RequestBody StockChangeRequest request) {
        productService.increaseStock(id, request);
    }
}
