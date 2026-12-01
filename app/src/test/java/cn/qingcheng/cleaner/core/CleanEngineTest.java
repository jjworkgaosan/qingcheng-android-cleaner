package cn.qingcheng.cleaner.core;

import cn.qingcheng.cleaner.model.CleanItem;

import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.BasicFileAttributes;
import java.util.Arrays;
import java.util.Collections;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class CleanEngineTest {
    @Rule
    public final TemporaryFolder temporary = new TemporaryFolder();

    @Test
    public void duplicateReferencesAreDeletedOnlyOnce() throws Exception {
        File root = temporary.newFolder("shared");
        File file = new File(root, "one.tmp");
        Files.write(file.toPath(), "123456".getBytes(StandardCharsets.UTF_8));
        CleanItem item = snapshot(file, true);

        CleanEngine.Result result = CleanEngine.clean(root, Arrays.asList(item, item));

        assertEquals(1, result.getDeletedCount());
        assertEquals(0, result.getFailedCount());
        assertEquals(6, result.getFreedBytes());
        assertFalse(file.exists());
    }

    @Test
    public void outsideRootAndSymbolicLinkAreRejected() throws Exception {
        File root = temporary.newFolder("shared");
        File outside = temporary.newFile("outside.tmp");
        Files.write(outside.toPath(), "keep".getBytes(StandardCharsets.UTF_8));
        Path link = root.toPath().resolve("link.tmp");
        Files.createSymbolicLink(link, outside.toPath());

        CleanEngine.Result outsideResult = CleanEngine.clean(root,
                Collections.singletonList(snapshot(outside, true)));
        CleanEngine.Result linkResult = CleanEngine.clean(root,
                Collections.singletonList(snapshot(link.toFile(), true)));

        assertEquals(1, outsideResult.getFailedCount());
        assertEquals(1, linkResult.getFailedCount());
        assertTrue(outside.exists());
        assertTrue(Files.isSymbolicLink(link));
    }

    @Test
    public void symbolicLinkDirectoryAncestorIsRejected() throws Exception {
        File root = temporary.newFolder("shared");
        File outside = temporary.newFolder("outside");
        File target = new File(outside, "target.tmp");
        Files.write(target.toPath(), "keep".getBytes(StandardCharsets.UTF_8));
        Path link = root.toPath().resolve("linked");
        Files.createSymbolicLink(link, outside.toPath());
        BasicFileAttributes attributes = Files.readAttributes(target.toPath(), BasicFileAttributes.class);
        CleanItem alias = new CleanItem(link.resolve("target.tmp").toFile(), attributes.size(),
                attributes.lastModifiedTime().toMillis(), true);

        CleanEngine.Result result = CleanEngine.clean(root,
                Collections.singletonList(alias));

        assertEquals(1, result.getFailedCount());
        assertTrue(target.exists());
    }

    @Test
    public void regularFileReplacedByEmptyDirectoryIsSkipped() throws Exception {
        File root = temporary.newFolder("shared");
        File file = new File(root, "swapped");
        Files.write(file.toPath(), new byte[0]);
        CleanItem item = snapshot(file, true);
        assertTrue(file.delete());
        assertTrue(file.mkdir());

        CleanEngine.Result result = CleanEngine.clean(root, Collections.singletonList(item));

        assertEquals(1, result.getFailedCount());
        assertTrue(file.isDirectory());
    }

    @Test
    public void changedFileIsSkippedInsteadOfDeleted() throws Exception {
        File root = temporary.newFolder("shared");
        File file = new File(root, "changing.tmp");
        Files.write(file.toPath(), "before".getBytes(StandardCharsets.UTF_8));
        CleanItem item = snapshot(file, true);
        Files.write(file.toPath(), "after-change".getBytes(StandardCharsets.UTF_8));

        CleanEngine.Result result = CleanEngine.clean(root, Collections.singletonList(item));

        assertEquals(0, result.getDeletedCount());
        assertEquals(1, result.getFailedCount());
        assertTrue(file.exists());
    }

    @Test
    public void onlyActuallyEmptyDirectoryCanBeDeleted() throws Exception {
        File root = temporary.newFolder("shared");
        File directory = new File(root, "empty");
        assertTrue(directory.mkdir());
        File child = new File(directory, "new.txt");
        Files.write(child.toPath(), "new".getBytes(StandardCharsets.UTF_8));
        CleanItem item = snapshot(directory, true);

        CleanEngine.Result nonEmpty = CleanEngine.clean(root, Collections.singletonList(item));
        assertEquals(1, nonEmpty.getFailedCount());
        assertTrue(directory.exists());

        assertTrue(child.delete());
        CleanEngine.Result empty = CleanEngine.clean(root, Collections.singletonList(item));
        assertEquals(1, empty.getDeletedCount());
        assertFalse(directory.exists());
    }

    @Test
    public void unselectedItemIsNotDeleted() throws Exception {
        File root = temporary.newFolder("shared");
        File file = new File(root, "keep.tmp");
        Files.write(file.toPath(), "keep".getBytes(StandardCharsets.UTF_8));

        CleanEngine.Result result = CleanEngine.clean(root,
                Collections.singletonList(snapshot(file, false)));

        assertEquals(0, result.getDeletedCount());
        assertTrue(file.exists());
    }

    private static CleanItem snapshot(File file, boolean selected) throws Exception {
        BasicFileAttributes attributes = Files.readAttributes(file.toPath(), BasicFileAttributes.class);
        return new CleanItem(file, attributes.isRegularFile() ? attributes.size() : 0,
                attributes.lastModifiedTime().toMillis(), selected);
    }
}
