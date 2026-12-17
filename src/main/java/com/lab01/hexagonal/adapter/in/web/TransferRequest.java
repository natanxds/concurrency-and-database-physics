package com.lab01.hexagonal.adapter.in.web;

import java.math.BigDecimal;

public record TransferRequest(Long sourceAccountId, Long targetAccountId, BigDecimal amount) {
}