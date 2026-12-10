package com.lab01.service;

import com.lab01.domain.Account;
import com.lab01.repository.AccountRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.assertEquals;

@SpringBootTest
class TransactionalTrapsTest {

    @Autowired
    private AccountService accountService;

    @Autowired
    private AccountRepository accountRepository;

    @BeforeEach
    void setUp() {
        accountRepository.deleteAll();
        // Saldo inicial de R$ 1.000,00
        accountRepository.save(new Account(1L, new BigDecimal("1000.00")));
    }

    @Test
    @DisplayName("Prova 1: Auto-invocação (this) ignora o @Transactional e NÃO faz rollback")
    void shouldFailRollbackOnSelfInvocation() {
        try {
            accountService.executeExternalCall(1L, new BigDecimal("500.00"));
        } catch (Exception e) {
            System.err.println("Exceção capturada: " + e.getMessage());
        }

        Account account = accountRepository.findById(1L).orElseThrow();

        System.out.println("--------------------------------------------------");
        System.out.println("SALDO ESPERADO (SE TIVESSE FEITO ROLLBACK): R$ 1000.00");
        System.out.println("SALDO REAL NO BANCO: R$ " + account.getBalance());
        System.out.println("--------------------------------------------------");

        // O saldo deveria ser 1000.00, mas o Spring ignorou o @Transactional e comitou 1500.00!
        assertEquals(new BigDecimal("1500.00"), account.getBalance().setScale(2));
    }

    @Test
    @DisplayName("Prova 2: Checked Exception NÃO sofre rollback por padrão no Spring")
    void shouldCommitEvenWhenCheckedExceptionIsThrown() {
        try {
            accountService.depositWithCheckedException(1L, new BigDecimal("200.00"));
        } catch (Exception e) {
            System.err.println("Exceção capturada: " + e.getMessage());
        }

        Account account = accountRepository.findById(1L).orElseThrow();

        System.out.println("--------------------------------------------------");
        System.out.println("SALDO APÓS CHECKED EXCEPTION: R$ " + account.getBalance());
        System.out.println("--------------------------------------------------");

        // O Spring comitou os 200.00 mesmo com IOException! Saldo virou 1200.00
        assertEquals(new BigDecimal("1200.00"), account.getBalance().setScale(2));
    }


    @Test
    @DisplayName("Correção 1: TransactionTemplate garante Rollback mesmo sem Proxy (Saldo = 1000.00)")
    void shouldRollbackSuccessfullyWithTransactionTemplate() {
        try {
            accountService.executeWithProgrammaticTransaction(1L, new BigDecimal("500.00"));
        } catch (Exception e) {
            System.err.println("Exceção capturada: " + e.getMessage());
        }

        Account account = accountRepository.findById(1L).orElseThrow();

        System.out.println("--------------------------------------------------");
        System.out.println("SALDO APÓS TRANSACTION TEMPLATE (DEVE SER 1000): R$ " + account.getBalance());
        System.out.println("--------------------------------------------------");

        // Agora o rollback DEVE ter funcionado! O saldo tem que continuar 1000.00
        assertEquals(new BigDecimal("1000.00"), account.getBalance().setScale(2));
    }

    @Test
    @DisplayName("Correção 2: rollbackFor = Exception.class garante Rollback em Checked Exceptions (Saldo = 1000.00)")
    void shouldRollbackOnCheckedExceptionWhenConfigured() {
        try {
            accountService.depositWithCheckedExceptionFixed(1L, new BigDecimal("200.00"));
        } catch (Exception e) {
            System.err.println("Exceção capturada: " + e.getMessage());
        }

        Account account = accountRepository.findById(1L).orElseThrow();

        System.out.println("--------------------------------------------------");
        System.out.println("SALDO APÓS CHECKED EXCEPTION CORRIGIDA (DEVE SER 1000): R$ " + account.getBalance());
        System.out.println("--------------------------------------------------");

        // O rollback DEVE ter funcionado! Saldo continua 1000.00
        assertEquals(new BigDecimal("1000.00"), account.getBalance().setScale(2));
    }
}