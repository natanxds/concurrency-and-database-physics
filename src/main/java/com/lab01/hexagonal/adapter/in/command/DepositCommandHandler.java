package com.lab01.hexagonal.adapter.in.command;

import com.lab01.hexagonal.domain.model.BankAccount;
import com.lab01.hexagonal.domain.port.out.LoadAccountPort;
import com.lab01.hexagonal.domain.port.out.SaveAccountPort;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class DepositCommandHandler {

    private final LoadAccountPort loadAccountPort;
    private final SaveAccountPort saveAccountPort;

    @Transactional
    public void handle(DepositMoneyCommand command) {
        BankAccount account = loadAccountPort.load(command.accountId())
                .orElseThrow(() -> new IllegalArgumentException("Conta não encontrada: " + command.accountId()));

        // Regra de negócio executada pelo modelo rico
        account.deposit(command.amount());

        saveAccountPort.save(account);
    }
}