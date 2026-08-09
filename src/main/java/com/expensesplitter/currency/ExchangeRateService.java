package com.expensesplitter.currency;

import java.math.BigDecimal;

/**
 * Provides real-time exchange rates and currency conversion.
 */
public interface ExchangeRateService {

    /**
     * Returns the exchange rate to convert {@code amount} from {@code fromCurrency}
     * into {@code toCurrency} (multiply amount by the returned rate).
     */
    BigDecimal getRate(String fromCurrency, String toCurrency);

    /**
     * Converts a monetary amount from one currency to another using a live exchange rate.
     */
    BigDecimal convert(BigDecimal amount, String fromCurrency, String toCurrency);
}
