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
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.FrameLayout;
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
        FrameLayout root = new FrameLayout(this);
        root.setBackgroundColor(Ui.PAPER);
        root.setClipChildren(false);
        Ui.setupWindow(this, root);

        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        scroll.setClipToPadding(false);
        scroll.setVerticalScrollBarEnabled(false);
        root.addView(scroll, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        LinearLayout content = new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setPadding(Ui.dp(this, 18), Ui.dp(this, 4),
                Ui.dp(this, 18), Ui.dp(this, 150));
        scroll.addView(content, new ScrollView.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        addHeader(content);
        addHero(content);
        addCategoryHeading(content);
        addCategories(content);
        addPrivacyNote(content);
        setContentView(root);
        addBottomBar(root);
    }

    private void addHeader(LinearLayout content) {
        LinearLayout header = new LinearLayout(this);
        header.setGravity(Gravity.CENTER_VERTICAL);
        header.setPadding(0, Ui.dp(this, 6), 0, Ui.dp(this, 12));

        ImageView brandIcon = new ImageView(this);
        brandIcon.setImageResource(R.drawable.ic_brand);
        header.addView(brandIcon, new LinearLayout.LayoutParams(
                Ui.dp(this, 34), Ui.dp(this, 34)));

        LinearLayout titles = new LinearLayout(this);
        titles.setOrientation(LinearLayout.VERTICAL);
        titles.setPadding(Ui.dp(this, 9), 0, 0, 0);
        titles.addView(Ui.text(this, "轻澄", 19, Ui.TEXT, true));
        titles.addView(Ui.text(this, "看得见才删", 10.5f, Ui.FAINT, false));
        header.addView(titles, new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1));

        TextView about = Ui.text(this, "关于", 13, Ui.MUTED, false);
        about.setGravity(Gravity.CENTER);
        about.setPadding(Ui.dp(this, 14), Ui.dp(this, 8), Ui.dp(this, 4), Ui.dp(this, 8));
        about.setOnClickListener(view -> showAbout());
        header.addView(about);
        content.addView(header);
    }

    private void addHero(LinearLayout content) {
        ScanResult result = ScanSession.get();
        long total = 0;
        long available = 0;
        try {
            // /data is always readable and shares the internal-storage volume, unlike the
            // scoped shared-storage mount before MANAGE_EXTERNAL_STORAGE is granted.
            StatFs stats = new StatFs(Environment.getDataDirectory().getAbsolutePath());
            total = stats.getTotalBytes();
            available = stats.getAvailableBytes();
        } catch (RuntimeException ignored) {
            // Keep the app usable; the card simply shows an unknown capacity.
        }
        long used = Math.max(0, total - available);
        float fraction = total > 0 ? Math.min(1f, (float) ((double) used / total)) : 0f;

        LinearLayout hero = new LinearLayout(this);
        hero.setOrientation(LinearLayout.VERTICAL);
        hero.setPadding(Ui.dp(this, 19), Ui.dp(this, 17), Ui.dp(this, 19), Ui.dp(this, 16));
        hero.setBackground(Ui.gradient(this, Ui.FOREST_SOFT, Ui.FOREST_DEEP, 26));
        Ui.elevate(hero, 5);

        LinearLayout topRow = new LinearLayout(this);
        topRow.setGravity(Gravity.CENTER_VERTICAL);
        topRow.addView(Ui.pill(this, "内部存储", 0x1FFFFFFF, Ui.LIME));
        topRow.addView(new View(this), new LinearLayout.LayoutParams(0, 1, 1));
        topRow.addView(Ui.text(this, "只在本机", 11, 0xB3D9E8E0, false));
        hero.addView(topRow);

        hero.addView(Ui.space(this, 12));

        LinearLayout statsRow = new LinearLayout(this);
        statsRow.setGravity(Gravity.CENTER_VERTICAL);

        LinearLayout numbers = new LinearLayout(this);
        numbers.setOrientation(LinearLayout.VERTICAL);
        TextView free = Ui.text(this, total > 0 ? Format.bytes(available) : "读取中", 30, Ui.WHITE, true);
        numbers.addView(free);
        numbers.addView(Ui.text(this, total > 0 ? "共 " + Format.bytes(total) : "正在读取容量",
                11.5f, Ui.MINT, false), Ui.margins(ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT, 0, Ui.dp(this, 2), 0, Ui.dp(this, 12)));

        LinearLayout bar = new LinearLayout(this);
        bar.setOrientation(LinearLayout.HORIZONTAL);
        bar.setBackground(Ui.round(this, 0x26FFFFFF, 6));
        View filled = new View(this);
        filled.setBackground(Ui.round(this, Ui.LIME, 6));
        View rest = new View(this);
        bar.addView(filled, new LinearLayout.LayoutParams(0, Ui.dp(this, 5),
                Math.max(fraction, 0.004f)));
        bar.addView(rest, new LinearLayout.LayoutParams(0, Ui.dp(this, 5),
                Math.max(1f - fraction, 0.004f)));
        numbers.addView(bar, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, Ui.dp(this, 5)));
        numbers.addView(Ui.text(this, "已占用 " + Format.bytes(used), 11, 0xA6CBD8CE, false),
                Ui.margins(ViewGroup.LayoutParams.WRAP_CONTENT,
                        ViewGroup.LayoutParams.WRAP_CONTENT, 0, Ui.dp(this, 7), 0, 0));
        statsRow.addView(numbers, new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1));

        StorageRingView ring = new StorageRingView(this);
        ring.setFraction(fraction);
        LinearLayout ringHolder = new LinearLayout(this);
        ringHolder.setGravity(Gravity.CENTER);
        ringHolder.addView(ring, new LinearLayout.LayoutParams(
                Ui.dp(this, 104), Ui.dp(this, 104)));
        statsRow.addView(ringHolder);
        hero.addView(statsRow);

        View line = new View(this);
        line.setBackgroundColor(0x1FFFFFFF);
        hero.addView(line, Ui.margins(ViewGroup.LayoutParams.MATCH_PARENT,
                Ui.dp(this, 1), 0, Ui.dp(this, 14), 0, 0));

        LinearLayout actionRow = new LinearLayout(this);
        actionRow.setGravity(Gravity.CENTER_VERTICAL);
        actionRow.setPadding(0, Ui.dp(this, 14), 0, 0);

        LinearLayout found = new LinearLayout(this);
        found.setOrientation(LinearLayout.VERTICAL);
        found.addView(Ui.text(this, scanning ? "正在翻文件" : "可以清理", 11, 0xA6CBD8CE, false));
        String bigValue = scanning ? "稍等"
                : result == null ? "—" : Format.bytes(result.totalSize());
        TextView foundValue = Ui.text(this, bigValue, 21, Ui.LIME, true);
        found.addView(foundValue, Ui.margins(ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT, 0, Ui.dp(this, 1), 0, 0));
        scanProgress = Ui.text(this, scanStatusText(result), 10.5f, 0x99C2D4CB, false);
        scanProgress.setSingleLine(true);
        found.addView(scanProgress);
        actionRow.addView(found, new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1));

        Button scan = Ui.button(this, scanning ? "取消" : hasStorageAccess() ? "开始扫描" : "去授权", false);
        scan.setTextSize(14);
        scan.setBackground(Ui.round(this, Ui.LIME, 14));
        scan.setTextColor(Ui.FOREST_DEEP);
        scan.setMinHeight(Ui.dp(this, 44));
        scan.setMinimumHeight(Ui.dp(this, 44));
        scan.setPadding(Ui.dp(this, 20), 0, Ui.dp(this, 20), 0);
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
        actionRow.addView(scan, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, Ui.dp(this, 44)));
        hero.addView(actionRow);

        content.addView(hero, Ui.margins(ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT, 0, 0, 0, 0));
    }

    private String scanStatusText(ScanResult result) {
        if (scanning) {
            return "正在逐个检查";
        }
        if (result == null) {
            return hasStorageAccess() ? "还没扫过" : "要先给权限";
        }
        String status = result.totalCount() + " 项";
        if (result.getSkippedEntries() > 0) {
            status += "，另有 " + result.getSkippedEntries() + " 项没权限看";
        }
        return status;
    }

    private void addCategoryHeading(LinearLayout content) {
        LinearLayout row = new LinearLayout(this);
        row.setGravity(Gravity.BOTTOM);
        row.setPadding(Ui.dp(this, 4), Ui.dp(this, 22), Ui.dp(this, 4), Ui.dp(this, 10));
        row.addView(Ui.text(this, "清理项目", 16, Ui.TEXT, true),
                new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));
        row.addView(Ui.text(this, "点开能看文件路径", 10.5f, Ui.FAINT, false));
        content.addView(row);
    }

    private void addCategories(LinearLayout content) {
        LinearLayout card = Ui.card(this);
        card.setPadding(Ui.dp(this, 6), Ui.dp(this, 6), Ui.dp(this, 6), Ui.dp(this, 6));
        Ui.elevate(card, 2);

        ScanResult result = ScanSession.get();
        JunkType[] types = JunkType.values();
        for (int index = 0; index < types.length; index++) {
            JunkType type = types[index];
            List<CleanItem> items = result == null ? new ArrayList<>() : result.itemsFor(type);
            boolean clickable = !items.isEmpty() && !scanning && !cleaning;

            LinearLayout row = new LinearLayout(this);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setPadding(Ui.dp(this, 10), Ui.dp(this, 9),
                    Ui.dp(this, 10), Ui.dp(this, 9));
            row.setContentDescription(type.getTitle() + "，" + items.size() + " 项");
            if (clickable) {
                row.setBackground(selectableBackground());
                row.setOnClickListener(view -> openDetails(type));
            }

            boolean warn = !type.isSelectedByDefault();
            row.addView(Ui.iconBox(this, type.getIconRes(),
                    warn ? Ui.AMBER : Ui.FOREST,
                    warn ? Ui.PALE_AMBER : Ui.PALE_MINT,
                    Ui.dp(this, 42)), new LinearLayout.LayoutParams(
                    Ui.dp(this, 42), Ui.dp(this, 42)));

            LinearLayout labels = new LinearLayout(this);
            labels.setOrientation(LinearLayout.VERTICAL);
            labels.setPadding(Ui.dp(this, 12), 0, Ui.dp(this, 6), 0);
            labels.addView(Ui.text(this, type.getTitle(), 14.5f, Ui.TEXT, true));
            TextView description = Ui.text(this, type.getDescription(), 10.5f, Ui.MUTED, false);
            description.setSingleLine(true);
            labels.addView(description, Ui.margins(ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT, 0, Ui.dp(this, 1), 0, 0));
            row.addView(labels, new LinearLayout.LayoutParams(0,
                    ViewGroup.LayoutParams.WRAP_CONTENT, 1));

            LinearLayout amounts = new LinearLayout(this);
            amounts.setOrientation(LinearLayout.VERTICAL);
            amounts.setGravity(Gravity.END);
            TextView size = Ui.text(this, result == null ? "" : Format.bytes(result.sizeOf(items)),
                    13.5f, items.isEmpty() ? Ui.FAINT : Ui.TEXT, true);
            size.setGravity(Gravity.END);
            amounts.addView(size);
            TextView count = Ui.text(this,
                    scanning ? "扫描中" : result == null ? "未扫描"
                            : items.isEmpty() ? "没有" : items.size() + " 项",
                    10.5f, Ui.FAINT, false);
            count.setGravity(Gravity.END);
            amounts.addView(count);
            row.addView(amounts);
            card.addView(row);

            if (index < types.length - 1) {
                card.addView(Ui.divider(this, Ui.dp(this, 64)));
            }
        }
        content.addView(card);
    }

    private void addPrivacyNote(LinearLayout content) {
        LinearLayout tags = new LinearLayout(this);
        tags.setGravity(Gravity.CENTER);
        tags.addView(Ui.pill(this, "不联网", Ui.PALE_MINT, Ui.FOREST_SOFT));
        tags.addView(Ui.pill(this, "不上传", Ui.PALE_MINT, Ui.FOREST_SOFT),
                Ui.margins(ViewGroup.LayoutParams.WRAP_CONTENT,
                        ViewGroup.LayoutParams.WRAP_CONTENT, Ui.dp(this, 6), 0, 0, 0));
        tags.addView(Ui.pill(this, "不用 Root", Ui.PALE_MINT, Ui.FOREST_SOFT),
                Ui.margins(ViewGroup.LayoutParams.WRAP_CONTENT,
                        ViewGroup.LayoutParams.WRAP_CONTENT, Ui.dp(this, 6), 0, 0, 0));
        content.addView(tags, Ui.margins(ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT, 0, Ui.dp(this, 18), 0, 0));

        long freed = history.getLong("freed_bytes", 0);
        long lastClean = history.getLong("last_clean", 0);
        String caption = freed > 0
                ? "到现在一共清了 " + Format.bytes(freed)
                + (lastClean == 0 ? "" : "，上次是 " + Format.shortDate(lastClean))
                : "还没清理过，先扫一遍看看。";
        TextView note = Ui.text(this, caption, 10.5f, Ui.FAINT, false);
        note.setGravity(Gravity.CENTER);
        content.addView(note, Ui.margins(ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT, 0, Ui.dp(this, 10), 0, 0));
    }

    private void addBottomBar(FrameLayout root) {
        ScanResult result = ScanSession.get();
        int count = result == null ? 0 : result.selectedCount();
        long size = result == null ? 0 : result.selectedSize();

        LinearLayout bar = new LinearLayout(this);
        bar.setGravity(Gravity.CENTER_VERTICAL);
        bar.setBackground(Ui.round(this, Ui.WHITE, 24));
        bar.setPadding(Ui.dp(this, 18), Ui.dp(this, 12), Ui.dp(this, 12), Ui.dp(this, 12));
        bar.setElevation(Ui.dp(this, 12));

        LinearLayout summary = new LinearLayout(this);
        summary.setOrientation(LinearLayout.VERTICAL);
        boolean ready = result != null && count > 0 && !scanning && !cleaning;
        TextView amount = Ui.text(this,
                scanning ? "正在扫描" : result == null ? "还没扫描"
                        : count == 0 ? "没有选中" : Format.bytes(size),
                18, ready ? Ui.FOREST : Ui.FAINT, true);
        summary.addView(amount);
        String detail;
        if (scanning) {
            detail = "可以随时取消";
        } else if (result == null) {
            detail = "扫完再决定删什么";
        } else if (count == 0) {
            detail = "去分类里挑几项";
        } else {
            detail = "已选 " + count + " 项";
        }
        summary.addView(Ui.text(this, detail, 10.5f, Ui.MUTED, false));
        bar.addView(summary, new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1));

        Button clean = Ui.button(this,
                cleaning ? "清理中" : count == 0 ? "清理" : "清掉这 " + count + " 项", true);
        clean.setTextSize(14.5f);
        clean.setMinHeight(Ui.dp(this, 48));
        clean.setMinimumHeight(Ui.dp(this, 48));
        clean.setPadding(Ui.dp(this, 20), 0, Ui.dp(this, 20), 0);
        // Keep the disabled state clean instead of a washed-out dark green.
        clean.setBackground(Ui.round(this, ready ? Ui.FOREST : 0xFFE7ECE6, 16));
        clean.setTextColor(ready ? Ui.WHITE : 0xFFA2AEA7);
        clean.setEnabled(ready);
        clean.setOnClickListener(view -> confirmClean());
        bar.addView(clean, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, Ui.dp(this, 48)));

        FrameLayout.LayoutParams params = new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        params.gravity = Gravity.BOTTOM;
        params.setMargins(Ui.dp(this, 16), 0, Ui.dp(this, 16), Ui.dp(this, 12));
        root.addView(bar, params);
    }

    private android.graphics.drawable.Drawable selectableBackground() {
        TypedValue value = new TypedValue();
        getTheme().resolveAttribute(android.R.attr.selectableItemBackground, value, true);
        android.graphics.drawable.Drawable drawable = getDrawable(value.resourceId);
        if (drawable == null) {
            return null;
        }
        // Each row needs its own ripple state, otherwise pressing one row lights up several.
        android.graphics.drawable.Drawable.ConstantState state = drawable.getConstantState();
        return state == null ? drawable : state.newDrawable().mutate();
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
                    Toast.makeText(this, "扫描停了，什么都没删", Toast.LENGTH_SHORT).show();
                    return;
                }
                if (result.getError() != null) {
                    ScanSession.clear();
                    buildContent();
                    new AlertDialog.Builder(this)
                            .setTitle("这次没扫成")
                            .setMessage("多半是权限被收回了，或者存储正忙。\n\n系统给的提示："
                                    + result.getError())
                            .setPositiveButton("知道了", null)
                            .show();
                    return;
                }
                ScanSession.set(result);
                buildContent();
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
            scanProgress.setText("正在停，等当前文件检查完");
        }
    }

    private void confirmClean() {
        ScanResult result = ScanSession.get();
        if (result == null || result.selectedCount() == 0 || cleaning) {
            return;
        }
        StringBuilder message = new StringBuilder();
        message.append("删掉之后就找不回来了，回收站里也没有。\n\n");
        int risky = result.selectedRiskyCount();
        if (risky > 0) {
            message.append("里面还有 ").append(risky)
                    .append(" 项大文件或安装包，建议先去分类页看一眼路径。\n\n");
        }
        message.append("一共 ").append(Format.bytes(result.selectedSize())).append("。");

        new AlertDialog.Builder(this)
                .setTitle("删掉这 " + result.selectedCount() + " 项？")
                .setMessage(message.toString())
                .setNegativeButton("再看看", null)
                .setPositiveButton("删吧", (dialog, which) -> cleanSelected())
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
                StringBuilder message = new StringBuilder();
                message.append("删掉 ").append(cleanResult.getDeletedCount()).append(" 项，腾出 ")
                        .append(Format.bytes(cleanResult.getFreedBytes())).append("。");
                if (cleanResult.getFailedCount() > 0) {
                    message.append("\n\n有 ").append(cleanResult.getFailedCount())
                            .append(" 项没删成，可能正被别的应用占着，或者刚被改过。下次扫描还能看到它们。");
                }
                new AlertDialog.Builder(this)
                        .setTitle(cleanResult.getFailedCount() == 0
                                ? "清好了，腾出 " + Format.bytes(cleanResult.getFreedBytes())
                                : "清了一部分")
                        .setMessage(message.toString())
                        .setPositiveButton("好", null)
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
                .setTitle("得先开个权限")
                .setMessage("安卓 11 以后，只有清理类应用能拿到「所有文件访问」。轻澄用它来看 Download、相册缓存这些地方堆了什么。\n\n权限只在这台手机上用，文件不会传出去。扫完想删什么，还是你自己勾。\n\n点「去设置」，把开关打开再回来，会自动开始扫描。")
                .setNegativeButton("先不扫", null)
                .setPositiveButton("去设置", (dialog, which) -> requestStorageAccess())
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
            Toast.makeText(this, "没给权限，那就先不扫了", Toast.LENGTH_LONG).show();
        }
    }

    private void showAbout() {
        new AlertDialog.Builder(this)
                .setTitle("轻澄 1.0.0")
                .setMessage("能清什么\n临时文件、日志、空文件夹、缩略图、下载的安装包、50 MB 以上的大文件，还有内容完全相同的重复文件（每组留一份）。\n\n"
                        + "默认勾了什么\n只勾临时文件、日志和空文件夹。大文件和安装包得你自己点。\n\n"
                        + "删得掉吗\n删除前会再看一眼文件有没有变过，变了就跳过。符号链接不碰，Android/data 和 Android/obb 不碰。\n\n"
                        + "关于隐私\n没有联网权限，没有广告和统计，也不开后台服务。清理记录只存在这台手机上。")
                .setPositiveButton("好", null)
                .show();
    }

    private static long saturatedAdd(long left, long right) {
        if (right > 0 && left > Long.MAX_VALUE - right) {
            return Long.MAX_VALUE;
        }
        return left + right;
    }
}
