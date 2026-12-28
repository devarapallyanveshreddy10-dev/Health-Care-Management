package dev.caredesk;

import jakarta.persistence.*;

@Entity
@Table(name = "doctors")
class Doctor extends BaseRecord {
    String name;
    String specialty;
    String phone;
    String email;
}
