package com.patika.atm.repository;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.patika.atm.domain.AccountTransaction;
import com.patika.atm.domain.enums.TransactionStatus;
import com.patika.atm.domain.enums.TransactionType;

public interface AccountTransactionRepository extends JpaRepository<AccountTransaction, Long> {

    @EntityGraph(attributePaths = {"sourceCustomer", "targetCustomer"})
    @Query(value = """
            select t from AccountTransaction t
            where t.sourceCustomer.id = :customerId or t.targetCustomer.id = :customerId
            """,
            countQuery = """
            select count(t) from AccountTransaction t
            where t.sourceCustomer.id = :customerId or t.targetCustomer.id = :customerId
            """)
    Page<AccountTransaction> findForCustomer(@Param("customerId") Long customerId, Pageable pageable);

    @EntityGraph(attributePaths = {"sourceCustomer", "targetCustomer"})
    @Query(value = """
            select t from AccountTransaction t
            where (t.sourceCustomer.id = :customerId or t.targetCustomer.id = :customerId)
              and t.type = :type
            """,
            countQuery = """
            select count(t) from AccountTransaction t
            where (t.sourceCustomer.id = :customerId or t.targetCustomer.id = :customerId)
              and t.type = :type
            """)
    Page<AccountTransaction> findForCustomerAndType(@Param("customerId") Long customerId,
                                                     @Param("type") TransactionType type,
                                                     Pageable pageable);

    @EntityGraph(attributePaths = {"sourceCustomer", "targetCustomer"})
    @Query("""
            select t from AccountTransaction t
            where t.sourceCustomer.id = :customerId or t.targetCustomer.id = :customerId
            order by t.createdAt desc
            """)
    List<AccountTransaction> findRecentForCustomer(@Param("customerId") Long customerId, Pageable pageable);

    @EntityGraph(attributePaths = {"sourceCustomer", "targetCustomer"})
    List<AccountTransaction> findTop8ByOrderByCreatedAtDesc();

    @EntityGraph(attributePaths = {"sourceCustomer", "targetCustomer"})
    @Query(value = "select t from AccountTransaction t order by t.createdAt desc",
            countQuery = "select count(t) from AccountTransaction t")
    Page<AccountTransaction> findAllNewest(Pageable pageable);

    @EntityGraph(attributePaths = {"sourceCustomer", "targetCustomer"})
    List<AccountTransaction> findAllByOrderByCreatedAtDesc();

    @EntityGraph(attributePaths = {"sourceCustomer", "targetCustomer"})
    @Query("select t from AccountTransaction t where t.createdAt >= :from and t.createdAt < :to order by t.createdAt desc")
    List<AccountTransaction> findAllInRange(@Param("from") LocalDateTime from, @Param("to") LocalDateTime to);

    @Query("""
            select coalesce(sum(t.amount), 0) from AccountTransaction t
            where t.status = :status and t.type = :type and t.sourceCustomer.id = :customerId
            """)
    BigDecimal sumSent(@Param("customerId") Long customerId,
                       @Param("type") TransactionType type,
                       @Param("status") TransactionStatus status);

    @Query("""
            select coalesce(sum(t.amount), 0) from AccountTransaction t
            where t.status = :status and t.type = :type and t.targetCustomer.id = :customerId
            """)
    BigDecimal sumReceived(@Param("customerId") Long customerId,
                           @Param("type") TransactionType type,
                           @Param("status") TransactionStatus status);

    @Query("""
            select count(t) from AccountTransaction t
            where t.status = :status
              and (t.sourceCustomer.id = :customerId or t.targetCustomer.id = :customerId)
            """)
    long countForCustomer(@Param("customerId") Long customerId, @Param("status") TransactionStatus status);

    @Query("""
            select count(t) from AccountTransaction t
            where t.status = :status and t.createdAt >= :from and t.createdAt < :to
            """)
    long countInRange(@Param("from") LocalDateTime from,
                      @Param("to") LocalDateTime to,
                      @Param("status") TransactionStatus status);
}
