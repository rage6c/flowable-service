package com.example.flowableservice.service;

import com.example.flowableservice.api.AdminDtos.DeadLetterJobResponse;
import com.example.flowableservice.api.AdminDtos.RetryResponse;
import java.util.List;
import org.flowable.engine.ManagementService;
import org.flowable.engine.RuntimeService;
import org.flowable.job.api.Job;
import org.springframework.stereotype.Service;

@Service
public class AdminService {

    private final ManagementService managementService;
    private final RuntimeService runtimeService;

    public AdminService(ManagementService managementService, RuntimeService runtimeService) {
        this.managementService = managementService;
        this.runtimeService = runtimeService;
    }

    public List<DeadLetterJobResponse> listDeadLetterJobs() {
        return managementService.createDeadLetterJobQuery()
                .list()
                .stream()
                .map(job -> new DeadLetterJobResponse(job.getId(), job.getProcessInstanceId(), job.getExceptionMessage(), job.getRetries()))
                .toList();
    }

    public RetryResponse retryDeadLetterJob(String jobId) {
        Job job = managementService.createDeadLetterJobQuery().jobId(jobId).singleResult();
        if (job == null) {
            throw new NotFoundException("JOB_NOT_FOUND", "Dead letter job " + jobId + " does not exist.");
        }
        managementService.moveDeadLetterJobToExecutableJob(jobId, 3);
        if (job.getProcessInstanceId() != null && runtimeService.createProcessInstanceQuery().processInstanceId(job.getProcessInstanceId()).singleResult() != null) {
            runtimeService.activateProcessInstanceById(job.getProcessInstanceId());
        }
        return new RetryResponse(job.getProcessInstanceId(), jobId, "RETRY_SCHEDULED");
    }

    public RetryResponse retryInstance(String processInstanceId) {
        Job job = managementService.createDeadLetterJobQuery().processInstanceId(processInstanceId).singleResult();
        if (job == null) {
            throw new NotFoundException("JOB_NOT_FOUND", "No dead letter job found for process instance " + processInstanceId + ".");
        }
        return retryDeadLetterJob(job.getId());
    }

    public void terminate(String processInstanceId, String reason) {
        if (runtimeService.createProcessInstanceQuery().processInstanceId(processInstanceId).singleResult() == null) {
            throw new NotFoundException("INSTANCE_NOT_FOUND", "Process instance " + processInstanceId + " does not exist.");
        }
        runtimeService.deleteProcessInstance(processInstanceId, reason);
    }
}
