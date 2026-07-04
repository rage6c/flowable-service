package com.example.flowableservice.api;

import com.example.flowableservice.api.TaskDtos.CompleteTaskRequest;
import com.example.flowableservice.api.TaskDtos.CompleteTaskResponse;
import com.example.flowableservice.api.TaskDtos.TaskSummary;
import com.example.flowableservice.auth.WorkflowAuthorizationService;
import com.example.flowableservice.service.TaskApiService;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/workflow/tasks")
public class TaskController {

    private final TaskApiService taskApiService;
    private final WorkflowAuthorizationService authorizationService;

    public TaskController(TaskApiService taskApiService, WorkflowAuthorizationService authorizationService) {
        this.taskApiService = taskApiService;
        this.authorizationService = authorizationService;
    }

    @GetMapping
    public List<TaskSummary> list(Authentication authentication) {
        return taskApiService.listForUser(
                authorizationService.currentUser(authentication),
                authorizationService.currentGroups(authentication));
    }

    @GetMapping("/{id}")
    public TaskSummary get(@PathVariable String id) {
        return taskApiService.get(id);
    }

    @PostMapping("/{id}/claim")
    public void claim(@PathVariable String id, Authentication authentication) {
        taskApiService.claim(
                id,
                authorizationService.currentUser(authentication),
                authorizationService.currentGroups(authentication),
                authorizationService.isAdmin(authentication));
    }

    @PostMapping("/{id}/unclaim")
    public void unclaim(@PathVariable String id, Authentication authentication) {
        taskApiService.unclaim(
                id,
                authorizationService.currentUser(authentication),
                authorizationService.isAdmin(authentication));
    }

    @PostMapping("/{id}/complete")
    public CompleteTaskResponse complete(@PathVariable String id, @Valid @RequestBody CompleteTaskRequest request,
                                         Authentication authentication) {
        return taskApiService.complete(
                id,
                request,
                authorizationService.currentUser(authentication),
                authorizationService.isAdmin(authentication));
    }
}
