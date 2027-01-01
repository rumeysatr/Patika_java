package com.patika.hr.repository;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.patika.hr.domain.Employee;

import jakarta.persistence.LockModeType;

public interface EmployeeRepository extends JpaRepository<Employee, Long>, JpaSpecificationExecutor<Employee> {

    Optional<Employee> findByUsernameIgnoreCase(String username);

    Optional<Employee> findByEmailIgnoreCase(String email);

    boolean existsByUsernameIgnoreCase(String username);

    boolean existsByEmailIgnoreCase(String email);

    @Query("select e.username from Employee e where e.id = :id")
    Optional<String> findUsernameById(@Param("id") Long id);

    @Query("select e.id from Employee e where lower(e.username) = lower(:username)")
    Optional<Long> findIdByUsername(@Param("username") String username);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select e from Employee e where e.id = :id")
    Optional<Employee> findByIdForUpdate(@Param("id") Long id);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select e from Employee e where lower(e.username) = lower(:username)")
    Optional<Employee> findByUsernameForUpdate(@Param("username") String username);

    /**
     * Admin dashboard / export query. Explicit INNER JOIN between employees and their admin.
     */
    @Query(value = "select e from Employee e inner join e.admin a where a.id = :adminId",
            countQuery = "select count(e) from Employee e inner join e.admin a where a.id = :adminId")
    Page<Employee> findAllByAdminId(@Param("adminId") Long adminId, Pageable pageable);

    @Query("select e from Employee e inner join e.admin a where a.id = :adminId order by e.id asc")
    List<Employee> findAllByAdminIdOrderById(@Param("adminId") Long adminId);

    @Query("select e from Employee e inner join e.admin a where a.id = :adminId order by e.salary desc, e.id asc")
    List<Employee> findAllByAdminIdOrderBySalaryDesc(@Param("adminId") Long adminId);

    @Query("select count(e) from Employee e inner join e.admin a where a.id = :adminId")
    long countByAdminId(@Param("adminId") Long adminId);

    @Query("select coalesce(sum(e.salary), 0) from Employee e inner join e.admin a where a.id = :adminId")
    BigDecimal sumSalaryByAdminId(@Param("adminId") Long adminId);

    @Override
    @EntityGraph(attributePaths = "admin")
    Page<Employee> findAll(Specification<Employee> specification, Pageable pageable);
}
