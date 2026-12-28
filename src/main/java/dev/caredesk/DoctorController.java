package dev.caredesk;

import jakarta.validation.Valid;
import java.net.URI;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import static dev.caredesk.ClinicData.*;

@RestController
@RequestMapping("/api/doctors")
class DoctorController {
    private final ClinicService service;

    DoctorController(ClinicService service) {
        this.service = service;
    }

    @GetMapping
    List<DoctorView> list() {
        return service.listDoctors();
    }

    @GetMapping("/{id}")
    DoctorView get(@PathVariable long id) {
        return service.getDoctor(id);
    }

    @PostMapping
    ResponseEntity<DoctorView> create(@RequestBody @Valid DoctorInput input) {
        var result = service.saveDoctor(null, input);
        return ResponseEntity.created(URI.create("/api/doctors/" + result.id())).body(result);
    }

    @PutMapping("/{id}")
    DoctorView update(@PathVariable long id, @RequestBody @Valid DoctorInput input) {
        return service.saveDoctor(id, input);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void delete(@PathVariable long id) {
        service.deleteDoctor(id);
    }
}
