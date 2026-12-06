package com.euphony.better_client.utils;

import java.util.Locale;

public class StringUtils {
    public static String toTitleCase(String input) {
        if (input == null || input.isEmpty()) {
            return input;
        }
        String lower = input.toLowerCase(Locale.ROOT);
        String[] words = lower.split("_");

        StringBuilder sb = new StringBuilder(input.length());
        for (String word : words) {
            if (!word.isEmpty()) {
                if (!sb.isEmpty()) {
                    sb.append(' ');
                }
                sb.append(Character.toUpperCase(word.charAt(0))).append(word, 1, word.length());
            }
        }
        return sb.toString();
    }
}
