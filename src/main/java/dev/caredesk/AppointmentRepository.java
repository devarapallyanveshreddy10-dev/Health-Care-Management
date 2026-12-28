package dev.caredesk;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

interface AppointmentRepository extends JpaRepository<Appointment, Long> {
    @EntityGraph(attributePaths = {"patient", "doctor"})
    List<Appointment> findAllByOrderByStartsAtAscIdAsc();

    @Override
    @EntityGraph(attributePaths = {"patient", "doctor"})
    Optional<Appointment> findById(Long id);

    boolean existsByPatientId(long id);
    boolean existsByPatientIdAndStartsAtBefore(long id, java.time.LocalDateTime cutoff);
    boolean existsByDoctorId(long id);
}
