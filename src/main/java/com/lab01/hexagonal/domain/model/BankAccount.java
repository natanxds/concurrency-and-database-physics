package com.lab01.hexagonal.domain.model;

import java.math.BigDecimal;

public class BankAccount {
    private final Long id;
    private BigDecimal balance;

    public BankAccount(Long id, BigDecimal balance) {
        if (balance == null || balance.compareTo(BigDecimal.ZERO) < 0) {
            throw new IllegalArgumentException("Saldo inicial não pode ser negativo");
        }
        this.id = id;
        this.balance = balance;
    }

    // Regra de Negócio Pura encapsulada no Domínio
    public void withdraw(BigDecimal amount) {
        if (amount == null || amount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("Valor do saque deve ser positivo");
        }
        if (this.balance.compareTo(amount) < 0) {
            throw new IllegalStateException("Saldo insuficiente para saque");
        }
        this.balance = this.balance.subtract(amount);
    }

    public void deposit(BigDecimal amount) {
        if (amount == null || amount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("Valor do depósito deve ser positivo");
        }
        this.balance = this.balance.add(amount);
    }

    public Long getId() { return id; }
    public BigDecimal getBalance() { return balance; }
}