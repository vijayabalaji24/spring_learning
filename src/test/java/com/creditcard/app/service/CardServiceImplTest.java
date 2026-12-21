package com.creditcard.app.service;

import com.creditcard.app.dto.card.CardResponse;
import com.creditcard.app.dto.card.CardUpdateRequest;
import com.creditcard.app.entity.CardStatus;
import com.creditcard.app.entity.CardType;
import com.creditcard.app.entity.CreditCard;
import com.creditcard.app.entity.Customer;
import com.creditcard.app.exception.InsufficientCreditLimitException;
import com.creditcard.app.repository.CreditCardRepository;
import com.creditcard.app.repository.CustomerRepository;
import com.creditcard.app.service.impl.CardServiceImpl;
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
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CardServiceImplTest {

    @Mock
    private CreditCardRepository creditCardRepository;

    @Mock
    private CustomerRepository customerRepository;

    private CardServiceImpl cardService;

    private CreditCard card;

    @BeforeEach
    void setUp() {
        cardService = new CardServiceImpl(creditCardRepository, customerRepository);

        Customer customer = Customer.builder().id(1L).fullName("Test User").email("test@example.com").build();
        card = CreditCard.builder()
                .id(1L)
                .cardNumber("4111111111111111")
                .cardType(CardType.VISA)
                .creditLimit(new BigDecimal("1000"))
                .availableBalance(new BigDecimal("600")) // 400 already utilized
                .issuedDate(LocalDate.now())
                .expiryDate(LocalDate.now().plusYears(4))
                .status(CardStatus.ACTIVE)
                .customer(customer)
                .build();
    }

    @Test
    void updateCreditLimit_increase_growsAvailableBalanceByTheSameAmount() {
        when(creditCardRepository.findById(1L)).thenReturn(Optional.of(card));

        CardResponse response = cardService.updateCreditLimit(1L, CardUpdateRequest.builder()
                .creditLimit(new BigDecimal("1500"))
                .build());

        assertThat(response.getCreditLimit()).isEqualByComparingTo("1500");
        assertThat(response.getAvailableBalance()).isEqualByComparingTo("1100"); // 400 still utilized
    }

    @Test
    void updateCreditLimit_belowUtilizedAmount_throwsInsufficientCreditLimit() {
        when(creditCardRepository.findById(1L)).thenReturn(Optional.of(card));

        // 400 is already utilized (1000 limit - 600 available); dropping the limit to 300 is impossible.
        assertThatThrownBy(() -> cardService.updateCreditLimit(1L, CardUpdateRequest.builder()
                .creditLimit(new BigDecimal("300"))
                .build()))
                .isInstanceOf(InsufficientCreditLimitException.class);
    }
}
