package com.expensesplitter.currency;

import com.expensesplitter.exception.BusinessValidationException;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Currency;

/**
 * Currency helpers for validating ISO 4217 currency codes and converting amounts.
 */
public final class CurrencySupport {

    public static final String DEFAULT_CURRENCY = "INR";
    private static final int MONEY_SCALE = 2;

    private CurrencySupport() {
    }

    public static Currency toCurrency(String currencyCode) {
        if (currencyCode == null || currencyCode.isBlank()) {
            throw new BusinessValidationException("Currency code is required");
        }
        try {
            return Currency.getInstance(currencyCode.trim().toUpperCase());
        } catch (IllegalArgumentException ex) {
            throw new BusinessValidationException("Invalid currency code: " + currencyCode);
        }
    }

    public static String normalizeCurrencyCode(String currencyCode) {
        return toCurrency(currencyCode).getCurrencyCode();
    }

    public static BigDecimal convert(BigDecimal amount, String fromCurrency, String toCurrency, BigDecimal rate) {
        Currency from = toCurrency(fromCurrency);
        Currency to = toCurrency(toCurrency);

        if (from.equals(to)) {
            return scaleMoney(amount);
        }

        return scaleMoney(scaleMoney(amount).multiply(rate));
    }

    public static BigDecimal scaleMoney(BigDecimal amount) {
        return amount.setScale(MONEY_SCALE, RoundingMode.HALF_UP);
    }
}
