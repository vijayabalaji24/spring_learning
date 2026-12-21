package com.creditcard.app.service.impl;

import com.creditcard.app.dto.customer.CustomerRequest;
import com.creditcard.app.dto.customer.CustomerResponse;
import com.creditcard.app.entity.Customer;
import com.creditcard.app.exception.DuplicateResourceException;
import com.creditcard.app.exception.ResourceNotFoundException;
import com.creditcard.app.mapper.CustomerMapper;
import com.creditcard.app.repository.CustomerRepository;
import com.creditcard.app.service.CustomerService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * Class-level @Transactional (read-write) is the default for every method; the two read-only
 * queries below override it with @Transactional(readOnly = true), which lets Hibernate skip
 * dirty-checking bookkeeping - a small but real performance win, and a common interview question
 * ("what does readOnly actually do?").
 */
@Service
@RequiredArgsConstructor
@Transactional
public class CustomerServiceImpl implements CustomerService {

    private final CustomerRepository customerRepository;

    @Override
    public CustomerResponse createCustomer(CustomerRequest request) {
        if (customerRepository.existsByEmail(request.getEmail())) {
            throw new DuplicateResourceException("Customer already exists with email: " + request.getEmail());
        }
        Customer saved = customerRepository.save(CustomerMapper.toEntity(request));
        return CustomerMapper.toResponse(saved);
    }

    @Override
    @Transactional(readOnly = true)
    public CustomerResponse getCustomerById(Long id) {
        return CustomerMapper.toResponse(findCustomerOrThrow(id));
    }

    @Override
    @Transactional(readOnly = true)
    public List<CustomerResponse> getAllCustomers() {
        return customerRepository.findAll().stream()
                .map(CustomerMapper::toResponse)
                .toList();
    }

    @Override
    public CustomerResponse updateCustomer(Long id, CustomerRequest request) {
        // No explicit save() call: `customer` is a managed entity inside this transaction, so
        // Hibernate's dirty checking flushes these field changes to the DB automatically on commit.
        Customer customer = findCustomerOrThrow(id);
        customer.setFullName(request.getFullName());
        customer.setPhoneNumber(request.getPhoneNumber());
        customer.setAddress(request.getAddress());
        return CustomerMapper.toResponse(customer);
    }

    @Override
    public void deleteCustomer(Long id) {
        customerRepository.delete(findCustomerOrThrow(id));
    }

    private Customer findCustomerOrThrow(Long id) {
        return customerRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Customer not found with id: " + id));
    }
}
