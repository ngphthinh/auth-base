package org.ngphthinh.authbase.exception;

import jakarta.servlet.http.HttpServletRequest;
import lombok.extern.slf4j.Slf4j;
import org.ngphthinh.authbase.dto.response.ApiResponse;
import org.ngphthinh.authbase.dto.response.ErrorResponse;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import tools.jackson.databind.exc.InvalidFormatException;

import java.time.Instant;
import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;
import java.util.stream.Collectors;

@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler {
    @ExceptionHandler(AppException.class)
    public ResponseEntity<ErrorResponse> handleAppException(AppException ex, HttpServletRequest request) {
        ErrorResponse response = ErrorResponse.builder()
                .status(ex.getStatus().value())
                .message(ex.getMessage())
                .error(HttpStatus.valueOf(ex.getStatus().value()).getReasonPhrase())
                .timestamp(Instant.now())
                .path(request.getRequestURI())
                .build();

        log.info("AppException at [{}]: {}", request.getRequestURI(), ex.getMessage());
        return ResponseEntity
                .status(ex.getStatus()).body(response);
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ErrorResponse> handleHttpMessageNotReadableException(
            HttpMessageNotReadableException ex, HttpServletRequest request) {

        Throwable cause = ex.getCause();
        ErrorCode errorCode = ErrorCode.BAD_REQUEST;
        log.info("HttpMessageNotReadableException at [{}]: {}", request.getRequestURI(), cause != null ? cause.getMessage() : ex.getMessage());
        String message;

        while (cause != null && !(cause instanceof InvalidFormatException)) {
            cause = cause.getCause();
        }

        if (cause instanceof InvalidFormatException ife
                && ife.getTargetType() != null
                && ife.getTargetType().isEnum()) {

            String fieldName = ife.getPath().isEmpty()
                    ? "field"
                    : ife.getPath().get(ife.getPath().size() - 1).getPropertyName();

            String accepted = Arrays.stream(ife.getTargetType().getEnumConstants())
                    .map(Object::toString)
                    .collect(Collectors.joining(", "));

            message = mapAttributes(
                    "Invalid value ''{value}'' for field ''{field}''. Accepted values: {accepted}",
                    Map.of(
                            "field", fieldName,
                            "value", String.valueOf(ife.getValue()),
                            "accepted", accepted
                    )
            );
        } else {
            message = errorCode.getMessage();
        }

        ErrorResponse response = ErrorResponse.builder()
                .timestamp(Instant.now())
                .status(errorCode.getHttpStatus().value())
                .error(HttpStatus.valueOf(errorCode.getHttpStatus().value()).getReasonPhrase())
                .message(message)
                .path(request.getRequestURI())
                .build();


        return ResponseEntity.status(errorCode.getHttpStatus()).body(response);
    }
    private String mapAttribute(String message, String attributeKey, String attributeValue) {
        if (message.contains("{" + attributeKey + "}")) {
            return message.replace("{" + attributeKey + "}", attributeValue);
        }
        return message;
    }

    private String mapAttributes(String message, Map<String, Object> attributes) {
        for (Map.Entry<String, Object> entry : attributes.entrySet()) {
            message = mapAttribute(message, entry.getKey(), entry.getValue().toString());
        }
        return message;
    }
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ErrorResponse> handleValidationException(
            MethodArgumentNotValidException ex,
            HttpServletRequest request
    ) {
        Map<String, String> errors = new HashMap<>();

        // Field-level errors (đã i18n qua MessageSource gắn vào LocalValidatorFactoryBean, nếu đã config)
        ex.getBindingResult()
                .getFieldErrors()
                .forEach(error ->
                        errors.put(
                                error.getField(),
                                error.getDefaultMessage()
                        ));

        // Class-level (object) errors
        ex.getBindingResult()
                .getGlobalErrors()
                .forEach(error ->
                        errors.put(
                                error.getObjectName(),
                                error.getDefaultMessage()
                        ));

        ErrorResponse response = new ErrorResponse(
                Instant.now(),
                HttpStatus.BAD_REQUEST.value(),
                HttpStatus.BAD_REQUEST.getReasonPhrase(),
                ErrorCode.VALIDATION_FAILED.getMessage(),
                request.getRequestURI(),
                errors
        );

        log.info("Validation failed at [{}]: {}", request.getRequestURI(), errors);
        return ResponseEntity.badRequest().body(response);
    }
    @ExceptionHandler(Exception.class)
    public ResponseEntity<ErrorResponse> handleException(Exception ex, HttpServletRequest request) {

        ErrorResponse response = ErrorResponse.builder()
                .status(ErrorCode.UNCATEGORIZED_EXCEPTION.getHttpStatus().value())
                .message(ErrorCode.UNCATEGORIZED_EXCEPTION.getMessage())
                .timestamp(Instant.now())
                .error(ex.getMessage())
                .path(request.getRequestURI())
                .build();


        log.error("Uncaught exception at [{}]", request.getRequestURI(), ex);

        return ResponseEntity
                .status(ErrorCode.UNCATEGORIZED_EXCEPTION.getHttpStatus()).body(response);
    }


}

