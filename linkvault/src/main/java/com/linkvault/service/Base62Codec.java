package com.linkvault.service;

public final class Base62Codec {
    private static final String ALPHABET = "0123456789abcdefghijklmnopqrstuvwxyzABCDEFGHIJKLMNOPQRSTUVWXYZ";
    private static final int WIDTH = 7;
    private static final long CAPACITY = power(ALPHABET.length(), WIDTH);

    private Base62Codec() { }

    public static String encodeFixedWidth(long value) {
        if (value < 0 || value >= CAPACITY) {
            throw new IllegalArgumentException("URL ID exceeds the seven-character Base62 capacity");
        }

        char[] result = new char[WIDTH];
        for (int position = WIDTH - 1; position >= 0; position--) {
            result[position] = ALPHABET.charAt((int) (value % ALPHABET.length()));
            value /= ALPHABET.length();
        }
        return new String(result);
    }

    private static long power(int base, int exponent) {
        long result = 1;
        for (int i = 0; i < exponent; i++) result *= base;
        return result;
    }
}
