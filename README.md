# 轻澄 QingCheng

一个 **37 KB** 的安卓清理工具。不联网，不要 Root，删之前先让你看清路径。

<p>
  <img alt="APK" src="https://img.shields.io/badge/APK-37%20KB-17453A">
  <img alt="Android" src="https://img.shields.io/badge/Android-8.0%2B-17453A">
  <img alt="No network" src="https://img.shields.io/badge/%E6%9D%83%E9%99%90-%E4%B8%8D%E8%81%94%E7%BD%91-2D6856">
  <img alt="License" src="https://img.shields.io/badge/license-MIT-2D6856">
</p>

<p align="center">
  <img src="docs/screenshots/home.png" width="330" alt="轻澄首页">
</p>

<p align="center"><sub>Android 15 上的实际界面。上面是这台手机的存储占用，下面是七类可清理的文件。</sub></p>

---

## 为什么又做一个清理工具

装一个清理 App，先要十几个权限，首页三个广告位，点一下「深度清理」扫出 3.2 GB。点进去看，全是别的应用的缓存，你一个也删不掉。清完再打开，手机还是那样。

轻澄只做三件事：**扫出来、让你看、按你的选择删**。

- **37 KB。** 比一张表情包还小。没有第三方 SDK，没有统计，没有广告，连网络权限都没申请。
- **每条都能看到路径。** 点进分类是真实文件列表，不是「其他垃圾 1.8 GB」这种糊涂账。
- **默认只勾三样。** 临时文件、日志、空文件夹。大文件和安装包默认不勾——删错了最麻烦的是这两类。
- **删之前再核对一次。** 扫描之后文件被改过、空文件夹里进了新东西、路径变成符号链接，都会跳过，不会硬删。
- **重复文件只删多余的。** 先比大小，再算 SHA-256，每组固定留一份。

## 能清什么

| 分类 | 具体是什么 | 默认勾选 |
| --- | --- | --- |
| 临时文件 | `.tmp` `.temp` `.part` `.crdownload` 这类下载残留 | 是 |
| 日志文件 | `.log`、崩溃记录 | 是 |
| 空文件夹 | 里面什么都没有的目录 | 是 |
| 缩略图 | `.thumbnails` 里的相册预览图，会重新生成 | 否 |
| 安装包 | 下载完装过一次的 `.apk` | 否 |
| 大文件 | 50 MB 以上的文件，按大小排序 | 否 |
| 重复文件 | 内容完全一致的多份，每组保留一份 | 否 |

## 清不了什么

这几件事做不到，也不想假装做得到：

- **别的应用的私有缓存**（`/data/data/...`）。系统不给普通应用这个权限。
- **`Android/data` 和 `Android/obb`**。Android 11 起限制访问，应用会直接跳过这两个目录。
- **系统垃圾、预装应用**。那需要 Root 或 ADB，不在这个应用的范围内。
- 应用自己的缓存，还是去「设置 → 应用 → 存储 → 清除缓存」最干净。

所以，任何号称「一键清理 5 GB 系统垃圾」的应用，你都可以多想一秒。

## 安装

1. 下载 [`qingcheng-1.0.0.apk`](https://github.com/jjworkgaosan/qingcheng-android-cleaner/raw/main/docs/qingcheng-1.0.0.apk)（37 KB），或者到 [Releases](https://github.com/jjworkgaosan/qingcheng-android-cleaner/releases) 页面。
2. 允许「安装未知来源应用」，装上就行。要求 Android 8.0 以上。
3. 第一次打开会让你开「所有文件访问」。这是安卓对清理类应用的硬性要求，不开就扫不出东西。

> 安装包用本地开发证书签名，适合自己侧载。要上架应用商店，请换成你自己的发布密钥。

## 从源码构建

```bash
git clone https://github.com/jjworkgaosan/qingcheng-android-cleaner.git
cd qingcheng-android-cleaner
./gradlew assembleRelease
```

- JDK 17、Android SDK 35
- 没有 Gradle 以外的依赖，`./gradlew testDebugUnitTest` 跑核心规则测试

## 37 KB 是怎么来的

- 纯 Java + 系统控件。没有 AppCompat、没有 RecyclerView、没有任何第三方库。
- 图标全是手写的 VectorDrawable，没有一张位图。
- R8 代码压缩 + 资源收缩，去掉所有没用的资源。
- 一个主题、两个 Activity，界面代码直接写，不引布局框架。

代价是界面比较朴素，也没有复杂的动画。换来的是装上就走，不占地方、不后台常驻。

## 隐私

APK 里没有 `INTERNET` 权限，装完可以用这条命令自己验证：

```bash
aapt dump permissions qingcheng-1.0.0.apk
```

清理记录（累计释放、上次清理时间）只存在本机 `SharedPreferences` 里，卸载即清空。

## 测试

- 11 个 JVM 单元测试覆盖扫描分类、重复文件去重、符号链接、文件变化跳过、空目录保护。
- 在 Android 15 模拟器上跑过仪器测试，真实点击「开始扫描」并校验结果。
- Lint 0 错误。

## English

QingCheng is a 37 KB storage cleaner for Android. It scans shared storage for temp files, logs, empty folders, thumbnails, leftover APKs, large files and duplicate files, shows you the real path of every item, and deletes only what you tick.

No internet permission, no ads, no analytics, no root. It explicitly skips `Android/data` and `Android/obb`, because Android does not allow a normal app to clean other apps' private storage — and pretending otherwise is how most "deep clean" apps lie to you.

Requires Android 8.0+. Download the [APK](https://github.com/jjworkgaosan/qingcheng-android-cleaner/raw/main/docs/qingcheng-1.0.0.apk) or check [Releases](https://github.com/jjworkgaosan/qingcheng-android-cleaner/releases).

## License

[MIT](LICENSE)
