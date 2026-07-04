package com.example.flowableservice.service;

import com.example.flowableservice.config.WorkflowProperties;
import org.flowable.engine.ManagementService;
import org.flowable.engine.RuntimeService;
import org.flowable.job.api.Job;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
public class DeadLetterRecoveryMonitor {

    private final ManagementService managementService;
    private final RuntimeService runtimeService;
    private final WorkflowProperties properties;

    public DeadLetterRecoveryMonitor(ManagementService managementService, RuntimeService runtimeService,
                                     WorkflowProperties properties) {
        this.managementService = managementService;
        this.runtimeService = runtimeService;
        this.properties = properties;
    }

    @Scheduled(fixedDelayString = "${flowable.workflow.dead-letter.monitor-delay:30000}")
    public void applyDeadLetterPolicy() {
        if (!properties.getDeadLetter().isAutoSuspend()) {
            return;
        }
        managementService.createDeadLetterJobQuery()
                .list()
                .stream()
                .map(Job::getProcessInstanceId)
                .filter(processInstanceId -> processInstanceId != null && !processInstanceId.isBlank())
                .distinct()
                .forEach(this::suspendIfActive);
    }

    private void suspendIfActive(String processInstanceId) {
        var instance = runtimeService.createProcessInstanceQuery()
                .processInstanceId(processInstanceId)
                .singleResult();
        if (instance != null && !instance.isSuspended()) {
            runtimeService.suspendProcessInstanceById(processInstanceId);
        }
    }
}
