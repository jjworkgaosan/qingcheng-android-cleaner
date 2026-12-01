package cn.qingcheng.cleaner.model;

import java.io.File;
import java.util.Objects;

public final class CleanItem {
    private final String path;
    private final long size;
    private final long lastModified;
    private final boolean directory;
    private boolean selected;

    public CleanItem(File file, long size, long lastModified, boolean selected) {
        this.path = file.getAbsolutePath();
        this.size = size;
        this.lastModified = lastModified;
        this.directory = file.isDirectory();
        this.selected = selected;
    }

    public String getPath() {
        return path;
    }

    public File asFile() {
        return new File(path);
    }

    public String getName() {
        String name = asFile().getName();
        return name.isEmpty() ? path : name;
    }

    public long getSize() {
        return size;
    }

    public long getLastModified() {
        return lastModified;
    }

    public boolean isDirectory() {
        return directory;
    }

    public boolean isSelected() {
        return selected;
    }

    public void setSelected(boolean selected) {
        this.selected = selected;
    }

    @Override
    public boolean equals(Object other) {
        return other instanceof CleanItem && path.equals(((CleanItem) other).path);
    }

    @Override
    public int hashCode() {
        return Objects.hash(path);
    }
}
