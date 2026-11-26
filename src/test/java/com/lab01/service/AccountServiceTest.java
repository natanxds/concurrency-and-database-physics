package com.lab01.service;

import com.lab01.domain.Account;
import com.lab01.repository.AccountRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.math.BigDecimal;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import static org.junit.jupiter.api.Assertions.assertEquals;

@SpringBootTest
class AccountConcurrencyTest {

    @Autowired
    private AccountService accountService;

    @Autowired
    private AccountRepository accountRepository;

    @BeforeEach
    void setUp() {
        accountRepository.deleteAll();
        // Criamos uma conta inicial com Saldo = R$ 1.000,00
        accountRepository.save(new Account(1L, new BigDecimal("1000.00")));
    }

    @Test
    @DisplayName("Simula 10 saques simultâneos de R$ 100 - Espera-se R$ 0,00 no final")
    void testConcurrentWithdrawals() throws InterruptedException {
        int numberOfThreads = 10;
        ExecutorService executor = Executors.newFixedThreadPool(numberOfThreads);
        CountDownLatch latch = new CountDownLatch(numberOfThreads);

        BigDecimal amount = new BigDecimal("100.00");

        for (int i = 0; i < numberOfThreads; i++) {
            executor.submit(() -> {
                try {
                    accountService.withdraw(1L, amount);
                } catch (Exception ignored) {
                } finally {
                    latch.countDown();
                }
            });
        }

        latch.await();
        executor.shutdown();

        Account account = accountRepository.findById(1L).orElseThrow();

        System.out.println("--------------------------------------------------");
        System.out.println("SALDO ESPERADO: R$ 0.00");
        System.out.println("SALDO REAL NO BANCO: R$ " + account.getBalance());
        System.out.println("--------------------------------------------------");

        assertEquals(new BigDecimal("0.00"), account.getBalance().setScale(2));
    }

    @Test
    @DisplayName("Deve forçar um Deadlock real no PostgreSQL entre transferências cruzadas")
    void shouldTriggerDeadlock() throws InterruptedException {
        accountRepository.deleteAll();
        accountRepository.save(new Account(1L, new BigDecimal("1000.00")));
        accountRepository.save(new Account(2L, new BigDecimal("1000.00")));

        CountDownLatch startSignal = new CountDownLatch(1);
        CountDownLatch doneSignal = new CountDownLatch(2);

        // Thread 1: Transfere de 1 para 2
        Thread thread1 = new Thread(() -> {
            try {
                startSignal.await(); // Aguarda o tiro de largada
                accountService.transfer(1L, 2L, new BigDecimal("100.00"));
            } catch (Exception e) {
                System.err.println(">>> THREAD 1 FALHOU COM ERRO: " + e.getMessage());
                e.printStackTrace();
            } finally {
                doneSignal.countDown();
            }
        });

        // Thread 2: Transfere de 2 para 1
        Thread thread2 = new Thread(() -> {
            try {
                startSignal.await(); // Aguarda o tiro de largada
                accountService.transfer(2L, 1L, new BigDecimal("200.00"));
            } catch (Exception e) {
                System.err.println(">>> THREAD 2 FALHOU COM ERRO: " + e.getMessage());
                e.printStackTrace();
            } finally {
                doneSignal.countDown();
            }
        });

        thread1.start();
        thread2.start();

        startSignal.countDown(); // Dispara as duas juntas no mesmo instante
        doneSignal.await();      // Aguarda o término
    }

    @Test
    @DisplayName("Deve disparar ObjectOptimisticLockingFailureException quando duas threads colidem")
    void shouldTriggerOptimisticLockingException() throws InterruptedException {
        accountRepository.deleteAll();
        accountRepository.save(new Account(1L, new BigDecimal("1000.00")));

        CountDownLatch startSignal = new CountDownLatch(1);
        CountDownLatch doneSignal = new CountDownLatch(2);

        // Thread 1
        Thread thread1 = new Thread(() -> {
            try {
                startSignal.await();
                accountService.withdrawOptimistic(1L, new BigDecimal("100.00"));
                System.out.println(">>> THREAD 1: Sucesso!");
            } catch (Exception e) {
                System.err.println(">>> THREAD 1 FALHOU: " + e.getClass().getSimpleName() + " - " + e.getMessage());
            } finally {
                doneSignal.countDown();
            }
        });

        // Thread 2
        Thread thread2 = new Thread(() -> {
            try {
                startSignal.await();
                accountService.withdrawOptimistic(1L, new BigDecimal("100.00"));
                System.out.println(">>> THREAD 2: Sucesso!");
            } catch (Exception e) {
                System.err.println(">>> THREAD 2 FALHOU: " + e.getClass().getSimpleName() + " - " + e.getMessage());
            } finally {
                doneSignal.countDown();
            }
        });

        thread1.start();
        thread2.start();

        startSignal.countDown(); // Dispara as duas juntas
        doneSignal.await();
    }
}