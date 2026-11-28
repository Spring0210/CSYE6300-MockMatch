package com.mockmatch;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
public class MockMatchApplication {
    public static void main(String[] args) {
        SpringApplication.run(MockMatchApplication.class, args);
    }
}
