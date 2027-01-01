package com.patika.hr.repository;

import java.time.LocalDateTime;
import java.util.List;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.patika.hr.domain.AuditEvent;
import com.patika.hr.domain.enums.AuditEventType;

public interface AuditEventRepository extends JpaRepository<AuditEvent, Long> {

    @EntityGraph(attributePaths = "employee")
    @Query(value = "select e from AuditEvent e order by e.createdAt desc",
            countQuery = "select count(e) from AuditEvent e")
    Page<AuditEvent> findAllNewest(Pageable pageable);

    @EntityGraph(attributePaths = "employee")
    @Query(value = "select e from AuditEvent e where e.type = :type order by e.createdAt desc",
            countQuery = "select count(e) from AuditEvent e where e.type = :type")
    Page<AuditEvent> findByTypeNewest(@Param("type") AuditEventType type, Pageable pageable);

    /**
     * Employee logins in a time window. Explicit INNER JOIN to employees so only real
     * employee login events are returned.
     */
    @EntityGraph(attributePaths = "employee")
    @Query(value = """
            select e from AuditEvent e inner join e.employee emp
            where e.type = :type and e.createdAt >= :from and e.createdAt < :to
            order by e.createdAt desc
            """,
            countQuery = """
            select count(e) from AuditEvent e inner join e.employee emp
            where e.type = :type and e.createdAt >= :from and e.createdAt < :to
            """)
    Page<AuditEvent> findEmployeeLoginsInRange(@Param("type") AuditEventType type,
                                               @Param("from") LocalDateTime from,
                                               @Param("to") LocalDateTime to,
                                               Pageable pageable);

    @Query("""
            select count(e) from AuditEvent e inner join e.employee emp
            where e.type = :type and e.createdAt >= :from and e.createdAt < :to
            """)
    long countEmployeeLoginsInRange(@Param("type") AuditEventType type,
                                    @Param("from") LocalDateTime from,
                                    @Param("to") LocalDateTime to);

    @EntityGraph(attributePaths = "employee")
    @Query("""
            select e from AuditEvent e
            where e.employee.id = :employeeId and e.type = :type
            order by e.createdAt desc
            """)
    List<AuditEvent> findLoginHistory(@Param("employeeId") Long employeeId,
                                      @Param("type") AuditEventType type,
                                      Pageable pageable);

    long countByEmployeeIdAndType(Long employeeId, AuditEventType type);
}
