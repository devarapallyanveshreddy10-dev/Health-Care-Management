package dev.caredesk;

import java.time.Clock;
import java.time.LocalDate;
import java.util.List;
import java.util.Locale;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import static dev.caredesk.ClinicData.*;

@Service
@Transactional(readOnly = true)
class ClinicService {
    private final PatientRepository patients;
    private final DoctorRepository doctors;
    private final AppointmentRepository appointments;
    private final Clock clock;

    ClinicService(PatientRepository patients, DoctorRepository doctors,
                  AppointmentRepository appointments, Clock clock) {
        this.patients = patients;
        this.doctors = doctors;
        this.appointments = appointments;
        this.clock = clock;
    }

    private Patient patient(long id) {
        return patients.findById(id).orElseThrow(() -> ClinicError.missing("Patient", id));
    }

    private Doctor doctor(long id) {
        return doctors.findById(id).orElseThrow(() -> ClinicError.missing("Doctor", id));
    }

    private Appointment appointment(long id) {
        return appointments.findById(id).orElseThrow(() -> ClinicError.missing("Appointment", id));
    }

    List<PatientView> listPatients() {
        return patients.findAll(Sort.by("name", "id")).stream().map(PatientView::from).toList();
    }

    PatientView getPatient(long id) {
        return PatientView.from(patient(id));
    }

    @Transactional
    PatientView savePatient(Long id, PatientInput input) {
        Patient p = id == null ? new Patient() : patient(id);
        if (id != null) p.checkVersion(input.version());
        if (input.dob().isBefore(LocalDate.of(1900, 1, 1)) || input.dob().isAfter(LocalDate.now(clock))) {
            throw ClinicError.invalid("Enter a birth date between 1900 and today.");
        }
        if (id != null && appointments.existsByPatientIdAndStartsAtBefore(id, input.dob().atStartOfDay())) {
            throw ClinicError.conflict("The new birth date is after an existing appointment.");
        }
        p.name = input.name().strip();
        p.dob = input.dob();
        p.gender = input.gender().strip();
        p.phone = input.phone();
        p.email = clean(input.email());
        p.notes = clean(input.notes());
        return PatientView.from(patients.saveAndFlush(p));
    }

    @Transactional
    void deletePatient(long id) {
        Patient p = patient(id);
        if (appointments.existsByPatientId(id)) {
            throw ClinicError.conflict("This patient has appointment history. Remove linked appointments first.");
        }
        patients.delete(p);
    }

    List<DoctorView> listDoctors() {
        return doctors.findAll(Sort.by("name", "id")).stream().map(DoctorView::from).toList();
    }

    DoctorView getDoctor(long id) {
        return DoctorView.from(doctor(id));
    }

    @Transactional
    DoctorView saveDoctor(Long id, DoctorInput input) {
        Doctor d = id == null ? new Doctor() : doctor(id);
        if (id != null) d.checkVersion(input.version());
        d.name = input.name().strip();
        d.specialty = input.specialty().strip();
        d.phone = input.phone();
        d.email = input.email().strip().toLowerCase(Locale.ROOT);
        return DoctorView.from(doctors.saveAndFlush(d));
    }

    @Transactional
    void deleteDoctor(long id) {
        Doctor d = doctor(id);
        if (appointments.existsByDoctorId(id)) {
            throw ClinicError.conflict("This doctor has appointment history. Remove linked appointments first.");
        }
        doctors.delete(d);
    }

    List<AppointmentView> listAppointments() {
        return appointments.findAllByOrderByStartsAtAscIdAsc().stream().map(AppointmentView::from).toList();
    }

    AppointmentView getAppointment(long id) {
        return AppointmentView.from(appointment(id));
    }

    @Transactional
    AppointmentView saveAppointment(Long id, AppointmentInput input) {
        Appointment a = id == null ? new Appointment() : appointment(id);
        if (id != null) a.checkVersion(input.version());
        var start = input.startsAt();
        if (start.getMinute() % 30 != 0 || start.getSecond() != 0 || start.getNano() != 0
                || start.getHour() < 8 || start.getHour() >= 20 || start.getYear() > 9999) {
            throw ClinicError.invalid("Choose a half-hour slot between 8:00 am and 7:30 pm IST.");
        }
        a.patient = patient(input.patientId());
        a.doctor = doctor(input.doctorId());
        if (start.toLocalDate().isBefore(a.patient.dob)) {
            throw ClinicError.invalid("The appointment cannot precede the patient's birth date.");
        }
        a.startsAt = start;
        a.reason = input.reason().strip();
        a.status = input.status();
        // Let the database arbitrate even if two clients book the last slot concurrently.
        return AppointmentView.from(appointments.saveAndFlush(a));
    }

    @Transactional
    void deleteAppointment(long id) {
        appointments.delete(appointment(id));
    }

    private String clean(String value) {
        return value == null || value.isBlank() ? null : value.strip();
    }
}
