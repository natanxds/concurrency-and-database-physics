package com.lab01.hexagonal.domain.port.in;

import java.math.BigDecimal;

public interface TransferMoneyUseCase {
    void transfer(Long sourceAccountId, Long targetAccountId, BigDecimal amount);
}