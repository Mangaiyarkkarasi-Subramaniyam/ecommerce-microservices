package com.ecommerce.order_service.util;

import java.security.SecureRandom;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;

public final class OrderNumberGenerator {

    private static final String CHARS = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";
    private static final SecureRandom RANDOM = new SecureRandom();
    private static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.ofPattern("yyyyMMdd");

    private OrderNumberGenerator() {
        // Prevent instantiation
    }

    public static String generate() {
        String datePart = LocalDate.now().format(DATE_FORMAT);
        StringBuilder randomPart = new StringBuilder(6);
        for (int i = 0; i < 6; i++) {
            randomPart.append(CHARS.charAt(RANDOM.nextInt(CHARS.length())));
        }
        return "ORD-" + datePart + "-" + randomPart;
    }
}
