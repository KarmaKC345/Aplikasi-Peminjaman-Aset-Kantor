package com.assetloan.common.exception;

import org.springframework.http.HttpStatus;

/** Permintaan bentrok dengan kondisi data saat ini (409). */
public class ConflictException extends BusinessException {

    public ConflictException(String message) {
        super(HttpStatus.CONFLICT, message);
    }
}
