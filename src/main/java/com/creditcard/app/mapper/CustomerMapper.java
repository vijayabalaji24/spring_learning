package com.creditcard.app.mapper;

import com.creditcard.app.dto.customer.CustomerRequest;
import com.creditcard.app.dto.customer.CustomerResponse;
import com.creditcard.app.entity.Customer;

/**
 * Hand-written mapper instead of MapStruct: for a project this size the mapping is trivial and
 * writing it by hand keeps the object graph fully explicit, which is a good talking point in an
 * interview (you can explain exactly how every field flows entity -> DTO). MapStruct earns its
 * keep once you have dozens of DTOs or nested mapping combinations.
 */
public final class CustomerMapper {

    private CustomerMapper() {
    }

    public static Customer toEntity(CustomerRequest request) {
        return Customer.builder()
                .fullName(request.getFullName())
                .email(request.getEmail())
                .phoneNumber(request.getPhoneNumber())
                .address(request.getAddress())
                .build();
    }

    public static CustomerResponse toResponse(Customer customer) {
        return CustomerResponse.builder()
                .id(customer.getId())
                .fullName(customer.getFullName())
                .email(customer.getEmail())
                .phoneNumber(customer.getPhoneNumber())
                .address(customer.getAddress())
                .createdAt(customer.getCreatedAt())
                .build();
    }
}
