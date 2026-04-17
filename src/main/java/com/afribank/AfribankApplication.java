package com.afribank;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
public class AfribankApplication {
    public static void main(String[] args) {
        SpringApplication.run(AfribankApplication.class, args);
    }
}
