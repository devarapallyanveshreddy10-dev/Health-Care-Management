package dev.caredesk;

import jakarta.persistence.*;

@MappedSuperclass
abstract class BaseRecord {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    Long id;
    @Version
    Long version;

    void checkVersion(Long expected) {
        if (expected != null && !expected.equals(version)) {
            throw ClinicError.conflict("This record has changed. Refresh and reopen it before saving.");
        }
    }
}
