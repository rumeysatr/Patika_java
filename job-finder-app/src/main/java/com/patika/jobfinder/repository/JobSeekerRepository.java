package com.patika.jobfinder.repository;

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

import com.patika.jobfinder.domain.JobSeeker;

import jakarta.persistence.LockModeType;

public interface JobSeekerRepository extends JpaRepository<JobSeeker, Long>, JpaSpecificationExecutor<JobSeeker> {

    Optional<JobSeeker> findByUsernameIgnoreCase(String username);

    Optional<JobSeeker> findByEmailIgnoreCase(String email);

    boolean existsByUsernameIgnoreCase(String username);

    boolean existsByEmailIgnoreCase(String email);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select j from JobSeeker j where j.id = :id")
    Optional<JobSeeker> findByIdForUpdate(@Param("id") Long id);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select j from JobSeeker j where lower(j.username) = lower(:username)")
    Optional<JobSeeker> findByUsernameForUpdate(@Param("username") String username);

    /**
     * Candidate list query with explicit INNER JOIN between job seekers and their company admin.
     */
    @Query(value = "select j from JobSeeker j inner join j.admin a where a.id = :adminId",
            countQuery = "select count(j) from JobSeeker j inner join j.admin a where a.id = :adminId")
    Page<JobSeeker> findAllByAdminId(@Param("adminId") Long adminId, Pageable pageable);

    @Query("select j from JobSeeker j inner join j.admin a where a.id = :adminId order by j.id asc")
    List<JobSeeker> findAllByAdminIdOrderById(@Param("adminId") Long adminId);

    @Query("select count(j) from JobSeeker j inner join j.admin a where a.id = :adminId")
    long countByAdminId(@Param("adminId") Long adminId);

    @Override
    @EntityGraph(attributePaths = "admin")
    Page<JobSeeker> findAll(Specification<JobSeeker> specification, Pageable pageable);
}
