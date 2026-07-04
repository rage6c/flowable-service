package com.example.flowableservice.api;

import com.example.flowableservice.auth.WorkflowAuthorizationService;
import com.example.flowableservice.service.DeploymentService;
import jakarta.validation.constraints.Min;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/v1/workflow/deployments")
public class DeploymentController {

    private final DeploymentService deploymentService;
    private final WorkflowAuthorizationService authorizationService;

    public DeploymentController(DeploymentService deploymentService, WorkflowAuthorizationService authorizationService) {
        this.deploymentService = deploymentService;
        this.authorizationService = authorizationService;
    }

    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    public DeploymentDtos.DeploymentResponse deploy(
            @RequestParam("file") MultipartFile file,
            @RequestParam("processDefinitionKey") String processDefinitionKey,
            @RequestParam(value = "metadata", required = false) String metadata,
            Authentication authentication) {
        authorizationService.requireAdmin(authentication);
        return deploymentService.deploy(file, processDefinitionKey, metadata);
    }

    @GetMapping
    public List<DeploymentDtos.DeploymentDetails> list(
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "20") @Min(1) int size) {
        return deploymentService.list(page, size);
    }

    @GetMapping("/{id}")
    public DeploymentDtos.DeploymentDetails get(@PathVariable String id) {
        return deploymentService.get(id);
    }
}
