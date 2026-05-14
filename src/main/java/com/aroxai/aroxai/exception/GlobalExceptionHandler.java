package com.aroxai.aroxai.exception;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.util.HashMap;
import java.util.Map;
import java.util.stream.Collectors;

@RestControllerAdvice
public class GlobalExceptionHandler {

  private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

  @ExceptionHandler(MethodArgumentNotValidException.class)
  public ResponseEntity<Map<String, Object>> handleValidation(MethodArgumentNotValidException ex) {
    String msg =
        ex.getBindingResult().getFieldErrors().stream()
            .map(FieldError::getDefaultMessage)
            .collect(Collectors.joining("; "));
    return error(HttpStatus.BAD_REQUEST, "validation_error", msg);
  }

  @ExceptionHandler(InvalidModelException.class)
  public ResponseEntity<Map<String, Object>> handleInvalidModel(InvalidModelException ex) {
    return error(HttpStatus.BAD_REQUEST, "invalid_model", ex.getMessage());
  }

  @ExceptionHandler(RateLimitExceededException.class)
  public ResponseEntity<Map<String, Object>> handleRateLimit(RateLimitExceededException ex) {
    return error(HttpStatus.TOO_MANY_REQUESTS, "rate_limit", ex.getMessage());
  }

  @ExceptionHandler(ApiKeyMissingException.class)
  public ResponseEntity<Map<String, Object>> handleMissingKey(ApiKeyMissingException ex) {
    return error(HttpStatus.SERVICE_UNAVAILABLE, "api_key_missing", ex.getMessage());
  }

  @ExceptionHandler(AnthropicApiException.class)
  public ResponseEntity<Map<String, Object>> handleAnthropic(AnthropicApiException ex) {
    HttpStatus status =
        ex.getStatusCode() == 401 || ex.getStatusCode() == 403
            ? HttpStatus.UNAUTHORIZED
            : HttpStatus.BAD_GATEWAY;
    return error(status, "anthropic_error", ex.getMessage());
  }

  @ExceptionHandler(Exception.class)
  public ResponseEntity<Map<String, Object>> handleGeneric(Exception ex) {
    log.error("Unhandled error", ex);
    return error(HttpStatus.INTERNAL_SERVER_ERROR, "internal_error", "Unexpected server error.");
  }

  private static ResponseEntity<Map<String, Object>> error(
      HttpStatus status, String code, String message) {
    Map<String, Object> body = new HashMap<>();
    body.put("error", code);
    body.put("message", message);
    return ResponseEntity.status(status).body(body);
  }
}
