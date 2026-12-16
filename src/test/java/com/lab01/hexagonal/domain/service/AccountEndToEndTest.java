package com.lab01.hexagonal.domain.service;


import com.lab01.hexagonal.domain.port.in.TransferMoneyUseCase;
import com.lab01.hexagonal.domain.port.out.persistence.AccountJpaEntity;
import com.lab01.hexagonal.domain.port.out.persistence.SpringDataAccountRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.assertEquals;

@SpringBootTest
class AccountEndToEndTest {

    @Autowired
    private TransferMoneyUseCase transferMoneyUseCase;

    @Autowired
    private SpringDataAccountRepository repository;

    @Test
    @DisplayName("Deve executar a transferência de ponta a ponta persistindo no banco via Hexagonal")
    void shouldExecuteTransferThroughHexagon() {
        repository.deleteAll();
        repository.save(new AccountJpaEntity(1L, new BigDecimal("1000.00")));
        repository.save(new AccountJpaEntity(2L, new BigDecimal("500.00")));

        // Dispara através do Inbound Port
        transferMoneyUseCase.transfer(1L, 2L, new BigDecimal("300.00"));

        AccountJpaEntity source = repository.findById(1L).orElseThrow();
        AccountJpaEntity target = repository.findById(2L).orElseThrow();

        System.out.println("--------------------------------------------------");
        System.out.println("CONTA 1 (ORIGEM) NO BANCO: R$ " + source.getBalance());
        System.out.println("CONTA 2 (DESTINO) NO BANCO: R$ " + target.getBalance());
        System.out.println("--------------------------------------------------");

        assertEquals(new BigDecimal("700.00"), source.getBalance().setScale(2));
        assertEquals(new BigDecimal("800.00"), target.getBalance().setScale(2));
    }
}