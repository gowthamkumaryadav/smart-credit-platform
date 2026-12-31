package com.smartcredit.card.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

@Configuration
public class CryptoConfig {

    @Value("${app.security.bcrypt-strength:10}")
    private int bcryptStrength;

    @Bean
    public PasswordEncoder passwordEncoder() {
        if (bcryptStrength < 10 || bcryptStrength > 31) {
            throw new IllegalStateException("app.security.bcrypt-strength must be between 10 and 31");
        }
        return new BCryptPasswordEncoder(bcryptStrength);
    }
}
