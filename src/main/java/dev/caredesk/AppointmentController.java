package dev.caredesk;

import jakarta.validation.Valid;
import java.net.URI;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import static dev.caredesk.ClinicData.*;

@RestController
@RequestMapping("/api/appointments")
class AppointmentController {
    private final ClinicService service;

    AppointmentController(ClinicService service) {
        this.service = service;
    }

    @GetMapping
    List<AppointmentView> list() {
        return service.listAppointments();
    }

    @GetMapping("/{id}")
    AppointmentView get(@PathVariable long id) {
        return service.getAppointment(id);
    }

    @PostMapping
    ResponseEntity<AppointmentView> create(@RequestBody @Valid AppointmentInput input) {
        var result = service.saveAppointment(null, input);
        return ResponseEntity.created(URI.create("/api/appointments/" + result.id())).body(result);
    }

    @PutMapping("/{id}")
    AppointmentView update(@PathVariable long id, @RequestBody @Valid AppointmentInput input) {
        return service.saveAppointment(id, input);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void delete(@PathVariable long id) {
        service.deleteAppointment(id);
    }
}
