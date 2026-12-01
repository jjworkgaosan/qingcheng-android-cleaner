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

    /** Human phrasing for "when did this happen": 今天 / 昨天 / 3 天前 / 11月8日. */
    public static String shortDate(long millis) {
        if (millis <= 0) {
            return "不久前";
        }
        long now = System.currentTimeMillis();
        long days = (now - millis) / 86400000L;
        if (days <= 0) {
            return "今天";
        }
        if (days == 1) {
            return "昨天";
        }
        if (days < 7) {
            return days + " 天前";
        }
        String pattern = new SimpleDateFormat("yyyy", Locale.CHINA).format(new Date(millis))
                .equals(new SimpleDateFormat("yyyy", Locale.CHINA).format(new Date(now)))
                ? "M月d日" : "yyyy年M月d日";
        return new SimpleDateFormat(pattern, Locale.CHINA).format(new Date(millis));
    }
}
