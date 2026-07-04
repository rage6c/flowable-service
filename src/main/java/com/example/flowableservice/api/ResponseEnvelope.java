package com.example.flowableservice.api;

public record ResponseEnvelope<T>(T data, ApiError error) {

    public static <T> ResponseEnvelope<T> data(T data) {
        return new ResponseEnvelope<>(data, null);
    }

    public static ResponseEnvelope<Void> error(String code, String message) {
        return new ResponseEnvelope<>(null, new ApiError(code, message));
    }
}
