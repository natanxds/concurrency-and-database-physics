package com.lab01.hexagonal.domain.service;

import com.lab01.hexagonal.domain.model.BankAccount;
import com.lab01.hexagonal.domain.port.in.TransferMoneyUseCase;
import com.lab01.hexagonal.domain.port.out.LoadAccountPort;
import com.lab01.hexagonal.domain.port.out.SaveAccountPort;

import java.math.BigDecimal;

public class TransferService implements TransferMoneyUseCase {

    private final LoadAccountPort loadAccountPort;
    private final SaveAccountPort saveAccountPort;

    public TransferService(LoadAccountPort loadAccountPort, SaveAccountPort saveAccountPort) {
        this.loadAccountPort = loadAccountPort;
        this.saveAccountPort = saveAccountPort;
    }

    @Override
    public void transfer(Long sourceAccountId, Long targetAccountId, BigDecimal amount) {
        BankAccount source = loadAccountPort.load(sourceAccountId)
                .orElseThrow(() -> new IllegalArgumentException("Conta de origem não encontrada"));

        BankAccount target = loadAccountPort.load(targetAccountId)
                .orElseThrow(() -> new IllegalArgumentException("Conta de destino não encontrada"));

        // O modelo de domínio executa a validação e a mutação
        source.withdraw(amount);
        target.deposit(amount);

        saveAccountPort.save(source);
        saveAccountPort.save(target);
    }
}