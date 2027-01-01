package com.patika.atm.repository;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.patika.atm.domain.Customer;
import com.patika.atm.domain.enums.AccountStatus;

import jakarta.persistence.LockModeType;

public interface CustomerRepository extends JpaRepository<Customer, Long> {

    Optional<Customer> findByUsernameIgnoreCase(String username);

    Optional<Customer> findByEmailIgnoreCase(String email);

    boolean existsByUsernameIgnoreCase(String username);

    boolean existsByEmailIgnoreCase(String email);

    @Query("select c.username from Customer c where c.id = :id")
    Optional<String> findUsernameById(@Param("id") Long id);

    @Query("select c.id from Customer c where lower(c.username) = lower(:username)")
    Optional<Long> findIdByUsername(@Param("username") String username);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select c from Customer c where c.id = :id")
    Optional<Customer> findByIdForUpdate(@Param("id") Long id);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select c from Customer c where lower(c.username) = lower(:username)")
    Optional<Customer> findByUsernameForUpdate(@Param("username") String username);

    /**
     * Admin dashboard / customer list query. Explicit INNER JOIN between customers and their admin.
     */
    @Query(value = "select c from Customer c inner join c.admin a where a.id = :adminId",
            countQuery = "select count(c) from Customer c inner join c.admin a where a.id = :adminId")
    Page<Customer> findAllByAdminId(@Param("adminId") Long adminId, Pageable pageable);

    @Query(value = """
            select c from Customer c inner join c.admin a
            where a.id = :adminId
              and (lower(c.fullName) like lower(concat('%', :query, '%'))
                or lower(c.username) like lower(concat('%', :query, '%'))
                or lower(c.email) like lower(concat('%', :query, '%')))
            """,
            countQuery = """
            select count(c) from Customer c inner join c.admin a
            where a.id = :adminId
              and (lower(c.fullName) like lower(concat('%', :query, '%'))
                or lower(c.username) like lower(concat('%', :query, '%'))
                or lower(c.email) like lower(concat('%', :query, '%')))
            """)
    Page<Customer> searchByAdminId(@Param("adminId") Long adminId,
                                   @Param("query") String query,
                                   Pageable pageable);

    @Query("select c from Customer c inner join c.admin a where a.id = :adminId order by c.balance desc")
    List<Customer> findTopByBalance(@Param("adminId") Long adminId, Pageable pageable);

    @Query("select c from Customer c inner join c.admin a where a.id = :adminId order by c.id asc")
    List<Customer> findAllByAdminIdOrderById(@Param("adminId") Long adminId);

    @Query("select count(c) from Customer c inner join c.admin a where a.id = :adminId")
    long countByAdminId(@Param("adminId") Long adminId);

    @Query("select coalesce(sum(c.balance), 0) from Customer c inner join c.admin a where a.id = :adminId")
    BigDecimal sumBalanceByAdminId(@Param("adminId") Long adminId);

    List<Customer> findAllByStatus(AccountStatus status);
}
