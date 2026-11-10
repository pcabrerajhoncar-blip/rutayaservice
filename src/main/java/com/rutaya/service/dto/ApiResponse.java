package com.rutaya.service.dto;

import com.fasterxml.jackson.annotation.JsonInclude;

/** Envoltorio de todas las respuestas: {"success":true,"data":...} o {"success":false,"error":"..."}. */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record ApiResponse<T>(boolean success, T data, String error) {

    public static <T> ApiResponse<T> ok(T data) {
        return new ApiResponse<>(true, data, null);
    }

    public static ApiResponse<Void> fail(String message) {
        return new ApiResponse<>(false, null, message);
    }
}
