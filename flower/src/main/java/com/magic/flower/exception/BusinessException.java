package com.magic.flower.exception;

public class BusinessException extends CustomException {
    public BusinessException(String message) {
        super(message, "BUSINESS_ERROR");
    }
}