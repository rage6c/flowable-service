package com.example.flowableservice.service;

import com.example.flowableservice.api.DeploymentDtos.DeploymentDetails;
import com.example.flowableservice.api.DeploymentDtos.DeploymentResponse;
import java.io.IOException;
import java.time.Instant;
import java.util.Comparator;
import java.util.List;
import org.flowable.engine.RepositoryService;
import org.flowable.engine.repository.Deployment;
import org.flowable.engine.repository.ProcessDefinition;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

@Service
public class DeploymentService {

    private final RepositoryService repositoryService;
    private final DeploymentValidator deploymentValidator;

    public DeploymentService(RepositoryService repositoryService, DeploymentValidator deploymentValidator) {
        this.repositoryService = repositoryService;
        this.deploymentValidator = deploymentValidator;
    }

    public DeploymentResponse deploy(MultipartFile file, String processDefinitionKey, String metadata) {
        if (file == null || file.isEmpty()) {
            throw new WorkflowValidationException("A BPMN file is required.");
        }
        if (processDefinitionKey == null || processDefinitionKey.isBlank()) {
            throw new WorkflowValidationException("processDefinitionKey is required.");
        }
        try {
            deploymentValidator.validate(file.getInputStream(), processDefinitionKey);
            Deployment deployment = repositoryService.createDeployment()
                    .name(processDefinitionKey)
                    .addInputStream(file.getOriginalFilename() == null ? processDefinitionKey + ".bpmn20.xml" : file.getOriginalFilename(),
                            file.getInputStream())
                    .deploy();
            ProcessDefinition definition = repositoryService.createProcessDefinitionQuery()
                    .deploymentId(deployment.getId())
                    .processDefinitionKey(processDefinitionKey)
                    .singleResult();
            if (definition == null) {
                throw new WorkflowValidationException("Deployment did not contain process definition key " + processDefinitionKey + ".");
            }
            return new DeploymentResponse(
                    deployment.getId(),
                    definition.getKey(),
                    definition.getVersion(),
                    "ACTIVE",
                    toInstant(deployment.getDeploymentTime()));
        } catch (IOException exception) {
            throw new WorkflowValidationException("Could not read BPMN file: " + exception.getMessage());
        } catch (RuntimeException exception) {
            throw new WorkflowValidationException("Invalid BPMN deployment: " + exception.getMessage());
        }
    }

    public List<DeploymentDetails> list(int page, int size) {
        int firstResult = Math.max(page, 0) * Math.max(size, 1);
        return repositoryService.createDeploymentQuery()
                .orderByDeploymentTime()
                .desc()
                .listPage(firstResult, Math.max(size, 1))
                .stream()
                .sorted(Comparator.comparing(Deployment::getDeploymentTime, Comparator.nullsLast(Comparator.reverseOrder())))
                .map(this::toDetails)
                .toList();
    }

    public DeploymentDetails get(String id) {
        Deployment deployment = repositoryService.createDeploymentQuery().deploymentId(id).singleResult();
        if (deployment == null) {
            throw new NotFoundException("DEPLOYMENT_NOT_FOUND", "Deployment " + id + " does not exist.");
        }
        return toDetails(deployment);
    }

    private DeploymentDetails toDetails(Deployment deployment) {
        return new DeploymentDetails(deployment.getId(), deployment.getName(), toInstant(deployment.getDeploymentTime()));
    }

    private Instant toInstant(java.util.Date date) {
        return date == null ? null : date.toInstant();
    }
}
