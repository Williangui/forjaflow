package br.com.forjaflow.finance.application.dto;

import java.math.BigDecimal;

public record ProfitLossView(String currency, BigDecimal income, BigDecimal expenses, BigDecimal net) {
}
