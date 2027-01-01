package com.patika.hr.repository;

import java.time.LocalDate;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.patika.hr.domain.LeaveRequest;
import com.patika.hr.domain.enums.LeaveStatus;

import jakarta.persistence.LockModeType;

public interface LeaveRequestRepository extends JpaRepository<LeaveRequest, Long>,
        JpaSpecificationExecutor<LeaveRequest> {

    @EntityGraph(attributePaths = {"employee", "reviewedBy"})
    @Query(value = "select l from LeaveRequest l where l.employee.id = :employeeId",
            countQuery = "select count(l) from LeaveRequest l where l.employee.id = :employeeId")
    Page<LeaveRequest> findByEmployeeId(@Param("employeeId") Long employeeId, Pageable pageable);

    @EntityGraph(attributePaths = {"employee", "reviewedBy"})
    @Query(value = "select l from LeaveRequest l where l.employee.id = :employeeId and l.status = :status",
            countQuery = "select count(l) from LeaveRequest l where l.employee.id = :employeeId and l.status = :status")
    Page<LeaveRequest> findByEmployeeIdAndStatus(@Param("employeeId") Long employeeId,
                                                 @Param("status") LeaveStatus status,
                                                 Pageable pageable);

    @EntityGraph(attributePaths = {"employee", "reviewedBy"})
    @Query("select l from LeaveRequest l where l.employee.id = :employeeId order by l.createdAt desc")
    List<LeaveRequest> findRecentByEmployeeId(@Param("employeeId") Long employeeId, Pageable pageable);

    @Override
    @EntityGraph(attributePaths = {"employee", "reviewedBy"})
    Page<LeaveRequest> findAll(Specification<LeaveRequest> specification, Pageable pageable);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select l from LeaveRequest l where l.id = :id")
    Optional<LeaveRequest> findByIdForUpdate(@Param("id") Long id);

    @Override
    long count(Specification<LeaveRequest> specification);

    @Query("""
            select count(l) from LeaveRequest l
            where l.employee.id = :employeeId
              and l.status in :statuses
              and l.startDate <= :endDate
              and l.endDate >= :startDate
            """)
    long countOverlapping(@Param("employeeId") Long employeeId,
                          @Param("startDate") LocalDate startDate,
                          @Param("endDate") LocalDate endDate,
                          @Param("statuses") Collection<LeaveStatus> statuses);

    @EntityGraph(attributePaths = {"employee", "reviewedBy"})
    @Query("""
            select l from LeaveRequest l
            inner join l.employee e inner join e.admin a
            where a.id = :adminId and l.status = :status
              and l.startDate <= :date and l.endDate >= :date
            order by l.startDate asc, l.employee.fullName asc
            """)
    List<LeaveRequest> findApprovedOnDate(@Param("adminId") Long adminId,
                                          @Param("date") LocalDate date,
                                          @Param("status") LeaveStatus status);

    @EntityGraph(attributePaths = {"employee", "reviewedBy"})
    @Query("""
            select l from LeaveRequest l
            inner join l.employee e inner join e.admin a
            where a.id = :adminId
            order by l.createdAt desc
            """)
    List<LeaveRequest> findAllByAdminIdOrderByCreatedAtDesc(@Param("adminId") Long adminId);

    @EntityGraph(attributePaths = {"employee", "reviewedBy"})
    @Query("""
            select l from LeaveRequest l
            inner join l.employee e inner join e.admin a
            where a.id = :adminId and l.employee.id = :employeeId
            order by l.createdAt desc
            """)
    List<LeaveRequest> findAllByAdminIdAndEmployeeId(@Param("adminId") Long adminId,
                                                     @Param("employeeId") Long employeeId);

    long countByEmployeeIdAndStatus(Long employeeId, LeaveStatus status);

    long countByEmployeeId(Long employeeId);

    List<LeaveRequest> findByEmployeeIdAndStatus(Long employeeId, LeaveStatus status);

    boolean existsByIdAndEmployeeId(Long id, Long employeeId);
}
