package com.example.flowableservice;

import com.example.flowableservice.config.WorkflowProperties;
import com.example.flowableservice.service.DeadLetterRecoveryMonitor;
import java.util.List;
import org.flowable.engine.ManagementService;
import org.flowable.engine.RuntimeService;
import org.flowable.engine.runtime.ProcessInstance;
import org.flowable.engine.runtime.ProcessInstanceQuery;
import org.flowable.job.api.DeadLetterJobQuery;
import org.flowable.job.api.Job;
import org.junit.jupiter.api.Test;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class DeadLetterRecoveryMonitorTest {

    private final ManagementService managementService = mock(ManagementService.class);
    private final RuntimeService runtimeService = mock(RuntimeService.class);
    private final WorkflowProperties properties = new WorkflowProperties();
    private final DeadLetterRecoveryMonitor monitor = new DeadLetterRecoveryMonitor(managementService, runtimeService, properties);

    @Test
    void suspendsActiveInstancesWithDeadLetterJobs() {
        DeadLetterJobQuery jobQuery = mock(DeadLetterJobQuery.class);
        Job job = mock(Job.class);
        ProcessInstanceQuery instanceQuery = mock(ProcessInstanceQuery.class);
        ProcessInstance instance = mock(ProcessInstance.class);

        when(managementService.createDeadLetterJobQuery()).thenReturn(jobQuery);
        when(jobQuery.list()).thenReturn(List.of(job));
        when(job.getProcessInstanceId()).thenReturn("proc-123");
        when(runtimeService.createProcessInstanceQuery()).thenReturn(instanceQuery);
        when(instanceQuery.processInstanceId("proc-123")).thenReturn(instanceQuery);
        when(instanceQuery.singleResult()).thenReturn(instance);
        when(instance.isSuspended()).thenReturn(false);

        monitor.applyDeadLetterPolicy();

        verify(runtimeService).suspendProcessInstanceById("proc-123");
    }

    @Test
    void doesNothingWhenAutoSuspendIsDisabled() {
        properties.getDeadLetter().setAutoSuspend(false);

        monitor.applyDeadLetterPolicy();

        verify(managementService, never()).createDeadLetterJobQuery();
    }
}
