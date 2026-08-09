package com.expensesplitter.currency;

import com.expensesplitter.exception.BusinessValidationException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class CurrencySupportTest {

    @Test
    void defaultCurrency_shouldBeInr() {
        assertThat(CurrencySupport.DEFAULT_CURRENCY).isEqualTo("INR");
    }

    @Test
    void normalizeCurrencyCode_shouldUppercaseValidCode() {
        assertThat(CurrencySupport.normalizeCurrencyCode("usd")).isEqualTo("USD");
        assertThat(CurrencySupport.normalizeCurrencyCode(" inr ")).isEqualTo("INR");
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"   "})
    void normalizeCurrencyCode_blankCode_shouldThrow(String currencyCode) {
        assertThatThrownBy(() -> CurrencySupport.normalizeCurrencyCode(currencyCode))
                .isInstanceOf(BusinessValidationException.class)
                .hasMessageContaining("Currency code is required");
    }

    @Test
    void normalizeCurrencyCode_invalidCode_shouldThrow() {
        assertThatThrownBy(() -> CurrencySupport.normalizeCurrencyCode("ZZZ"))
                .isInstanceOf(BusinessValidationException.class)
                .hasMessageContaining("Invalid currency code");
    }

    @Test
    void convert_sameCurrency_shouldReturnScaledAmount() {
        BigDecimal result = CurrencySupport.convert(
                new BigDecimal("100.456"),
                "INR",
                "INR",
                new BigDecimal("99.99"));

        assertThat(result).isEqualByComparingTo("100.46");
    }

    @Test
    void convert_differentCurrency_shouldApplyRate() {
        BigDecimal result = CurrencySupport.convert(
                new BigDecimal("100.00"),
                "USD",
                "INR",
                new BigDecimal("83.00"));

        assertThat(result).isEqualByComparingTo("8300.00");
    }

    @Test
    void scaleMoney_shouldRoundHalfUpToTwoDecimals() {
        assertThat(CurrencySupport.scaleMoney(new BigDecimal("10.125"))).isEqualByComparingTo("10.13");
        assertThat(CurrencySupport.scaleMoney(new BigDecimal("10.124"))).isEqualByComparingTo("10.12");
    }
}
