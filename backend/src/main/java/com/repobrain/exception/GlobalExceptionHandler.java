package com.repobrain.exception;

import com.repobrain.analysis.discovery.AnalysisSourceNotFoundException;
import com.repobrain.analysis.discovery.InvalidAnalysisSourcePathException;
import com.repobrain.analysis.service.RepositoryAnalysisNotFoundException;
import com.repobrain.dto.ApiErrorResponse;
import com.repobrain.exception.DuplicatePullRequestException;
import com.repobrain.exception.PullRequestNotFoundException;
import com.repobrain.github.exception.GitHubApiException;
import com.repobrain.github.exception.GitHubPrivateRepositoryUnsupportedException;
import com.repobrain.github.exception.GitHubRateLimitException;
import com.repobrain.github.exception.GitHubRepositoryUnavailableException;
import com.repobrain.github.exception.GitHubUnavailableException;
import com.repobrain.github.url.InvalidGitHubRepositoryUrlException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.ConstraintViolationException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.HttpMediaTypeNotSupportedException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;

@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(RepositoryNotFoundException.class)
    public ResponseEntity<ApiErrorResponse> handleNotFound(
            RepositoryNotFoundException exception, HttpServletRequest request) {
        return error(HttpStatus.NOT_FOUND, exception.getMessage(), request, Map.of());
    }

    @ExceptionHandler(PullRequestNotFoundException.class)
    public ResponseEntity<ApiErrorResponse> handlePullRequestNotFound(
            PullRequestNotFoundException exception, HttpServletRequest request) {
        return error(HttpStatus.NOT_FOUND, exception.getMessage(), request, Map.of());
    }

    @ExceptionHandler(DuplicatePullRequestException.class)
    public ResponseEntity<ApiErrorResponse> handleDuplicatePullRequest(
            DuplicatePullRequestException exception, HttpServletRequest request) {
        return error(HttpStatus.CONFLICT, exception.getMessage(), request, Map.of());
    }

    @ExceptionHandler({AnalysisSourceNotFoundException.class, RepositoryAnalysisNotFoundException.class})
    public ResponseEntity<ApiErrorResponse> handleAnalysisNotFound(
            RuntimeException exception, HttpServletRequest request) {
        return error(HttpStatus.NOT_FOUND, exception.getMessage(), request, Map.of());
    }

    @ExceptionHandler(InvalidAnalysisSourcePathException.class)
    public ResponseEntity<ApiErrorResponse> handleInvalidAnalysisSourcePath(
            InvalidAnalysisSourcePathException exception, HttpServletRequest request) {
        return error(HttpStatus.BAD_REQUEST, exception.getMessage(), request, Map.of());
    }

    @ExceptionHandler(DuplicateRepositoryException.class)
    public ResponseEntity<ApiErrorResponse> handleDuplicate(HttpServletRequest request) {
        return error(HttpStatus.CONFLICT, "A repository with the same external identity already exists.", request,
                Map.of());
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<ApiErrorResponse> handleDataConflict(HttpServletRequest request) {
        return error(HttpStatus.CONFLICT, "Resource data conflicts with an existing record.", request, Map.of());
    }

    @ExceptionHandler(InvalidGitHubRepositoryUrlException.class)
    public ResponseEntity<ApiErrorResponse> handleInvalidGitHubUrl(
            InvalidGitHubRepositoryUrlException exception, HttpServletRequest request) {
        return error(HttpStatus.BAD_REQUEST, exception.getMessage(), request, Map.of());
    }

    @ExceptionHandler(GitHubPrivateRepositoryUnsupportedException.class)
    public ResponseEntity<ApiErrorResponse> handleUnsupportedPrivateRepository(
            GitHubPrivateRepositoryUnsupportedException exception, HttpServletRequest request) {
        return error(HttpStatus.UNPROCESSABLE_ENTITY, exception.getMessage(), request, Map.of());
    }

    @ExceptionHandler(GitHubRepositoryUnavailableException.class)
    public ResponseEntity<ApiErrorResponse> handleGitHubRepositoryUnavailable(
            GitHubRepositoryUnavailableException exception, HttpServletRequest request) {
        return error(HttpStatus.NOT_FOUND, exception.getMessage(), request, Map.of());
    }

    @ExceptionHandler(GitHubRateLimitException.class)
    public ResponseEntity<ApiErrorResponse> handleGitHubRateLimit(
            GitHubRateLimitException exception, HttpServletRequest request) {
        ResponseEntity<ApiErrorResponse> response = error(HttpStatus.TOO_MANY_REQUESTS,
                exception.getMessage(), request, Map.of());
        if (exception.getRetryAfter().isZero()) {
            return response;
        }
        long retryAfterSeconds = Math.max(1, exception.getRetryAfter().toSeconds());
        return ResponseEntity.status(response.getStatusCode())
                .header("Retry-After", Long.toString(retryAfterSeconds))
                .body(response.getBody());
    }

    @ExceptionHandler(GitHubUnavailableException.class)
    public ResponseEntity<ApiErrorResponse> handleGitHubUnavailable(
            GitHubUnavailableException exception, HttpServletRequest request) {
        return error(HttpStatus.SERVICE_UNAVAILABLE, exception.getMessage(), request, Map.of());
    }

    @ExceptionHandler(GitHubApiException.class)
    public ResponseEntity<ApiErrorResponse> handleGitHubApiFailure(
            GitHubApiException exception, HttpServletRequest request) {
        return error(HttpStatus.BAD_GATEWAY, "GitHub returned an unsuccessful response.", request, Map.of());
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ApiErrorResponse> handleValidation(
            MethodArgumentNotValidException exception, HttpServletRequest request) {
        Map<String, String> fieldErrors = new LinkedHashMap<>();
        exception.getBindingResult().getFieldErrors().forEach(fieldError ->
                fieldErrors.putIfAbsent(fieldError.getField(), fieldError.getDefaultMessage()));
        return error(HttpStatus.BAD_REQUEST, "Request validation failed.", request, fieldErrors);
    }

    @ExceptionHandler(ConstraintViolationException.class)
    public ResponseEntity<ApiErrorResponse> handleConstraintViolation(
            ConstraintViolationException exception, HttpServletRequest request) {
        Map<String, String> fieldErrors = new LinkedHashMap<>();
        exception.getConstraintViolations().forEach(violation ->
                fieldErrors.putIfAbsent(violation.getPropertyPath().toString(), violation.getMessage()));
        return error(HttpStatus.BAD_REQUEST, "Request validation failed.", request, fieldErrors);
    }

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<ApiErrorResponse> handleTypeMismatch(
            MethodArgumentTypeMismatchException exception, HttpServletRequest request) {
        String message = "Invalid value for '" + exception.getName() + "'.";
        return error(HttpStatus.BAD_REQUEST, message, request, Map.of());
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ApiErrorResponse> handleUnreadableRequest(HttpServletRequest request) {
        return error(HttpStatus.BAD_REQUEST, "Request body is missing or contains invalid data.", request, Map.of());
    }

    @ExceptionHandler(HttpMediaTypeNotSupportedException.class)
    public ResponseEntity<ApiErrorResponse> handleUnsupportedMediaType(HttpServletRequest request) {
        return error(HttpStatus.UNSUPPORTED_MEDIA_TYPE, "Content type is not supported.", request, Map.of());
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<ApiErrorResponse> handleBadRequest(
            IllegalArgumentException exception, HttpServletRequest request) {
        return error(HttpStatus.BAD_REQUEST, exception.getMessage(), request, Map.of());
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ApiErrorResponse> handleUnexpected(HttpServletRequest request) {
        return error(HttpStatus.INTERNAL_SERVER_ERROR, "An unexpected server error occurred.", request, Map.of());
    }

    private ResponseEntity<ApiErrorResponse> error(
            HttpStatus status, String message, HttpServletRequest request, Map<String, String> fieldErrors) {
        ApiErrorResponse body = new ApiErrorResponse(
                Instant.now(), status.value(), status.getReasonPhrase(), message, request.getRequestURI(), fieldErrors);
        return ResponseEntity.status(status).body(body);
    }
}
