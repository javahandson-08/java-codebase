package com.javahandson.saga.orchestrator.client;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.web.client.RestClient;

import java.time.Duration;

/**
 * One RestClient per participant service. Timeouts matter in a saga:
 * without them, one slow service would block the whole workflow forever.
 */
@Configuration
public class RestClientConfig {

    @Bean
    RestClient orderRestClient(RestClient.Builder builder, @Value("${services.order.url}") String url) {
        return build(builder, url);
    }

    @Bean
    RestClient paymentRestClient(RestClient.Builder builder, @Value("${services.payment.url}") String url) {
        return build(builder, url);
    }

    @Bean
    RestClient inventoryRestClient(RestClient.Builder builder, @Value("${services.inventory.url}") String url) {
        return build(builder, url);
    }

    private static RestClient build(RestClient.Builder builder, String baseUrl) {
        SimpleClientHttpRequestFactory requestFactory = new SimpleClientHttpRequestFactory();
        requestFactory.setConnectTimeout(Duration.ofSeconds(2));
        requestFactory.setReadTimeout(Duration.ofSeconds(5));
        return builder.clone()
                .baseUrl(baseUrl)
                .requestFactory(requestFactory)
                .build();
    }
}
