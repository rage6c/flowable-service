package com.example.flowableservice.service;

import com.example.flowableservice.api.InstanceDtos.InstanceDetails;
import com.example.flowableservice.api.InstanceDtos.InstanceResponse;
import com.example.flowableservice.api.InstanceDtos.StartInstanceRequest;
import java.time.Instant;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.flowable.engine.RepositoryService;
import org.flowable.engine.RuntimeService;
import org.flowable.engine.repository.ProcessDefinition;
import org.flowable.engine.runtime.ProcessInstance;
import org.springframework.stereotype.Service;

@Service
public class InstanceService {

    private final RuntimeService runtimeService;
    private final RepositoryService repositoryService;

    public InstanceService(RuntimeService runtimeService, RepositoryService repositoryService) {
        this.runtimeService = runtimeService;
        this.repositoryService = repositoryService;
    }

    public InstanceResponse start(StartInstanceRequest request) {
        Map<String, Object> variables = request.variables() == null ? Map.of() : new HashMap<>(request.variables());
        ProcessInstance instance;
        if (request.processDefinitionVersion() == null) {
            instance = runtimeService.startProcessInstanceByKey(request.processDefinitionKey(), request.businessKey(), variables);
        } else {
            ProcessDefinition definition = repositoryService.createProcessDefinitionQuery()
                    .processDefinitionKey(request.processDefinitionKey())
                    .processDefinitionVersion(request.processDefinitionVersion())
                    .singleResult();
            if (definition == null) {
                throw new NotFoundException("PROCESS_DEFINITION_NOT_FOUND", "Process definition does not exist.");
            }
            instance = runtimeService.startProcessInstanceById(definition.getId(), request.businessKey(), variables);
        }
        ProcessDefinition definition = repositoryService.createProcessDefinitionQuery()
                .processDefinitionId(instance.getProcessDefinitionId())
                .singleResult();
        return new InstanceResponse(
                instance.getId(),
                definition == null ? request.processDefinitionKey() : definition.getKey(),
                definition == null ? request.processDefinitionVersion() : definition.getVersion(),
                instance.getBusinessKey(),
                "RUNNING",
                Instant.now());
    }

    public List<InstanceDetails> list(String businessKey) {
        var query = runtimeService.createProcessInstanceQuery();
        if (businessKey != null && !businessKey.isBlank()) {
            query.processInstanceBusinessKey(businessKey);
        }
        return query.list().stream().map(this::toDetails).toList();
    }

    public InstanceDetails get(String id) {
        ProcessInstance instance = runtimeService.createProcessInstanceQuery().processInstanceId(id).singleResult();
        if (instance == null) {
            throw new NotFoundException("INSTANCE_NOT_FOUND", "Process instance " + id + " does not exist.");
        }
        return toDetails(instance);
    }

    public void cancel(String id, String reason) {
        ProcessInstance instance = runtimeService.createProcessInstanceQuery().processInstanceId(id).singleResult();
        if (instance == null) {
            throw new NotFoundException("INSTANCE_NOT_FOUND", "Process instance " + id + " does not exist.");
        }
        runtimeService.deleteProcessInstance(id, reason);
    }

    private InstanceDetails toDetails(ProcessInstance instance) {
        Map<String, Object> variables = runtimeService.getVariables(instance.getId());
        return new InstanceDetails(instance.getId(), instance.getProcessDefinitionId(), instance.getBusinessKey(), "RUNNING", variables);
    }
}
