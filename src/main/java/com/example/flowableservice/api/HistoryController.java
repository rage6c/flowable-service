package com.example.flowableservice.api;

import com.example.flowableservice.api.HistoryDtos.AuditTrail;
import com.example.flowableservice.api.HistoryDtos.HistoricInstanceResponse;
import com.example.flowableservice.service.HistoryApiService;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/workflow/history")
public class HistoryController {

    private final HistoryApiService historyApiService;

    public HistoryController(HistoryApiService historyApiService) {
        this.historyApiService = historyApiService;
    }

    @GetMapping("/instances")
    public List<HistoricInstanceResponse> instances() {
        return historyApiService.listFinished();
    }

    @GetMapping("/instances/{id}")
    public AuditTrail auditTrail(@PathVariable String id) {
        return historyApiService.auditTrail(id);
    }

    @GetMapping("/tasks")
    public List<Object> tasks() {
        return List.of();
    }
}
