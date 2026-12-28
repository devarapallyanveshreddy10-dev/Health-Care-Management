package dev.caredesk;

import jakarta.validation.Valid;
import java.net.URI;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import static dev.caredesk.ClinicData.*;

@RestController
@RequestMapping("/api/patients")
class PatientController {
    private final ClinicService service;

    PatientController(ClinicService service) {
        this.service = service;
    }

    @GetMapping
    List<PatientView> list() {
        return service.listPatients();
    }

    @GetMapping("/{id}")
    PatientView get(@PathVariable long id) {
        return service.getPatient(id);
    }

    @PostMapping
    ResponseEntity<PatientView> create(@RequestBody @Valid PatientInput input) {
        var result = service.savePatient(null, input);
        return ResponseEntity.created(URI.create("/api/patients/" + result.id())).body(result);
    }

    @PutMapping("/{id}")
    PatientView update(@PathVariable long id, @RequestBody @Valid PatientInput input) {
        return service.savePatient(id, input);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void delete(@PathVariable long id) {
        service.deletePatient(id);
    }
}
