package com.lab01.cache;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.lab01.domain.Account;
import com.lab01.repository.AccountRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Duration;

@Slf4j
@Service
@RequiredArgsConstructor
public class AccountCacheService {

    private final AccountRepository accountRepository;
    private final StringRedisTemplate redisTemplate;
    private final ObjectMapper objectMapper;

    private static final String CACHE_PREFIX = "account:";
    private static final Duration TTL = Duration.ofMinutes(5); // TTL de segurança

    // -------------------------------------------------------------
    // LEITURA COM CACHE-ASIDE (Get -> Miss -> DB -> Populate)
    // -------------------------------------------------------------
    public Account getAccountWithCacheAside(Long accountId) {
        String key = CACHE_PREFIX + accountId;

        // 1. Tenta buscar no Redis (Cache Hit?)
        String cachedJson = redisTemplate.opsForValue().get(key);
        if (cachedJson != null) {
            log.info(">>> [CACHE HIT] Retornando conta {} direto da memória RAM do Redis!", accountId);
            try {
                return objectMapper.readValue(cachedJson, Account.class);
            } catch (JsonProcessingException e) {
                log.error("Erro ao desserializar cache, fazendo fallback para banco...", e);
            }
        }

        // 2. Cache Miss: Busca no PostgreSQL
        log.warn(">>> [CACHE MISS] Buscando conta {} no disco do PostgreSQL...", accountId);
        Account account = accountRepository.findById(accountId)
                .orElseThrow(() -> new IllegalArgumentException("Conta não encontrada"));

        // 3. Popula o Redis com TTL de segurança (SETEX)
        try {
            String json = objectMapper.writeValueAsString(account);
            redisTemplate.opsForValue().set(key, json, TTL);
            log.info(">>> [CACHE POPULATE] Chave {} salva no Redis com TTL de 5 minutos.", key);
        } catch (JsonProcessingException e) {
            log.error("Erro ao serializar conta para o Redis", e);
        }

        return account;
    }

    // -------------------------------------------------------------
    // ESCRITA COM EVICTION (Grava no banco e DELETA o cache)
    // -------------------------------------------------------------
    @Transactional
    public void updateBalanceWithEviction(Long accountId, BigDecimal newBalance) {
        log.info("Atualizando saldo no PostgreSQL...");
        Account account = accountRepository.findById(accountId)
                .orElseThrow(() -> new IllegalArgumentException("Conta não encontrada"));

        account.setBalance(newBalance);
        accountRepository.save(account);

        // REGRA DE OURO: EVICT (Deleta a chave para evitar Race Condition)
        String key = CACHE_PREFIX + accountId;
        Boolean deleted = redisTemplate.delete(key);
        log.info(">>> [CACHE EVICT] Chave {} deletada do Redis com sucesso: {}", key, deleted);
    }
}