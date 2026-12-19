package com.euphony.better_client.utils;

import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class FormatUtils {
    private static final Pattern PLACEHOLDER_PATTERN = Pattern.compile("\\{\\s*(\\w+)\\s*}");

    public static String format(String template, Map<String, Object> values) {
        if (template == null || template.indexOf('{') < 0) {
            return template;
        }
        Matcher matcher = PLACEHOLDER_PATTERN.matcher(template);
        StringBuilder sb = new StringBuilder(template.length());
        while (matcher.find()) {
            String key = matcher.group(1);
            Object replacement = values != null && values.containsKey(key) ? values.get(key) : "{" + key + "}";
            matcher.appendReplacement(sb, Matcher.quoteReplacement(String.valueOf(replacement)));
        }
        matcher.appendTail(sb);
        return sb.toString();
    }
}
