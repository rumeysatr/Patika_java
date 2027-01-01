package com.patika.atm.domain;

import java.math.BigDecimal;

import com.patika.atm.domain.enums.TransactionStatus;
import com.patika.atm.domain.enums.TransactionType;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.experimental.SuperBuilder;

/**
 * Immutable record of a completed money movement. A transfer is stored once with both
 * source and target customers so it appears in both account histories.
 */
@Entity
@Table(name = "account_transactions", indexes = {
        @Index(name = "idx_tx_source", columnList = "source_customer_id"),
        @Index(name = "idx_tx_target", columnList = "target_customer_id"),
        @Index(name = "idx_tx_created", columnList = "created_at")
})
@Getter
@Setter
@NoArgsConstructor
@SuperBuilder
public class AccountTransaction extends BaseEntity {

    @Column(name = "reference_no", nullable = false, unique = true, length = 40)
    private String referenceNo;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private TransactionType type;

    @Builder.Default
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private TransactionStatus status = TransactionStatus.SUCCESS;

    @Column(nullable = false, precision = 19, scale = 2)
    private BigDecimal amount;

    @Column(name = "source_balance_after", nullable = false, precision = 19, scale = 2)
    private BigDecimal sourceBalanceAfter;

    @Column(name = "target_balance_after", precision = 19, scale = 2)
    private BigDecimal targetBalanceAfter;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "source_customer_id", nullable = false)
    private Customer sourceCustomer;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "target_customer_id")
    private Customer targetCustomer;

    @Column(length = 255)
    private String description;

    @Column(name = "ip_address", length = 45)
    private String ipAddress;
}
