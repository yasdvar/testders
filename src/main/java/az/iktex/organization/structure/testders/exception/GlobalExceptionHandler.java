package az.iktex.organization.structure.testders.exception;

import az.iktex.organization.structure.testders.enums.ErrorCode;
import az.iktex.organization.structure.testders.response.ErrorResponse;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.slf4j.MDC;
import org.springframework.context.MessageSource;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.DisabledException;
import org.springframework.security.authentication.LockedException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.validation.FieldError;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.servlet.LocaleResolver;
import org.springframework.web.servlet.resource.NoResourceFoundException;

import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.stream.Collectors;

@RestControllerAdvice
@Slf4j
@RequiredArgsConstructor
public class GlobalExceptionHandler {

    private final MessageSource messageSource;
    private final LocaleResolver localeResolver;

    private ResponseEntity<ErrorResponse> build(HttpServletRequest request, Exception ex,
                                                ErrorCode errorCode, Map<String, String> errors,
                                                Object... args) {
        HttpStatus status = errorCode.getStatus();
        logError(request, ex, errorCode, args);
        String key = errorCode.getMessageKey();
        String message = messageSource.getMessage(key, args, key,
                localeResolver.resolveLocale(request));
        return ResponseEntity.status(status).body(new ErrorResponse(status.value(),
                errorCode.getCode(),
                message, errors, MDC.get("traceId"), LocalDateTime.now()));
    }

    private void logError(HttpServletRequest request, Exception ex, ErrorCode errorCode, Object[] args) {
        String line = "Request failed: " + request.getMethod() + " " + request.getRequestURI()
                + " -> " + errorCode.getStatus().value() + " " + errorCode.getCode()
                + " (" + errorCode.getMessageKey() + ") [" + ex.getClass().getSimpleName() + "]"
                + " args=" + Arrays.toString(args);

        if (errorCode.getStatus().is5xxServerError()) {
            log.error("{}", line, ex);   // 5xx: stack trace ilə
        } else {
            log.warn("{}", line);        // 4xx: stack trace olmadan
        }
    }

    @ExceptionHandler(BaseException.class)
    public ResponseEntity<ErrorResponse> handleBase(BaseException ex, HttpServletRequest request) {
        return build(request, ex, ex.getErrorCode(), Map.of(), ex.getArgs());
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ErrorResponse> handleMethodArgumentNotValid(MethodArgumentNotValidException ex, HttpServletRequest request) {
        Map<String,String> errors=ex.getBindingResult().getFieldErrors().stream().collect(Collectors.toMap(
                FieldError::getField,fe -> fe.getDefaultMessage()==null ?"":fe.getDefaultMessage(),
                (first,second)->first, LinkedHashMap::new));
        return build(request, ex, ErrorCode.VALIDATION_ERROR, errors);

    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ErrorResponse> handleHttpMessageNotReadable(HttpMessageNotReadableException ex, HttpServletRequest request) {
        return build(request, ex, ErrorCode.MALFORMED_REQUEST_ERROR, Map.of());
    }

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<ErrorResponse> handleMethodArgumentTypeMismatch(MethodArgumentTypeMismatchException ex, HttpServletRequest request) {
        return build(request, ex, ErrorCode.TYPE_MISMATCH, Map.of());
    }

    @ExceptionHandler(MissingServletRequestParameterException.class)
    public ResponseEntity<ErrorResponse> handleMissingServletRequestParameter(MissingServletRequestParameterException ex, HttpServletRequest request) {
        return build(request, ex, ErrorCode.MISSING_PARAMETER, Map.of());
    }

    @ExceptionHandler(HttpRequestMethodNotSupportedException.class)
    public ResponseEntity<ErrorResponse> handleHttpRequestMethodNotSupported(HttpRequestMethodNotSupportedException ex, HttpServletRequest request) {
        return build(request, ex, ErrorCode.METHOD_NOT_SUPPORTED, Map.of());
    }

    @ExceptionHandler(NoResourceFoundException.class)
    public ResponseEntity<ErrorResponse> handleNoResourceFound(NoResourceFoundException ex, HttpServletRequest request) {
        return build(request,ex,ErrorCode.URL_NOT_FOUND,Map.of());
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<ErrorResponse> handleDataIntegrityViolation(DataIntegrityViolationException ex, HttpServletRequest request) {
        return build(request,ex,ErrorCode.DATA_INTEGRITY_VIOLATION,Map.of());
    }

    @ExceptionHandler(BadCredentialsException.class)
    public ResponseEntity<ErrorResponse> handleBadCredentials(BadCredentialsException ex, HttpServletRequest request) {
        return build(request, ex, ErrorCode.AUTH_BAD_CREDENTIALS, Map.of());
    }

    @ExceptionHandler(DisabledException.class)
    public ResponseEntity<ErrorResponse> handleDisabled(DisabledException ex, HttpServletRequest request) {
        return build(request, ex, ErrorCode.AUTH_ACCOUNT_DISABLED, Map.of());
    }

    @ExceptionHandler(LockedException.class)
    public ResponseEntity<ErrorResponse> handleLocked(LockedException ex, HttpServletRequest request) {
        return build(request, ex, ErrorCode.AUTH_ACCOUNT_LOCKED, Map.of());
    }

    // AuthorizationDeniedException (@PreAuthorize) da AccessDeniedException-dan miras alir
    @ExceptionHandler(AccessDeniedException.class)
    public ResponseEntity<ErrorResponse> handleAccessDenied(AccessDeniedException ex, HttpServletRequest request) {
        return build(request, ex, ErrorCode.AUTH_ACCESS_DENIED, Map.of());
    }

    @ExceptionHandler(AuthenticationException.class)
    public ResponseEntity<ErrorResponse> handleAuthentication(AuthenticationException ex, HttpServletRequest request) {
        return build(request, ex, ErrorCode.AUTH_UNAUTHORIZED, Map.of());
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ErrorResponse> handleException(Exception ex,HttpServletRequest request) {
        return build(request,ex,ErrorCode.INTERNAL_ERROR,Map.of());
    }

}