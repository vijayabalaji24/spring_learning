package com.creditcard.app.security;

/**
 * The single contract the orchestration layer uses to ask "is the current caller allowed to do
 * this". Orchestration classes never touch SecurityContextHolder or JWTs directly — they call
 * this interface, which keeps the authorization policy in one place and out of the JWT plumbing.
 */
public interface SecurityService {

    /** Username of the currently authenticated caller. */
    String getCurrentUsername();

    boolean isAdmin();

    /** Customer id linked to the current caller, or null if the caller is an ADMIN. */
    Long getCurrentCustomerId();

    /** @throws org.springframework.security.access.AccessDeniedException if the caller is not ADMIN. */
    void requireAdmin();

    /**
     * Allows ADMIN unconditionally, or a CUSTOMER whose linked customerId matches the given one.
     * @throws org.springframework.security.access.AccessDeniedException otherwise.
     */
    void requireSelfOrAdmin(Long customerId);
}
