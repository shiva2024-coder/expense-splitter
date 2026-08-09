package com.expensesplitter.currency;

import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;

import java.math.BigDecimal;
import java.util.Map;

@TestConfiguration
public class TestExchangeRateConfig {

    @Bean
    @Primary
    ExchangeRateService testExchangeRateService() {
        return new StubExchangeRateService(Map.of(
                "USD_THB", new BigDecimal("33.00"),
                "THB_USD", new BigDecimal("0.030303"),
                "USD_INR", new BigDecimal("83.00"),
                "INR_USD", new BigDecimal("0.012048"),
                "THB_INR", new BigDecimal("2.515152"),
                "INR_THB", new BigDecimal("0.397590")
        ));
    }

    static class StubExchangeRateService implements ExchangeRateService {

        private final Map<String, BigDecimal> rates;

        StubExchangeRateService(Map<String, BigDecimal> rates) {
            this.rates = rates;
        }

        @Override
        public BigDecimal getRate(String fromCurrency, String toCurrency) {
            String from = CurrencySupport.normalizeCurrencyCode(fromCurrency);
            String to = CurrencySupport.normalizeCurrencyCode(toCurrency);
            if (from.equals(to)) {
                return BigDecimal.ONE;
            }
            BigDecimal rate = rates.get(from + "_" + to);
            if (rate == null) {
                throw new com.expensesplitter.exception.BusinessValidationException(
                        "Exchange rate unavailable for " + from + " -> " + to);
            }
            return rate;
        }

        @Override
        public BigDecimal convert(BigDecimal amount, String fromCurrency, String toCurrency) {
            return CurrencySupport.convert(amount, fromCurrency, toCurrency, getRate(fromCurrency, toCurrency));
        }
    }
}
