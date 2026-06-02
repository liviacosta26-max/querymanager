package com.vmetrix.querymanager.exception.handler;

import com.vmetrix.querymanager.dto.response.ValidationResponse;
import com.vmetrix.querymanager.exception.MetadataNotFoundException;
import com.vmetrix.querymanager.exception.QueryValidationException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.util.Collections;
import java.util.List;
import java.util.stream.Collectors;

@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(QueryValidationException.class)
    public ResponseEntity<ValidationResponse> handleQueryValidation(QueryValidationException ex) {
        log.debug("Query validation error: {}", ex.getMessage());
        ValidationResponse response = ValidationResponse.builder()
                .valid(false)
                .errors(Collections.singletonList(
                        ValidationResponse.ValidationError.builder().message(ex.getMessage()).build()
                ))
                .build();
        return ResponseEntity.badRequest().body(response);
    }

    @ExceptionHandler(MetadataNotFoundException.class)
    public ResponseEntity<ValidationResponse> handleMetadataNotFound(MetadataNotFoundException ex) {
        ValidationResponse response = ValidationResponse.builder()
                .valid(false)
                .errors(Collections.singletonList(
                    ValidationResponse.ValidationError.builder().message(ex.getMessage()).build()
                ))
                .build();
        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(response);
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ValidationResponse> handleBeanValidation(MethodArgumentNotValidException ex) {
        List<ValidationResponse.ValidationError> errors = ex.getBindingResult()
                .getFieldErrors().stream()
                .map(e -> ValidationResponse.ValidationError.builder()
                        .field(e.getField())
                        .message(e.getDefaultMessage())
                        .build())
                .collect(Collectors.toList());

        return ResponseEntity.badRequest().body(
            ValidationResponse.builder().valid(false).errors(errors).build()
        );
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ValidationResponse> handleGeneral(Exception ex) {
        log.error("Unexpected error", ex);
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(
            ValidationResponse.builder()
                .valid(false)
                .errors(Collections.singletonList(ValidationResponse.ValidationError.builder()
                    .message("Internal server error: " + ex.getMessage()).build()))
                .build()
        );
    }
}
