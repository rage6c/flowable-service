package com.example.flowableservice.api;

import java.time.Instant;
import java.util.List;

public final class HistoryDtos {
    private HistoryDtos() {
    }

    public record HistoricInstanceResponse(
            String id,
            String processDefinitionId,
            String businessKey,
            Instant startTime,
            Instant endTime,
            String deleteReason
    ) {
    }

    public record AuditActivity(String id, String activityId, String activityName, Instant startTime, Instant endTime) {
    }

    public record AuditTrail(HistoricInstanceResponse instance, List<AuditActivity> activities) {
    }
}
