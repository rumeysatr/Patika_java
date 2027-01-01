package com.patika.onlinecv.repository;

import java.time.LocalDateTime;
import java.util.List;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.patika.onlinecv.domain.AuditEvent;
import com.patika.onlinecv.domain.enums.AuditEventType;

public interface AuditEventRepository extends JpaRepository<AuditEvent, Long> {

    @EntityGraph(attributePaths = "cvUser")
    @Query(value = "select e from AuditEvent e order by e.createdAt desc",
            countQuery = "select count(e) from AuditEvent e")
    Page<AuditEvent> findAllNewest(Pageable pageable);

    @EntityGraph(attributePaths = "cvUser")
    @Query(value = "select e from AuditEvent e where e.type = :type order by e.createdAt desc",
            countQuery = "select count(e) from AuditEvent e where e.type = :type")
    Page<AuditEvent> findByTypeNewest(@Param("type") AuditEventType type, Pageable pageable);

    /**
     * User logins in a time window. Explicit INNER JOIN to CV users so only real user login
     * events are returned.
     */
    @EntityGraph(attributePaths = "cvUser")
    @Query(value = """
            select e from AuditEvent e inner join e.cvUser u
            where e.type = :type and e.createdAt >= :from and e.createdAt < :to
            order by e.createdAt desc
            """,
            countQuery = """
            select count(e) from AuditEvent e inner join e.cvUser u
            where e.type = :type and e.createdAt >= :from and e.createdAt < :to
            """)
    Page<AuditEvent> findUserLoginsInRange(@Param("type") AuditEventType type,
                                           @Param("from") LocalDateTime from,
                                           @Param("to") LocalDateTime to,
                                           Pageable pageable);

    @Query("""
            select count(e) from AuditEvent e inner join e.cvUser u
            where e.type = :type and e.createdAt >= :from and e.createdAt < :to
            """)
    long countUserLoginsInRange(@Param("type") AuditEventType type,
                                @Param("from") LocalDateTime from,
                                @Param("to") LocalDateTime to);

    @EntityGraph(attributePaths = "cvUser")
    @Query("""
            select e from AuditEvent e
            where e.cvUser.id = :cvUserId and e.type = :type
            order by e.createdAt desc
            """)
    List<AuditEvent> findLoginHistory(@Param("cvUserId") Long cvUserId,
                                      @Param("type") AuditEventType type,
                                      Pageable pageable);

    @EntityGraph(attributePaths = "cvUser")
    @Query("select e from AuditEvent e where e.cvUser.id = :cvUserId order by e.createdAt desc")
    List<AuditEvent> findByCvUserId(@Param("cvUserId") Long cvUserId, Pageable pageable);

    long countByCvUserIdAndType(Long cvUserId, AuditEventType type);
}
