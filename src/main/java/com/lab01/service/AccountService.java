package com.lab01.service;

import com.lab01.domain.Account;
import com.lab01.repository.AccountRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.retry.annotation.Backoff;
import org.springframework.retry.annotation.Retryable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;

import java.io.IOException;
import java.math.BigDecimal;

@Service
@Slf4j
@RequiredArgsConstructor
public class AccountService {

    private final AccountRepository accountRepository;
    private final TransactionTemplate transactionTemplate; // Injeção do gerenciador programático nativo do Spring

    // -------------------------------------------------------------
    // CONSERTO 1: Transação Programática via TransactionTemplate
    // Não sofre com proxy, this, nem auto-invocação!
    // -------------------------------------------------------------
    public void executeWithProgrammaticTransaction(Long accountId, BigDecimal amount) {
        log.info("Executando operação via TransactionTemplate...");

        transactionTemplate.execute(status -> {
            Account account = accountRepository.findById(accountId)
                    .orElseThrow(() -> new IllegalArgumentException("Conta não encontrada"));

            account.setBalance(account.getBalance().add(amount));
            accountRepository.save(account);

            // Forçamos a mesma falha grave
            throw new RuntimeException("FALHA CATASTRÓFICA PROGRAMÁTICA!");
        });
    }

    // -------------------------------------------------------------
    // CONSERTO 2: rollbackFor = Exception.class
    // Força o rollback para Checked Exceptions
    // -------------------------------------------------------------
    @Transactional(rollbackFor = Exception.class)
    public void depositWithCheckedExceptionFixed(Long accountId, BigDecimal amount) throws IOException {
        Account account = accountRepository.findById(accountId)
                .orElseThrow(() -> new IllegalArgumentException("Conta não encontrada"));

        account.setBalance(account.getBalance().add(amount));
        accountRepository.save(account);

        throw new IOException("Falha de I/O em arquivo/rede!");
    }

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

    public void executeExternalCall(Long accountId, BigDecimal amount) {
        log.info("Chamando método externo (SEM @Transactional)...");
        // Chamada interna via "this": BURLA O PROXY DO SPRING
        this.executeInternalTransaction(accountId, amount);
    }

    @Transactional
    public void executeInternalTransaction(Long accountId, BigDecimal amount) {
        log.info("Executando método interno com @Transactional...");
        Account account = accountRepository.findById(accountId)
                .orElseThrow(() -> new IllegalArgumentException("Conta não encontrada"));

        account.setBalance(account.getBalance().add(amount));
        accountRepository.save(account);

        // Simulamos uma falha de negócio grave após o save
        throw new RuntimeException("FALHA CATASTRÓFICA APÓS O SAVE!");
    }

    // -------------------------------------------------------------
    // ARMADILHA 2: Rollback Silencioso com Checked Exception
    // -------------------------------------------------------------
    @Transactional // Sem rollbackFor explicito!
    public void depositWithCheckedException(Long accountId, BigDecimal amount) throws IOException {
        Account account = accountRepository.findById(accountId)
                .orElseThrow(() -> new IllegalArgumentException("Conta não encontrada"));

        account.setBalance(account.getBalance().add(amount));
        accountRepository.save(account);

        // Lança uma Checked Exception (filha de Exception, não RuntimeException)
        throw new IOException("Falha de I/O em arquivo/rede!");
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

    // 1. retryFor: captura apenas colisão de versão otimista
    // 2. maxAttempts: tenta no máximo 3 vezes
    // 3. backoff com delay inicial de 50ms, multiplicador 2 (50ms, 100ms) e random=true (Jitter!)
    @Retryable(
            retryFor = ObjectOptimisticLockingFailureException.class,
            maxAttempts = 3,
            backoff = @Backoff(delay = 50, multiplier = 2.0, random = true)
    )
    @Transactional
    public void withdrawOptimistic(Long accountId, BigDecimal amount) {
        log.info("Tentando executar saque na conta {}...", accountId);

        Account account = accountRepository.findById(accountId)
                .orElseThrow(() -> new IllegalArgumentException("Conta não encontrada"));

        try {
            Thread.sleep(50); // Simula o processamento
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }

        if (account.getBalance().compareTo(amount) >= 0) {
            account.setBalance(account.getBalance().subtract(amount));
            accountRepository.save(account);
            log.info("Saque de R$ {} efetuado com sucesso na conta {}! Nova versão: {}",
                    amount, accountId, account.getVersion());
        } else {
            throw new IllegalStateException("Saldo insuficiente");
        }
    }

    // Método 1: Ponto de entrada SEM @Transactional
    public void executeWithoutTransaction(Long accountId, BigDecimal amount) {
        log.info("Entrando no método externo (sem transação)...");
        // Auto-invocação via "this": burla o Proxy dinâmico do Spring
        this.saveWithTransaction(accountId, amount);
    }

    // Método 2: TEM @Transactional, mas é chamado internamente
    @Transactional
    public void saveWithTransaction(Long accountId, BigDecimal amount) {
        log.info("Entrando no método interno com @Transactional...");
        Account account = accountRepository.findById(accountId)
                .orElseThrow(() -> new IllegalArgumentException("Conta não encontrada"));

        account.setBalance(account.getBalance().add(amount));
        accountRepository.save(account);

        // Simulamos uma falha catastrófica de negócio logo após o save
        throw new RuntimeException("FALHA GRAVE APÓS GRAVAÇÃO!");
    }
}