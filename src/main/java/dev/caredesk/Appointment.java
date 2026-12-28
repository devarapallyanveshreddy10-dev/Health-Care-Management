package dev.caredesk;

import jakarta.persistence.*;
import java.time.LocalDateTime;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

@Entity
@Table(name = "appointments")
class Appointment extends BaseRecord {
    enum Status { SCHEDULED, COMPLETED, CANCELLED }

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "patient_id")
    Patient patient;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "doctor_id")
    Doctor doctor;

    LocalDateTime startsAt;
    String reason;
    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    Status status;
    private Integer occupied;

    @PrePersist @PreUpdate
    void reserveSlot() {
        occupied = status == Status.CANCELLED ? null : 1;
    }
}
