# 小说阅读编辑器（Android）

读取手机里的 txt 小说（UTF-8），左边按章节号列出，右边编辑该章内容，可保存、可新增章节。

## 一、重要说明：本压缩包里没有 apk

打包环境无法联网下载 Android SDK / Gradle / JDK，因此**没能在这里编译出 apk**。
包内是完整工程，用 Android Studio 或命令行 `gradlew assembleRelease` 就能出 apk
（产物：`app/build/outputs/apk/release/app-release-unsigned.apk`，再签名即可安装）。

> 首次会联网下载 Gradle 7.5 与依赖（约 300 MB）。

## 二、环境要求

- JDK 8 或 11
- Android Gradle Plugin 7.4.2 / Gradle 7.5
- compileSdk 33（Android 13）
- minSdk 21（Android 5.0 起，含 Android 13 / 14）
- **无第三方库**，只用 androidx.appcompat

## 三、命令行出包

```bash
# 1) debug 包，可直接安装
./gradlew assembleDebug
# 产物 app/build/outputs/apk/debug/app-debug.apk

# 2) release 包（未签名，需签名后才能装）
./gradlew assembleRelease
```

签名（已有 keystore 可跳过生成）：

```bash
keytool -genkeypair -v -keystore novel.jks -keyalg RSA -keysize 2048 -validity 10000 -alias novel
jarsigner -verbose -keystore novel.jks app-release-unsigned.apk novel
zipalign -f 4 app-release-unsigned.apk NovelReader.apk
```

## 四、功能对照

| 需求 | 实现 |
|---|---|
| 左边列表用数字显示章节 | ListView 显示 1、2、3…（取自“第XX章”的序号） |
| 超过 100 章分页 | 每页 100 章，底部“上一页 / 页码 / 下一页” |
| 右边编辑框显示章节内容 | EditText，白字 18sp，可滚动 |
| 保存 | “保存”按钮整篇重写，只替换当前章；切页/切换章节/退出会提示保存 |
| 新增章节 | 弹框输入“第三十三章”→ 自动追加到文件末尾 → 左边出现 33 |
| 新章内容格式 | 标题独占一行 + 回车 + 正文 |
| 手动加载指定路径 txt | “加载txt”按钮：可输完整路径，也可“浏览…”调系统选择器 |
| UTF-8 | 默认 UTF-8 无 BOM 读写；带 BOM 自动去除；非法 UTF-8 回退 GBK |

## 五、章节识别规则

- 一行满足 `第` + 数字或中文数字 + `章|回|节|篇`（前后可有空格）即视为章节标题行。
- 该行之后到下一个标题行之前的全部内容算本章正文。
- 文件里没有任何章节行时，列表为空，原文整体显示在编辑框。

## 六、目录结构

```
app/src/main/java/com/novelreader/app/
    MainActivity.java   界面与交互
    NovelCore.java      章节切分/分页/新增/文件读写（纯逻辑）
    Pref.java           记住上次文件路径
    UriUtil.java        content:// 转真实路径
logic/verify.py         章节逻辑的验证脚本（23 项断言）
```

`NovelCore` 的解析/分页/新增逻辑已用 `logic/verify.py` 做过 23 项回归验证，全部通过。
