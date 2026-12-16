package com.assetloan.common.exception;

import org.springframework.http.HttpStatus;

/** Terlalu banyak percobaan dalam rentang waktu tertentu (429). */
public class TooManyRequestsException extends BusinessException {

    public TooManyRequestsException(String message) {
        super(HttpStatus.TOO_MANY_REQUESTS, message);
    }
}
