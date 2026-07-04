package com.example.flowableservice.api;

import com.example.flowableservice.api.AdminDtos.RetryResponse;
import com.example.flowableservice.api.AdminDtos.TerminateRequest;
import com.example.flowableservice.api.InstanceDtos.InstanceDetails;
import com.example.flowableservice.api.InstanceDtos.InstanceResponse;
import com.example.flowableservice.api.InstanceDtos.StartInstanceRequest;
import com.example.flowableservice.auth.WorkflowAuthorizationService;
import com.example.flowableservice.service.AdminService;
import com.example.flowableservice.service.InstanceService;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/workflow/instances")
public class InstanceController {

    private final InstanceService instanceService;
    private final AdminService adminService;
    private final WorkflowAuthorizationService authorizationService;

    public InstanceController(InstanceService instanceService, AdminService adminService,
                              WorkflowAuthorizationService authorizationService) {
        this.instanceService = instanceService;
        this.adminService = adminService;
        this.authorizationService = authorizationService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public InstanceResponse start(@Valid @RequestBody StartInstanceRequest request, Authentication authentication) {
        authorizationService.requireCanStart(authentication, request.processDefinitionKey());
        return instanceService.start(request);
    }

    @GetMapping
    public List<InstanceDetails> list(String businessKey) {
        return instanceService.list(businessKey);
    }

    @GetMapping("/{id}")
    public InstanceDetails get(@PathVariable String id) {
        return instanceService.get(id);
    }

    @DeleteMapping("/{id}")
    public void cancel(@PathVariable String id, Authentication authentication) {
        instanceService.cancel(id, "Cancelled by " + authorizationService.currentUser(authentication));
    }

    @PostMapping("/{id}/retry")
    @ResponseStatus(HttpStatus.ACCEPTED)
    public RetryResponse retry(@PathVariable String id, Authentication authentication) {
        authorizationService.requireAdmin(authentication);
        return adminService.retryInstance(id);
    }

    @PostMapping("/{id}/terminate")
    @ResponseStatus(HttpStatus.ACCEPTED)
    public void terminate(@PathVariable String id, @Valid @RequestBody TerminateRequest request,
                          Authentication authentication) {
        authorizationService.requireAdmin(authentication);
        adminService.terminate(id, request.reason());
    }
}
