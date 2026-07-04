package com.example.flowableservice.api;

import java.time.Instant;
import java.util.Map;

public final class TaskDtos {
    private TaskDtos() {
    }

    public record TaskSummary(
            String id,
            String name,
            String assignee,
            String processInstanceId,
            Instant createdAt
    ) {
    }

    public record CompleteTaskRequest(Map<String, Object> variables) {
    }

    public record CompleteTaskResponse(
            String taskId,
            String processInstanceId,
            String status,
            Instant completedAt
    ) {
    }
}
