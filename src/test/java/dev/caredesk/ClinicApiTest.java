package dev.caredesk;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.*;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(properties = {"spring.profiles.active=test,${TEST_DB:h2}", "clinic.seed=false"})
@AutoConfigureMockMvc
class ClinicApiTest {
    @Autowired MockMvc mvc;
    @Autowired ObjectMapper mapper;
    private static final String PATIENTS = "/api/patients";
    private static final String DOCTORS = "/api/doctors";
    private static final String VISITS = "/api/appointments";
    private static final String SLOT = "2030-06-15T09:00:00";

    private ResultActions send(MockHttpServletRequestBuilder request, Object body) throws Exception {
        return mvc.perform(request.contentType(MediaType.APPLICATION_JSON)
            .content(mapper.writeValueAsBytes(body)));
    }

    private JsonNode create(String path, Object body) throws Exception {
        var result = send(post(path), body).andExpect(status().isCreated()).andReturn();
        JsonNode record = mapper.readTree(result.getResponse().getContentAsString());
        assertThat(result.getResponse().getHeader("Location")).isEqualTo(path + "/" + record.get("id"));
        return record;
    }

    private Map<String, Object> patient(String name) {
        return Map.of("name", name, "dob", "2000-05-04", "gender", "Female",
            "phone", "0000000001", "notes", "Sample");
    }

    private Map<String, Object> doctor(String name, String email) {
        return Map.of("name", name, "specialty", "General Medicine", "phone", "0000000002", "email", email);
    }

    private Map<String, Object> visit(long patient, long doctor, String start, String status) {
        return Map.of("patientId", patient, "doctorId", doctor, "startsAt", start,
            "status", status, "reason", "Review");
    }

    private long newPatient() throws Exception {
        return create(PATIENTS, patient("Test patient")).get("id").asLong();
    }

    private long newDoctor() throws Exception {
        return create(DOCTORS, doctor("Test doctor", UUID.randomUUID() + "@example.org")).get("id").asLong();
    }

    @Test
    void fullClinicWorkflowExposesAllFifteenEndpoints() throws Exception {
        long p = newPatient(), d = newDoctor();
        long a = create(VISITS, visit(p, d, SLOT, "SCHEDULED")).get("id").asLong();
        String person = PATIENTS + "/" + p, clinician = DOCTORS + "/" + d, appointment = VISITS + "/" + a;
        for (String path : new String[]{PATIENTS, DOCTORS, VISITS}) {
            mvc.perform(get(path)).andExpect(status().isOk()).andExpect(jsonPath("$").isArray())
                .andExpect(jsonPath("$[0].id").isNumber());
        }
        mvc.perform(get(person)).andExpect(status().isOk()).andExpect(jsonPath("$.name").value("Test patient"));
        mvc.perform(get(clinician)).andExpect(status().isOk()).andExpect(jsonPath("$.name").value("Test doctor"));
        send(put(person), patient("Updated patient")).andExpect(status().isOk());
        send(put(clinician), doctor("Updated doctor", UUID.randomUUID()+"@example.org")).andExpect(status().isOk());
        send(put(appointment), visit(p,d,"2030-06-15T10:30:00","COMPLETED"))
            .andExpect(status().isOk()).andExpect(jsonPath("$.status").value("COMPLETED"));
        mvc.perform(get(appointment)).andExpect(status().isOk())
            .andExpect(jsonPath("$.patientName").value("Updated patient"))
            .andExpect(jsonPath("$.doctorName").value("Updated doctor"))
            .andExpect(jsonPath("$.startsAt").value("2030-06-15T10:30:00"));
        for (String path : new String[]{appointment, person, clinician}) {
            mvc.perform(delete(path)).andExpect(status().isNoContent());
            mvc.perform(get(path)).andExpect(status().isNotFound());
        }
    }

    @Test
    void doctorAndPatientCannotBeDoubleBooked() throws Exception {
        long p = newPatient(), d = newDoctor();
        create(VISITS, visit(p, d, SLOT, "SCHEDULED"));
        send(post(VISITS), visit(newPatient(),d,SLOT,"SCHEDULED")).andExpect(status().isConflict())
            .andExpect(jsonPath("$.detail").value("This doctor is already booked at that time."));
        send(post(VISITS), visit(p,newDoctor(),SLOT,"COMPLETED")).andExpect(status().isConflict())
            .andExpect(jsonPath("$.detail").value("This patient already has an appointment at that time."));
        create(VISITS, visit(p,d,"2030-06-15T09:30:00","SCHEDULED"));
    }

    @Test
    void cancellationReleasesSlotButStillProtectsHistory() throws Exception {
        long p = newPatient(), d = newDoctor();
        long a = create(VISITS, visit(p, d, SLOT, "SCHEDULED")).get("id").asLong();
        send(put(VISITS + "/" + a), visit(p,d,SLOT,"CANCELLED")).andExpect(status().isOk());
        mvc.perform(delete(PATIENTS + "/" + p)).andExpect(status().isConflict());
        mvc.perform(delete(DOCTORS + "/" + d)).andExpect(status().isConflict());
        create(VISITS, visit(p, d, SLOT, "SCHEDULED"));
        send(put(VISITS + "/" + a), visit(p,d,SLOT,"SCHEDULED")).andExpect(status().isConflict());
        mvc.perform(get(VISITS + "/" + a)).andExpect(jsonPath("$.status").value("CANCELLED"));
    }

    @Test
    void racesHaveOneWinner() throws Exception {
        long p1 = newPatient(), p2 = newPatient(), d = newDoctor();
        var gate = new CyclicBarrier(2);
        var pool = Executors.newFixedThreadPool(2);
        try {
            var attempts = java.util.stream.LongStream.of(p1, p2).mapToObj(p -> pool.submit(() -> {
                gate.await(5, TimeUnit.SECONDS);
                return send(post(VISITS), visit(p,d,SLOT,"SCHEDULED")).andReturn().getResponse().getStatus();
            })).toList();
            assertThat(java.util.List.of(attempts.get(0).get(10,TimeUnit.SECONDS),
                attempts.get(1).get(10,TimeUnit.SECONDS))).containsExactlyInAnyOrder(201,409);
        } finally {
            pool.shutdownNow();
        }
    }

    @Test
    void invalidPatientAndDoctorDetailsAreRejected() throws Exception {
        send(post(PATIENTS), Map.of("name", " ", "phone", "12", "gender", "", "dob", "2020-03-21"))
            .andExpect(status().isBadRequest()).andExpect(jsonPath("$.fields.phone").exists())
            .andExpect(jsonPath("$.fields.name").exists());
        send(post(DOCTORS), doctor("Sample","no-email")).andExpect(status().isBadRequest());
        var future = new java.util.HashMap<>(patient("Sample"));
        future.put("dob", "2999-01-01");
        send(post(PATIENTS), future).andExpect(status().isBadRequest());
    }

    @Test
    void malformedJsonAndUnknownStatusesFailClearly() throws Exception {
        mvc.perform(post(VISITS).contentType(MediaType.APPLICATION_JSON).content("{bad"))
            .andExpect(status().isBadRequest()).andExpect(jsonPath("$.detail").exists());
        send(post(VISITS), visit(1,1,SLOT,"UNKNOWN")).andExpect(status().isBadRequest());
    }

    @Test
    void visitMustFitHoursAndUseRealProfiles() throws Exception {
        long p = newPatient(), d = newDoctor();
        for (String time : new String[]{"07:30:00","09:00:01","12:15:00","20:00:00"}) {
            send(post(VISITS),visit(p,d,"2030-06-15T"+time,"SCHEDULED")).andExpect(status().isBadRequest());
        }
        send(post(VISITS),visit(p,Long.MAX_VALUE,SLOT,"SCHEDULED")).andExpect(status().isNotFound());
        send(post(VISITS),visit(Long.MAX_VALUE,d,SLOT,"SCHEDULED")).andExpect(status().isNotFound());
        send(post(VISITS),visit(p,d,"1999-01-01T08:00:00","SCHEDULED")).andExpect(status().isBadRequest());
    }

    @Test
    void noDuplicateDoctorEmailIgnoringCase() throws Exception {
        String email = UUID.randomUUID() + "@example.org";
        create(DOCTORS,doctor("One",email));
        send(post(DOCTORS),doctor("Two",email.toUpperCase(java.util.Locale.ROOT)))
            .andExpect(status().isConflict()).andExpect(jsonPath("$.detail").value("A doctor already uses this email address."));
    }

    @Test
    void outdatedFormCannotOverwriteEdits() throws Exception {
        String path = PATIENTS + "/" + newPatient();
        var patch = new java.util.HashMap<>(patient("Fresh name"));
        patch.put("version", 0);
        send(put(path),patch).andExpect(status().isOk()).andExpect(jsonPath("$.version").value(1));
        patch.put("name", "Old name");
        send(put(path),patch).andExpect(status().isConflict());
        mvc.perform(get(path)).andExpect(jsonPath("$.name").value("Fresh name"));
    }

    @Test
    void profileEditCannotInvalidateExistingVisit() throws Exception {
        long p = newPatient();
        create(VISITS,visit(p,newDoctor(),"2001-10-10T18:00:00","COMPLETED"));
        var changed = new java.util.HashMap<>(patient("Sample"));
        changed.put("dob","2002-10-10");
        send(put(PATIENTS + "/" + p),changed).andExpect(status().isConflict());
    }
}
