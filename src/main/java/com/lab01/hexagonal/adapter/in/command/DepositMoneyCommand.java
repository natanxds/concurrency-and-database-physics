package com.lab01.hexagonal.adapter.in.command;

import java.math.BigDecimal;

public record DepositMoneyCommand(Long accountId, BigDecimal amount) {
    public DepositMoneyCommand {
        if (accountId == null) throw new IllegalArgumentException("AccountId é obrigatório");
        if (amount == null || amount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("Valor do depósito deve ser positivo");
        }
    }
}