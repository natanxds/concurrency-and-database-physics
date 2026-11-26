package com.lab01.service;

import com.lab01.domain.Account;
import com.lab01.repository.AccountRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;

@Service
@RequiredArgsConstructor
public class AccountService {

    private final AccountRepository accountRepository;

    @Transactional
    public void withdraw(Long accountId, BigDecimal amount) {
        // AGORA USAMOS A BUSCA COM LOCK PESSIMISTA (SELECT FOR UPDATE)
        Account account = accountRepository.findByIdWithLock(accountId)
                .orElseThrow(() -> new IllegalArgumentException("Conta não encontrada"));

        try {
            Thread.sleep(10);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }

        if (account.getBalance().compareTo(amount) >= 0) {
            account.setBalance(account.getBalance().subtract(amount));
            accountRepository.save(account);
        } else {
            throw new IllegalStateException("Saldo insuficiente");
        }
    }

    @Transactional
    public void transfer(Long fromAccountId, Long toAccountId, BigDecimal amount) {
        if (fromAccountId.equals(toAccountId)) {
            throw new IllegalArgumentException("Conta de origem e destino não podem ser iguais");
        }

        // 1. DETERMINA A ORDEM MATEMÁTICA DOS LOCKS (Sempre o menor ID primeiro)
        Long firstLockId = fromAccountId < toAccountId ? fromAccountId : toAccountId;
        Long secondLockId = fromAccountId < toAccountId ? toAccountId : fromAccountId;

        // 2. ADQUIRE OS LOCKS RIGOROSAMENTE NA MESMA ORDEM
        Account firstAccount = accountRepository.findByIdWithLock(firstLockId)
                .orElseThrow(() -> new IllegalArgumentException("Conta não encontrada: " + firstLockId));

        // Mantemos o sleep de propósito para provar que, mesmo com lentidão, não há deadlock!
        try {
            Thread.sleep(50);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }

        Account secondAccount = accountRepository.findByIdWithLock(secondLockId)
                .orElseThrow(() -> new IllegalArgumentException("Conta não encontrada: " + secondLockId));

        // 3. IDENTIFICA QUEM É ORIGEM E QUEM É DESTINO PARA APLICAR A REGRA DE NEGÓCIO
        Account fromAccount = fromAccountId.equals(firstAccount.getId()) ? firstAccount : secondAccount;
        Account toAccount = toAccountId.equals(firstAccount.getId()) ? firstAccount : secondAccount;

        // 4. EXECUTA A OPERAÇÃO
        if (fromAccount.getBalance().compareTo(amount) >= 0) {
            fromAccount.setBalance(fromAccount.getBalance().subtract(amount));
            toAccount.setBalance(toAccount.getBalance().add(amount));

            accountRepository.save(fromAccount);
            accountRepository.save(toAccount);
        } else {
            throw new IllegalStateException("Saldo insuficiente");
        }
    }

    @Transactional
    public void withdrawOptimistic(Long accountId, BigDecimal amount) {
        // Busca comum sem lock pessimista
        Account account = accountRepository.findById(accountId)
                .orElseThrow(() -> new IllegalArgumentException("Conta não encontrada"));

        // Simula processamento em memória
        try {
            Thread.sleep(50);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }

        if (account.getBalance().compareTo(amount) >= 0) {
            account.setBalance(account.getBalance().subtract(amount));
            accountRepository.save(account);
        } else {
            throw new IllegalStateException("Saldo insuficiente");
        }
    }
}