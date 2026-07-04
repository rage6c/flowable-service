package com.example.flowableservice.api;

import jakarta.validation.constraints.NotBlank;
import java.time.Instant;
import java.util.Map;

public final class InstanceDtos {
    private InstanceDtos() {
    }

    public record StartInstanceRequest(
            @NotBlank String processDefinitionKey,
            Integer processDefinitionVersion,
            @NotBlank String businessKey,
            Map<String, Object> variables
    ) {
    }

    public record InstanceResponse(
            String id,
            String processDefinitionKey,
            Integer processDefinitionVersion,
            String businessKey,
            String status,
            Instant startedAt
    ) {
    }

    public record InstanceDetails(
            String id,
            String processDefinitionId,
            String businessKey,
            String status,
            Map<String, Object> variables
    ) {
    }
}
