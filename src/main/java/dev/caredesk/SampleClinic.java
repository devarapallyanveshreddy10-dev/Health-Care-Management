package dev.caredesk;

import java.time.Clock;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import org.springframework.beans.factory.SmartInitializingSingleton;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import static dev.caredesk.Appointment.Status.*;
import static dev.caredesk.ClinicData.*;

@Component
@ConditionalOnProperty(name = "clinic.seed", havingValue = "true")
class SampleClinic implements SmartInitializingSingleton {
    private final ClinicService clinic;
    private final Clock clock;

    SampleClinic(ClinicService clinic, Clock clock) {
        this.clinic = clinic;
        this.clock = clock;
    }

    @Override
    @Transactional
    public void afterSingletonsInstantiated() {
        if (!clinic.listPatients().isEmpty() || !clinic.listDoctors().isEmpty()) return;
        String[][] clinicians = {
            {"Meera Rao", "General Medicine"}, {"Arjun Menon", "Cardiology"},
            {"Kavya Nair", "Dermatology"}, {"Rohan Shah", "Orthopaedics"},
            {"Isha Kapoor", "Ophthalmology"}, {"Vikram Bose", "Neurology"}
        };
        List<DoctorView> doctors = new ArrayList<>();
        for (int i = 0; i < clinicians.length; i++) {
            doctors.add(clinic.saveDoctor(null, new DoctorInput(clinicians[i][0], clinicians[i][1],
                "000001000" + i, "doctor" + (i + 1) + "@example.org", null)));
        }

        String[] names = {"Aarav Sharma", "Diya Reddy", "Kabir Patel", "Ananya Iyer", "Ravi Kumar",
            "Neha Verma", "Aditya Singh", "Priya Das", "Kiran Joshi", "Sana Ali", "Dev Anand",
            "Nisha Sen", "Aman Gupta", "Lavanya Roy", "Ishaan Rao", "Riya Jain", "Arun Nanda", "Tara Paul"};
        List<PatientView> patients = new ArrayList<>();
        for (int i = 0; i < names.length; i++) {
            patients.add(clinic.savePatient(null, new PatientInput(names[i],
                LocalDate.of(1965 + (i * 7) % 43, i % 12 + 1, 2 + i),
                i % 2 == 0 ? "Male" : "Female", "00000200" + String.format("%02d", i),
                "patient" + (i + 1) + "@example.org", null, null)));
        }

        LocalDate today = LocalDate.now(clock);
        String[] reasons = {"Routine check-up", "Follow-up", "Skin consultation",
            "Joint review", "Eye examination", "Consultation"};
        for (int day = -3; day <= 6; day++) {
            int count = day == 0 ? 8 : 2 + Math.floorMod(day, 4);
            for (int i = 0; i < count; i++) {
                int d = Math.floorMod(i + day, doctors.size());
                var patient = patients.get(Math.floorMod(i + day * 5, patients.size()));
                var time = today.plusDays(day).atTime(9 + i, i % 3 == 1 ? 30 : 0);
                var status = day < 0 || (day == 0 && i < 2) ? COMPLETED
                    : day == 0 && i == 5 ? CANCELLED : SCHEDULED;
                clinic.saveAppointment(null, new AppointmentInput(patient.id(), doctors.get(d).id(),
                    time, reasons[d], status, null));
            }
        }
    }
}
