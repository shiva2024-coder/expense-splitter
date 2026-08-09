package com.expensesplitter.currency;

import com.expensesplitter.exception.BusinessValidationException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withException;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

class FrankfurterExchangeRateServiceTest {

    private static final String BASE_URL = "https://api.frankfurter.dev/v2";

    private MockRestServiceServer server;
    private FrankfurterExchangeRateService exchangeRateService;

    @BeforeEach
    void setUp() {
        RestClient.Builder builder = RestClient.builder();
        server = MockRestServiceServer.bindTo(builder).build();
        exchangeRateService = new FrankfurterExchangeRateService(builder, BASE_URL);
    }

    @Test
    void getRate_sameCurrency_shouldReturnOne() {
        assertThat(exchangeRateService.getRate("INR", "INR")).isEqualByComparingTo("1");
        server.verify();
    }

    @Test
    void getRate_shouldFetchFromFrankfurterApi() {
        server.expect(requestTo(BASE_URL + "/rate/USD/THB"))
                .andRespond(withSuccess(
                        "{\"base\":\"USD\",\"quote\":\"THB\",\"rate\":33.066}",
                        MediaType.APPLICATION_JSON));

        assertThat(exchangeRateService.getRate("USD", "THB")).isEqualByComparingTo("33.066");
        server.verify();
    }

    @Test
    void getRate_shouldNormalizeCurrencyCodes() {
        server.expect(requestTo(BASE_URL + "/rate/USD/INR"))
                .andRespond(withSuccess(
                        "{\"base\":\"USD\",\"quote\":\"INR\",\"rate\":83.0}",
                        MediaType.APPLICATION_JSON));

        assertThat(exchangeRateService.getRate("usd", "inr")).isEqualByComparingTo("83.0");
        server.verify();
    }

    @Test
    void getRate_secondCall_shouldUseCache() {
        server.expect(requestTo(BASE_URL + "/rate/USD/THB"))
                .andRespond(withSuccess(
                        "{\"base\":\"USD\",\"quote\":\"THB\",\"rate\":33.0}",
                        MediaType.APPLICATION_JSON));

        assertThat(exchangeRateService.getRate("USD", "THB")).isEqualByComparingTo("33.0");
        assertThat(exchangeRateService.getRate("USD", "THB")).isEqualByComparingTo("33.0");
        server.verify();
    }

    @Test
    void getRate_nullRateInResponse_shouldThrow() {
        server.expect(requestTo(BASE_URL + "/rate/USD/THB"))
                .andRespond(withSuccess("{\"base\":\"USD\",\"quote\":\"THB\"}", MediaType.APPLICATION_JSON));

        assertThatThrownBy(() -> exchangeRateService.getRate("USD", "THB"))
                .isInstanceOf(BusinessValidationException.class)
                .hasMessageContaining("Exchange rate unavailable");
    }

    @Test
    void getRate_apiFailure_shouldThrow() {
        server.expect(requestTo(BASE_URL + "/rate/USD/THB"))
                .andRespond(withException(new java.io.IOException("connection reset")));

        assertThatThrownBy(() -> exchangeRateService.getRate("USD", "THB"))
                .isInstanceOf(BusinessValidationException.class)
                .hasMessageContaining("Failed to fetch exchange rate");
    }

    @Test
    void getRate_invalidCurrency_shouldThrow() {
        assertThatThrownBy(() -> exchangeRateService.getRate("USD", "ZZZ"))
                .isInstanceOf(BusinessValidationException.class)
                .hasMessageContaining("Invalid currency code");
        server.verify();
    }

    @Test
    void convert_shouldFetchRateAndConvertAmount() {
        server.expect(requestTo(BASE_URL + "/rate/USD/INR"))
                .andRespond(withSuccess(
                        "{\"base\":\"USD\",\"quote\":\"INR\",\"rate\":83.0}",
                        MediaType.APPLICATION_JSON));

        BigDecimal converted = exchangeRateService.convert(new BigDecimal("10.00"), "USD", "INR");

        assertThat(converted).isEqualByComparingTo("830.00");
        server.verify();
    }
}
