package com.patika.atm.domain;

import java.math.BigDecimal;

import com.patika.atm.domain.enums.AuditEventType;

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
 * Database audit trail. Every registration, login attempt, money movement and admin action
 * is recorded here in addition to the application log files.
 */
@Entity
@Table(name = "audit_events", indexes = {
        @Index(name = "idx_audit_type_created", columnList = "type, created_at"),
        @Index(name = "idx_audit_customer", columnList = "customer_id")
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
    @JoinColumn(name = "customer_id")
    private Customer customer;

    @Column(precision = 19, scale = 2)
    private BigDecimal amount;

    @Column(name = "reference_no", length = 40)
    private String referenceNo;

    @Column(nullable = false, length = 500)
    private String message;

    @Column(name = "ip_address", length = 45)
    private String ipAddress;
}
