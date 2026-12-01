package cn.qingcheng.cleaner.core;

import cn.qingcheng.cleaner.model.CleanItem;
import cn.qingcheng.cleaner.model.JunkType;

import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class StorageScannerTest {
    @Rule
    public final TemporaryFolder temporary = new TemporaryFolder();

    @Test
    public void classifiesFilesSkipsProtectedDirectoriesAndFindsExactDuplicates() throws Exception {
        File root = temporary.newFolder("shared");
        write(root, "cache/run.tmp", "abc");
        write(root, "logs/run.log", "1234");
        write(root, "Download/app.apk", "12345");
        write(root, "DCIM/.thumbnails/preview", "123456");
        write(root, "Android/data/com.example/private.tmp", "protected");
        Files.createDirectories(root.toPath().resolve("empty/nested"));
        write(root, "duplicates/a.bin", "same-content");
        write(root, "duplicates/b.bin", "same-content");
        write(root, "duplicates/c.bin", "xxxx-content");
        write(root, "Download/resume.part", "part");

        ScanResult result = new StorageScanner(root, 6, 6, null).scan();

        assertEquals(null, result.getError());
        assertFalse(result.isCancelled());
        assertEquals(1, result.itemsFor(JunkType.TEMP).size());
        assertTrue(result.itemsFor(JunkType.TEMP).get(0).getPath().endsWith("run.tmp"));
        assertEquals(1, result.itemsFor(JunkType.LOG).size());
        assertEquals(1, result.itemsFor(JunkType.APK).size());
        assertEquals(1, result.itemsFor(JunkType.THUMBNAIL).size());
        assertEquals(1, result.itemsFor(JunkType.EMPTY_DIR).size());
        assertEquals(1, result.itemsFor(JunkType.DUPLICATE).size());
        assertTrue(result.itemsFor(JunkType.DUPLICATE).get(0).getPath().endsWith("b.bin"));
        assertEquals(8, result.totalCount());
        assertTrue(result.getSkippedEntries() >= 1);
        assertEquals(result.totalCount(), result.allItems().size());
    }

    @Test
    public void cancellationIsReportedWithoutPublishingPartialResults() throws Exception {
        File root = temporary.newFolder("shared");
        write(root, "one.tmp", "1");
        write(root, "two.tmp", "2");
        StorageScanner scanner = new StorageScanner(root, 50, 1, null);
        scanner.cancel();

        ScanResult result = scanner.scan();

        assertTrue(result.isCancelled());
        assertEquals(0, result.totalCount());
    }

    @Test
    public void symbolicLinkIsNeverFollowedOrClassified() throws Exception {
        File root = temporary.newFolder("shared");
        File outside = temporary.newFile("outside.tmp");
        Files.write(outside.toPath(), "keep".getBytes(StandardCharsets.UTF_8));
        Path link = root.toPath().resolve("link.tmp");
        Files.createSymbolicLink(link, outside.toPath());

        ScanResult result = new StorageScanner(root, 50, 1, null).scan();

        assertEquals(0, result.itemsFor(JunkType.TEMP).size());
        assertTrue(Files.exists(outside.toPath()));
        assertTrue(Files.isSymbolicLink(link));
    }

    @Test
    public void sharedItemAcrossCategoriesIsCountedOnlyOnce() throws Exception {
        File root = temporary.newFolder("shared");
        File file = write(root, "large.tmp", "123456789");
        ScanResult result = new ScanResult(root);
        CleanItem temporaryItem = result.add(JunkType.TEMP, file, file.length(), file.lastModified());
        result.add(JunkType.LARGE, file, file.length(), file.lastModified());
        result.add(JunkType.DUPLICATE, temporaryItem);

        assertEquals(1, result.totalCount());
        assertEquals(1, result.selectedCount());
        assertEquals(file.length(), result.selectedSize());
        assertEquals(1, result.selectedItems().size());
        List<CleanItem> large = result.itemsFor(JunkType.LARGE);
        assertTrue(large.get(0).isSelected());
    }

    private static File write(File root, String relative, String content) throws Exception {
        Path path = root.toPath().resolve(relative);
        Files.createDirectories(path.getParent());
        Files.write(path, content.getBytes(StandardCharsets.UTF_8));
        return path.toFile();
    }
}
