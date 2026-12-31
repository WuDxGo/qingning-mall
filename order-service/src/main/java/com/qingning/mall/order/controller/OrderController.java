package com.qingning.mall.order.controller;

import com.qingning.mall.common.api.PageResult;
import com.qingning.mall.order.model.CreateOrderRequest;
import com.qingning.mall.order.model.OrderCounts;
import com.qingning.mall.order.model.OrderDetail;
import com.qingning.mall.order.model.OrderSummary;
import com.qingning.mall.order.service.OrderService;
import jakarta.validation.Valid;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/orders")
public class OrderController {

    private final OrderService orderService;

    public OrderController(OrderService orderService) {
        this.orderService = orderService;
    }

    @GetMapping
    public PageResult<OrderSummary> list(
            @AuthenticationPrincipal Jwt jwt,
            @RequestParam(required = false) String status,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int size) {
        return orderService.listOrders(jwt.getSubject(), status, page, size);
    }

    @GetMapping("/counts")
    public OrderCounts counts(@AuthenticationPrincipal Jwt jwt) {
        return orderService.getCounts(jwt.getSubject());
    }

    @GetMapping("/{id}")
    public OrderDetail detail(@AuthenticationPrincipal Jwt jwt, @PathVariable String id) {
        return orderService.getOrder(jwt.getSubject(), id);
    }

    @PostMapping
    public OrderDetail create(@AuthenticationPrincipal Jwt jwt, @Valid @RequestBody CreateOrderRequest request) {
        return orderService.createOrder(jwt.getSubject(), request);
    }

    @PostMapping("/{id}/pay")
    public OrderDetail pay(@AuthenticationPrincipal Jwt jwt, @PathVariable String id) {
        return orderService.pay(jwt.getSubject(), id);
    }

    @PostMapping("/{id}/ship")
    public OrderDetail ship(@AuthenticationPrincipal Jwt jwt, @PathVariable String id) {
        return orderService.ship(jwt.getSubject(), id);
    }

    @PostMapping("/{id}/confirm")
    public OrderDetail confirm(@AuthenticationPrincipal Jwt jwt, @PathVariable String id) {
        return orderService.confirmReceipt(jwt.getSubject(), id);
    }

    @PostMapping("/{id}/cancel")
    public OrderDetail cancel(@AuthenticationPrincipal Jwt jwt, @PathVariable String id) {
        return orderService.cancel(jwt.getSubject(), id);
    }
}
