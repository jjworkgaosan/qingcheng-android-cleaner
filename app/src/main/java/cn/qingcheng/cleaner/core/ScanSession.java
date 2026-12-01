package cn.qingcheng.cleaner.core;

public final class ScanSession {
    private static ScanResult result;

    private ScanSession() {
    }

    public static synchronized ScanResult get() {
        return result;
    }

    public static synchronized void set(ScanResult value) {
        result = value;
    }

    public static synchronized void clear() {
        result = null;
    }
}
