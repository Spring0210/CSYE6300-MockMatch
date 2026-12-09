package com.mockmatch.config;

import com.mockmatch.matching.eligibility.AvailabilityEligibilityDecorator;
import com.mockmatch.matching.eligibility.PartnerEligibility;
import com.mockmatch.matching.eligibility.StudentEligibility;
import com.mockmatch.matching.eligibility.TopicEligibilityDecorator;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.time.Clock;

@Configuration
public class AppConfig {

    /** Wires the eligibility decorator chain once so every candidate is filtered by topic then availability. */
    @Bean
    public PartnerEligibility partnerEligibility() {
        return new AvailabilityEligibilityDecorator(new TopicEligibilityDecorator(new StudentEligibility()));
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    /** Injected everywhere "now" is needed so tests can control time. */
    @Bean
    public Clock clock() {
        return Clock.systemUTC();
    }
}
