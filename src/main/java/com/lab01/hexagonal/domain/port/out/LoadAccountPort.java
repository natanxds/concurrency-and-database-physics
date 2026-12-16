package com.lab01.hexagonal.domain.port.out;

import com.lab01.hexagonal.domain.model.BankAccount;
import java.util.Optional;

public interface LoadAccountPort {
    Optional<BankAccount> load(Long accountId);
}