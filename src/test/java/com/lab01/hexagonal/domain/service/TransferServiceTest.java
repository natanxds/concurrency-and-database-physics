package com.lab01.hexagonal.domain.service;


import com.lab01.hexagonal.domain.model.BankAccount;
import com.lab01.hexagonal.domain.port.out.LoadAccountPort;
import com.lab01.hexagonal.domain.port.out.SaveAccountPort;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class TransferServiceTest {

    @Test
    @DisplayName("Deve transferir dinheiro entre contas em 2ms sem depender de Spring ou banco de dados")
    void shouldTransferMoneySuccessfullyWithoutSpringContext() {
        // Mocking manual via Ports (Fakes em memória)
        Map<Long, BankAccount> inMemoryDb = new HashMap<>();
        inMemoryDb.put(1L, new BankAccount(1L, new BigDecimal("1000.00")));
        inMemoryDb.put(2L, new BankAccount(2L, new BigDecimal("500.00")));

        LoadAccountPort loadFake = id -> Optional.ofNullable(inMemoryDb.get(id));
        SaveAccountPort saveFake = account -> inMemoryDb.put(account.getId(), account);

        TransferService transferService = new TransferService(loadFake, saveFake);

        // Execução do Use Case
        transferService.transfer(1L, 2L, new BigDecimal("200.00"));

        assertEquals(new BigDecimal("800.00"), inMemoryDb.get(1L).getBalance());
        assertEquals(new BigDecimal("700.00"), inMemoryDb.get(2L).getBalance());
    }

    @Test
    @DisplayName("Deve lançar erro de saldo insuficiente sem tocar em nenhuma camada externa")
    void shouldFailWhenInsufficientBalance() {
        Map<Long, BankAccount> inMemoryDb = new HashMap<>();
        inMemoryDb.put(1L, new BankAccount(1L, new BigDecimal("50.00")));
        inMemoryDb.put(2L, new BankAccount(2L, new BigDecimal("500.00")));

        TransferService transferService = new TransferService(
                id -> Optional.ofNullable(inMemoryDb.get(id)),
                account -> inMemoryDb.put(account.getId(), account)
        );

        assertThrows(IllegalStateException.class, () ->
                transferService.transfer(1L, 2L, new BigDecimal("100.00"))
        );
    }
}