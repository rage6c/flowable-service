package com.example.flowableservice.api;

import com.example.flowableservice.api.AdminDtos.DeadLetterJobResponse;
import com.example.flowableservice.api.AdminDtos.RetryResponse;
import com.example.flowableservice.auth.WorkflowAuthorizationService;
import com.example.flowableservice.service.AdminService;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/workflow/admin")
public class AdminController {

    private final AdminService adminService;
    private final WorkflowAuthorizationService authorizationService;

    public AdminController(AdminService adminService, WorkflowAuthorizationService authorizationService) {
        this.adminService = adminService;
        this.authorizationService = authorizationService;
    }

    @GetMapping("/dead-letter-jobs")
    public List<DeadLetterJobResponse> deadLetterJobs(Authentication authentication) {
        authorizationService.requireAdmin(authentication);
        return adminService.listDeadLetterJobs();
    }

    @PostMapping("/dead-letter-jobs/{jobId}/retry")
    @ResponseStatus(HttpStatus.ACCEPTED)
    public RetryResponse retry(@PathVariable String jobId, Authentication authentication) {
        authorizationService.requireAdmin(authentication);
        return adminService.retryDeadLetterJob(jobId);
    }
}
