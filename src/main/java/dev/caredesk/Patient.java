package dev.caredesk;

import jakarta.persistence.*;
import java.time.LocalDate;

@Entity
@Table(name = "patients")
class Patient extends BaseRecord {
    String name;
    LocalDate dob;
    String gender;
    String phone;
    String email;
    String notes;
}
