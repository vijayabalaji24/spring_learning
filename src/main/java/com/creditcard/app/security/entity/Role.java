package com.creditcard.app.security.entity;

/**
 * ADMIN can act on any resource. CUSTOMER is restricted to resources owned by their linked
 * Customer record — enforced by SecurityService, not by Spring's method-security annotations,
 * so the ownership check can consult the resource itself (e.g. a card's customerId).
 */
public enum Role {
    ADMIN,
    CUSTOMER
}
