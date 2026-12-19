# GitHub Actions 自动出 APK

三个 workflow 已放在 `.github/workflows/`，推到 GitHub 即可用。

## 1. 只想每次提交都编一遍
`build.yml` 会在 push 到 main / PR 时编译，APK 挂在 Artifacts 上，保留 30 天。

## 2. 想在手机上一点就下载（推荐）
`release.yml`：
- 打 tag 触发：`git tag v1.0 && git push origin v1.0`
- 或在网页 / GitHub 手机 App 里点 **Run workflow**

跑完会自动建一个 Release，APK 就在 Release 的 Assets 里。
GitHub Mobile → 仓库 → Releases → 点 APK 即可下载安装。

> 仓库需**公开**，或私有仓库有 Actions 分钟额度。
> `permissions: contents: write` 已配，`GITHUB_TOKEN` 是 Actions 自带的，不用自己建。

## 3. 要正式签名版（可选）
`release-signed.yml`。先在仓库 **Settings → Secrets and variables → Actions** 加 4 个密钥：
- `KEYSTORE_BASE64`：本机执行 `base64 -w0 novelreader.jks` 的输出
- `KEYSTORE_PASS`、`KEY_ALIAS`、`KEY_PASS`

自建 keystore：`keytool -genkeypair -v -keystore novelreader.jks -keyalg RSA -keysize 2048 -validity 10000 -alias novelreader`

## 首次推送前检查
```bash
chmod +x gradlew          # 否则 Actions 会报 Permission denied
git add -A && git commit -m "ci: 加 Actions workflow"
git tag v1.0 && git push origin main --tags
```

## 常见失败原因
| 现象 | 处理 |
|---|---|
| Permission denied: gradlew | 上面已 chmod，提交时注意文件模式变了 |
| SDK 版本找不到 | 改 app/build.gradle 的 compileSdk，runner 自带 33/34 |
| Release 上传 403 | 检查 workflow 的 permissions 是否为 write |
