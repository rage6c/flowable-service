package com.example.flowableservice.api;

import java.time.Instant;

public final class DeploymentDtos {
    private DeploymentDtos() {
    }

    public record DeploymentResponse(
            String deploymentId,
            String processDefinitionKey,
            Integer processDefinitionVersion,
            String status,
            Instant deployedAt
    ) {
    }

    public record DeploymentDetails(
            String deploymentId,
            String name,
            Instant deployedAt
    ) {
    }
}
