package com.creditcard.app.service;

import com.creditcard.app.dto.transaction.TransactionRequest;
import com.creditcard.app.dto.transaction.TransactionResponse;
import com.creditcard.app.entity.CardStatus;
import com.creditcard.app.entity.CardType;
import com.creditcard.app.entity.CreditCard;
import com.creditcard.app.entity.Customer;
import com.creditcard.app.entity.Transaction;
import com.creditcard.app.entity.TransactionStatus;
import com.creditcard.app.entity.TransactionType;
import com.creditcard.app.exception.CardNotActiveException;
import com.creditcard.app.exception.InsufficientCreditLimitException;
import com.creditcard.app.exception.ResourceNotFoundException;
import com.creditcard.app.repository.CreditCardRepository;
import com.creditcard.app.repository.TransactionRepository;
import com.creditcard.app.service.impl.TransactionServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

/**
 * Unit tests for the business rules that matter most in this domain: does a purchase correctly
 * reduce the available balance, does it reject amounts over the limit, and is a blocked card
 * rejected outright. The repositories are mocked with Mockito so these tests run in milliseconds
 * with no Spring context and no database - that's the point of a "unit" test versus an
 * "integration" test (see CreditCardFlowIntegrationTest for the latter).
 */
@ExtendWith(MockitoExtension.class)
class TransactionServiceImplTest {

    @Mock
    private TransactionRepository transactionRepository;

    @Mock
    private CreditCardRepository creditCardRepository;

    private TransactionServiceImpl transactionService;

    private CreditCard card;

    @BeforeEach
    void setUp() {
        transactionService = new TransactionServiceImpl(transactionRepository, creditCardRepository);

        Customer customer = Customer.builder().id(1L).fullName("Test User").email("test@example.com").build();
        card = CreditCard.builder()
                .id(1L)
                .cardNumber("4111111111111111")
                .cardType(CardType.VISA)
                .creditLimit(new BigDecimal("1000"))
                .availableBalance(new BigDecimal("1000"))
                .issuedDate(LocalDate.now())
                .expiryDate(LocalDate.now().plusYears(4))
                .status(CardStatus.ACTIVE)
                .customer(customer)
                .build();
    }

    @Test
    void purchase_reducesAvailableBalance() {
        when(creditCardRepository.findById(1L)).thenReturn(Optional.of(card));
        when(transactionRepository.save(any(Transaction.class))).thenAnswer(invocation -> invocation.getArgument(0));

        TransactionRequest request = TransactionRequest.builder()
                .cardId(1L)
                .amount(new BigDecimal("200"))
                .merchantName("Amazon")
                .transactionType(TransactionType.PURCHASE)
                .build();

        TransactionResponse response = transactionService.createTransaction(request);

        assertThat(response.getStatus()).isEqualTo(TransactionStatus.SUCCESS);
        assertThat(card.getAvailableBalance()).isEqualByComparingTo("800");
    }

    @Test
    void purchase_exceedingBalance_throwsInsufficientCreditLimit() {
        when(creditCardRepository.findById(1L)).thenReturn(Optional.of(card));

        TransactionRequest request = TransactionRequest.builder()
                .cardId(1L)
                .amount(new BigDecimal("5000"))
                .merchantName("Amazon")
                .transactionType(TransactionType.PURCHASE)
                .build();

        assertThatThrownBy(() -> transactionService.createTransaction(request))
                .isInstanceOf(InsufficientCreditLimitException.class);
    }

    @Test
    void transaction_onBlockedCard_throwsCardNotActive() {
        card.setStatus(CardStatus.BLOCKED);
        when(creditCardRepository.findById(1L)).thenReturn(Optional.of(card));

        TransactionRequest request = TransactionRequest.builder()
                .cardId(1L)
                .amount(new BigDecimal("50"))
                .merchantName("Amazon")
                .transactionType(TransactionType.PURCHASE)
                .build();

        assertThatThrownBy(() -> transactionService.createTransaction(request))
                .isInstanceOf(CardNotActiveException.class);
    }

    @Test
    void payment_increasesBalance_cappedAtCreditLimit() {
        card.setAvailableBalance(new BigDecimal("900"));
        when(creditCardRepository.findById(1L)).thenReturn(Optional.of(card));
        when(transactionRepository.save(any(Transaction.class))).thenAnswer(invocation -> invocation.getArgument(0));

        TransactionRequest request = TransactionRequest.builder()
                .cardId(1L)
                .amount(new BigDecimal("500"))
                .merchantName("Bill Payment")
                .transactionType(TransactionType.PAYMENT)
                .build();

        transactionService.createTransaction(request);

        assertThat(card.getAvailableBalance()).isEqualByComparingTo("1000");
    }

    @Test
    void deleteTransaction_purchase_restoresAvailableBalance() {
        card.setAvailableBalance(new BigDecimal("800")); // 200 already spent out of a 1000 limit
        Transaction purchase = Transaction.builder()
                .id(10L)
                .creditCard(card)
                .amount(new BigDecimal("200"))
                .transactionType(TransactionType.PURCHASE)
                .status(TransactionStatus.SUCCESS)
                .build();
        when(transactionRepository.findById(10L)).thenReturn(Optional.of(purchase));

        transactionService.deleteTransaction(10L);

        assertThat(card.getAvailableBalance()).isEqualByComparingTo("1000");
    }

    @Test
    void deleteTransaction_payment_reducesAvailableBalanceBack() {
        card.setAvailableBalance(new BigDecimal("1000")); // fully paid off, at the limit
        Transaction payment = Transaction.builder()
                .id(11L)
                .creditCard(card)
                .amount(new BigDecimal("300"))
                .transactionType(TransactionType.PAYMENT)
                .status(TransactionStatus.SUCCESS)
                .build();
        when(transactionRepository.findById(11L)).thenReturn(Optional.of(payment));

        transactionService.deleteTransaction(11L);

        assertThat(card.getAvailableBalance()).isEqualByComparingTo("700");
    }

    @Test
    void createTransaction_cardNotFound_throwsResourceNotFound() {
        when(creditCardRepository.findById(99L)).thenReturn(Optional.empty());

        TransactionRequest request = TransactionRequest.builder()
                .cardId(99L)
                .amount(new BigDecimal("50"))
                .merchantName("Amazon")
                .transactionType(TransactionType.PURCHASE)
                .build();

        assertThatThrownBy(() -> transactionService.createTransaction(request))
                .isInstanceOf(ResourceNotFoundException.class);
    }
}
