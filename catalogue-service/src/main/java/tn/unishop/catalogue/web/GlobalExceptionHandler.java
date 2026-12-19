package tn.unishop.catalogue.web;

import jakarta.servlet.http.HttpServletRequest;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import java.time.Instant;
import java.util.stream.Collectors;

@RestControllerAdvice
public class GlobalExceptionHandler {
    private static final Logger LOG = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    private static ResponseEntity<ErreurDTO> erreur(HttpStatus s, String code, String msg, HttpServletRequest req) {
        return ResponseEntity.status(s).body(new ErreurDTO(s.value(), code, msg, req.getRequestURI(), Instant.now()));
    }

    @ExceptionHandler(ApiException.class)
    ResponseEntity<ErreurDTO> api(ApiException e, HttpServletRequest req) { return erreur(e.getStatus(), e.getCode(), e.getMessage(), req); }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    ResponseEntity<ErreurDTO> validation(MethodArgumentNotValidException e, HttpServletRequest req) {
        String msg = e.getBindingResult().getFieldErrors().stream().map(f -> f.getField() + " : " + f.getDefaultMessage()).sorted().collect(Collectors.joining(", "));
        return erreur(HttpStatus.BAD_REQUEST, "VALIDATION", msg, req);
    }

    @ExceptionHandler({HttpMessageNotReadableException.class, MethodArgumentTypeMismatchException.class})
    ResponseEntity<ErreurDTO> illisible(Exception e, HttpServletRequest req) { return erreur(HttpStatus.BAD_REQUEST, "REQUETE_INVALIDE", "Requête invalide.", req); }
}
