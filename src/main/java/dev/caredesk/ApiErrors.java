package dev.caredesk;

import java.util.TreeMap;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.*;

@org.springframework.core.annotation.Order(org.springframework.core.Ordered.HIGHEST_PRECEDENCE)
@RestControllerAdvice
class ApiErrors {
    @ExceptionHandler(ClinicError.class)
    ProblemDetail handle(ClinicError error) {
        return ProblemDetail.forStatusAndDetail(error.status, error.getMessage());
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    ProblemDetail validation(MethodArgumentNotValidException error) {
        var fields = new TreeMap<String, String>();
        error.getBindingResult().getFieldErrors().forEach(e -> fields.putIfAbsent(e.getField(), e.getDefaultMessage()));
        var problem = ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, "Check the highlighted fields.");
        problem.setProperty("fields", fields);
        return problem;
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    ProblemDetail malformed() {
        return handle(ClinicError.invalid("Check the JSON fields, dates and status values."));
    }

    @ExceptionHandler(OptimisticLockingFailureException.class)
    ProblemDetail stale() {
        return handle(ClinicError.conflict("Another user changed this record. Refresh and try again."));
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    ProblemDetail conflict(DataIntegrityViolationException error) {
        String message = String.valueOf(error.getMostSpecificCause().getMessage()).toLowerCase(java.util.Locale.ROOT);
        if (message.contains("doctor_slot")) return handle(ClinicError.conflict("This doctor is already booked at that time."));
        if (message.contains("patient_slot")) return handle(ClinicError.conflict("This patient already has an appointment at that time."));
        if (message.contains("email")) return handle(ClinicError.conflict("A doctor already uses this email address."));
        return handle(ClinicError.conflict("Another record conflicts with this change. Refresh and try again."));
    }
}
