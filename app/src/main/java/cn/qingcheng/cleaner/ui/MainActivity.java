package cn.qingcheng.cleaner.ui;

import android.Manifest;
import android.app.Activity;
import android.app.AlertDialog;
import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.media.MediaScannerConnection;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Environment;
import android.os.Handler;
import android.os.Looper;
import android.os.StatFs;
import android.provider.Settings;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import cn.qingcheng.cleaner.R;
import cn.qingcheng.cleaner.core.CleanEngine;
import cn.qingcheng.cleaner.core.ScanResult;
import cn.qingcheng.cleaner.core.ScanSession;
import cn.qingcheng.cleaner.core.StorageScanner;
import cn.qingcheng.cleaner.model.CleanItem;
import cn.qingcheng.cleaner.model.JunkType;
import cn.qingcheng.cleaner.util.Format;

import java.io.File;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

public final class MainActivity extends Activity {
    private static final int STORAGE_PERMISSION_REQUEST = 41;
    private final ExecutorService executor = Executors.newSingleThreadExecutor();
    private final Handler mainHandler = new Handler(Looper.getMainLooper());
    private SharedPreferences history;
    private StorageScanner activeScanner;
    private Future<?> activeTask;
    private boolean scanning;
    private boolean cleaning;
    private boolean pendingScan;
    private TextView scanProgress;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        history = getSharedPreferences("history", MODE_PRIVATE);
        buildContent();
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (pendingScan && hasStorageAccess() && !scanning) {
            pendingScan = false;
            startScan();
        } else if (!scanning && !cleaning) {
            buildContent();
        }
    }

    @Override
    protected void onDestroy() {
        if (activeScanner != null) {
            activeScanner.cancel();
        }
        if (activeTask != null) {
            activeTask.cancel(true);
        }
        executor.shutdownNow();
        super.onDestroy();
    }

    private void buildContent() {
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(Ui.PAPER);
        Ui.setupWindow(this, root);

        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        scroll.setClipToPadding(false);
        root.addView(scroll, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        LinearLayout content = new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setPadding(Ui.dp(this, 20), Ui.dp(this, 12), Ui.dp(this, 20), Ui.dp(this, 28));
        scroll.addView(content, new ScrollView.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        addHeader(content);
        content.addView(Ui.text(this, "让手机，轻一点。", 29, Ui.TEXT, true),
                Ui.margins(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT,
                        0, Ui.dp(this, 24), 0, 0));
        content.addView(Ui.text(this, "只清理看得见的文件，选择权始终在你。", 14, Ui.MUTED, false),
                Ui.margins(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT,
                        0, Ui.dp(this, 6), 0, Ui.dp(this, 20)));
        addStorageCard(content);
        content.addView(Ui.space(this, 18));
        addCategories(content);
        content.addView(Ui.space(this, 18));
        addCleanControls(content);
        content.addView(Ui.space(this, 20));
        addFooter(content);
        setContentView(root);
    }

    private void addHeader(LinearLayout content) {
        LinearLayout header = new LinearLayout(this);
        header.setGravity(Gravity.CENTER_VERTICAL);
        ImageView logo = new ImageView(this);
        logo.setImageResource(R.drawable.ic_launcher);
        logo.setContentDescription("轻澄图标");
        header.addView(logo, new LinearLayout.LayoutParams(Ui.dp(this, 42), Ui.dp(this, 42)));
        TextView brand = Ui.text(this, "轻澄", 23, Ui.FOREST, true);
        header.addView(brand, Ui.margins(ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT, Ui.dp(this, 10), 0, 0, 0));
        View flexible = new View(this);
        header.addView(flexible, new LinearLayout.LayoutParams(0, 1, 1));
        Button about = Ui.button(this, "清理说明", false);
        about.setTextSize(13);
        about.setMinHeight(Ui.dp(this, 38));
        about.setMinimumHeight(Ui.dp(this, 38));
        about.setOnClickListener(view -> showAbout());
        header.addView(about, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, Ui.dp(this, 40)));
        content.addView(header);
    }

    private void addStorageCard(LinearLayout content) {
        LinearLayout card = Ui.card(this);
        card.setBackground(Ui.round(this, Ui.FOREST, 22));
        card.setPadding(Ui.dp(this, 20), Ui.dp(this, 20), Ui.dp(this, 20), Ui.dp(this, 20));

        LinearLayout titleRow = new LinearLayout(this);
        titleRow.setGravity(Gravity.CENTER_VERTICAL);
        titleRow.addView(Ui.text(this, "内部存储", 15, Ui.WHITE, true),
                new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));
        TextView local = Ui.text(this, "仅在本机运行", 12, Ui.MINT, false);
        local.setGravity(Gravity.CENTER);
        local.setBackground(Ui.round(this, 0x22FFFFFF, 20));
        local.setPadding(Ui.dp(this, 10), Ui.dp(this, 5), Ui.dp(this, 10), Ui.dp(this, 5));
        titleRow.addView(local);
        card.addView(titleRow);

        long total = 0;
        long available = 0;
        try {
            // /data is always readable and shares the internal-storage volume, unlike the
            // scoped shared-storage mount before MANAGE_EXTERNAL_STORAGE is granted.
            StatFs stats = new StatFs(Environment.getDataDirectory().getAbsolutePath());
            total = stats.getTotalBytes();
            available = stats.getAvailableBytes();
        } catch (RuntimeException ignored) {
            // Keep the app usable; the ring simply shows an unknown capacity.
        }
        long used = Math.max(0, total - available);
        float fraction = total > 0 ? Math.min(1f, (float) ((double) used / total)) : 0f;

        LinearLayout statsRow = new LinearLayout(this);
        statsRow.setGravity(Gravity.CENTER_VERTICAL);
        StorageRingView ring = new StorageRingView(this);
        ring.setFraction(fraction);
        statsRow.addView(ring, new LinearLayout.LayoutParams(Ui.dp(this, 132), Ui.dp(this, 132)));
        LinearLayout numbers = new LinearLayout(this);
        numbers.setOrientation(LinearLayout.VERTICAL);
        numbers.setPadding(Ui.dp(this, 14), 0, 0, 0);
        numbers.addView(Ui.text(this, "已使用 " + Format.bytes(used), 20, Ui.WHITE, true));
        TextView totalText = Ui.text(this, "共 " + Format.bytes(total), 13, Ui.MINT, false);
        numbers.addView(totalText, Ui.margins(ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT, 0, Ui.dp(this, 5), 0, 0));
        TextView freeText = Ui.text(this, "剩余 " + Format.bytes(available), 13, Ui.MINT, false);
        numbers.addView(freeText, Ui.margins(ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT, 0, Ui.dp(this, 3), 0, 0));
        statsRow.addView(numbers, new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1));
        card.addView(statsRow, Ui.margins(ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT, 0, Ui.dp(this, 10), 0, Ui.dp(this, 10)));

        ScanResult result = ScanSession.get();
        TextView foundCaption = Ui.text(this,
                scanning ? "正在逐项检查共享存储" : result == null ? "尚未开始扫描" : "本次发现可清理内容",
                12, Ui.MINT, false);
        card.addView(foundCaption);
        TextView foundValue = Ui.text(this,
                scanning ? "请稍候" : Format.bytes(result == null ? 0 : result.totalSize()),
                30, Ui.WHITE, true);
        card.addView(foundValue, Ui.margins(ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT, 0, Ui.dp(this, 2), 0, 0));
        scanProgress = Ui.text(this, scanStatusText(result), 12, Ui.MINT, false);
        card.addView(scanProgress, Ui.margins(ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT, 0, Ui.dp(this, 2), 0, Ui.dp(this, 14)));

        Button scan = Ui.button(this, scanning ? "取消扫描" : hasStorageAccess() ? "开始扫描" : "授权并扫描", false);
        scan.setBackground(Ui.round(this, Ui.MINT, 15));
        scan.setTextColor(Ui.FOREST);
        Ui.setEnabled(scan, !cleaning);
        scan.setOnClickListener(view -> {
            if (scanning) {
                cancelScan();
            } else if (hasStorageAccess()) {
                startScan();
            } else {
                explainStoragePermission();
            }
        });
        card.addView(scan, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, Ui.dp(this, 52)));
        content.addView(card);
    }

    private String scanStatusText(ScanResult result) {
        if (scanning) {
            return "正在准备扫描…";
        }
        if (result == null) {
            return hasStorageAccess() ? "扫描完成后，可先预览再决定" : "需要“所有文件访问”权限才能扫描";
        }
        String status = Format.count(result.totalCount()) + " 项 · 已扫描 "
                + Format.count(result.getScannedFiles()) + " 个文件";
        if (result.getSkippedEntries() > 0) {
            status += " · 跳过 " + Format.count(result.getSkippedEntries()) + " 项";
        }
        return status;
    }

    private void addCategories(LinearLayout content) {
        LinearLayout card = Ui.card(this);
        LinearLayout heading = new LinearLayout(this);
        heading.setGravity(Gravity.CENTER_VERTICAL);
        heading.addView(Ui.text(this, "清理项目", 18, Ui.TEXT, true),
                new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));
        heading.addView(Ui.text(this, "点开可查看路径", 12, Ui.MUTED, false));
        card.addView(heading);
        card.addView(Ui.space(this, 10));

        ScanResult result = ScanSession.get();
        JunkType[] types = JunkType.values();
        for (int index = 0; index < types.length; index++) {
            JunkType type = types[index];
            List<CleanItem> items = result == null ? new ArrayList<>() : result.itemsFor(type);
            LinearLayout row = new LinearLayout(this);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setPadding(0, Ui.dp(this, 10), 0, Ui.dp(this, 10));
            row.setContentDescription(type.getTitle() + "，" + items.size() + " 项");

            TextView badge = Ui.text(this, badgeFor(type), 15,
                    type.isSelectedByDefault() ? Ui.FOREST : Ui.AMBER, true);
            badge.setGravity(Gravity.CENTER);
            badge.setBackground(Ui.round(this,
                    type.isSelectedByDefault() ? Ui.PALE_MINT : 0xFFF7EDDA, 13));
            row.addView(badge, new LinearLayout.LayoutParams(Ui.dp(this, 44), Ui.dp(this, 44)));

            LinearLayout labels = new LinearLayout(this);
            labels.setOrientation(LinearLayout.VERTICAL);
            labels.setPadding(Ui.dp(this, 12), 0, Ui.dp(this, 8), 0);
            labels.addView(Ui.text(this, type.getTitle(), 15, Ui.TEXT, true));
            labels.addView(Ui.text(this, type.getDescription(), 11, Ui.MUTED, false));
            row.addView(labels, new LinearLayout.LayoutParams(0,
                    ViewGroup.LayoutParams.WRAP_CONTENT, 1));

            LinearLayout amounts = new LinearLayout(this);
            amounts.setOrientation(LinearLayout.VERTICAL);
            TextView size = Ui.text(this, result == null ? "—" : Format.bytes(result.sizeOf(items)),
                    14, items.isEmpty() ? Ui.MUTED : Ui.FOREST, true);
            size.setGravity(Gravity.END);
            amounts.addView(size);
            TextView count = Ui.text(this, result == null ? "待扫描" : items.size() + " 项 ›",
                    11, Ui.MUTED, false);
            count.setGravity(Gravity.END);
            amounts.addView(count);
            row.addView(amounts, new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT));

            if (!items.isEmpty() && !scanning && !cleaning) {
                row.setOnClickListener(view -> openDetails(type));
                row.setBackground(Ui.outlined(this, Color.TRANSPARENT, Color.TRANSPARENT, 12));
            } else {
                row.setAlpha(result == null ? 0.55f : 0.75f);
            }
            card.addView(row);
            if (index < types.length - 1) {
                card.addView(Ui.divider(this));
            }
        }
        content.addView(card);
    }

    private void addCleanControls(LinearLayout content) {
        ScanResult result = ScanSession.get();
        int count = result == null ? 0 : result.selectedCount();
        long size = result == null ? 0 : result.selectedSize();
        TextView summary = Ui.text(this,
                result == null ? "扫描后默认仅勾选临时文件、日志和空目录"
                        : "已选 " + count + " 项 · " + Format.bytes(size) + "，删除后无法恢复",
                12, Ui.MUTED, false);
        summary.setGravity(Gravity.CENTER);
        content.addView(summary);
        Button clean = Ui.button(this,
                cleaning ? "正在安全清理…" : count == 0 ? "尚未选择文件" : "清理已选 · " + Format.bytes(size), true);
        clean.setBackground(Ui.round(this, Ui.FOREST, 16));
        Ui.setEnabled(clean, result != null && count > 0 && !scanning && !cleaning);
        clean.setOnClickListener(view -> confirmClean());
        content.addView(clean, Ui.margins(ViewGroup.LayoutParams.MATCH_PARENT, Ui.dp(this, 54),
                0, Ui.dp(this, 10), 0, 0));
    }

    private void addFooter(LinearLayout content) {
        LinearLayout historyCard = new LinearLayout(this);
        historyCard.setOrientation(LinearLayout.VERTICAL);
        historyCard.setPadding(Ui.dp(this, 18), Ui.dp(this, 16), Ui.dp(this, 18), Ui.dp(this, 16));
        historyCard.setBackground(Ui.round(this, Ui.PALE_MINT, 18));
        historyCard.addView(Ui.text(this,
                "累计释放 " + Format.bytes(history.getLong("freed_bytes", 0)),
                16, Ui.FOREST, true));
        long lastClean = history.getLong("last_clean", 0);
        historyCard.addView(Ui.text(this,
                lastClean == 0 ? "没有账号、广告和云端上传，清理记录只保存在本机。"
                        : "上次清理 " + Format.date(lastClean) + " · 记录仅保存在本机",
                12, Ui.MUTED, false), Ui.margins(ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT, 0, Ui.dp(this, 4), 0, 0));
        content.addView(historyCard);
        TextView boundary = Ui.text(this,
                "不访问其他应用私有数据 · 不绕过 Android/data 限制 · 不包含 Root 清理",
                11, Ui.MUTED, false);
        boundary.setGravity(Gravity.CENTER);
        content.addView(boundary, Ui.margins(ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT, 0, Ui.dp(this, 18), 0, 0));
    }

    private void openDetails(JunkType type) {
        Intent intent = new Intent(this, DetailActivity.class);
        intent.putExtra(DetailActivity.EXTRA_TYPE, type.name());
        startActivity(intent);
    }

    private void startScan() {
        if (scanning || cleaning || !hasStorageAccess()) {
            return;
        }
        ScanSession.clear();
        scanning = true;
        buildContent();
        activeScanner = new StorageScanner(Environment.getExternalStorageDirectory(), count ->
                mainHandler.post(() -> {
                    if (scanning && scanProgress != null) {
                        scanProgress.setText(getString(R.string.scan_progress, Format.count(count)));
                    }
                }));
        activeTask = executor.submit(() -> {
            ScanResult result = activeScanner.scan();
            mainHandler.post(() -> {
                if (isDestroyed()) {
                    return;
                }
                scanning = false;
                activeScanner = null;
                activeTask = null;
                if (result.isCancelled()) {
                    ScanSession.clear();
                    buildContent();
                    Toast.makeText(this, "扫描已取消", Toast.LENGTH_SHORT).show();
                    return;
                }
                if (result.getError() != null) {
                    ScanSession.clear();
                    buildContent();
                    new AlertDialog.Builder(this)
                            .setTitle("暂时无法完成扫描")
                            .setMessage("请确认已允许“所有文件访问”，然后重试。\n\n系统信息：" + result.getError())
                            .setPositiveButton("知道了", null)
                            .show();
                    return;
                }
                ScanSession.set(result);
                buildContent();
                Toast.makeText(this, "发现 " + result.totalCount() + " 项，可逐类预览",
                        Toast.LENGTH_LONG).show();
            });
        });
    }

    private void cancelScan() {
        if (activeScanner != null) {
            activeScanner.cancel();
        }
        if (activeTask != null) {
            activeTask.cancel(true);
        }
        if (scanProgress != null) {
            scanProgress.setText("正在取消，等待当前文件校验完成…");
        }
    }

    private void confirmClean() {
        ScanResult result = ScanSession.get();
        if (result == null || result.selectedCount() == 0 || cleaning) {
            return;
        }
        new AlertDialog.Builder(this)
                .setTitle("确认永久删除？")
                .setMessage("将删除已勾选的 " + result.selectedCount() + " 项，释放约 "
                        + Format.bytes(result.selectedSize()) + "。\n\n文件不会进入回收站，删除后无法恢复。大文件、安装包和重复文件请确认路径无误。")
                .setNegativeButton("再检查一下", null)
                .setPositiveButton("确认删除", (dialog, which) -> cleanSelected())
                .show();
    }

    private void cleanSelected() {
        ScanResult session = ScanSession.get();
        if (session == null) {
            return;
        }
        List<CleanItem> selected = session.selectedItems();
        cleaning = true;
        buildContent();
        executor.submit(() -> {
            CleanEngine.Result cleanResult = CleanEngine.clean(session.getRoot(), selected);
            for (String path : cleanResult.getDeletedPaths()) {
                MediaScannerConnection.scanFile(this, new String[]{path}, null, null);
            }
            mainHandler.post(() -> {
                if (isDestroyed()) {
                    return;
                }
                cleaning = false;
                session.removePaths(cleanResult.getDeletedPaths());
                if (cleanResult.getFreedBytes() > 0) {
                    history.edit()
                            .putLong("freed_bytes", saturatedAdd(history.getLong("freed_bytes", 0),
                                    cleanResult.getFreedBytes()))
                            .putLong("last_clean", System.currentTimeMillis())
                            .apply();
                }
                buildContent();
                String message = "已删除 " + cleanResult.getDeletedCount() + " 项，释放 "
                        + Format.bytes(cleanResult.getFreedBytes()) + "。";
                if (cleanResult.getFailedCount() > 0) {
                    message += "\n\n" + cleanResult.getFailedCount()
                            + " 项未删除：文件可能已变化、受系统保护或不再为空。可重新扫描后再试。";
                }
                new AlertDialog.Builder(this)
                        .setTitle(cleanResult.getFailedCount() == 0 ? "清理完成" : "清理完成，部分跳过")
                        .setMessage(message)
                        .setPositiveButton("完成", null)
                        .show();
            });
        });
    }

    private boolean hasStorageAccess() {
        if (Build.VERSION.SDK_INT >= 30) {
            return Environment.isExternalStorageManager();
        }
        return checkSelfPermission(Manifest.permission.READ_EXTERNAL_STORAGE) == PackageManager.PERMISSION_GRANTED
                && checkSelfPermission(Manifest.permission.WRITE_EXTERNAL_STORAGE) == PackageManager.PERMISSION_GRANTED;
    }

    private void explainStoragePermission() {
        new AlertDialog.Builder(this)
                .setTitle("授权后才能扫描")
                .setMessage("轻澄需要“所有文件访问”权限来查找共享存储中的垃圾文件。授权只用于本机扫描与删除，不会上传文件。\n\n安卓 11 及以上仍不能访问其他应用私有目录，也会跳过 Android/data 和 Android/obb。")
                .setNegativeButton("取消", null)
                .setPositiveButton("去系统设置", (dialog, which) -> requestStorageAccess())
                .show();
    }

    private void requestStorageAccess() {
        pendingScan = true;
        if (Build.VERSION.SDK_INT >= 30) {
            try {
                Intent intent = new Intent(Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION);
                intent.setData(Uri.parse("package:" + getPackageName()));
                startActivity(intent);
            } catch (ActivityNotFoundException error) {
                startActivity(new Intent(Settings.ACTION_MANAGE_ALL_FILES_ACCESS_PERMISSION));
            }
        } else {
            requestPermissions(new String[]{Manifest.permission.READ_EXTERNAL_STORAGE,
                    Manifest.permission.WRITE_EXTERNAL_STORAGE}, STORAGE_PERMISSION_REQUEST);
        }
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode != STORAGE_PERMISSION_REQUEST) {
            return;
        }
        pendingScan = false;
        if (hasStorageAccess()) {
            startScan();
        } else {
            Toast.makeText(this, "未获得存储权限，暂时无法扫描", Toast.LENGTH_LONG).show();
        }
    }

    private void showAbout() {
        new AlertDialog.Builder(this)
                .setTitle("轻澄 1.0 · 清理说明")
                .setMessage("可清理内容\n临时文件、日志、空目录、缩略图缓存、APK 安装包、50 MB 以上大文件，以及经 SHA-256 校验的重复文件。\n\n安全规则\n仅临时文件、日志和空目录默认勾选；其他项目需手动选择。重复文件每组保留一份不列入待删项。删除前会校验文件是否变化，所有删除均需你确认。\n\n系统边界\n无法直接清理其他应用私有缓存，不绕过 Android/data 与 Android/obb 限制，不使用 Root、无障碍自动点击或云端上传。部分系统目录会跳过。\n\n隐私\n应用未申请联网权限，无广告、无统计、无后台服务，记录只保存在本机。")
                .setPositiveButton("知道了", null)
                .show();
    }

    private static String badgeFor(JunkType type) {
        switch (type) {
            case TEMP:
                return "临";
            case LOG:
                return "志";
            case EMPTY_DIR:
                return "空";
            case THUMBNAIL:
                return "图";
            case APK:
                return "包";
            case LARGE:
                return "大";
            case DUPLICATE:
            default:
                return "复";
        }
    }

    private static long saturatedAdd(long left, long right) {
        if (right > 0 && left > Long.MAX_VALUE - right) {
            return Long.MAX_VALUE;
        }
        return left + right;
    }
}
