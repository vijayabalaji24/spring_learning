package com.creditcard.app.dto.card;

import com.creditcard.app.entity.CardStatus;
import com.creditcard.app.entity.CardType;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDate;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CardResponse {

    private Long id;
    private String maskedCardNumber;
    private CardType cardType;
    private BigDecimal creditLimit;
    private BigDecimal availableBalance;
    private LocalDate issuedDate;
    private LocalDate expiryDate;
    private CardStatus status;
    private Long customerId;
}
