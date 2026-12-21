# 腕表商店 · WatchStore

面向 240×320 小屏 Android 手表的应用商店：用 GitHub 当软件源，安装、更新、回退历史版本，也能装扩展包。

纯 Java 手写 View，无 Gradle、无 AndroidX、无第三方依赖，APK 约 58KB，内置自更新，适配 240×320 / 240×240。

## 功能

- **应用列表**：图标、名称、当前版本、体积，已装 / 可更新状态一眼可见，支持「全部 / 可更新 / 已安装」筛选。
- **安装与更新**：直接调系统安装器，装完回来自动刷新状态；支持「打开」「卸载」。
- **版本历史**：每个应用保留最近若干历史版本（含版本号、日期、体积、更新说明），点一下即可降级安装（会先提示卸载当前版本）。
- **扩展包**：如哔哩哔哩手表版的 YouTube 扩展、扫码登录扩展，独立安装、独立更新。
- **兼容包**：同一应用的多版本安装包，例如哔哩哔哩手表版「常规版（Android 7+）」与「兼容版（Android 5+）」。
- **应用介绍**：简介 + 最新版更新说明，长按历史版本可看该版本说明。
- **多索引源**：jsDelivr / GitHub Raw / 豆包 CDN 三路自动回退，失败时读本地缓存，弱网也能打开。
- **下载校验**：每个包都带大小与 SHA-256，校验不过自动换源重下。
- **自带图标缓存与下载缓存清理**。

## 安装

从 [Releases](https://github.com/honkainexusanima/WatchStore/releases) 下载 `WatchStore.apk`，adb 或手表端直接安装（Android 5.0+）。

首次安装其它应用时，系统会要求允许「安装未知应用」，允许一次即可。

## 索引源

商店启动时拉取 `index.json`（默认依次尝试 jsDelivr → GitHub Raw → CDN 镜像），结构如下：

```json
{
  "schema": 1,
  "name": "腕表商店",
  "updated": "2026-12-21",
  "apps": [
    {
      "id": "biliwatch",
      "name": "哔哩哔哩手表版",
      "pkg": "com.bili.watch",
      "category": "影音",
      "tagline": "信息流 · 弹幕 · 直播 · 后台播",
      "desc": "应用介绍……",
      "icon": "https://…/icons/biliwatch.png",
      "versionCode": 251,
      "versionName": "2.9.221",
      "size": 426401,
      "sha256": "…",
      "updated": "2026-12-21",
      "notes": "最新版更新说明……",
      "urls": ["https://cdn…", "https://github.com/…apk"],
      "variants": [
        {"label": "兼容版", "pkg": "com.bili.watch", "versionCode": 251,
         "versionName": "2.9.221-lite", "size": 438888, "sha256": "…", "urls": ["…"]}
      ],
      "history": [
        {"versionCode": 250, "versionName": "2.9.220", "size": 426401,
         "sha256": "…", "date": "2026-12-21", "notes": "…", "urls": ["…"]}
      ],
      "extras": [
        {"label": "YouTube 扩展", "pkg": "com.bili.watch.youtube", "versionCode": 3,
         "versionName": "1.2", "size": 38384, "sha256": "…", "desc": "…", "urls": ["…"]}
      ]
    }
  ]
}
```

- `urls` 是候选下载地址，按顺序回退；`sha256` / `size` 用于校验，可留空但建议填写。
- `history` 越靠前越新；`variants` 用于同包名的其它构建（lite / 不同 ABI）；`extras` 是独立包名的扩展。
- 应用商店只依赖这份索引，**新增软件不需要更新商店 APK**。

## 新增一个软件

1. 在该软件的 GitHub Release 里上传 APK，文件名保持稳定（便于正则匹配）。
2. 在 `tools/build_index.py` 的 `APPS` 列表里加一项：

```python
{
    "id": "myapp", "name": "我的应用", "pkg": "com.example.myapp",
    "repo": "MyApp-update",           # 放 Release 的仓库
    "asset": r"^MyApp-[\d.]+\.apk$",  # 主安装包正则
    "history": 8,                      # 保留多少个历史版本
    "category": "工具", "tagline": "一句话介绍",
    "desc": "应用介绍……", "icon": "myapp",
},
```

3. 运行 `python3 tools/build_index.py --app myapp`，会下载 Release 里的 APK，自动读取包名 / versionCode / minSdk，计算 SHA-256，并把图标导出到 `icons/`。
4. 提交 `index.json` 与 `icons/`，商店下次刷新即可看到新应用。

> 依赖：Python 3、`aapt`（Android build-tools）、可选 Pillow；GitHub API 需要 token（自动读取 `~/.config/gh/hosts.yml` 或 `GITHUB_TOKEN`）。
> CDN 镜像：把新的 `index.json` 上传到豆包 CDN 后，替换 `StoreIndex.CDN_MIRROR` 并重新构建商店即可（不替换也能用，只是少一路加速源）。

## 构建

```bash
./build.sh
# 产物 build/WatchStore.apk
```

脚本使用 `aapt2 + javac + d8 + zipalign + apksigner`，需要 `SDK`（默认 `/home/user/android-sdk`）和 `JDK`（默认 `/home/user/jdk17`）环境变量指向本地安装。

签名用仓库里的 `keystore.jks`（别名 / 密码均为 `watchstore`），保证后续版本可覆盖安装。

## 目录

```
AndroidManifest.xml
build.sh                 # 打包脚本
index.json               # 商店索引（软件源）
icons/                   # 应用图标
res/                     # 图标与主题
src/com/watchstore/      # MainActivity / DetailActivity / 索引 / 下载 / FileProvider
tools/build_index.py     # 索引生成器
```

## 说明

商店只做「索引 + 下载 + 调系统安装器」，不修改、不重签任何第三方安装包；各应用的签名、更新逻辑仍由原项目负责。

## 当前收录（19 款）

| 应用 | 版本 | 说明 |
| --- | --- | --- |
| 时钟日历 | 1.5.0 | 闹钟 / 日历 / 秒表 / 节气 |
| 腕语输入法 | 1.8.0 | 手表中文输入法，含在线词库与语言包 |
| 哔哩哔哩手表版 | 2.9.221 | 含兼容版、YouTube 扩展、扫码扩展与历史版本 |
| 米游社手表版 | 2.1.99 | 社区 / 签到 / 消息 |
| 腕上桌面 | 1.4 | 240×320 手表启动器 |
| 光影工坊 | 3.29.1 | 照片编辑器 |
| 局域网快传 | 1.0 | 免流量互传 + 消息 |
| WPS Office | 5.5.3 | 老设备文档办公（Android 2.1+） |
| 蓝云 | 1.3.2.9 | 第三方蓝奏云客户端 |
| DeepSeek | 1.8.3 | AI 对话（去更新版） |
| Microsoft Edge | 93.0.961.69 | 浏览器 |
| Google Chrome | 119.0.6045.134 | 32 位浏览器 |
| Hiddify Next | 0.1.0 | 多协议代理（armv7a） |
| Shadowsocks | 5.3.4 | 代理客户端 |
| LX Music | 1.8.4 | 多源音乐（arm64） |
| 听听广播 | 2.2.2 | 网络收音机 |
| Bedlam | 1.7.1 | 代理客户端（armv7a） |
| NekoBox | 1.4.2 | sing-box 内核代理（armv7a） |
| Shadowsocks TV | 5.3.4 | 电视版代理（官方签名） |

第三方应用由 `tools/external_apps.json` 维护，二进制托管在 Release `catalog-2026.12`，版权归原作者所有，仅作个人测试分发。新增软件时在该文件或 `tools/build_index.py` 的 `APPS` 中加一项，重跑生成器即可。
