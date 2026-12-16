package com.lab01.hexagonal.domain.port.out.persistence;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;

@Entity
@Table(name = "hex_accounts")
@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
public class AccountJpaEntity {

    @Id
    private Long id;
    private BigDecimal balance;
}