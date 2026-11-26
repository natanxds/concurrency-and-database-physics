package com.lab01.domain;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;

@Entity
@Table(name = "accounts")
@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
public class Account {

    @Id
    private Long id;

    private BigDecimal balance;

    @Version
    private Long version; // O JPA / Hibernate gerencia esse campo automaticamente

    public Account(Long id, BigDecimal balance) {
        this.id = id;
        this.balance = balance;
    }
}