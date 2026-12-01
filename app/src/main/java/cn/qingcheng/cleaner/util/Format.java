package cn.qingcheng.cleaner.util;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public final class Format {
    private Format() {
    }

    public static String bytes(long bytes) {
        if (bytes < 0) {
            return "—";
        }
        final String[] units = {"B", "KB", "MB", "GB", "TB"};
        double value = bytes;
        int unit = 0;
        while (value >= 1024.0 && unit < units.length - 1) {
            value /= 1024.0;
            unit++;
        }
        if (unit == 0) {
            return String.format(Locale.CHINA, "%.0f %s", value, units[unit]);
        }
        return String.format(Locale.CHINA, value >= 100 ? "%.0f %s" : "%.1f %s", value, units[unit]);
    }

    public static String count(int count) {
        return String.format(Locale.CHINA, "%,d", count);
    }

    public static String date(long millis) {
        if (millis <= 0) {
            return "时间未知";
        }
        return new SimpleDateFormat("yyyy-MM-dd", Locale.CHINA).format(new Date(millis));
    }
}
