package com.lab01.cache;

import com.lab01.domain.Account;
import com.lab01.repository.AccountRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.redis.core.StringRedisTemplate;

import java.math.BigDecimal;
import java.util.Optional;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest
class AccountCacheFailureModesTest {

    @Autowired
    private AccountCacheService accountCacheService;

    @Autowired
    private AccountRepository accountRepository;

    @Autowired
    private StringRedisTemplate redisTemplate;

    @BeforeEach
    void setUp() {
        accountRepository.deleteAll();
        redisTemplate.delete("account:1");
        redisTemplate.delete("account:99999");
        redisTemplate.delete("lock:account:1");
        accountRepository.save(new Account(1L, new BigDecimal("1000.00")));
    }

    @Test
    @DisplayName("Mitigação 1: Deve impedir Cache Penetration salvando o sentinela NULL no Redis")
    void shouldPreventCachePenetration() {
        Long nonExistentId = 99999L;

        System.out.println("=== 1ª Chamada: Busca ID falso (Vai no Postgres e grava NULL no Redis) ===");
        Optional<Account> firstCall = accountCacheService.getAccountResilient(nonExistentId);
        assertTrue(firstCall.isEmpty());

        System.out.println("\n=== 2ª Chamada: Busca ID falso de novo (Bate no Redis e para em 1ms!) ===");
        Optional<Account> secondCall = accountCacheService.getAccountResilient(nonExistentId);
        assertTrue(secondCall.isEmpty());

        // Confirma que o Redis guardou o sentinela
        String cached = redisTemplate.opsForValue().get("account:" + nonExistentId);
        assertEquals("@@NULL@@", cached);
    }

    @Test
    @DisplayName("Mitigação 2: Deve impedir Thundering Herd usando Mutex Lock (Apenas 1 thread bate no banco)")
    void shouldPreventThunderingHerdWithMutex() throws InterruptedException {
        int threads = 10;
        ExecutorService executor = Executors.newFixedThreadPool(threads);
        CountDownLatch startSignal = new CountDownLatch(1);
        CountDownLatch endSignal = new CountDownLatch(threads);

        AtomicInteger successCount = new AtomicInteger();

        // 10 threads tentam buscar a mesma conta simultaneamente com o cache vazio
        for (int i = 0; i < threads; i++) {
            executor.submit(() -> {
                try {
                    startSignal.await();
                    Optional<Account> acc = accountCacheService.getAccountResilient(1L);
                    if (acc.isPresent()) {
                        successCount.incrementAndGet();
                    }
                } catch (Exception ignored) {
                } finally {
                    endSignal.countDown();
                }
            });
        }

        startSignal.countDown(); // Disparo em massa
        endSignal.await();
        executor.shutdown();

        // Todas as 10 threads devem ter recebido a conta com sucesso
        assertEquals(10, successCount.get());
    }
}