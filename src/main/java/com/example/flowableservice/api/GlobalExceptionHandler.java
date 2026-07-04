package com.example.flowableservice.api;

import com.example.flowableservice.auth.WorkflowAccessDeniedException;
import com.example.flowableservice.service.NotFoundException;
import com.example.flowableservice.service.WorkflowConflictException;
import com.example.flowableservice.service.WorkflowValidationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice(basePackages = "com.example.flowableservice.api")
public class GlobalExceptionHandler {

    @ExceptionHandler({WorkflowAccessDeniedException.class, AccessDeniedException.class})
    ResponseEntity<ResponseEnvelope<Void>> forbidden(RuntimeException exception) {
        return error(HttpStatus.FORBIDDEN, "FORBIDDEN", exception.getMessage());
    }

    @ExceptionHandler(NotFoundException.class)
    ResponseEntity<ResponseEnvelope<Void>> notFound(NotFoundException exception) {
        return error(HttpStatus.NOT_FOUND, exception.code(), exception.getMessage());
    }

    @ExceptionHandler(WorkflowConflictException.class)
    ResponseEntity<ResponseEnvelope<Void>> conflict(WorkflowConflictException exception) {
        return error(HttpStatus.CONFLICT, "STATE_CONFLICT", exception.getMessage());
    }

    @ExceptionHandler({WorkflowValidationException.class, MethodArgumentNotValidException.class, IllegalArgumentException.class})
    ResponseEntity<ResponseEnvelope<Void>> badRequest(Exception exception) {
        return error(HttpStatus.BAD_REQUEST, "INVALID_REQUEST", exception.getMessage());
    }

    @ExceptionHandler(Exception.class)
    ResponseEntity<ResponseEnvelope<Void>> serverError(Exception exception) {
        return error(HttpStatus.INTERNAL_SERVER_ERROR, "INTERNAL_ERROR", exception.getMessage());
    }

    private ResponseEntity<ResponseEnvelope<Void>> error(HttpStatus status, String code, String message) {
        return ResponseEntity.status(status).body(ResponseEnvelope.error(code, message));
    }
}
