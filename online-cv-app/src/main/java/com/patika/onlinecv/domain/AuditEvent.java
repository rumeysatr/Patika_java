package com.patika.onlinecv.domain;

import com.patika.onlinecv.domain.enums.AuditEventType;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.experimental.SuperBuilder;

/**
 * Database audit trail. Every registration, login attempt, CV update, retention renewal,
 * download, unlock and export is recorded here in addition to the application log files.
 */
@Entity
@Table(name = "audit_events", indexes = {
        @Index(name = "idx_audit_type_created", columnList = "type, created_at"),
        @Index(name = "idx_audit_user", columnList = "cv_user_id")
})
@Getter
@Setter
@NoArgsConstructor
@SuperBuilder
public class AuditEvent extends BaseEntity {

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 40)
    private AuditEventType type;

    @Column(name = "actor_username", nullable = false, length = 60)
    private String actorUsername;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "cv_user_id")
    private CvUser cvUser;

    @Column(nullable = false, length = 500)
    private String message;

    @Column(name = "ip_address", length = 45)
    private String ipAddress;
}
