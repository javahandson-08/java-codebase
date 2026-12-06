package com.example.shop.dto;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Objects;

/** Amount plus currency. Always stored with two decimal places. */
public final class MoneyDto {

    private final BigDecimal amount;
    private final String currency;

    public MoneyDto(BigDecimal amount, String currency) {
        this.amount = amount.setScale(2, RoundingMode.HALF_EVEN);
        this.currency = currency;
    }

    public BigDecimal getAmount() {
        return amount;
    }

    public String getCurrency() {
        return currency;
    }

    public MoneyDto plus(MoneyDto other) {
        if (!currency.equals(other.currency)) {
            throw new IllegalArgumentException("Currency mismatch: " + currency + " vs " + other.currency);
        }
        return new MoneyDto(amount.add(other.amount), currency);
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof MoneyDto)) return false;
        MoneyDto that = (MoneyDto) o;
        return Objects.equals(amount, that.amount) && Objects.equals(currency, that.currency);
    }

    @Override
    public int hashCode() {
        return Objects.hash(amount, currency);
    }

    @Override
    public String toString() {
        return amount + " " + currency;
    }
}
