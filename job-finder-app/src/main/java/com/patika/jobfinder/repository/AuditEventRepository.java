package com.patika.jobfinder.repository;

import java.time.LocalDateTime;
import java.util.List;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.patika.jobfinder.domain.AuditEvent;
import com.patika.jobfinder.domain.enums.AuditEventType;

public interface AuditEventRepository extends JpaRepository<AuditEvent, Long> {

    @EntityGraph(attributePaths = "jobSeeker")
    @Query(value = "select e from AuditEvent e order by e.createdAt desc",
            countQuery = "select count(e) from AuditEvent e")
    Page<AuditEvent> findAllNewest(Pageable pageable);

    @EntityGraph(attributePaths = "jobSeeker")
    @Query(value = "select e from AuditEvent e where e.type = :type order by e.createdAt desc",
            countQuery = "select count(e) from AuditEvent e where e.type = :type")
    Page<AuditEvent> findByTypeNewest(@Param("type") AuditEventType type, Pageable pageable);

    /**
     * Job seeker logins in a time window. Explicit INNER JOIN to job seekers so only real
     * seeker login events are returned.
     */
    @EntityGraph(attributePaths = "jobSeeker")
    @Query(value = """
            select e from AuditEvent e inner join e.jobSeeker js
            where e.type = :type and e.createdAt >= :from and e.createdAt < :to
            order by e.createdAt desc
            """,
            countQuery = """
            select count(e) from AuditEvent e inner join e.jobSeeker js
            where e.type = :type and e.createdAt >= :from and e.createdAt < :to
            """)
    Page<AuditEvent> findSeekerLoginsInRange(@Param("type") AuditEventType type,
                                             @Param("from") LocalDateTime from,
                                             @Param("to") LocalDateTime to,
                                             Pageable pageable);

    @Query("""
            select count(e) from AuditEvent e inner join e.jobSeeker js
            where e.type = :type and e.createdAt >= :from and e.createdAt < :to
            """)
    long countSeekerLoginsInRange(@Param("type") AuditEventType type,
                                  @Param("from") LocalDateTime from,
                                  @Param("to") LocalDateTime to);

    @EntityGraph(attributePaths = "jobSeeker")
    @Query("""
            select e from AuditEvent e
            where e.jobSeeker.id = :jobSeekerId and e.type = :type
            order by e.createdAt desc
            """)
    List<AuditEvent> findLoginHistory(@Param("jobSeekerId") Long jobSeekerId,
                                      @Param("type") AuditEventType type,
                                      Pageable pageable);

    long countByJobSeekerIdAndType(Long jobSeekerId, AuditEventType type);
}
