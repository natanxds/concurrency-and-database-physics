package com.lab01.hexagonal;


import com.lab01.hexagonal.adapter.in.command.DepositCommandHandler;
import com.lab01.hexagonal.adapter.in.command.DepositMoneyCommand;
import com.lab01.hexagonal.adapter.out.persistence.AccountJpaEntity;
import com.lab01.hexagonal.adapter.out.persistence.SpringDataAccountRepository;
import com.lab01.hexagonal.adapter.out.query.AccountQueryRepository;
import com.lab01.hexagonal.adapter.out.query.AccountSummaryView;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest
class CqrsArchitectureTest {

    @Autowired
    private DepositCommandHandler commandHandler;

    @Autowired
    private AccountQueryRepository queryRepository;

    @Autowired
    private SpringDataAccountRepository baseRepository;

    @Test
    @DisplayName("Deve executar mutação via Command e consultar via Projeção de Leitura (CQRS)")
    void shouldExecuteCommandAndQuerySeparately() {
        baseRepository.deleteAll();
        baseRepository.save(new AccountJpaEntity(1L, new BigDecimal("100.00")));

        // 1. VIA WRITE (Command): Deposita R$ 250,00
        commandHandler.handle(new DepositMoneyCommand(1L, new BigDecimal("250.00")));

        // 2. VIA READ (Query): Consulta a visão otimizada diretamente
        AccountSummaryView summary = queryRepository.getSummaryById(1L).orElseThrow();

        System.out.println("--------------------------------------------------");
        System.out.println("PROJEÇÃO CQRS LIDA DO BANCO: " + summary);
        System.out.println("--------------------------------------------------");

        assertEquals(1L, summary.accountId());
        assertEquals(new BigDecimal("350.00"), summary.balance().setScale(2));
        assertEquals("REGULAR", summary.status());
    }
}