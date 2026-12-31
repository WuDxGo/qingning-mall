package com.qingning.mall.order.controller;

import com.qingning.mall.order.model.Address;
import com.qingning.mall.order.model.AddressRequest;
import com.qingning.mall.order.service.AddressService;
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

import java.util.List;

@RestController
@RequestMapping("/api/addresses")
public class AddressController {

    private final AddressService addressService;

    public AddressController(AddressService addressService) {
        this.addressService = addressService;
    }

    @GetMapping
    public List<Address> list(@AuthenticationPrincipal Jwt jwt) {
        return addressService.list(jwt.getSubject());
    }

    @PostMapping
    public List<Address> create(@AuthenticationPrincipal Jwt jwt, @Valid @RequestBody AddressRequest request) {
        return addressService.create(jwt.getSubject(), request);
    }

    @PutMapping("/{id}")
    public List<Address> update(@AuthenticationPrincipal Jwt jwt, @PathVariable long id,
                                @Valid @RequestBody AddressRequest request) {
        return addressService.update(jwt.getSubject(), id, request);
    }

    @DeleteMapping("/{id}")
    public List<Address> delete(@AuthenticationPrincipal Jwt jwt, @PathVariable long id) {
        return addressService.delete(jwt.getSubject(), id);
    }

    @PutMapping("/{id}/default")
    public List<Address> setDefault(@AuthenticationPrincipal Jwt jwt, @PathVariable long id) {
        return addressService.setDefault(jwt.getSubject(), id);
    }
}
