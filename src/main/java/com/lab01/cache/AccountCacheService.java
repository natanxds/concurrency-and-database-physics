package com.lab01.cache;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.lab01.domain.Account;
import com.lab01.repository.AccountRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.util.Optional;
import java.util.concurrent.ThreadLocalRandom;

@Slf4j
@Service
@RequiredArgsConstructor
public class AccountCacheService {

    private final AccountRepository accountRepository;
    private final StringRedisTemplate redisTemplate;
    private final ObjectMapper objectMapper;

    private static final String CACHE_PREFIX = "account:";
    private static final String LOCK_PREFIX = "lock:account:";
    private static final String NULL_SENTINEL = "@@NULL@@"; // Valor sentinela contra Cache Penetration

    private static final long BASE_TTL_SECONDS = 300; // 5 minutos
    private static final long NULL_TTL_SECONDS = 30;  // 30 segundos para chaves inexistentes

    // ---------------------------------------------------------------------
    // Leitura Blindada: Protegida contra Penetration, Avalanche e Stampede
    // ---------------------------------------------------------------------
    public Optional<Account> getAccountResilient(Long accountId) {
        String key = CACHE_PREFIX + accountId;

        // 1. Tenta buscar no Redis
        String cachedValue = redisTemplate.opsForValue().get(key);

        if (cachedValue != null) {
            // MITIGAÇÃO 1: CACHE PENETRATION (Detecta o nulo sentinela em 1ms)
            if (NULL_SENTINEL.equals(cachedValue)) {
                log.info(">>> [CACHE HIT - PENETRATION SHIELD] Conta {} confirmada como inexistente no cache!", accountId);
                return Optional.empty();
            }
            log.info(">>> [CACHE HIT] Retornando conta {} direto da memória do Redis!", accountId);
            return deserialize(cachedValue);
        }

        // MITIGAÇÃO 2: CACHE STAMPEDE / THUNDERING HERD (Mutex Lock com SETNX)
        String lockKey = LOCK_PREFIX + accountId;
        // Tenta adquirir o lock por 5 segundos usando SETNX (setIfAbsent)
        Boolean lockAcquired = redisTemplate.opsForValue().setIfAbsent(lockKey, "LOCKED", Duration.ofSeconds(5));

        if (Boolean.TRUE.equals(lockAcquired)) {
            try {
                // Apenas a thread vencedora vai ao PostgreSQL
                log.warn(">>> [MUTEX ACQUIRED] Thread vencedora buscando conta {} no PostgreSQL...", accountId);
                Optional<Account> accountOpt = accountRepository.findById(accountId);

                if (accountOpt.isPresent()) {
                    // MITIGAÇÃO 3: CACHE AVALANCHE (TTL com Jitter aleatório)
                    Duration staggeredTtl = calculateTtlWithJitter();
                    String json = objectMapper.writeValueAsString(accountOpt.get());
                    redisTemplate.opsForValue().set(key, json, staggeredTtl);
                    log.info(">>> [CACHE POPULATE] Conta {} salva no Redis com TTL de {} segundos.", accountId, staggeredTtl.getSeconds());
                } else {
                    // MITIGAÇÃO 1: Grava o sentinela com TTL curto contra ataques de IDs falsos
                    redisTemplate.opsForValue().set(key, NULL_SENTINEL, Duration.ofSeconds(NULL_TTL_SECONDS));
                    log.warn(">>> [PENETRATION DEFENSE] Gravando sentinela NULL no Redis para ID inexistente {}", accountId);
                }

                return accountOpt;
            } catch (Exception e) {
                log.error("Erro ao buscar no banco ou serializar", e);
                return Optional.empty();
            } finally {
                // Libera o lock distribuído
                redisTemplate.delete(lockKey);
            }
        } else {
            // As outras threads que perderam o lock esperam 50ms e tentam ler do cache novamente
            log.info(">>> [MUTEX WAITING] Outra thread já está repovoando o cache da conta {}. Aguardando...", accountId);
            try {
                Thread.sleep(50);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
            // Retenta a leitura (agora o cache já deve estar povoado pela thread vencedora)
            return getAccountResilient(accountId);
        }
    }

    // Calcula TTL Base + Jitter aleatório entre 0 e 60 segundos contra Avalanche
    private Duration calculateTtlWithJitter() {
        long jitter = ThreadLocalRandom.current().nextLong(0, 60);
        return Duration.ofSeconds(BASE_TTL_SECONDS + jitter);
    }

    private Optional<Account> deserialize(String json) {
        try {
            return Optional.of(objectMapper.readValue(json, Account.class));
        } catch (JsonProcessingException e) {
            log.error("Erro de desserialização", e);
            return Optional.empty();
        }
    }
}