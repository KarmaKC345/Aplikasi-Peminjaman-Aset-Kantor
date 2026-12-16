package com.assetloan.common.exception;

import org.springframework.http.HttpStatus;

/** Resource yang diminta tidak ada (404). */
public class NotFoundException extends BusinessException {

    public NotFoundException(String message) {
        super(HttpStatus.NOT_FOUND, message);
    }
}
