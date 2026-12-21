package com.creditcard.app.config;

import com.creditcard.app.entity.CardStatus;
import com.creditcard.app.entity.CardType;
import com.creditcard.app.entity.CreditCard;
import com.creditcard.app.entity.Customer;
import com.creditcard.app.repository.CreditCardRepository;
import com.creditcard.app.repository.CustomerRepository;
import com.creditcard.app.security.entity.AppUser;
import com.creditcard.app.security.entity.Role;
import com.creditcard.app.security.repository.AppUserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * Runs once on startup so the H2 in-memory database always has something to explore via
 * /h2-console or Swagger without having to POST data manually first. CommandLineRunner beans
 * run after the application context is fully initialized.
 */
@Component
@RequiredArgsConstructor
public class DataSeeder implements CommandLineRunner {

    private final CustomerRepository customerRepository;
    private final CreditCardRepository creditCardRepository;
    private final AppUserRepository appUserRepository;
    private final PasswordEncoder passwordEncoder;

    @Override
    public void run(String... args) {
        Customer customer = customerRepository.save(Customer.builder()
                .fullName("Vijay Balaji")
                .email("vijay@example.com")
                .phoneNumber("9876543210")
                .address("Chennai, India")
                .build());

        creditCardRepository.save(CreditCard.builder()
                .cardNumber("4111111111111111")
                .cardType(CardType.VISA)
                .creditLimit(new BigDecimal("50000"))
                .availableBalance(new BigDecimal("50000"))
                .issuedDate(LocalDate.now())
                .expiryDate(LocalDate.now().plusYears(4))
                .status(CardStatus.ACTIVE)
                .customer(customer)
                .build());

        // Login credentials for trying the API end-to-end via /api/auth/login. "admin" can act on
        // any resource; "vijay" is scoped to the seeded customer above via customerId.
        appUserRepository.save(AppUser.builder()
                .username("admin")
                .password(passwordEncoder.encode("admin123"))
                .role(Role.ADMIN)
                .build());

        appUserRepository.save(AppUser.builder()
                .username("vijay")
                .password(passwordEncoder.encode("vijay123"))
                .role(Role.CUSTOMER)
                .customerId(customer.getId())
                .build());
    }
}
