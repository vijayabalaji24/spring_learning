package com.creditcard.app.exception;

public class CardNotActiveException extends RuntimeException {

    public CardNotActiveException(String message) {
        super(message);
    }
}
