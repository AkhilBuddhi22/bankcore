package com.bankcore.service;

import java.security.SecureRandom;
import org.springframework.stereotype.Component;

@Component
public class AccountNumberGenerator {

    private final SecureRandom random = new SecureRandom();

    public String generate() {

        StringBuilder number = new StringBuilder("91");

        for (int i = 0; i < 10; i++) {
            number.append(random.nextInt(10));
        }

        return number.toString();
    }
}
