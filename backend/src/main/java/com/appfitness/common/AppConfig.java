package com.appfitness.common;

import java.time.Clock;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableAsync;

@Configuration
@EnableAsync
@EnableConfigurationProperties(AppProperties.class)
public class AppConfig {
    /** Reloj inyectable para poder probar vencimientos sin esperar. */
    @Bean
    public Clock clock() {
        return Clock.systemUTC();
    }
}
