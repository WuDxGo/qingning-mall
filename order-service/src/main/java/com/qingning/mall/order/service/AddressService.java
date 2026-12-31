package com.qingning.mall.order.service;

import com.qingning.mall.common.web.BusinessException;
import com.qingning.mall.order.model.Address;
import com.qingning.mall.order.model.AddressRequest;
import com.qingning.mall.order.repository.AddressRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class AddressService {

    private final AddressRepository addressRepository;

    public AddressService(AddressRepository addressRepository) {
        this.addressRepository = addressRepository;
    }

    public List<Address> list(String userId) {
        return addressRepository.findByUser(userId);
    }

    /**
     * 第一条地址自动成为默认地址；显式指定默认时先清掉旧的默认项。
     */
    @Transactional
    public List<Address> create(String userId, AddressRequest request) {
        boolean firstAddress = addressRepository.countByUser(userId) == 0;
        boolean isDefault = firstAddress || Boolean.TRUE.equals(request.isDefault());
        if (isDefault) {
            addressRepository.clearDefault(userId);
        }
        addressRepository.insert(userId, request, isDefault);
        return addressRepository.findByUser(userId);
    }

    @Transactional
    public List<Address> update(String userId, long id, AddressRequest request) {
        Address existing = requireAddress(userId, id);
        boolean isDefault = request.isDefault() == null ? existing.isDefault() : request.isDefault();
        if (isDefault) {
            addressRepository.clearDefault(userId);
        }
        addressRepository.update(id, userId, request, isDefault);
        return addressRepository.findByUser(userId);
    }

    @Transactional
    public List<Address> delete(String userId, long id) {
        requireAddress(userId, id);
        addressRepository.delete(id, userId);
        addressRepository.promoteLatestToDefaultIfNeeded(userId);
        return addressRepository.findByUser(userId);
    }

    public List<Address> setDefault(String userId, long id) {
        requireAddress(userId, id);
        addressRepository.setDefault(id, userId);
        return addressRepository.findByUser(userId);
    }

    public Address requireAddress(String userId, long id) {
        return addressRepository.findByIdAndUser(id, userId)
                .orElseThrow(() -> BusinessException.notFound("收货地址不存在"));
    }
}
