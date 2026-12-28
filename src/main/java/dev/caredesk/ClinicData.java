package dev.caredesk;

import jakarta.validation.constraints.*;
import java.time.LocalDate;
import java.time.LocalDateTime;
import static dev.caredesk.Appointment.Status;

/** Keep HTTP input separate from database entities, including generated identifiers. */
final class ClinicData {
    private ClinicData() {}
    static final String PHONE = "[+]?[0-9]{7,15}";

    record PatientInput(
        @NotBlank @Size(max = 90) String name,
        @NotNull LocalDate dob,
        @NotBlank @Size(max = 30) String gender,
        @NotNull @Pattern(regexp = PHONE, message = "Use 7 to 15 digits with an optional + prefix.") String phone,
        @Email @Size(max = 160) String email,
        @Size(max = 1000) String notes,
        @PositiveOrZero Long version
    ) {}

    record PatientView(long id, String name, LocalDate dob, String gender, String phone,
                       String email, String notes, long version) {
        static PatientView from(Patient p) {
            return new PatientView(p.id, p.name, p.dob, p.gender, p.phone, p.email, p.notes, p.version);
        }
    }

    record DoctorInput(
        @NotBlank @Size(max = 90) String name,
        @NotBlank @Size(max = 80) String specialty,
        @NotNull @Pattern(regexp = PHONE, message = "Use 7 to 15 digits with an optional + prefix.") String phone,
        @NotBlank @Email @Size(max = 160) String email,
        @PositiveOrZero Long version
    ) {}

    record DoctorView(long id, String name, String specialty, String phone, String email, long version) {
        static DoctorView from(Doctor d) {
            return new DoctorView(d.id, d.name, d.specialty, d.phone, d.email, d.version);
        }
    }

    record AppointmentInput(
        @NotNull @Positive Long patientId,
        @NotNull @Positive Long doctorId,
        @NotNull LocalDateTime startsAt,
        @NotBlank @Size(max = 160) String reason,
        @NotNull Status status,
        @PositiveOrZero Long version
    ) {}

    record AppointmentView(long id, long patientId, String patientName, long doctorId,
                           String doctorName, String specialty, LocalDateTime startsAt,
                           String reason, Status status, long version) {
        static AppointmentView from(Appointment a) {
            return new AppointmentView(a.id, a.patient.id, a.patient.name, a.doctor.id, a.doctor.name,
                a.doctor.specialty, a.startsAt, a.reason, a.status, a.version);
        }
    }
}
