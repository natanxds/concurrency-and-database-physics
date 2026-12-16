package com.lab01.hexagonal.domain.port.out;

import com.lab01.hexagonal.domain.model.BankAccount;

public interface SaveAccountPort {
    void save(BankAccount account);
}