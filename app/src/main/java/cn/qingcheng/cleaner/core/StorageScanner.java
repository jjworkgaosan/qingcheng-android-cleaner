package cn.qingcheng.cleaner.core;

import cn.qingcheng.cleaner.model.CleanItem;
import cn.qingcheng.cleaner.model.JunkType;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.FileVisitResult;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.nio.file.SimpleFileVisitor;
import java.nio.file.attribute.BasicFileAttributes;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public final class StorageScanner {
    public static final long DEFAULT_LARGE_FILE_BYTES = 50L * 1024L * 1024L;
    public static final long DEFAULT_DUPLICATE_FILE_BYTES = 1024L * 1024L;

    public interface ProgressListener {
        void onProgress(int scannedFiles);
    }

    private final File root;
    private final long largeFileBytes;
    private final long duplicateFileBytes;
    private final ProgressListener listener;
    private volatile boolean cancelled;

    public StorageScanner(File root, ProgressListener listener) {
        this(root, DEFAULT_LARGE_FILE_BYTES, DEFAULT_DUPLICATE_FILE_BYTES, listener);
    }

    public StorageScanner(File root, long largeFileBytes, long duplicateFileBytes,
                          ProgressListener listener) {
        this.root = root.getAbsoluteFile();
        this.largeFileBytes = largeFileBytes;
        this.duplicateFileBytes = duplicateFileBytes;
        this.listener = listener;
    }

    public void cancel() {
        cancelled = true;
    }

    public ScanResult scan() {
        long started = System.nanoTime();
        ScanResult result = new ScanResult(root);
        Map<Long, List<FileEntry>> duplicateCandidates = new HashMap<>();
        Path rootPath = root.toPath();
        Path androidData = rootPath.resolve("Android").resolve("data");
        Path androidObb = rootPath.resolve("Android").resolve("obb");

        try {
            if (!Files.isDirectory(rootPath)) {
                result.setError("存储目录不可用");
                return result;
            }
            Files.walkFileTree(rootPath, new SimpleFileVisitor<Path>() {
                @Override
                public FileVisitResult preVisitDirectory(Path dir, BasicFileAttributes attrs) throws IOException {
                    checkCancelled();
                    if (dir.equals(androidData) || dir.equals(androidObb)) {
                        result.incrementSkipped();
                        return FileVisitResult.SKIP_SUBTREE;
                    }
                    return FileVisitResult.CONTINUE;
                }

                @Override
                public FileVisitResult visitFile(Path path, BasicFileAttributes attrs) throws IOException {
                    checkCancelled();
                    if (!attrs.isRegularFile() || Files.isSymbolicLink(path)) {
                        result.incrementSkipped();
                        return FileVisitResult.CONTINUE;
                    }
                    result.incrementScannedFiles();
                    long size = attrs.size();
                    long modified = attrs.lastModifiedTime().toMillis();
                    File file = path.toFile();
                    String lowerName = file.getName().toLowerCase(Locale.ROOT);
                    if (isTemporary(lowerName)) {
                        result.add(JunkType.TEMP, file, size, modified);
                    } else if (isLog(lowerName)) {
                        result.add(JunkType.LOG, file, size, modified);
                    } else if (isInsideThumbnailDirectory(path, rootPath)) {
                        result.add(JunkType.THUMBNAIL, file, size, modified);
                    } else if (lowerName.endsWith(".apk")) {
                        result.add(JunkType.APK, file, size, modified);
                    }

                    if (size >= largeFileBytes && size > 0) {
                        result.add(JunkType.LARGE, file, size, modified);
                    }
                    if (size >= duplicateFileBytes && size > 0) {
                        duplicateCandidates.computeIfAbsent(size, key -> new ArrayList<>())
                                .add(new FileEntry(path, size, modified));
                    }
                    if (listener != null && result.getScannedFiles() % 64 == 0) {
                        listener.onProgress(result.getScannedFiles());
                    }
                    return FileVisitResult.CONTINUE;
                }

                @Override
                public FileVisitResult visitFileFailed(Path path, IOException error) {
                    result.incrementSkipped();
                    return FileVisitResult.CONTINUE;
                }

                @Override
                public FileVisitResult postVisitDirectory(Path dir, IOException error) throws IOException {
                    checkCancelled();
                    if (error != null) {
                        result.incrementSkipped();
                        return FileVisitResult.CONTINUE;
                    }
                    if (!dir.equals(rootPath) && isEmptyDirectory(dir)) {
                        result.add(JunkType.EMPTY_DIR, dir.toFile(), 0,
                                Files.isDirectory(dir, LinkOption.NOFOLLOW_LINKS)
                                        ? dir.toFile().lastModified() : 0);
                    }
                    return FileVisitResult.CONTINUE;
                }
            });

            findDuplicates(result, duplicateCandidates);
        } catch (CancelledException cancelledException) {
            result.setCancelled(true);
        } catch (IOException | SecurityException error) {
            result.setError(error.getMessage() == null ? error.getClass().getSimpleName() : error.getMessage());
        } finally {
            result.setElapsedMillis((System.nanoTime() - started) / 1_000_000L);
        }
        return result;
    }

    private void findDuplicates(ScanResult result, Map<Long, List<FileEntry>> candidates)
            throws IOException {
        for (List<FileEntry> sameSize : candidates.values()) {
            checkCancelled();
            if (sameSize.size() < 2) {
                continue;
            }
            Map<String, List<FileEntry>> sameHash = new HashMap<>();
            for (FileEntry entry : sameSize) {
                checkCancelled();
                try {
                    String hash = sha256(entry.path);
                    sameHash.computeIfAbsent(hash, key -> new ArrayList<>()).add(entry);
                } catch (CancelledException cancelled) {
                    throw cancelled;
                } catch (IOException | SecurityException error) {
                    result.incrementSkipped();
                }
            }
            for (List<FileEntry> identical : sameHash.values()) {
                if (identical.size() < 2) {
                    continue;
                }
                identical.sort(Comparator.comparing(entry -> entry.path.toString()));
                // The first path is the suggested retained copy and is not listed as a duplicate.
                for (int index = 1; index < identical.size(); index++) {
                    FileEntry entry = identical.get(index);
                    result.add(JunkType.DUPLICATE, entry.path.toFile(), entry.size, entry.modified);
                }
            }
        }
    }

    private String sha256(Path path) throws IOException {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] buffer = new byte[64 * 1024];
            try (InputStream input = Files.newInputStream(path)) {
                int read;
                while ((read = input.read(buffer)) != -1) {
                    checkCancelled();
                    digest.update(buffer, 0, read);
                }
            }
            StringBuilder hex = new StringBuilder(64);
            for (byte value : digest.digest()) {
                hex.append(String.format(Locale.ROOT, "%02x", value & 0xff));
            }
            return hex.toString();
        } catch (NoSuchAlgorithmException impossible) {
            throw new IOException("当前系统不支持 SHA-256", impossible);
        }
    }

    private void checkCancelled() throws CancelledException {
        if (cancelled || Thread.currentThread().isInterrupted()) {
            throw new CancelledException();
        }
    }

    private static boolean isTemporary(String name) {
        return name.endsWith(".tmp") || name.endsWith(".temp") || name.endsWith(".cache")
                || name.endsWith(".dmp") || name.equals(".ds_store");
    }

    private static boolean isLog(String name) {
        return name.endsWith(".log") || name.endsWith(".xlog") || name.endsWith(".logcat");
    }

    private static boolean isInsideThumbnailDirectory(Path path, Path root) {
        Path relative = root.relativize(path);
        for (Path part : relative) {
            if (part.toString().equalsIgnoreCase(".thumbnails")) {
                return true;
            }
        }
        return false;
    }

    private static boolean isEmptyDirectory(Path directory) {
        try (java.nio.file.DirectoryStream<Path> entries = Files.newDirectoryStream(directory)) {
            return !entries.iterator().hasNext();
        } catch (IOException | SecurityException error) {
            return false;
        }
    }

    private static final class FileEntry {
        final Path path;
        final long size;
        final long modified;

        FileEntry(Path path, long size, long modified) {
            this.path = path;
            this.size = size;
            this.modified = modified;
        }
    }

    private static final class CancelledException extends IOException {
    }
}
