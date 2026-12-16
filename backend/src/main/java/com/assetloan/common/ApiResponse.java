package com.assetloan.common;

import java.util.Map;

/**
 * Amplop response seragam untuk seluruh endpoint.
 *
 * @param success penanda keberhasilan
 * @param data    payload; {@code null} saat gagal
 * @param message pesan untuk ditampilkan ke pengguna; {@code null} saat sukses tanpa pesan
 * @param errors  galat per-field dari validasi; {@code null} bila tidak ada
 */
public record ApiResponse<T>(boolean success, T data, String message, Map<String, String> errors) {

    public static <T> ApiResponse<T> ok(T data) {
        return new ApiResponse<>(true, data, null, null);
    }

    public static <T> ApiResponse<T> ok(T data, String message) {
        return new ApiResponse<>(true, data, message, null);
    }

    public static <T> ApiResponse<T> fail(String message) {
        return new ApiResponse<>(false, null, message, null);
    }

    public static <T> ApiResponse<T> fail(String message, Map<String, String> errors) {
        return new ApiResponse<>(false, null, message, errors);
    }
}
