package com.creditcard.app.mapper;

import com.creditcard.app.dto.card.CardResponse;
import com.creditcard.app.entity.CreditCard;

public final class CardMapper {

    private CardMapper() {
    }

    public static CardResponse toResponse(CreditCard card) {
        return CardResponse.builder()
                .id(card.getId())
                .maskedCardNumber(mask(card.getCardNumber()))
                .cardType(card.getCardType())
                .creditLimit(card.getCreditLimit())
                .availableBalance(card.getAvailableBalance())
                .issuedDate(card.getIssuedDate())
                .expiryDate(card.getExpiryDate())
                .status(card.getStatus())
                .customerId(card.getCustomer().getId())
                .build();
    }

    // Never return the full PAN (Primary Account Number) over the API - a basic PCI-DSS-style
    // habit worth having even in a learning project: show only the last 4 digits.
    private static String mask(String cardNumber) {
        if (cardNumber == null || cardNumber.length() < 4) {
            return cardNumber;
        }
        return "**** **** **** " + cardNumber.substring(cardNumber.length() - 4);
    }
}
