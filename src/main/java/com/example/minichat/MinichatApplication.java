package com.example.minichat;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
public class MinichatApplication {

    public static void main(String[] args) {
        SpringApplication.run(MinichatApplication.class, args);
    }

}
