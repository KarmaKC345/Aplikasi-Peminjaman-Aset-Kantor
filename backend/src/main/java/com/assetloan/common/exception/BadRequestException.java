package com.assetloan.common.exception;

import org.springframework.http.HttpStatus;

/** Input melanggar aturan bisnis (400). */
public class BadRequestException extends BusinessException {

    public BadRequestException(String message) {
        super(HttpStatus.BAD_REQUEST, message);
    }
}
