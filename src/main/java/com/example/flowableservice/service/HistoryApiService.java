package com.example.flowableservice.service;

import com.example.flowableservice.api.HistoryDtos.AuditActivity;
import com.example.flowableservice.api.HistoryDtos.AuditTrail;
import com.example.flowableservice.api.HistoryDtos.HistoricInstanceResponse;
import java.time.Instant;
import java.util.List;
import org.flowable.engine.HistoryService;
import org.flowable.engine.history.HistoricActivityInstance;
import org.flowable.engine.history.HistoricProcessInstance;
import org.springframework.stereotype.Service;

@Service
public class HistoryApiService {

    private final HistoryService historyService;

    public HistoryApiService(HistoryService historyService) {
        this.historyService = historyService;
    }

    public List<HistoricInstanceResponse> listFinished() {
        return historyService.createHistoricProcessInstanceQuery()
                .finished()
                .orderByProcessInstanceEndTime()
                .desc()
                .list()
                .stream()
                .map(this::toResponse)
                .toList();
    }

    public AuditTrail auditTrail(String id) {
        HistoricProcessInstance instance = historyService.createHistoricProcessInstanceQuery()
                .processInstanceId(id)
                .singleResult();
        if (instance == null) {
            throw new NotFoundException("INSTANCE_NOT_FOUND", "Process instance " + id + " does not exist.");
        }
        List<AuditActivity> activities = historyService.createHistoricActivityInstanceQuery()
                .processInstanceId(id)
                .orderByHistoricActivityInstanceStartTime()
                .asc()
                .list()
                .stream()
                .map(this::toActivity)
                .toList();
        return new AuditTrail(toResponse(instance), activities);
    }

    private HistoricInstanceResponse toResponse(HistoricProcessInstance instance) {
        return new HistoricInstanceResponse(
                instance.getId(),
                instance.getProcessDefinitionId(),
                instance.getBusinessKey(),
                toInstant(instance.getStartTime()),
                toInstant(instance.getEndTime()),
                instance.getDeleteReason());
    }

    private AuditActivity toActivity(HistoricActivityInstance activity) {
        return new AuditActivity(
                activity.getId(),
                activity.getActivityId(),
                activity.getActivityName(),
                toInstant(activity.getStartTime()),
                toInstant(activity.getEndTime()));
    }

    private Instant toInstant(java.util.Date date) {
        return date == null ? null : date.toInstant();
    }
}
