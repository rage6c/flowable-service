package com.example.flowableservice.service;

import com.example.flowableservice.api.TaskDtos.CompleteTaskRequest;
import com.example.flowableservice.api.TaskDtos.CompleteTaskResponse;
import com.example.flowableservice.api.TaskDtos.TaskSummary;
import java.time.Instant;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.flowable.engine.TaskService;
import org.flowable.task.api.Task;
import org.springframework.stereotype.Service;

@Service
public class TaskApiService {

    private final TaskService taskService;

    public TaskApiService(TaskService taskService) {
        this.taskService = taskService;
    }

    public List<TaskSummary> listForUser(String user, List<String> groups) {
        return taskService.createTaskQuery()
                .or()
                .taskAssignee(user)
                .taskCandidateUser(user)
                .taskCandidateGroupIn(groups == null || groups.isEmpty() ? List.of("__NO_GROUPS__") : groups)
                .endOr()
                .orderByTaskCreateTime()
                .desc()
                .list()
                .stream()
                .map(this::toSummary)
                .toList();
    }

    public TaskSummary get(String id) {
        Task task = findTask(id);
        return toSummary(task);
    }

    public void claim(String id, String user) {
        findTask(id);
        taskService.claim(id, user);
    }

    public void unclaim(String id) {
        findTask(id);
        taskService.unclaim(id);
    }

    public CompleteTaskResponse complete(String id, CompleteTaskRequest request) {
        Task task = findTask(id);
        Map<String, Object> variables = request == null || request.variables() == null ? Map.of() : new HashMap<>(request.variables());
        taskService.complete(id, variables);
        return new CompleteTaskResponse(id, task.getProcessInstanceId(), "COMPLETED", Instant.now());
    }

    private Task findTask(String id) {
        Task task = taskService.createTaskQuery().taskId(id).singleResult();
        if (task == null) {
            throw new NotFoundException("TASK_NOT_FOUND", "Task " + id + " does not exist.");
        }
        return task;
    }

    private TaskSummary toSummary(Task task) {
        return new TaskSummary(task.getId(), task.getName(), task.getAssignee(), task.getProcessInstanceId(), toInstant(task.getCreateTime()));
    }

    private Instant toInstant(java.util.Date date) {
        return date == null ? null : date.toInstant();
    }
}
