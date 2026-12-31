package com.qingning.mall.order.controller;

import com.qingning.mall.order.model.AddCartRequest;
import com.qingning.mall.order.model.CartView;
import com.qingning.mall.order.model.SelectAllRequest;
import com.qingning.mall.order.model.UpdateCartRequest;
import com.qingning.mall.order.service.CartService;
import jakarta.validation.Valid;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/cart")
public class CartController {

    private final CartService cartService;

    public CartController(CartService cartService) {
        this.cartService = cartService;
    }

    @GetMapping
    public CartView cart(@AuthenticationPrincipal Jwt jwt) {
        return cartService.getCart(jwt.getSubject());
    }

    @PostMapping("/items")
    public CartView addItem(@AuthenticationPrincipal Jwt jwt, @Valid @RequestBody AddCartRequest request) {
        return cartService.addItem(jwt.getSubject(), request);
    }

    @PutMapping("/items/{id}")
    public CartView updateItem(@AuthenticationPrincipal Jwt jwt, @PathVariable long id,
                               @Valid @RequestBody UpdateCartRequest request) {
        return cartService.updateItem(jwt.getSubject(), id, request);
    }

    @DeleteMapping("/items/{id}")
    public CartView removeItem(@AuthenticationPrincipal Jwt jwt, @PathVariable long id) {
        return cartService.removeItem(jwt.getSubject(), id);
    }

    @PutMapping("/select-all")
    public CartView selectAll(@AuthenticationPrincipal Jwt jwt, @Valid @RequestBody SelectAllRequest request) {
        return cartService.selectAll(jwt.getSubject(), request);
    }

    @DeleteMapping("/selected")
    public CartView removeSelected(@AuthenticationPrincipal Jwt jwt) {
        return cartService.removeSelected(jwt.getSubject());
    }
}
