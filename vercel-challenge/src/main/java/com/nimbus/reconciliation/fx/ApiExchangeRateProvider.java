package com.nimbus.reconciliation.fx;

import com.nimbus.reconciliation.config.ExchangeRateProperties;
import com.nimbus.reconciliation.time.UtcDateTime;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Optional;

@Component
@ConditionalOnProperty(name = "reconciliation.exchange-rate.provider", havingValue = "api")
public class ApiExchangeRateProvider implements ExchangeRateProvider {

    private static final Logger log = LoggerFactory.getLogger(ApiExchangeRateProvider.class);

    private final ExchangeRateProperties properties;
    private final RestClient restClient;

    public ApiExchangeRateProvider(ExchangeRateProperties properties) {
        this.properties = properties;
        this.restClient = RestClient.create();
    }

    @Override
    public Optional<BigDecimal> fetchRate(String fromCurrency, String toCurrency, Instant at) {
        if (properties.getApiUrl() == null || properties.getApiUrl().isBlank()) {
            log.warn("FX API provider selected but reconciliation.exchange-rate.api-url is not configured");
            return Optional.empty();
        }
        if (properties.getApiKey() == null || properties.getApiKey().isBlank()) {
            log.warn("FX API provider selected but reconciliation.exchange-rate.api-key is not configured");
            return Optional.empty();
        }

        try {
            String utcDay = UtcDateTime.utcLocalDate(at).toString();
            String url = String.format("%s?from=%s&to=%s&date=%s",
                    properties.getApiUrl(), fromCurrency, toCurrency, utcDay);
            ApiRateResponse response = restClient.get()
                    .uri(url)
                    .header("Authorization", "Bearer " + properties.getApiKey())
                    .retrieve()
                    .body(ApiRateResponse.class);

            if (response != null && response.rate() != null) {
                return Optional.of(response.rate());
            }
        } catch (Exception ex) {
            log.error("Failed to fetch FX rate {} -> {} at {}: {}", fromCurrency, toCurrency, at, ex.getMessage());
        }
        return Optional.empty();
    }

    private record ApiRateResponse(BigDecimal rate) {
    }
}
