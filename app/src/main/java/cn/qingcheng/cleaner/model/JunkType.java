package cn.qingcheng.cleaner.model;

import cn.qingcheng.cleaner.R;

public enum JunkType {
    TEMP("临时文件", "下载断了、应用没删干净的 .tmp", true, R.drawable.ic_cat_temp),
    LOG("日志文件", ".log 和崩溃记录，删了不影响用", true, R.drawable.ic_cat_log),
    EMPTY_DIR("空文件夹", "里面什么都没有", true, R.drawable.ic_cat_empty),
    THUMBNAIL("缩略图", "相册预览图，之后会自己重建", false, R.drawable.ic_cat_thumb),
    APK("安装包", "装完就忘了的 .apk", false, R.drawable.ic_cat_apk),
    LARGE("大文件", "超过 50 MB，删前先看一眼", false, R.drawable.ic_cat_large),
    DUPLICATE("重复文件", "内容一模一样，只留一份", false, R.drawable.ic_cat_dup);

    private final String title;
    private final String description;
    private final boolean selectedByDefault;
    private final int iconRes;

    JunkType(String title, String description, boolean selectedByDefault, int iconRes) {
        this.title = title;
        this.description = description;
        this.selectedByDefault = selectedByDefault;
        this.iconRes = iconRes;
    }

    public String getTitle() {
        return title;
    }

    public String getDescription() {
        return description;
    }

    public boolean isSelectedByDefault() {
        return selectedByDefault;
    }

    public int getIconRes() {
        return iconRes;
    }

    /** One-line explanation shown at the top of a category page. */
    public String getPageHint() {
        switch (this) {
            case DUPLICATE:
                return "这里只列多出来的副本，每组会留一份不动。";
            case LARGE:
                return "按大小排好了。删之前最好点开路径确认一下。";
            case APK:
                return "装过的安装包留着也没用，但重装时可能要重新下。";
            case THUMBNAIL:
                return "相册下次打开会重新生成，第一次翻图可能稍慢。";
            default:
                return "这些默认已经勾上了，不想删的点一下取消。";
        }
    }
}
