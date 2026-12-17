package com.lab01.hexagonal.adapter.out.query;

import com.lab01.hexagonal.adapter.out.persistence.AccountJpaEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

public interface AccountQueryRepository extends JpaRepository<AccountJpaEntity, Long> {

    // Projeção Direta: O Hibernate monta o DTO direto do banco, sem carregar entidades no Heap!
    @Transactional(readOnly = true)
    @Query("""
        SELECT new com.lab01.hexagonal.adapter.out.query.AccountSummaryView(
            a.id, 
            a.balance, 
            CASE WHEN a.balance > 0 THEN 'REGULAR' ELSE 'SEM_SALDO' END
        )
        FROM AccountJpaEntity a
        WHERE a.id = :id
    """)
    Optional<AccountSummaryView> getSummaryById(@Param("id") Long id);
}