package com.tastemap.service;

import org.springframework.stereotype.Component;

import java.util.UUID;

@Component
public class IdGenerator {
    public String create(String prefix) {
        return prefix + "_" + UUID.randomUUID();
    }
}
