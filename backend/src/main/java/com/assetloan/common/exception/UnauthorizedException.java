package com.assetloan.common.exception;

import org.springframework.http.HttpStatus;

/** Kredensial salah atau sesi tidak valid (401). */
public class UnauthorizedException extends BusinessException {

    public UnauthorizedException(String message) {
        super(HttpStatus.UNAUTHORIZED, message);
    }
}
