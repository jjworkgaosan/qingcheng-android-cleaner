package cn.qingcheng.cleaner.core;

import cn.qingcheng.cleaner.model.CleanItem;

import java.io.File;
import java.io.IOException;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.nio.file.attribute.BasicFileAttributes;
import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class CleanEngine {
    public static final class Result {
        private final List<String> deletedPaths = new ArrayList<>();
        private final List<String> failedPaths = new ArrayList<>();
        private long freedBytes;

        public List<String> getDeletedPaths() {
            return deletedPaths;
        }

        public List<String> getFailedPaths() {
            return failedPaths;
        }

        public long getFreedBytes() {
            return freedBytes;
        }

        public int getDeletedCount() {
            return deletedPaths.size();
        }

        public int getFailedCount() {
            return failedPaths.size();
        }
    }

    private CleanEngine() {
    }

    public static Result clean(File root, Collection<CleanItem> requestedItems) {
        Result result = new Result();
        Path safeRoot = root.toPath().toAbsolutePath().normalize();
        Map<String, CleanItem> distinct = new LinkedHashMap<>();
        for (CleanItem item : requestedItems) {
            if (item.isSelected()) {
                distinct.putIfAbsent(item.getPath(), item);
            }
        }

        for (CleanItem item : distinct.values()) {
            Path candidate = item.asFile().toPath().toAbsolutePath().normalize();
            if (candidate.equals(safeRoot) || !candidate.startsWith(safeRoot)
                    || Files.isSymbolicLink(candidate) || hasSymlinkAncestor(safeRoot, candidate)) {
                result.failedPaths.add(item.getPath());
                continue;
            }
            try {
                BasicFileAttributes current = Files.readAttributes(
                        candidate, BasicFileAttributes.class, LinkOption.NOFOLLOW_LINKS);
                if (current.isDirectory()) {
                    if (!item.isDirectory() || item.getSize() != 0 || !isEmpty(candidate)) {
                        result.failedPaths.add(item.getPath());
                        continue;
                    }
                    Files.delete(candidate);
                    result.deletedPaths.add(item.getPath());
                } else if (current.isRegularFile()) {
                    // Never delete a file that changed after the preview shown to the user.
                    if (item.isDirectory() || current.size() != item.getSize()
                            || current.lastModifiedTime().toMillis() != item.getLastModified()) {
                        result.failedPaths.add(item.getPath());
                        continue;
                    }
                    Files.delete(candidate);
                    result.freedBytes = saturatedAdd(result.freedBytes, current.size());
                    result.deletedPaths.add(item.getPath());
                } else {
                    result.failedPaths.add(item.getPath());
                }
            } catch (IOException | SecurityException error) {
                result.failedPaths.add(item.getPath());
            }
        }
        return result;
    }

    private static boolean hasSymlinkAncestor(Path root, Path candidate) {
        Path relative = root.relativize(candidate);
        Path current = root;
        for (int index = 0; index < relative.getNameCount() - 1; index++) {
            current = current.resolve(relative.getName(index));
            if (Files.isSymbolicLink(current)) {
                return true;
            }
        }
        return false;
    }

    private static boolean isEmpty(Path directory) throws IOException {
        try (DirectoryStream<Path> entries = Files.newDirectoryStream(directory)) {
            return !entries.iterator().hasNext();
        }
    }

    private static long saturatedAdd(long left, long right) {
        if (right > 0 && left > Long.MAX_VALUE - right) {
            return Long.MAX_VALUE;
        }
        return left + right;
    }
}
