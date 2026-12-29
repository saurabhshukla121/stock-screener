package com.stockscreener.api;

import com.stockscreener.api.config.AppProperties;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;

@SpringBootApplication
@EnableConfigurationProperties(AppProperties.class)
public class StockScreenerApiApplication {
    public static void main(String[] args) {
        SpringApplication.run(StockScreenerApiApplication.class, args);
    }
}
