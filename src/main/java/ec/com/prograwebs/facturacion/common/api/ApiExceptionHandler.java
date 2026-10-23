package ec.com.prograwebs.facturacion.common.api;

import ec.com.prograwebs.facturacion.common.exception.ConflictException;
import ec.com.prograwebs.facturacion.common.exception.NotFoundException;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.Map;
import java.util.stream.Collectors;

@RestControllerAdvice
public class ApiExceptionHandler {

    @ExceptionHandler(ec.com.prograwebs.facturacion.common.exception.TooManyAttemptsException.class)
    ResponseEntity<ApiError> handleLimit(Exception ex,HttpServletRequest request) {
        return response(HttpStatus.TOO_MANY_REQUESTS,"Too many attempts; retry later",request,null);
    }

    @ExceptionHandler(org.springframework.security.core.AuthenticationException.class)
    ResponseEntity<ApiError> handleAuthentication(Exception ex, HttpServletRequest request) {
        return response(HttpStatus.UNAUTHORIZED,"Invalid credentials",request,null);
    }

    @ExceptionHandler(org.springframework.security.access.AccessDeniedException.class)
    ResponseEntity<ApiError> handleForbidden(Exception ex, HttpServletRequest request) {
        return response(HttpStatus.FORBIDDEN,"Insufficient permission",request,null);
    }

    @ExceptionHandler({org.springframework.dao.DataIntegrityViolationException.class,
        org.springframework.orm.ObjectOptimisticLockingFailureException.class,
        org.springframework.dao.PessimisticLockingFailureException.class})
    ResponseEntity<ApiError> handleIntegrity(Exception ex, HttpServletRequest request) {
        return response(HttpStatus.CONFLICT,"Operation conflicts with existing data",request,null);
    }

    @ExceptionHandler(ec.com.prograwebs.facturacion.sri.domain.CertificateValidationException.class)
    ResponseEntity<ApiError> handleCertificate(
            ec.com.prograwebs.facturacion.sri.domain.CertificateValidationException ex,
            HttpServletRequest request) {
        // A whitelist enum is safe to expose; never return raw provider errors,
        // certificate subjects, path, alias or supplied password.
        return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                .header("Cache-Control", "no-store")
                .header("X-Sri-Certificate-Stage", ex.phase().name())
                .body(new ApiError(
                        OffsetDateTime.now(ZoneOffset.UTC),
                        400,
                        "Bad Request",
                        "Signing certificate could not be validated",
                        request.getRequestURI(),
                        null));
    }

    @ExceptionHandler({IllegalArgumentException.class,
        org.springframework.http.converter.HttpMessageNotReadableException.class,
        org.springframework.web.bind.MissingServletRequestParameterException.class,
        org.springframework.web.method.annotation.MethodArgumentTypeMismatchException.class})
    ResponseEntity<ApiError> handleMalformed(Exception ex, HttpServletRequest request) {
        return response(HttpStatus.BAD_REQUEST,"Invalid request",request,null);
    }
    @ExceptionHandler(org.springframework.web.multipart.MaxUploadSizeExceededException.class)
    ResponseEntity<ApiError> handleUpload(Exception ex,HttpServletRequest request){return response(HttpStatus.PAYLOAD_TOO_LARGE,"Upload exceeds permitted size",request,null);}

    @ExceptionHandler(NotFoundException.class)
    ResponseEntity<ApiError> handleNotFound(NotFoundException ex, HttpServletRequest request) {
        return response(HttpStatus.NOT_FOUND, ex.getMessage(), request, null);
    }

    @ExceptionHandler(ConflictException.class)
    ResponseEntity<ApiError> handleConflict(ConflictException ex, HttpServletRequest request) {
        return response(HttpStatus.CONFLICT, ex.getMessage(), request, null);
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    ResponseEntity<ApiError> handleValidation(MethodArgumentNotValidException ex, HttpServletRequest request) {
        Map<String, String> fields = ex.getBindingResult().getFieldErrors().stream()
                .collect(Collectors.toMap(
                        error -> error.getField(),
                        error -> error.getDefaultMessage() == null ? "invalid value" : error.getDefaultMessage(),
                        (first, ignored) -> first
                ));
        return response(HttpStatus.BAD_REQUEST, "Validation failed", request, fields);
    }

    private ResponseEntity<ApiError> response(
            HttpStatus status,
            String message,
            HttpServletRequest request,
            Map<String, String> fields) {

        return ResponseEntity.status(status).body(new ApiError(
                OffsetDateTime.now(ZoneOffset.UTC),
                status.value(),
                status.getReasonPhrase(),
                message,
                request.getRequestURI(),
                fields
        ));
    }
}
