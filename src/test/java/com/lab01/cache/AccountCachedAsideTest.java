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

import static org.junit.jupiter.api.Assertions.assertEquals;

@SpringBootTest
class AccountCacheAsideTest {

    @Autowired
    private AccountCacheService accountCacheService;

    @Autowired
    private AccountRepository accountRepository;

    @Autowired
    private StringRedisTemplate redisTemplate;

    @BeforeEach
    void setUp() {
        // Limpa banco e cache antes do teste
        accountRepository.deleteAll();
        redisTemplate.delete("account:1");
        accountRepository.save(new Account(1L, new BigDecimal("1000.00")));
    }

    @Test
    @DisplayName("Deve validar o ciclo completo do Cache-Aside: Miss -> Hit -> Evict -> Miss")
    void shouldExecuteCacheAsideLifecycle() {
        System.out.println("=== ETAPA 1: PRIMEIRA LEITURA (Deve ser CACHE MISS) ===");
        Account acc1 = accountCacheService.getAccountWithCacheAside(1L);
        assertEquals(new BigDecimal("1000.00"), acc1.getBalance());

        System.out.println("\n=== ETAPA 2: SEGUNDA LEITURA (Deve ser CACHE HIT) ===");
        Account acc2 = accountCacheService.getAccountWithCacheAside(1L);
        assertEquals(new BigDecimal("1000.00"), acc2.getBalance());

        System.out.println("\n=== ETAPA 3: ATUALIZAÇÃO DE SALDO (Deve executar EVICT no Redis) ===");
        accountCacheService.updateBalanceWithEviction(1L, new BigDecimal("1500.00"));

        System.out.println("\n=== ETAPA 4: TERCEIRA LEITURA (Deve ser CACHE MISS com novo valor) ===");
        Account acc3 = accountCacheService.getAccountWithCacheAside(1L);
        assertEquals(new BigDecimal("1500.00"), acc3.getBalance());
    }
}