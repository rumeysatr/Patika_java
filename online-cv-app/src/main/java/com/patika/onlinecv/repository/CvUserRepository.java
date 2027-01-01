package com.patika.onlinecv.repository;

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

import com.patika.onlinecv.domain.CvUser;

import jakarta.persistence.LockModeType;

public interface CvUserRepository extends JpaRepository<CvUser, Long>, JpaSpecificationExecutor<CvUser> {

    Optional<CvUser> findByUsernameIgnoreCase(String username);

    Optional<CvUser> findByEmailIgnoreCase(String email);

    boolean existsByUsernameIgnoreCase(String username);

    boolean existsByEmailIgnoreCase(String email);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select u from CvUser u where u.id = :id")
    Optional<CvUser> findByIdForUpdate(@Param("id") Long id);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select u from CvUser u where lower(u.username) = lower(:username)")
    Optional<CvUser> findByUsernameForUpdate(@Param("username") String username);

    /**
     * HR candidate list query with explicit INNER JOIN between CV users and their HR admin.
     */
    @Query(value = "select u from CvUser u inner join u.admin a where a.id = :adminId",
            countQuery = "select count(u) from CvUser u inner join u.admin a where a.id = :adminId")
    Page<CvUser> findAllByAdminId(@Param("adminId") Long adminId, Pageable pageable);

    @Query("select u from CvUser u inner join u.admin a where a.id = :adminId order by u.id asc")
    List<CvUser> findAllByAdminIdOrderById(@Param("adminId") Long adminId);

    @Query("select count(u) from CvUser u inner join u.admin a where a.id = :adminId")
    long countByAdminId(@Param("adminId") Long adminId);

    @Override
    @EntityGraph(attributePaths = "admin")
    Page<CvUser> findAll(Specification<CvUser> specification, Pageable pageable);
}
