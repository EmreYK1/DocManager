package com.docmanager.document.exception;

import com.docmanager.document.dto.ErrorResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.multipart.support.MissingServletRequestPartException;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

import java.time.Instant;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Bringt alle Fehler in unser Format. Nur hier steht, welche unserer Exceptions welchen HTTP-Status ergibt.
 * Bei allen anderen Fehlern bestimmt ihn Spring, z. B. bei ungültiger UUID, unbekanntem Pfad,
 * falscher Methode oder zu großer Datei.
 */
@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler extends ResponseEntityExceptionHandler {

    @ExceptionHandler(NotFoundException.class)
    public ResponseEntity<Object> handleNotFound(NotFoundException ex) {
        return respond(HttpStatus.NOT_FOUND, ex.getMessage(), ex);
    }

    @ExceptionHandler(InvalidRequestException.class)
    public ResponseEntity<Object> handleInvalidRequest(InvalidRequestException ex) {
        return respond(HttpStatus.BAD_REQUEST, ex.getMessage(), ex);
    }

    @ExceptionHandler(StorageException.class)
    public ResponseEntity<Object> handleStorage(StorageException ex) {
        return respond(HttpStatus.INTERNAL_SERVER_ERROR, ex.getMessage(), ex);
    }

    @ExceptionHandler(SearchException.class)
    public ResponseEntity<Object> handleSearch(SearchException ex) {
        return respond(HttpStatus.SERVICE_UNAVAILABLE, ex.getMessage(), ex);
    }

    @ExceptionHandler(OptimisticLockingFailureException.class)
    public ResponseEntity<Object> handleConcurrentChange(OptimisticLockingFailureException ex) {
        return respond(HttpStatus.CONFLICT, "Gleichzeitig geändert, bitte erneut versuchen", ex);
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<Object> handleConflict(DataIntegrityViolationException ex) {
        return respond(HttpStatus.CONFLICT, "Ressource wird noch verwendet", ex);
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<Object> handleUnexpected(Exception ex) {
        return respond(HttpStatus.INTERNAL_SERVER_ERROR, "Interner Serverfehler", ex);
    }

    @Override
    protected ResponseEntity<Object> handleExceptionInternal(
            Exception ex, Object body, HttpHeaders headers, HttpStatusCode status, WebRequest request) {
        String message =
                switch (ex) {
                    case MethodArgumentNotValidException e -> "Validierungsfehler";
                    case HttpMessageNotReadableException e -> "Ungültiger Request-Body";
                    case MissingServletRequestPartException e -> "Feld '" + e.getRequestPartName() + "' fehlt";
                    default -> "Ungültige Anfrage";
                };
        return respond(status, message, ex);
    }

    private static ResponseEntity<Object> respond(HttpStatusCode status, String message, Exception ex) {
        if (status.is5xxServerError()) {
            log.error(message, ex);
        } else {
            log.warn("{}: {}", message, ex.getMessage());
        }
        Map<String, String> fields = ex instanceof MethodArgumentNotValidException invalid
                ? invalid.getFieldErrors().stream()
                        .collect(Collectors.toMap(FieldError::getField, FieldError::getDefaultMessage, (a, b) -> a))
                : null;
        HttpHeaders headers =
                ex instanceof org.springframework.web.ErrorResponse error ? error.getHeaders() : HttpHeaders.EMPTY;
        return ResponseEntity.status(status)
                .headers(headers)
                .body(new ErrorResponse(status.value(), message, Instant.now(), fields));
    }
}
