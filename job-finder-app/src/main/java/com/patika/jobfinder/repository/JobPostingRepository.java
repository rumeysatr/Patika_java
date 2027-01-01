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

import com.patika.jobfinder.domain.JobPosting;
import com.patika.jobfinder.domain.enums.PostingStatus;

import jakarta.persistence.LockModeType;

public interface JobPostingRepository extends JpaRepository<JobPosting, Long>,
        JpaSpecificationExecutor<JobPosting> {

    @EntityGraph(attributePaths = "company")
    @Query(value = "select p from JobPosting p inner join p.company c where c.id = :companyId",
            countQuery = "select count(p) from JobPosting p inner join p.company c where c.id = :companyId")
    Page<JobPosting> findAllByCompanyId(@Param("companyId") Long companyId, Pageable pageable);

    @EntityGraph(attributePaths = "company")
    @Query("select p from JobPosting p inner join p.company c where c.id = :companyId order by p.createdAt desc")
    List<JobPosting> findAllByCompanyIdOrderByCreatedAtDesc(@Param("companyId") Long companyId);

    @EntityGraph(attributePaths = "company")
    @Override
    Page<JobPosting> findAll(Specification<JobPosting> specification, Pageable pageable);

    @EntityGraph(attributePaths = "company")
    @Query("select p from JobPosting p where p.id = :id")
    Optional<JobPosting> findWithCompanyById(@Param("id") Long id);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select p from JobPosting p where p.id = :id")
    Optional<JobPosting> findByIdForUpdate(@Param("id") Long id);

    @EntityGraph(attributePaths = "company")
    List<JobPosting> findByCompanyIdAndStatusOrderByCreatedAtDesc(Long companyId, PostingStatus status);

    @EntityGraph(attributePaths = "company")
    List<JobPosting> findByStatusOrderByCreatedAtDesc(PostingStatus status);

    long countByCompanyId(Long companyId);

    long countByCompanyIdAndStatus(Long companyId, PostingStatus status);
}
