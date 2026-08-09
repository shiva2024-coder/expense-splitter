package com.expensesplitter.currency;

import com.expensesplitter.exception.BusinessValidationException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Fetches exchange rates from the Frankfurter API and converts amounts with JavaMoney.
 */
@Service
public class FrankfurterExchangeRateService implements ExchangeRateService {

    private static final Duration CACHE_TTL = Duration.ofHours(1);

    private final RestClient restClient;
    private final String baseUrl;
    private final Map<String, CachedRate> cache = new ConcurrentHashMap<>();

    public FrankfurterExchangeRateService(RestClient.Builder restClientBuilder,
                                          @Value("${frankfurter.api.base-url:https://api.frankfurter.dev/v2}") String baseUrl) {
        this.restClient = restClientBuilder.build();
        this.baseUrl = baseUrl;
    }

    @Override
    public BigDecimal getRate(String fromCurrency, String toCurrency) {
        String from = CurrencySupport.normalizeCurrencyCode(fromCurrency);
        String to = CurrencySupport.normalizeCurrencyCode(toCurrency);

        if (from.equals(to)) {
            return BigDecimal.ONE;
        }

        String cacheKey = from + "_" + to;
        CachedRate cached = cache.get(cacheKey);
        if (cached != null && !cached.isExpired()) {
            return cached.rate();
        }

        try {
            FrankfurterRateResponse response = restClient.get()
                    .uri(baseUrl + "/rate/{from}/{to}", from, to)
                    .retrieve()
                    .body(FrankfurterRateResponse.class);

            if (response == null || response.getRate() == null) {
                throw new BusinessValidationException(
                        "Exchange rate unavailable for " + from + " -> " + to);
            }

            BigDecimal rate = response.getRate();
            cache.put(cacheKey, new CachedRate(rate, Instant.now()));
            return rate;
        } catch (RestClientException ex) {
            throw new BusinessValidationException(
                    "Failed to fetch exchange rate for " + from + " -> " + to + ": " + ex.getMessage());
        }
    }

    @Override
    public BigDecimal convert(BigDecimal amount, String fromCurrency, String toCurrency) {
        BigDecimal rate = getRate(fromCurrency, toCurrency);
        return CurrencySupport.convert(amount, fromCurrency, toCurrency, rate);
    }

    private record CachedRate(BigDecimal rate, Instant fetchedAt) {

        boolean isExpired() {
            return fetchedAt.plus(CACHE_TTL).isBefore(Instant.now());
        }
    }
}
