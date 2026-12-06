package com.euphony.better_client.utils;

public class ColorUtils {
    public static final int COLOR_UNKNOWN = 0xFF6A1A5A;
    public static final int COLOR_GOOD = 0xFF4CAF50;
    public static final int COLOR_NORMAL = 0xFFFFEB3B;
    public static final int COLOR_BAD = 0xFFF57C00;
    public static final int COLOR_VERY_BAD = 0xFFB71C1C;

    public static int getPingTextColor(int latency) {
        if (latency < 0) {
            return COLOR_UNKNOWN;
        } else if (latency < 150) {
            return COLOR_GOOD;
        } else if (latency < 300) {
            return COLOR_NORMAL;
        } else if (latency < 600) {
            return COLOR_BAD;
        } else {
            return COLOR_VERY_BAD;
        }
    }
}
