package com.patika.atm.repository;

import java.time.LocalDateTime;
import java.util.List;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.patika.atm.domain.AuditEvent;
import com.patika.atm.domain.enums.AuditEventType;

public interface AuditEventRepository extends JpaRepository<AuditEvent, Long> {

    @EntityGraph(attributePaths = "customer")
    @Query(value = "select e from AuditEvent e order by e.createdAt desc",
            countQuery = "select count(e) from AuditEvent e")
    Page<AuditEvent> findAllNewest(Pageable pageable);

    @EntityGraph(attributePaths = "customer")
    @Query(value = "select e from AuditEvent e where e.type = :type order by e.createdAt desc",
            countQuery = "select count(e) from AuditEvent e where e.type = :type")
    Page<AuditEvent> findByTypeNewest(@Param("type") AuditEventType type, Pageable pageable);

    /**
     * Customers who logged in within a time window. Uses an explicit INNER JOIN between
     * audit events and customers so only real customer logins are returned.
     */
    @EntityGraph(attributePaths = "customer")
    @Query(value = """
            select e from AuditEvent e inner join e.customer c
            where e.type = :type and e.createdAt >= :from and e.createdAt < :to
            order by e.createdAt desc
            """,
            countQuery = """
            select count(e) from AuditEvent e inner join e.customer c
            where e.type = :type and e.createdAt >= :from and e.createdAt < :to
            """)
    Page<AuditEvent> findCustomerLoginsInRange(@Param("type") AuditEventType type,
                                               @Param("from") LocalDateTime from,
                                               @Param("to") LocalDateTime to,
                                               Pageable pageable);

    @Query("""
            select count(e) from AuditEvent e inner join e.customer c
            where e.type = :type and e.createdAt >= :from and e.createdAt < :to
            """)
    long countCustomerLoginsInRange(@Param("type") AuditEventType type,
                                    @Param("from") LocalDateTime from,
                                    @Param("to") LocalDateTime to);

    @EntityGraph(attributePaths = "customer")
    @Query("""
            select e from AuditEvent e
            where e.customer.id = :customerId and e.type = :type
            order by e.createdAt desc
            """)
    List<AuditEvent> findLoginHistory(@Param("customerId") Long customerId,
                                      @Param("type") AuditEventType type,
                                      Pageable pageable);

    @Query("""
            select count(e) from AuditEvent e
            where e.customer.id = :customerId and e.type = :type
            """)
    long countLoginHistory(@Param("customerId") Long customerId, @Param("type") AuditEventType type);
}
