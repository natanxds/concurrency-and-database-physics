package com.lab01.hexagonal.adapter.out.query;

import java.math.BigDecimal;

public record AccountSummaryView(Long accountId, BigDecimal balance, String status) {
}