package com.meterflow.common;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Currency;
import java.util.Locale;
import java.util.Objects;

/**
 * Immutable monetary value with ISO-4217 currency and HALF_UP minor-unit rounding.
 */
public record Money(BigDecimal amount, String currency) {

    public static final RoundingMode DEFAULT_ROUNDING = RoundingMode.HALF_UP;

    public Money {
        Objects.requireNonNull(amount, "amount must not be null");
        Objects.requireNonNull(currency, "currency must not be null");
        String normalizedCurrency = currency.trim().toUpperCase(Locale.ROOT);
        Currency isoCurrency;
        try {
            isoCurrency = Currency.getInstance(normalizedCurrency);
        } catch (IllegalArgumentException ex) {
            throw new DomainValidationException("Unsupported ISO-4217 currency: " + currency);
        }
        int scale = Math.max(0, isoCurrency.getDefaultFractionDigits());
        amount = amount.setScale(scale, DEFAULT_ROUNDING);
        currency = isoCurrency.getCurrencyCode();
    }

    public static Money of(BigDecimal amount, String currency) {
        return new Money(amount, currency);
    }

    public static Money zero(String currency) {
        return new Money(BigDecimal.ZERO, currency);
    }

    public Money add(Money other) {
        requireSameCurrency(other);
        return new Money(amount.add(other.amount), currency);
    }

    public Money subtract(Money other) {
        requireSameCurrency(other);
        return new Money(amount.subtract(other.amount), currency);
    }

    public Money multiply(BigDecimal multiplier) {
        Objects.requireNonNull(multiplier, "multiplier must not be null");
        return new Money(amount.multiply(multiplier), currency);
    }

    public Money multiply(long quantity) {
        return multiply(BigDecimal.valueOf(quantity));
    }

    private void requireSameCurrency(Money other) {
        Objects.requireNonNull(other, "other money must not be null");
        if (!currency.equals(other.currency)) {
            throw new DomainValidationException(
                    "Currency mismatch: expected " + currency + " but got " + other.currency);
        }
    }
}
