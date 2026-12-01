package cn.qingcheng.cleaner.core;

import cn.qingcheng.cleaner.model.CleanItem;
import cn.qingcheng.cleaner.model.JunkType;

import java.io.File;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class ScanResult {
    private final File root;
    private final Map<String, CleanItem> uniqueItems = new LinkedHashMap<>();
    private final EnumMap<JunkType, List<CleanItem>> categories = new EnumMap<>(JunkType.class);
    private int scannedFiles;
    private int skippedEntries;
    private boolean cancelled;
    private long elapsedMillis;
    private String error;

    public ScanResult(File root) {
        this.root = root;
        for (JunkType type : JunkType.values()) {
            categories.put(type, new ArrayList<>());
        }
    }

    public synchronized CleanItem add(JunkType type, File file, long size, long modified) {
        String path = file.getAbsolutePath();
        CleanItem item = uniqueItems.get(path);
        if (item == null) {
            item = new CleanItem(file, size, modified, type.isSelectedByDefault());
            uniqueItems.put(path, item);
        }
        List<CleanItem> items = categories.get(type);
        if (!items.contains(item)) {
            items.add(item);
        }
        return item;
    }

    public synchronized void add(JunkType type, CleanItem item) {
        uniqueItems.putIfAbsent(item.getPath(), item);
        List<CleanItem> items = categories.get(type);
        if (!items.contains(item)) {
            items.add(item);
        }
    }

    public File getRoot() {
        return root;
    }

    public synchronized List<CleanItem> itemsFor(JunkType type) {
        return Collections.unmodifiableList(categories.get(type));
    }

    public synchronized List<CleanItem> allItems() {
        return new ArrayList<>(uniqueItems.values());
    }

    public synchronized List<CleanItem> selectedItems() {
        List<CleanItem> selected = new ArrayList<>();
        for (CleanItem item : uniqueItems.values()) {
            if (item.isSelected()) {
                selected.add(item);
            }
        }
        return selected;
    }

    public synchronized long sizeOf(Collection<CleanItem> items) {
        long total = 0;
        for (CleanItem item : items) {
            total = saturatedAdd(total, item.getSize());
        }
        return total;
    }

    public synchronized long totalSize() {
        return sizeOf(uniqueItems.values());
    }

    public synchronized long selectedSize() {
        return sizeOf(selectedItems());
    }

    public synchronized int totalCount() {
        return uniqueItems.size();
    }

    public synchronized int selectedCount() {
        return selectedItems().size();
    }

    /** Selected items that are easy to regret: big files, installers and duplicate copies. */
    public synchronized int selectedRiskyCount() {
        int count = 0;
        for (CleanItem item : uniqueItems.values()) {
            if (!item.isSelected()) {
                continue;
            }
            if (categories.get(JunkType.LARGE).contains(item)
                    || categories.get(JunkType.APK).contains(item)
                    || categories.get(JunkType.DUPLICATE).contains(item)) {
                count++;
            }
        }
        return count;
    }

    public synchronized void removePaths(Collection<String> paths) {
        for (String path : paths) {
            CleanItem removed = uniqueItems.remove(path);
            if (removed != null) {
                for (List<CleanItem> items : categories.values()) {
                    items.remove(removed);
                }
            }
        }
    }

    public synchronized void incrementScannedFiles() {
        scannedFiles++;
    }

    public synchronized void incrementSkipped() {
        skippedEntries++;
    }

    public synchronized int getScannedFiles() {
        return scannedFiles;
    }

    public synchronized int getSkippedEntries() {
        return skippedEntries;
    }

    public boolean isCancelled() {
        return cancelled;
    }

    public void setCancelled(boolean cancelled) {
        this.cancelled = cancelled;
    }

    public long getElapsedMillis() {
        return elapsedMillis;
    }

    public void setElapsedMillis(long elapsedMillis) {
        this.elapsedMillis = elapsedMillis;
    }

    public String getError() {
        return error;
    }

    public void setError(String error) {
        this.error = error;
    }

    private static long saturatedAdd(long left, long right) {
        if (right > 0 && left > Long.MAX_VALUE - right) {
            return Long.MAX_VALUE;
        }
        return left + right;
    }
}
