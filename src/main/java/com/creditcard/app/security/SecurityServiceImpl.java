package com.creditcard.app.security;

import com.creditcard.app.security.auth.AppUserPrincipal;
import com.creditcard.app.security.entity.Role;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;

@Service
public class SecurityServiceImpl implements SecurityService {

    @Override
    public String getCurrentUsername() {
        return principal().getUsername();
    }

    @Override
    public boolean isAdmin() {
        return principal().getRole() == Role.ADMIN;
    }

    @Override
    public Long getCurrentCustomerId() {
        return principal().getCustomerId();
    }

    @Override
    public void requireAdmin() {
        if (!isAdmin()) {
            throw new AccessDeniedException("This operation requires an ADMIN role");
        }
    }

    @Override
    public void requireSelfOrAdmin(Long customerId) {
        if (isAdmin()) {
            return;
        }
        Long currentCustomerId = getCurrentCustomerId();
        if (currentCustomerId == null || !currentCustomerId.equals(customerId)) {
            throw new AccessDeniedException("You are not allowed to access this customer's resources");
        }
    }

    private AppUserPrincipal principal() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !(authentication.getPrincipal() instanceof AppUserPrincipal principal)) {
            throw new AccessDeniedException("No authenticated user in context");
        }
        return principal;
    }
}
