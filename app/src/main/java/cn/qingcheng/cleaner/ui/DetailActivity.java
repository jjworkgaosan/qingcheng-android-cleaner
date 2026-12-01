package cn.qingcheng.cleaner.ui;

import android.app.Activity;
import android.graphics.Color;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.TextView;

import cn.qingcheng.cleaner.R;
import cn.qingcheng.cleaner.core.ScanResult;
import cn.qingcheng.cleaner.core.ScanSession;
import cn.qingcheng.cleaner.model.CleanItem;
import cn.qingcheng.cleaner.model.JunkType;
import cn.qingcheng.cleaner.util.Format;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

public final class DetailActivity extends Activity {
    public static final String EXTRA_TYPE = "junk_type";
    private JunkType type;
    private ScanResult result;
    private List<CleanItem> items;
    private ItemAdapter adapter;
    private TextView selectionSummary;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        result = ScanSession.get();
        try {
            type = JunkType.valueOf(getIntent().getStringExtra(EXTRA_TYPE));
        } catch (IllegalArgumentException | NullPointerException error) {
            finish();
            return;
        }
        if (result == null) {
            finish();
            return;
        }
        items = new ArrayList<>(result.itemsFor(type));
        items.sort(Comparator.comparingLong(CleanItem::getSize).reversed()
                .thenComparing(CleanItem::getPath));
        buildContent();
    }

    private void buildContent() {
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(Ui.PAPER);
        root.setPadding(Ui.dp(this, 16), Ui.dp(this, 6), Ui.dp(this, 16), Ui.dp(this, 10));
        Ui.setupWindow(this, root);

        LinearLayout header = new LinearLayout(this);
        header.setGravity(Gravity.CENTER_VERTICAL);

        Button back = Ui.button(this, "‹", false);
        back.setTextSize(26);
        back.setContentDescription("返回");
        back.setTextColor(Ui.TEXT);
        back.setBackground(Ui.round(this, Ui.PALE_MINT, 20));
        back.setPadding(0, 0, 0, Ui.dp(this, 4));
        back.setMinHeight(Ui.dp(this, 40));
        back.setMinimumHeight(Ui.dp(this, 40));
        back.setOnClickListener(view -> finish());
        header.addView(back, new LinearLayout.LayoutParams(Ui.dp(this, 40), Ui.dp(this, 40)));

        LinearLayout titles = new LinearLayout(this);
        titles.setOrientation(LinearLayout.VERTICAL);
        titles.setPadding(Ui.dp(this, 11), 0, 0, 0);

        LinearLayout titleRow = new LinearLayout(this);
        titleRow.setGravity(Gravity.CENTER_VERTICAL);
        ImageView icon = new ImageView(this);
        icon.setImageResource(type.getIconRes());
        icon.setColorFilter(type.isSelectedByDefault() ? Ui.FOREST : Ui.AMBER);
        titleRow.addView(icon, new LinearLayout.LayoutParams(Ui.dp(this, 18), Ui.dp(this, 18)));
        TextView title = Ui.text(this, type.getTitle(), 21, Ui.TEXT, true);
        titleRow.addView(title, Ui.margins(ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT, Ui.dp(this, 7), 0, 0, 0));
        titles.addView(titleRow);
        titles.addView(Ui.text(this,
                items.size() + " 项，共 " + Format.bytes(result.sizeOf(items)),
                10.5f, Ui.MUTED, false), Ui.margins(ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT, 0, Ui.dp(this, 1), 0, 0));
        header.addView(titles, new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1));
        root.addView(header);

        TextView note = Ui.text(this, type.getPageHint(), 11.5f,
                type.isSelectedByDefault() ? Ui.FOREST_SOFT : Ui.AMBER, false);
        note.setPadding(Ui.dp(this, 12), Ui.dp(this, 9), Ui.dp(this, 12), Ui.dp(this, 9));
        note.setBackground(Ui.round(this,
                type.isSelectedByDefault() ? Ui.PALE_MINT : Ui.PALE_AMBER, 12));
        root.addView(note, Ui.margins(ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT, 0, Ui.dp(this, 11), 0, Ui.dp(this, 4)));

        LinearLayout tools = new LinearLayout(this);
        tools.setGravity(Gravity.CENTER_VERTICAL);
        tools.setPadding(Ui.dp(this, 4), Ui.dp(this, 4), Ui.dp(this, 4), Ui.dp(this, 2));
        TextView all = Ui.text(this, "全选", 12, Ui.FOREST_SOFT, true);
        all.setPadding(0, Ui.dp(this, 8), Ui.dp(this, 18), Ui.dp(this, 8));
        all.setOnClickListener(view -> selectAll(true));
        tools.addView(all);
        TextView none = Ui.text(this, "都不选", 12, Ui.MUTED, false);
        none.setPadding(0, Ui.dp(this, 8), 0, Ui.dp(this, 8));
        none.setOnClickListener(view -> selectAll(false));
        tools.addView(none);
        tools.addView(new View(this), new LinearLayout.LayoutParams(0, 1, 1));
        root.addView(tools);

        adapter = new ItemAdapter();
        ListView list = new ListView(this);
        list.setAdapter(adapter);
        list.setDivider(null);
        list.setDividerHeight(0);
        list.setCacheColorHint(Color.TRANSPARENT);
        list.setSelector(android.R.color.transparent);
        list.setClipToPadding(false);
        list.setPadding(0, Ui.dp(this, 4), 0, Ui.dp(this, 4));
        list.setOnItemClickListener((parent, view, position, id) -> {
            CleanItem item = items.get(position);
            item.setSelected(!item.isSelected());
            adapter.notifyDataSetChanged();
            updateSummary();
        });
        root.addView(list, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1));

        selectionSummary = Ui.text(this, "", 10.5f, Ui.MUTED, false);
        selectionSummary.setGravity(Gravity.CENTER);
        root.addView(selectionSummary, Ui.margins(ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT, 0, Ui.dp(this, 6), 0, Ui.dp(this, 6)));

        Button done = Ui.button(this, "好了", true);
        done.setBackground(Ui.round(this, Ui.FOREST, 16));
        done.setOnClickListener(view -> finish());
        root.addView(done, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, Ui.dp(this, 50)));
        setContentView(root);
        updateSummary();
    }

    private void selectAll(boolean selected) {
        for (CleanItem item : items) {
            item.setSelected(selected);
        }
        adapter.notifyDataSetChanged();
        updateSummary();
    }

    private void updateSummary() {
        int count = 0;
        long size = 0;
        for (CleanItem item : items) {
            if (item.isSelected()) {
                count++;
                size = saturatedAdd(size, item.getSize());
            }
        }
        selectionSummary.setText(getString(R.string.selection_summary, count, Format.bytes(size)));
    }

    private String relativePath(CleanItem item) {
        String rootPath = result.getRoot().getAbsolutePath();
        String path = item.getPath();
        if (path.startsWith(rootPath + "/")) {
            return path.substring(rootPath.length() + 1);
        }
        return path;
    }

    private final class ItemAdapter extends BaseAdapter {
        @Override
        public int getCount() {
            return items.size();
        }

        @Override
        public CleanItem getItem(int position) {
            return items.get(position);
        }

        @Override
        public long getItemId(int position) {
            return items.get(position).getPath().hashCode();
        }

        @Override
        public View getView(int position, View convertView, ViewGroup parent) {
            Holder holder;
            if (convertView == null) {
                LinearLayout wrapper = new LinearLayout(DetailActivity.this);
                wrapper.setPadding(0, 0, 0, Ui.dp(DetailActivity.this, 7));
                LinearLayout row = new LinearLayout(DetailActivity.this);
                row.setGravity(Gravity.CENTER_VERTICAL);
                row.setPadding(Ui.dp(DetailActivity.this, 8), Ui.dp(DetailActivity.this, 11),
                        Ui.dp(DetailActivity.this, 13), Ui.dp(DetailActivity.this, 11));
                row.setBackground(Ui.round(DetailActivity.this, Ui.WHITE, 16));
                wrapper.addView(row, new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

                holder = new Holder();
                holder.check = new CheckBox(DetailActivity.this);
                holder.check.setButtonTintList(Ui.checkboxTint());
                row.addView(holder.check, new LinearLayout.LayoutParams(
                        Ui.dp(DetailActivity.this, 38), Ui.dp(DetailActivity.this, 42)));

                LinearLayout labels = new LinearLayout(DetailActivity.this);
                labels.setOrientation(LinearLayout.VERTICAL);
                labels.setPadding(Ui.dp(DetailActivity.this, 4), 0, Ui.dp(DetailActivity.this, 8), 0);
                holder.name = Ui.text(DetailActivity.this, "", 13.5f, Ui.TEXT, true);
                holder.name.setSingleLine(true);
                holder.name.setEllipsize(TextUtils.TruncateAt.MIDDLE);
                labels.addView(holder.name);
                holder.path = Ui.text(DetailActivity.this, "", 10.5f, Ui.FAINT, false);
                holder.path.setSingleLine(true);
                holder.path.setEllipsize(TextUtils.TruncateAt.MIDDLE);
                labels.addView(holder.path, Ui.margins(ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.WRAP_CONTENT, 0, Ui.dp(DetailActivity.this, 1), 0, 0));
                row.addView(labels, new LinearLayout.LayoutParams(0,
                        ViewGroup.LayoutParams.WRAP_CONTENT, 1));

                holder.meta = Ui.text(DetailActivity.this, "", 11, Ui.MUTED, false);
                holder.meta.setGravity(Gravity.END);
                row.addView(holder.meta, new LinearLayout.LayoutParams(
                        Ui.dp(DetailActivity.this, 74), ViewGroup.LayoutParams.WRAP_CONTENT));
                wrapper.setTag(holder);
                convertView = wrapper;
            } else {
                holder = (Holder) convertView.getTag();
            }

            CleanItem item = getItem(position);
            holder.name.setText(item.getName());
            holder.path.setText(relativePath(item));
            holder.meta.setText(type == JunkType.EMPTY_DIR
                    ? getString(R.string.empty_dir_meta, Format.date(item.getLastModified()))
                    : getString(R.string.file_meta, Format.bytes(item.getSize()),
                    Format.date(item.getLastModified())));
            holder.check.setOnCheckedChangeListener(null);
            holder.check.setTag(item);
            holder.check.setChecked(item.isSelected());
            holder.check.setOnCheckedChangeListener((button, checked) -> {
                CleanItem current = (CleanItem) button.getTag();
                current.setSelected(checked);
                updateSummary();
            });
            return convertView;
        }
    }

    private static final class Holder {
        CheckBox check;
        TextView name;
        TextView path;
        TextView meta;
    }

    private static long saturatedAdd(long left, long right) {
        if (right > 0 && left > Long.MAX_VALUE - right) {
            return Long.MAX_VALUE;
        }
        return left + right;
    }
}
