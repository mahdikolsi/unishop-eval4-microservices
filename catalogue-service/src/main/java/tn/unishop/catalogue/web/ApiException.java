package tn.unishop.catalogue.web;

import org.springframework.http.HttpStatus;

/** Exception métier portant son statut HTTP et un code stable. */
public class ApiException extends RuntimeException {
    private final HttpStatus status;
    private final String code;

    public ApiException(HttpStatus status, String code, String message) { super(message); this.status = status; this.code = code; }

    public static ApiException introuvable(String msg) { return new ApiException(HttpStatus.NOT_FOUND, "RESSOURCE_INTROUVABLE", msg); }
    public static ApiException validation(String msg) { return new ApiException(HttpStatus.BAD_REQUEST, "VALIDATION", msg); }
    public static ApiException conflit(String code, String msg) { return new ApiException(HttpStatus.CONFLICT, code, msg); }

    public HttpStatus getStatus() { return status; }
    public String getCode() { return code; }
}
