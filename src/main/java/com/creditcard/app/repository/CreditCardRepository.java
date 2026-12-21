package com.creditcard.app.repository;

import com.creditcard.app.entity.CreditCard;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface CreditCardRepository extends JpaRepository<CreditCard, Long> {

    List<CreditCard> findByCustomerId(Long customerId);

    Optional<CreditCard> findByCardNumber(String cardNumber);

    boolean existsByCardNumber(String cardNumber);
}
