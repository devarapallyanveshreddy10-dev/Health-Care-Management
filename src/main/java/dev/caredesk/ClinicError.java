package dev.caredesk;

import org.springframework.http.HttpStatus;

class ClinicError extends RuntimeException {
    final HttpStatus status;

    private ClinicError(HttpStatus status, String detail) {
        super(detail);
        this.status = status;
    }

    static ClinicError missing(String type, long id) {
        return new ClinicError(HttpStatus.NOT_FOUND, type + " #" + id + " was not found.");
    }

    static ClinicError conflict(String detail) {
        return new ClinicError(HttpStatus.CONFLICT, detail);
    }

    static ClinicError invalid(String detail) {
        return new ClinicError(HttpStatus.BAD_REQUEST, detail);
    }
}
