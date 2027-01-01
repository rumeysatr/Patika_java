package com.patika.jobfinder.repository;

import java.util.List;
import java.util.Optional;
import java.util.Collection;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.patika.jobfinder.domain.JobApplication;
import com.patika.jobfinder.domain.enums.ApplicationStatus;

import jakarta.persistence.LockModeType;

public interface JobApplicationRepository extends JpaRepository<JobApplication, Long>,
        JpaSpecificationExecutor<JobApplication> {

    boolean existsByPostingIdAndApplicantId(Long postingId, Long applicantId);

    @EntityGraph(attributePaths = {"posting", "posting.company", "applicant", "reviewedBy"})
    Optional<JobApplication> findByPostingIdAndApplicantId(Long postingId, Long applicantId);

    @EntityGraph(attributePaths = {"posting", "posting.company", "applicant", "reviewedBy"})
    @Override
    Page<JobApplication> findAll(Specification<JobApplication> specification, Pageable pageable);

    @EntityGraph(attributePaths = {"posting", "posting.company", "applicant", "reviewedBy"})
    @Query(value = "select a from JobApplication a where a.applicant.id = :applicantId",
            countQuery = "select count(a) from JobApplication a where a.applicant.id = :applicantId")
    Page<JobApplication> findByApplicantId(@Param("applicantId") Long applicantId, Pageable pageable);

    @EntityGraph(attributePaths = {"posting", "posting.company", "applicant", "reviewedBy"})
    @Query("select a from JobApplication a where a.applicant.id = :applicantId order by a.createdAt desc")
    List<JobApplication> findRecentByApplicantId(@Param("applicantId") Long applicantId, Pageable pageable);

    @EntityGraph(attributePaths = {"posting", "posting.company", "applicant", "reviewedBy"})
    @Query("select a from JobApplication a where a.applicant.id = :applicantId order by a.createdAt desc")
    List<JobApplication> findAllByApplicantIdOrderByCreatedAtDesc(@Param("applicantId") Long applicantId);

    @EntityGraph(attributePaths = {"posting", "posting.company", "applicant", "reviewedBy"})
    @Query("select a from JobApplication a inner join a.posting p inner join p.company c where c.id = :companyId order by a.createdAt desc")
    List<JobApplication> findAllByCompanyIdOrderByCreatedAtDesc(@Param("companyId") Long companyId);

    @EntityGraph(attributePaths = {"posting", "posting.company", "applicant", "reviewedBy"})
    @Query("select a from JobApplication a where a.posting.id = :postingId order by a.createdAt desc")
    List<JobApplication> findByPostingId(@Param("postingId") Long postingId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select a from JobApplication a where a.id = :id")
    Optional<JobApplication> findByIdForUpdate(@Param("id") Long id);

    long countByPostingId(Long postingId);

    long countByStatus(ApplicationStatus status);

    long countByApplicantId(Long applicantId);

    long countByApplicantIdAndStatus(Long applicantId, ApplicationStatus status);

    long countByApplicantIdAndStatusIn(Long applicantId, Collection<ApplicationStatus> statuses);

    @Query("""
            select count(a) from JobApplication a
            inner join a.posting p inner join p.company c
            where c.id = :companyId and a.status = :status
            """)
    long countByCompanyIdAndStatus(@Param("companyId") Long companyId, @Param("status") ApplicationStatus status);

    @Query("""
            select count(a) from JobApplication a
            inner join a.posting p inner join p.company c
            where c.id = :companyId
            """)
    long countByCompanyId(@Param("companyId") Long companyId);
}
