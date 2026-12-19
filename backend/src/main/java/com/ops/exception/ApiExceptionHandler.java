package com.ops.exception;
import com.ops.service.IngestionErrorService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.ConstraintViolationException;
import org.springframework.http.*;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.method.annotation.HandlerMethodValidationException;
import org.springframework.web.util.*;
import java.nio.charset.StandardCharsets;
import java.util.Map;
@RestControllerAdvice
public class ApiExceptionHandler {
    private final IngestionErrorService errors;
    public ApiExceptionHandler(IngestionErrorService errors) { this.errors = errors; }
    @ExceptionHandler({HttpMessageNotReadableException.class, MethodArgumentNotValidException.class,
        ConstraintViolationException.class, HandlerMethodValidationException.class})
    public ResponseEntity<Map<String, String>> invalid(Exception exception, HttpServletRequest request) {
        String message = "Malformed JSON or invalid request fields";
        if (request.getRequestURI().equals("/api/v1/events/batch")) {
            ContentCachingRequestWrapper wrapper = WebUtils.getNativeRequest(request, ContentCachingRequestWrapper.class);
            String raw = wrapper == null ? "" : new String(wrapper.getContentAsByteArray(), StandardCharsets.UTF_8);
            errors.save(raw, message + ": " + exception.getMessage());
        }
        return ResponseEntity.badRequest().body(Map.of("error", message));
    }
}
