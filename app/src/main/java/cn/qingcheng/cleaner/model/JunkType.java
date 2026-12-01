package cn.qingcheng.cleaner.model;

public enum JunkType {
    TEMP("临时文件", "应用运行产生的临时数据", true),
    LOG("日志文件", "诊断日志与崩溃记录", true),
    EMPTY_DIR("空文件夹", "不包含任何内容的目录", true),
    THUMBNAIL("缩略图缓存", "图库可以重新生成", false),
    APK("安装包", "已下载的 APK 安装文件", false),
    LARGE("大文件", "50 MB 以上，请逐项确认", false),
    DUPLICATE("重复文件", "内容完全相同，可保留一份", false);

    private final String title;
    private final String description;
    private final boolean selectedByDefault;

    JunkType(String title, String description, boolean selectedByDefault) {
        this.title = title;
        this.description = description;
        this.selectedByDefault = selectedByDefault;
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
}
