package com.stockscreener.api.config;

import java.time.Clock;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import software.amazon.awssdk.http.urlconnection.UrlConnectionHttpClient;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.cognitoidentityprovider.CognitoIdentityProviderClient;

@Configuration
public class CognitoConfiguration {
    @Bean
    CognitoIdentityProviderClient cognitoIdentityProviderClient(AppProperties properties) {
        return CognitoIdentityProviderClient.builder()
                .region(Region.of(properties.cognito().region()))
                .httpClientBuilder(UrlConnectionHttpClient.builder())
                .build();
    }

    @Bean
    Clock clock() {
        return Clock.systemUTC();
    }
}
