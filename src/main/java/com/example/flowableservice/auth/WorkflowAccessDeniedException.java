package com.example.flowableservice.auth;

public class WorkflowAccessDeniedException extends RuntimeException {

    public WorkflowAccessDeniedException(String message) {
        super(message);
    }
}
