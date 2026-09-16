package com.tastemap;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableAsync;

@SpringBootApplication
@EnableAsync
public class TasteMapApplication {

    public static void main(String[] args) {
        SpringApplication.run(TasteMapApplication.class, args);
    }
}
