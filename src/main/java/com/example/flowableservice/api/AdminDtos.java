package com.example.flowableservice.api;

import jakarta.validation.constraints.NotBlank;

public final class AdminDtos {
    private AdminDtos() {
    }

    public record TerminateRequest(@NotBlank String reason) {
    }

    public record RetryResponse(String processInstanceId, String jobId, String status) {
    }

    public record DeadLetterJobResponse(String jobId, String processInstanceId, String exceptionMessage, int retries) {
    }
}
