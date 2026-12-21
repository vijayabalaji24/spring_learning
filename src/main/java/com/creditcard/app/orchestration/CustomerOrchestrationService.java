package com.creditcard.app.orchestration;

import com.creditcard.app.dto.customer.CustomerRequest;
import com.creditcard.app.dto.customer.CustomerResponse;
import com.creditcard.app.security.SecurityService;
import com.creditcard.app.service.CustomerService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * Sits between CustomerController and CustomerService: every method first asks SecurityService
 * whether the current caller is allowed to touch the resource, then delegates the actual work to
 * the business-logic service. Controllers never call CustomerService directly.
 */
@Service
@RequiredArgsConstructor
public class CustomerOrchestrationService {

    private final CustomerService customerService;
    private final SecurityService securityService;

    public CustomerResponse createCustomer(CustomerRequest request) {
        securityService.requireAdmin();
        return customerService.createCustomer(request);
    }

    public CustomerResponse getCustomerById(Long id) {
        securityService.requireSelfOrAdmin(id);
        return customerService.getCustomerById(id);
    }

    public List<CustomerResponse> getAllCustomers() {
        securityService.requireAdmin();
        return customerService.getAllCustomers();
    }

    public CustomerResponse updateCustomer(Long id, CustomerRequest request) {
        securityService.requireSelfOrAdmin(id);
        return customerService.updateCustomer(id, request);
    }

    public void deleteCustomer(Long id) {
        securityService.requireAdmin();
        customerService.deleteCustomer(id);
    }
}
