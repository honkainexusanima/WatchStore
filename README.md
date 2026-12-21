# 腕表商店 · WatchStore

面向 240×320 小屏 Android 手表的应用商店：用 GitHub 当软件源，安装、更新、回退历史版本，也能装扩展包。

纯 Java 手写 View，无 Gradle、无 AndroidX、无第三方依赖，APK 约 68KB，内置自更新，适配 240×320 / 240×240。

## 功能

- **应用列表**：图标、名称、当前版本、体积，已装 / 可更新状态一眼可见，支持「全部 / 可更新 / 已安装」筛选。
- **搜索**：按应用名、包名、分类、介绍关键词即时过滤，右侧一键清空。
- **分类**：工具 / 影音 / 游戏 / 桌面 / 效率 / 系统 / 网络 / 浏览 / 办公 / 学习 / 输入 / 图像 / 社区，横向滑动的分类条，点一下只看该分类。
- **按机型自动适配**：读取本机 Android 版本、CPU 架构（arm64 / armv7 / x86）与屏幕尺寸，只显示装得上的版本；索引里带 `abis` 字段，arm64-only、x86-only、minSdk 过高的包会被自动隐藏（设置里可关掉「隐藏不适配的应用」），详情页也会写明原因。
- **更新提醒**：发现已装应用有新版本时发系统通知（点击直达「可更新」），后台每 6 小时用 JobScheduler 自动检查一次，同一批更新只提醒一次；Android 13+ 首次会申请通知权限。
- **安装与更新**：直接调系统安装器，装完回来自动刷新状态；支持「打开」「卸载」。
- **版本历史**：每个应用保留最近若干历史版本（含版本号、日期、体积、更新说明），点一下即可降级安装（会先提示卸载当前版本）。
- **扩展包**：如哔哩哔哩手表版的 YouTube 扩展、扫码登录扩展，独立安装、独立更新。
- **兼容包**：同一应用的多版本安装包，例如哔哩哔哩手表版「常规版（Android 7+）」与「兼容版（Android 5+）」。
- **应用介绍**：简介 + 最新版更新说明，长按历史版本可看该版本说明。
- **多索引源**：豆包资料夹加速 CDN 与 GitHub Raw 并发拉取，按 `rev` 取最新一份，失败时读本地缓存，弱网也能打开。
- **热门榜**：列表顶部「热门」「周榜」两个标签，按总下载量或本周下载量从高到低排序，每行直接显示「下载 N 次 · 本周 M 次」。
- **下载统计**：每点一次下载都会记录一次（时间、应用、版本、实际下载源），本地即时生效；配了 GitHub token 就实时写进仓库 `stats/events.jsonl`，GitHub Actions 每 2 小时把 Release 资产下载量与点击事件汇总成 `stats.json`，详情页能看到总次数、本周次数与最近下载时间。
- **下载校验**：每个包都带大小与 SHA-256，校验不过自动换源重下。
- **界面缩放**：全局 4 档（紧凑 / 标准 / 大 / 特大），字号、图标、行高与点按区域一起缩放；手表小屏（最小宽度 ≤ 240dp）默认「大」，手机自动用「标准」。
- **设置页**：独立页面分外观 / 列表 / 更新 / 下载 / 统计 / 存储 / 关于七块——5 套主题配色、默认排序（智能 / 名称 / 最近更新 / 体积 / 下载量）、打开时默认标签、隐藏已安装、紧凑列表、下载次数开关、自动检查间隔（关闭 / 6 / 12 / 24 小时）、仅 Wi-Fi 下载、安装包/图标/索引三类缓存分开清理、恢复默认（保留统计 token）。
- **自带图标缓存与下载缓存清理**。

## 安装

从 [Releases](https://github.com/honkainexusanima/WatchStore/releases) 下载 `WatchStore.apk`，adb 或手表端直接安装（Android 5.0+）。

首次安装其它应用时，系统会要求允许「安装未知应用」，允许一次即可。

## 索引源

商店启动时并发拉取 `index.json`（豆包 CDN 镜像 + GitHub Raw，按 `rev` 取最新），结构如下：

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
      "minSdk": 21,
      "abis": [],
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

## 当前收录（464 款）

索引：`index.json`（rev 2026122120）· 商店版本 v1.3.2

安装包全部逐个核对了包名、版本号、minSdk、签名证书与 SHA-256：测试密钥签名（AOSP / HTC 公开测试证书）、debuggable、版本与说明不符、重复或改包的条目一律不上架。2026-12 这批新增条目取自老豆荚（oldpods.cn）原件，仓库只做索引与分发，不重签、不改包。

| 分类 | 数量 |
| --- | --- |
| 工具 | 68 |
| 影音 | 69 |
| 游戏 | 79 |
| 桌面 | 43 |
| 效率 | 9 |
| 系统 | 67 |
| 网络 | 22 |
| 浏览 | 25 |
| 办公 | 12 |
| 学习 | 19 |
| 输入 | 12 |
| 图像 | 24 |
| 社区 | 15 |

### 工具（68）

| 应用 | 版本 | 包名 | 说明 |
| --- | --- | --- | --- |
| 360天气 | 3.22 | `net.qihoo.launcher.widget.clockweather` | 安卓2.1+ · 32位 · 7.0MB |
| 360跑分王 | 1.0.3.1026 | `com.qihoo360.mobilesafe.bench` | 安卓1.6+ · 32位 · 1.7MB |
| AIDA64 1.48Lite | 1.48Lite | `com.finalwire.aida64.lite` | 安卓2.1+ · 32位 · 1.5MB |
| AOSP 日历 | 15.7.3 | `com.android.calendar` | 原生日历 · 日程 |
| AlarmClock | - | `com.android.alarmclock` | 安卓1.6+ · 32位 · 150KB |
| Apktool M | 2.4.0-250627 | `ru.maximoff.apktool` | APK 反编译 · 签名 |
| ApowerMirror | 1.7.29 | `com.apowersoft.mirror` | 手机投屏到电脑 |
| AppChina - 应用汇 | 0.9.9600 | `com.yingyonghui.market` | 安卓1.5+ · 32位 · 841KB |
| Authenticator | 7.0 | `com.google.android.apps.authenticator2` | 两步验证码 |
| B站日常 | 1.0 | `com.doubao.bilitask` | 一键升经验 |
| CX 文件管理器 | 2.4.2 | `com.cxinventor.file.explorer` | 双栏 · 免 root |
| Cloud Print | 1.47 | `com.google.android.apps.cloudprint` | Google 云打印 |
| DevCheck | 4.66 | `flar2.devcheck` | 安卓4.1+ · 32位 · 7.5MB |
| Digital Image Clock Stone | 1.1.1 | `com.spforum.DigitalImageClock.Stone_Beta` | 安卓2.1+ · 32位 · 333KB |
| Easter Eggs | 4.2.0 | `com.dede.android_eggs` | 安卓5+ · 5.2MB |
| EtchDroid | 2.0 | `eu.depau.etchdroid` | 写系统镜像到 U 盘 |
| Funny Rings | 1.1 | `org.clopy.ringtones.FunRingtones` | 安卓2.1+ · 32位 · 462KB |
| Go 安装器 | 4.8.7 | `com.goplaycn.googleinstall` | 一键补 GMS |
| Google 计算器 | 8.2 (453324893) | `com.google.android.calculator` | 科学计算 · 单位换算 |
| Google 通讯录 | 3.57.1.406937374 | `com.google.android.contacts` | 联系人 · 备份 |
| LiquidIsland | 1.4.0 | `com.example.liquidisland` | 安卓7+ · 9.3MB |
| MT 管理器 | 2.26.1 | `bin.mt.plus` | APK 编辑 · 文件管理 |
| My APK | 2.6.6 | `com.andatsoft.myapk.fwa` | 安卓4.1+ · 4.5MB |
| Old AI Chat Open | 1.6 | `com.oac.nazhiyazi.op.lg` | 安卓2.1+ · 2.1MB |
| Photo Editor | 1.3.18.2 | `com.iudesk.android.photo.editor` | 安卓2.2+ · 32位 · 2.0MB |
| Rotation | 22.3.0 | `com.pranavpandey.rotation` | 安卓4.1+ · 4.1MB |
| SWAP No Root | v4.7.2 | `com.allakore.swapnoroot` | 免 root 扩内存 |
| ScreenLight | 1.2.4 | `com.workpail.flashlight` | 安卓2.1+ · 32位 · 106KB |
| TTS 引擎 | 0.2_202212201955 | `me.ag2s.tts` | 离线文字转语音 |
| TWRP | 1.22 | `me.twrp.twrpapp` | TWRP 官方客户端 |
| ZArchiver | 1.0.10 | `ru.zdevs.zarchiver` | 压缩包管理 |
| 云盘 | 1.0 | `com.yunpan.client` | 私有云盘客户端 · 多账号 |
| 互传 | 6.4.4.8 | `com.vivo.easyshare` | vivo 官方互传 |
| 关机重启 | 3.2 | `com.huangxj.reboot` | 一键关机 / 重启 |
| 分屏互动 | 1.0 | `com.lrshared` | 双窗口分屏 |
| 创建快捷方式 | 1.18 | `com.x7890.shortcutcreator` | 安卓4.4+ · 32位 · 1.3MB |
| 努比亚日历 | V4.1.0.0310 | `cn.nubia.calendar.preset` | 农历 · 节气 · 日程 |
| 墨迹天气极速版 | 7.0302.02 | `com.moji.mjweather.light` | 安卓4.2+ · 32位 · 3.8MB |
| 天气 | 1.8.5.171024102601.09b356e | `net.oneplus.weather` | 安卓7.1+ · 8.3MB |
| 天气 1.0 | 1.0 | `com.shumin.weather.lite` | 安卓1.5+ · 85KB |
| 安卓短信 | 3.5.2 | `com.nd.sms` | 轻量短信客户端 |
| 安智市场 | V4.2 | `cn.goapk.market` | 安卓1.6+ · 32位 · 1.9MB |
| 小米应用商店 | 4.75.2 | `com.xiaomi.market` | 小米官方应用市场 |
| 小米语音引擎 | 1.4.6 | `com.xiaomi.mibrain.speech` | 离线语音合成 |
| 局域网快传 | 1.2 | `com.landrop.app` | 免流量互传 · 聊天式收件箱 |
| 展开通知栏 | 1.1 | `com.tldev.expandbar` | 一键下拉通知栏 |
| 应用宝 | 9.0.2 | `com.tencent.android.qqdownloader` | 腾讯应用市场 |
| 开发者选项 | 1.0 | `com.xiehao.developer` | 直达开发设置 |
| 微思应用商店 | 4.1 | `com.wys.appmarket` | 安卓4.4+ · 15.1MB |
| 拼多多 | 7.68.0 | `com.xunmeng.pinduoduo` | 安卓4.4+ · 2.5MB |
| 文件工坊 | 2.0 | `com.fileworkshop.app` | APK 解析 · 改名改包 · 重签 |
| 新机表 | 1.13.2 | `app.xunxun.homeclock` | 安卓2.3+ · 1.4MB |
| 方向控制 | 11.0 | `com.tile.rotation` | 安卓4.1+ · 14KB |
| 时钟日历 | 1.6.0 | `com.clockcalendar.watch` | 闹钟 · 日历 · 秒表 · 节气 |
| 测噪器 | 1.0 | `com.vanceinfo.detector` | 安卓1.6+ · 32位 · 577KB |
| 淘宝 | 10.2.10.1106 | `com.taobao.taobao` | 安卓4.3+ · 32位 · 4.8MB |
| 清浊 | 2.1.8-1 | `com.farplace.qingzhuo` | 一键清理 · 规则自定义 |
| 画世界Pro | 1.4.1 | `net.huanci.hsjpro` | 安卓4.4+ · 14.5MB |
| 百度地圖 | 7.0.0 | `com.baidu.BaiduMap` | 安卓2.1+ · 32位 · 17.5MB |
| 百度手机助手 | 9.6.2.8 | `com.baidu.appsearch` | 百度应用市场 |
| 短信备份 | 1.2.0 | `com.thinkyeah.message` | 短信导出与还原 |
| 联想日历 | 2.19.240.150323.aef50fe_PRC | `com.lenovo.android.calendar` | 月历 · 农历 · 提醒 |
| 视频压缩 | 1.0 | `com.vidmini.compress` | 转格式 · 降画质 · 多档位 |
| 豌豆荚 | 8.3.11.2 | `com.wandoujia.phoenix2` | 老牌应用市场 |
| 超级兔子系统评测 | 1.0 | `com.antutu.ABenchMark` | 安卓1.6+ · 32位 · 727KB |
| 超级截屏 | 5.0.8.8 | `com.tianxingjian.screenshot` | 截屏 · 录屏 · 标注 |
| 锤子时钟 | 1.4.1 | `com.smartisan.clock` | 安卓4+ · 32位 · 7.4MB |
| 音效大全 | 1.0 | `com.amewong.isound` | 安卓1.5+ · 32位 · 1003KB |

### 影音（69）

| 应用 | 版本 | 包名 | 说明 |
| --- | --- | --- | --- |
| 360隐私保险箱 | 1.1.0.1013 | `com.qihoo360.mobilesafe.strongbox` | 安卓2.2+ · 2.2MB |
| 5sing原创音乐 | 6.1.0 | `com.sing.client` | 安卓4+ · 32位 · 12.3MB |
| APK编辑器 | 1.6.12 | `com.gmail.heagoo.apkeditor.pro` | 安卓3.1+ · 32位 · 5.3MB |
| APlayer | 1.6.4.0 | `remix.myplayer` | 安卓4.4+ · 4.7MB |
| Bili Saver | 1.0.2 | `com.laydev.bilibili` | B 站视频下载 |
| CCRMusic | 3.2 | `com.ccnmusic.web` | 安卓4+ · 1.8MB |
| CRMusic | v4-r7 | `com.crmusic.legacy` | 安卓1.6+ · 237KB |
| DN相册 | 1.0 | `com.smartalbum.gallery` | 安卓4.2+ · 2.6MB |
| KeydroidX 音乐 | 1.3.0 | `io.github.cctyl.keydroidx.music` | 安卓4.4+ · 9.5MB |
| LX Music | 1.8.4 | `cn.toside.music.mobile` | 音乐 · 多源 · 无损 |
| LightTube | 1.0 | `com.lighttube.watch` | B站 + YouTube 双站客户端 |
| LocalSend | 1.15.1.6fix | `org.localsend.localsend_app.android44` | 安卓4.4+ · 32位 · 12.2MB |
| MJ | 1.0.2 | `io.github.woods_marshes.mj` | 安卓7+ · 9.6MB |
| MX Player Pro | 1.8.0.nightly.20151103 | `com.mxtech.videoplayer.pro` | 安卓2.3+ · 32位 · 12.7MB |
| Music | - | `com.android.music9` | 安卓0.9+ · 32位 · 262KB |
| MyBilibili | 1.0.0 | `com.flutter.bilibili` | 安卓4.1+ · 32位 · 9.9MB |
| MyGesture - 全面屏手势/导航手势操作扩展 | 6.353 | `me.hisn.mygesture` | 822KB |
| OPlayer Lite | 2.1.01 | `com.olimsoft.android.oplayer` | 安卓2.3+ · 32位 · 14.1MB |
| OTTOhub | 0.3.2 | `cn.ottohub.oh2013` | 安卓1.5+ · 8.1MB |
| Old photos | 1.0 | `com.oldphotos.app` | 安卓2.3+ · 32位 · 157KB |
| QQ音乐 | 7.9.5.16 | `com.tencent.qqmusic` | 安卓1.6+ · 32位 · 3.0MB |
| RainyMusic | 3.0-Beta1 | `top.rainy.music` | 安卓2.3+ · 537KB |
| Spirit UL | May5 | `com.mikersmicros.fm_unlock` | 安卓2.1+ · 32位 · 588KB |
| VLC | 3.6.5 | `org.videolan.vlc` | 全格式播放器 |
| WearOS 工具箱 | 1.0.0 | `com.flyfishstudio.wearosbox` | 安卓5+ · 9.4MB |
| XT | 0.2.8 | `com.chinasoul.xt` | 安卓4.4+ · 1.5MB |
| bbspace | 1.8.04 | `com.naaammme.bbspace` | 安卓7+ · 32位 · 6.0MB |
| notPipe | 0.3.0 | `io.github.gohoski.notpipe` | 安卓1.5+ · 32位 · 122KB |
| nyplayer | 2.1.3 | `org.rpawdev.nyplayer` | 安卓5+ · 712KB |
| 千千静听 | 2.1.0 | `com.ting.mp3.qianqian.android` | 经典本地音乐播放器 |
| 原键鼠标 | 1.2 | `io.github.cctyl.keydroidx.focus` | 安卓4.4+ · 5.6MB |
| 听听广播 | 2.2.2 | `net.joydao.radio` | 电台 · 全国广播 · 收藏 |
| 哔哩哔哩 | 6.53.0 | `tv.danmaku.bili` | B 站官方客户端（v7a 版） |
| 哔哩哔哩手表版 | 2.9.227 | `com.bili.watch` | 信息流 · 弹幕 · 直播 · 后台播 |
| 哔哩音乐 | 1.0.0 | `com.example.bilimusic` | 安卓4.4+ · 13.2MB |
| 喜马拉雅 | 9.3.79.3 | `com.ximalaya.ting.android` | 有声书 · 播客 · 电台 |
| 嗶哩經典-Legacy解碼包 | 1.4 | `tv.biliclassic.libnovfp` | 安卓1+ · 32位 · 1.1MB |
| 好看视频 | 5.18.0.20 | `com.baidu.haokan` | 安卓4.1+ · 32位 · 6.0MB |
| 媒体播放器 | 1.7 | `com.lite.play` | 本地音视频 · 局域网共享 |
| 微思应用商店 3.7.2-CE | 3.7.2-CE | `com.qx.wysappmarket` | 安卓7+ · 7.9MB |
| 快手 | 4.53.1.100099 | `com.kwai.mercury` | 安卓4+ · 10.4MB |
| 快手 10.5.31.26318 | 10.5.31.26318 | `com.smile.gifmaker` | 安卓4.3+ · 32位 · 11.8MB |
| 快牙 | v1.8 (OPPO) | `com.dewmobile.kuaiya` | 安卓2.2+ · 32位 · 9.5MB |
| 快牙 5.9.8 (US) | 5.9.8 (US) | `com.dewmobile.kuaiya.play` | 安卓4.1+ · 15.0MB |
| 愛奇藝視頻 | 6.8.1 | `com.qiyi.video` | 安卓4+ · 32位 · 10.5MB |
| 抖音PadPC | 1.5.0 | `com.douyiesin.pcpad` | 安卓6+ · 13.7MB |
| 抖音极速版 | 10.8.0 | `com.ss.android.ugc.aweme.lite` | 安卓4.1+ · 32位 · 13.1MB |
| 抖音短视频 | 16.2.0 | `com.ss.android.ugc.aweme` | 安卓4.2+ · 32位 · 16.2MB |
| 文件动力 | 1.0 | `cn.opda.android.smartfilemanager` | 安卓2.1+ · 32位 · 1.5MB |
| 星火电视 | 1.0.50 | `com.aesq.iwzhe` | 海外电视直播 |
| 沙發管家 | 4.9.25 | `com.shafa.market` | 安卓4+ · 32位 · 7.1MB |
| 电子市场 | 1.0 | `ovh.lyano.market.fuckyeah` | 安卓1.5+ · 32位 · 716KB |
| 留声机 | 1.3.5 | `com.kabouzeid.gramophone.mokee` | 安卓4.1+ · 5.0MB |
| 相机 | 1 | `com.google.android.camera` | 安卓4+ · 32位 · 2.4MB |
| 相机 | 2.0.002 (ANDB-01.12.010.03.02.mainz-30) | `com.android.camera2` | 安卓4+ · 32位 · 3.2MB |
| 网易云音乐 | 3.0.32 | `com.netease.cloudmusic.watch` | 安卓4.4+ · 15.6MB |
| 网易云音乐 9.9.9 | 9.9.9 | `com.netease.cloudmusic` | 安卓2.3+ · 32位 · 11.4MB |
| 腕上哔哩 | 4.6 | `cn.luern0313.wristbilibili` | 安卓5+ · 12.0MB |
| 腾讯视频 | 1.0.0.366 | `com.tencent.qqlive.audiobox` | 安卓4.4+ · 32位 · 4.6MB |
| 计算器 | 4.4.4-ANDB-01.12.010.03.02.mainz | `com.android.calculator2` | 安卓4.4+ · 230KB |
| 酷狗叮咚 | 1.0 | `com.android.mediaplayer` | 安卓1.5+ · 32位 · 546KB |
| 酷狗音乐 | 6.2.4 | `com.kugou.android` | 安卓2.2+ · 32位 · 8.5MB |
| 野草助手 | 2.0.16 | `fun.yecao.helper` | 安卓4.4+ · 15.5MB |
| 阅读 | 3.26072114 | `com.legado.app.release` | 安卓6+ · 16.4MB |
| 防沉迷手机助手 | 1.0 | `project1.zipxin.com` | 安卓2.2+ · 1.5MB |
| 音乐 | 2.0 | `com.smartisanos.music` | 安卓4+ · 32位 · 4.0MB |
| 音乐 | 4.4.4-ANDB-01.12.010.03.02.mainz | `com.android.music` | 安卓2.2+ · 32位 · 351KB |
| 音乐下载器 | 2.0.0.build.6 | `org.meoproj.musicdownloader` | 多平台音乐下载 |
| 音频剪辑 | 2.01.03.0805 | `audioeditor.musiceditor.soundeditor.songeditor` | 剪切 · 合并 · 变声 |

### 游戏（79）

| 应用 | 版本 | 包名 | 说明 |
| --- | --- | --- | --- |
| 0u0 | 1.3b | `com.elpatrixf.OuO` | 安卓2.3+ · 32位 · 1.9MB |
| 100Games Plan | 1.20 | `com.playbox.app` | 安卓7+ · 2.9MB |
| 1940's Mafia Shootout | 1.0 | `com.aceviral.mafiashootout` | 安卓2.1+ · 32位 · 10.1MB |
| 2048 | 2.7.2 | `com.digiplex.game` | 安卓2.3+ · 2.4MB |
| 2048沉浸版 | 1.0.1 | `com.magicalstory.game2048` | 安卓5+ · 2.8MB |
| 2D Strike | 5.9.6 | `kz.qqqschulz.strike2d` | 安卓2.3+ · 32位 · 11.3MB |
| Asphalt 5 | 3.2.2 | `com.gameloft.android.ANMP.GloftAsphalt5Demo.asphalt5` | 安卓2+ · 32位 · 3.3MB |
| Assassin | 1.1.6 | `com.gameloft.android.GAND.GloftASC3` | 安卓1.5+ · 32位 · 6.5MB |
| Baka | 1.1 | `touhou.phone.baka` | 安卓1+ · 568KB |
| Bejeweled | - | `ca.jamdat.flight.bejeweled` | 安卓4+ · 655KB |
| Blocktopograph | 1.9.4 | `rbq2012.blocktopograph` | 安卓4.1+ · 32位 · 9.0MB |
| Canabalt HD | 3.0 | `fishnoodle.canabalt` | 安卓2.3+ · 14.2MB |
| Cat Fishing | 4.2.12 | `com.cat5games.catgoesfishing` | 安卓2.3+ · 32位 · 14.4MB |
| Dig2China | 1.0 | `com.mygdx.digtochina.android` | 安卓2.2+ · 11.4MB |
| Excel杀(怀旧) | M6.03.26 | `excel.sgs.old` | 安卓1.6+ · 32位 · 3.9MB |
| FC NES游戏 | 3.0.3 | `com.androidemu.leo` | 安卓2.2+ · 32位 · 12.2MB |
| Flappy Bird | 1.3 | `com.dotgears.flappybird` | 安卓2.2+ · 32位 · 894KB |
| GeekTyper | 0.0.1 | `com.blumont.geektyper` | 安卓4+ · 4.7MB |
| Hill Climb Car | 1.0 | `com.mezanthanah.app6` | 安卓3+ · 32位 · 17.4MB |
| J2ME Loader | 1.8.2-play | `ru.playsoftware.j2meloader` | 安卓4+ · 32位 · 4.8MB |
| JJ斗地主 | 3.03.04 | `cn.jj` | 安卓2.1+ · 32位 · 14.0MB |
| Minecraft - Pocket Edition | 0.4.0 | `com.mojang.minecraftpe` | 安卓2.1+ · 32位 · 2.2MB |
| ModdedPE | 2.2.3 | `org.mcal.moddedpe_new` | 安卓4.2+ · 4.0MB |
| ModdedPE 1.0.0.1 | 1.0.0.1 | `com.mcal.ModdedPE` | 安卓4+ · 32位 · 3.5MB |
| ModifiedEight New Additions | 1.5.1 | `net.eqozqq.modifiedeight.newadditions` | 安卓4+ · 32位 · 12.1MB |
| Phone飞车 | 1.60 | `com.aniapp.foncar` | 安卓2.1+ · 4.5MB |
| Play Tennis | 1.2 | `com.clapfootgames.tennis` | 安卓2.1+ · 32位 · 7.4MB |
| PopStar | 2.0.3 | `com.wpd.game.popstar` | 安卓2.2+ · 32位 · 2.7MB |
| QQ连连看 | 1.0 | `com.tencent.qqgame.link` | 安卓1.5+ · 4.0MB |
| Stop Kim! | 1.11 | `com.bengigi.stopkim` | 安卓2.3+ · 32位 · 9.8MB |
| Survivalcraft | 1.26.7.0 | `com.candyrufusgames.survivalcraft` | 安卓2.2+ · 32位 · 15.6MB |
| Tetris | 1.0.33 | `com.ea.tetris` | 安卓1.5+ · 32位 · 7.6MB |
| UNO | 3.2.6 | `com.gameloft.android.GloftUNOG_ANMP_EU` | 安卓1.1+ · 32位 · 4.1MB |
| YShelper | 3.9.7 | `com.lelaer.yshelper` | 原神辅助工具集 |
| Zuma | 1.0 | `com.trans.zuma_qcast` | 安卓4.1+ · 32位 · 16.2MB |
| osu!droid | 1.6.5.1012-0224 | `ru.nsu.ccfit.zuev.osuplus` | 安卓4+ · 32位 · 10.1MB |
| 中国象棋 | 1.70 | `com.cnvcs.xiangqi` | 安卓1.6+ · 32位 · 10.6MB |
| 九游游戏中心 | 1.3.2 | `cn.ninegame.gamemanager` | 安卓2.2+ · 32位 · 1.1MB |
| 云·原神 | 6.0.0 | `com.miHoYo.cloudgames.ys` | 云游戏 · 免下载 |
| 云·星穹铁道 | 3.3.0 | `com.miHoYo.cloudgames.hkrpg` | 云游戏 · 免下载 |
| 云·绝区零 | 2.2.0 | `com.miHoYo.cloudgames.Nap` | 云游戏客户端 · 免下载 |
| 五子棋大师 | 1.50 | `com.cnvcs.gomoku` | 安卓1.6+ · 32位 · 4.3MB |
| 儿童弹珠机 | 4.3.0 | `com.familykuai.android.marble` | 安卓2.3+ · 32位 · 4.2MB |
| 全能模拟器​​​ | 2.5.6 | `com.droidemu.game.lite` | 安卓1.5+ · 32位 · 3.8MB |
| 创意糕点部 | 1.0.7 | `net.kairosoft.android.okashi_ja` | 安卓2.2+ · 32位 · 10.1MB |
| 别踩白块儿 | 2.9.7 | `com.umonistudio.tile` | 安卓2.3+ · 32位 · 5.0MB |
| 动感泡泡龙 | 1.33 | `com.hyperkani.bubbles` | 安卓1.6+ · 32位 · 2.7MB |
| 原神启动 | 2.3.0 | `com.yuansheng.genshin` | 安卓5+ · 7.5MB |
| 原神链接 | 1.2.4 | `com.qyinter.yuanshenlink` | 抽卡记录 · 战绩查询 |
| 合战忍者村 | 1.0.1 | `net.kairosoft.android.ninja_ja` | 安卓1.6+ · 32位 · 6.1MB |
| 吞食鱼2 | 1.0 | `com.test91` | 安卓1.6+ · 32位 · 5.0MB |
| 啊啊啪 | 1.1 | `me.codeand.ahahpah` | 安卓1.6+ · 32位 · 1.0MB |
| 国王保卫战2内购破解版 | 1.0.3 | `com.aozhiyou.KingdomDefend2mod` | 安卓2.2+ · 32位 · 8.2MB |
| 小恐龙 | 1.0 | `com.shumin.dino` | 安卓1+ · 72KB |
| 快乐小鸡 | 1.0.1 | `com.lemon.hens` | 安卓4+ · 32位 · 2.4MB |
| 我的世界盒子 | 1.0.9 | `com.duowan.groundhog.mctools` | 安卓4+ · 32位 · 4.7MB |
| 我的世界盒子皮肤编辑 | 1.8.9 | `com.wfhappyi.heziskined` | 安卓4.1+ · 32位 · 14.3MB |
| 手机弹钢琴 | 1.2 | `evertone.Piano` | 安卓1.6+ · 32位 · 2.1MB |
| 扫雷 | 1.2 | `com.gker.mine` | 安卓1.5+ · 32位 · 461KB |
| 斗地主 | - | `com.reyoung.puke` | 安卓1.5+ · 2.4MB |
| 植物大战僵尸 | 2.81 | `com.sohu.blog.lzn1007.pvz` | 安卓1.6+ · 32位 · 3.4MB |
| 植物大战僵尸 2 | 2.9.10 | `com.ea.game.pvzfree_row` | 官方国际版 · 塔防 |
| 植物大战僵尸teamtop3版 | 1.0.100820.1232 | `com.crystal.pvza` | 安卓1.6+ · 32位 · 7.3MB |
| 消消鸟 | 1.0.0 | `org.XiaoXiaoNiao.game` | 安卓2.2+ · 32位 · 6.5MB |
| 消灭糖果星星 | 2.9.2 | `wb.gc.xmxx.zxb.anzhi` | 安卓2.2+ · 32位 · 5.5MB |
| 狂野飙车6 火线追击 | 1.2.9 | `com.gameloft.android.ANMP.GloftA6HP` | 安卓2.2+ · 32位 · 9.9MB |
| 米游 Link | 1.2.0 | `com.qyinter.miyou_link` | 米游社工具集 |
| 绝区零工坊助手 | 1.6.0 | `com.bitlingqi.zzzmap` | 地图 · 攻略 · 材料 |
| 网易云游戏 | 1.4.2.3 | `com.netease.android.cloudgame.tv` | 安卓4.1+ · 32位 · 11.2MB |
| 美丽国斩杀线游戏 | 1.0 | `com.mlgzs.app` | 安卓4.4+ · 32位 · 3.5MB |
| 花樣少年 戀愛學苑 | 1.0.3 | `com.autra.love_school.zhtw.normal` | 安卓2.3+ · 3.9MB |
| 超级玛丽 | 2.1 | `com.aaa.bbb.chaojimali` | 安卓2+ · 32位 · 1.3MB |
| 超级玛丽 天空之镜 | 2022.04.21.18 | `cc.game.emu_nes.cjml` | 安卓4+ · 5.4MB |
| 超级玛丽3 | 2022.06.02.16 | `cc.game.emu_nes.cjml3` | 安卓4+ · 5.8MB |
| 超级玛丽旗舰版 | 1.5.1 | `com.strawhat.mario` | 安卓1.6+ · 32位 · 11.4MB |
| 跳一跳 | 1.0 | `com.android.xgtytdjyx` | 安卓4+ · 32位 · 6.6MB |
| 软天空 | 8.7.3 | `com.rtk.app` | 安卓4.4+ · 32位 · 17.2MB |
| 钓鱼助手 | 1.2 | `com.fishball.assist` | 星布谷地 · 自动收线 |
| 飞机 | 1.0 | `appinventor.ai_admin.feijidazhan` | 安卓4+ · 4.7MB |

### 桌面（43）

| 应用 | 版本 | 包名 | 说明 |
| --- | --- | --- | --- |
| 360桌面 | 7.1.2 | `com.qihoo360.launcher` | 安卓2.1+ · 32位 · 6.3MB |
| 360美化桌面 | 1.3.2 | `com.qihoo360.ilauncher` | 安卓2.1+ · 32位 · 5.7MB |
| 360锁屏 | 2.1.6 | `com.qihoo360.launcher.screenlock` | 安卓2.2+ · 32位 · 3.9MB |
| A Playmio™ 3D Sky | 1.0.9 | `com.playmio.android.wallpapers.sky` | 安卓2.1+ · 32位 · 4.2MB |
| AnLinux | 6.50 Stable | `exa.lnx.a` | 安卓5+ · 4.5MB |
| Android 11 桌面 | 1.0.1 | `st.android.android11.android.eleven.wallpapers.theme.launcher` | Android 11 风格桌面 |
| Angry Birds LWP | 2.4.0 | `com.oslwp.angry_birds_season` | 安卓2.1+ · 32位 · 825KB |
| AnyLauncher：任何应用都能做启动器 | 1.11 | `com.tumuyan.fixedplay` | 安卓2.3+ · 32位 · 829KB |
| Atom桌面 | 2.2.91 | `com.dlto.atom.launcher` | 安卓4+ · 7.5MB |
| DNA桌面 | 1.3.7.6 | `com.atlantis.launcher` | 安卓5+ · 12.8MB |
| GO桌面 | 7.31 | `com.gau.go.launcherex` | 安卓3+ · 32位 · 7.8MB |
| GO桌面HD | 1.19 | `com.go.launcherpad` | 安卓2.3+ · 32位 · 4.2MB |
| GO桌面中国版 | 3.9 | `com.gau.go.launcherex.zh` | 安卓2+ · 32位 · 7.8MB |
| HyperDroid | 1.4 | `com.binary.hyperdroid` | 仿 HyperOS 桌面 |
| KeydroidXLauncher | 1.3.2-open | `io.github.cctyl.nokia` | 安卓4.4+ · 12.0MB |
| Launcher3 | 10.0.0-r48 | `org.aospstudio.launcher3` | AOSP 原生桌面 · 可调图标 |
| Lawnchair | 1.1.0.1742 | `ch.deletescape.lawnchair` | 安卓5+ · 3.5MB |
| Lean Launcher | 1.1.7 | `com.hdeva.launcher` | 轻量可定制桌面 |
| Microsoft Launcher | 6.2.201202.93346 | `com.microsoft.launcher` | 微软桌面 · 跨设备 |
| Mint桌面 | 1.1.4.10 | `com.mi.android.go.globallauncher` | 安卓5+ · 32位 · 8.3MB |
| Mystical Grass LWP Free | 1.2.2 | `com.fairylabs.mysticalgrasslite` | 安卓2.1+ · 32位 · 64KB |
| Niagara 启动器 | 0.2 build 4 | `bitpit.launcher` | 安卓5+ · 3.6MB |
| Nova Launcher | 5.4.1 | `com.teslacoilsw.launcher` | 安卓4.1+ · 7.9MB |
| QuickSSHd | 2.0.3 Superuser.apk 2.2 fixes | `com.teslacoilsw.quicksshd` | 安卓1.5+ · 32位 · 654KB |
| Rootless Pixel Launcher | 3.9.1 | `amirz.rootless.nexuslauncher` | Pixel 桌面 · 免 root |
| Screen | 2.3.6 | `com.access_company.android.nflifescreen` | 安卓2.1+ · 32位 · 3.8MB |
| WP桌面 | 3.4.8 | `com.lx.launcher` | 安卓4+ · 32位 · 12.7MB |
| Win10安卓桌面 | 3.1.2 | `com.xpping.windows10` | 安卓4.3+ · 5.4MB |
| Wind OS | 1.2.2 | `com.bamboo.windos` | 安卓1.5+ · 32位 · 1017KB |
| X Launcher Pro | 3.4.4 | `com.ioslauncher.pro` | 安卓5+ · 4.4MB |
| 一键锁屏 | 1.0 | `com.zhiyong.quicklock` | 安卓2.2+ · 16KB |
| 奶蛙 | 1.0 | `com.naiwaguajianby7723` | 安卓6+ · 9.2MB |
| 小米桌面 | 3.8.0 | `com.miui.mihome2` | 安卓2.3+ · 32位 · 7.1MB |
| 小黑屋 | 1.9.17.1c | `web1n.stopapp` | 安卓5.1+ · 1.8MB |
| 按钮大师 | 2.7 | `com.mozapps.buttonmaster.free` | 安卓5+ · 11.1MB |
| 时钟 | 2.32 | `com.best.deskclock` | 安卓6+ · 6.8MB |
| 星空视频壁纸 | 5.20.3 | `yyc.xk` | 安卓5+ · 11.4MB |
| 璃块 OS | 1.1.5 | `com.pen.launcher` | 安卓5+ · 12.7MB |
| 系统桌面 | 3.3.6-lite | `com.dangbei.TVlauncher` | 安卓4.4+ · 5.7MB |
| 腕上桌面 | 1.4 | `com.wl.watchdesk` | 手表启动器 · 应用网格 · 快捷卡片 |
| 腾讯桌面 | 2.1 | `com.tencent.launcher` | 安卓2.1+ · 32位 · 2.7MB |
| 轻听音乐 | 0.7.1 build 0701.1026 | `com.galapk.litelisten` | 安卓2+ · 32位 · 4.1MB |
| 迷你桌面 | 3.0.18 | `com.atomicadd.tinylauncher` | 安卓4.1+ · 424KB |

### 效率（9）

| 应用 | 版本 | 包名 | 说明 |
| --- | --- | --- | --- |
| Google 助理 | 0.1.452181178 | `com.google.android.apps.googleassistant` | 语音助手 · 免手动 |
| Inbox by Gmail | 1.31 (133851585) | `com.google.android.apps.inbox` | Google 收件箱（已停服） |
| TheDay | 0.2.14 | `bos.consoar.countdown` | 倒计时 · 纪念日 |
| iCalendar | 1.1.0 | `com.nhstudio.icalendar.calendarios.iphonecalendar` | 仿 iOS 日历 |
| 倒数日 | 1.10.14 | `com.clover.daysmatter` | 纪念日 · 正倒数 |
| 小度 | 6.5.5.100_r_112617_JXW | `com.baidu.voicesearch` | 语音助手 · 问答 |
| 小爱同学 | 6.124.3.0018 | `com.miui.voiceassist` | 语音助手 · 设备控制 |
| 微信 | 8.0.0 | `com.tencent.mm` | 聊天 · 支付 · 小程序 |
| 锤子日历 | 1.7.4 | `com.smartisan.calendar` | 农历 · 节假日 |

### 系统（67）

| 应用 | 版本 | 包名 | 说明 |
| --- | --- | --- | --- |
| 360卫士 | 6.2.3 | `com.qihoo360.mobilesafe` | 安卓2.1+ · 32位 · 9.6MB |
| 360卫士 1.0.0 | 1.0.0 | `com.qihoo360.mobilesafe_lite` | 安卓2.2+ · 32位 · 4.9MB |
| 360超级ROOT | 6.6.2 | `com.qihoo.permmgr` | 安卓2.2+ · 32位 · 4.0MB |
| Absolute Blocks | 1.3.9 | `com.herocraft.game.absolute_tris_` | 安卓1.5+ · 1.1MB |
| Adobe Reader | 10.5.2 | `com.adobe.reader` | 安卓2.2+ · 32位 · 6.6MB |
| ApkCrack | 0.8.2 | `zhao.apkcrack` | 安卓2.3+ · 32位 · 1.9MB |
| AppMgr III | 5.23 | `com.a0soft.gphone.app2sd` | 安卓4.1+ · 32位 · 5.8MB |
| Apps2SD PRO | 16 | `in.co.pricealert.apps2sd` | 安卓2.3+ · 14.9MB |
| Bochs Core | 2.6.11 | `net.sourceforge.bochs` | 安卓4.2+ · 12.8MB |
| DeepSeek | 2.1.0 | `com.deepseek.chat` | 安卓6+ · 32位 · 11.9MB |
| EInkReader | 1.0.3 | `com.einkreader` | 安卓4.4+ · 401KB |
| ES 任務管理器 | 1.1.4 | `com.estrongs.android.taskmanager` | 安卓1.5+ · 32位 · 247KB |
| Google 文件极客 | 1.0.226285151 | `com.google.android.apps.nbu.files` | 安卓5+ · 32位 · 9.8MB |
| Gspace | 2.3.1 | `com.gspace.android` | 安卓4.4+ · 15.3MB |
| MT管理器 | bate1.0 | `bin.mt` | 安卓2.1+ · 32位 · 657KB |
| NoRoot 防火牆 | 3.0.1 | `app.greyshirts.firewall` | 安卓4+ · 32位 · 1.0MB |
| One Shade | 2.3.5 | `com.treydev.ons` | 自定义通知栏 |
| QQMax增强模块 | 1.2.0 | `com.tencent.qqlitepro` | 安卓5+ · 32位 · 1.7MB |
| RAR | 5.20.build29 | `com.rarlab.rar` | 安卓4+ · 32位 · 4.1MB |
| ROOT大师 | 3.5.3 | `com.mgyun.shua.su` | 安卓4+ · 32位 · 13.7MB |
| SAI | 4.5 | `com.aefyr.sai` | 安卓5+ · 4.9MB |
| SD Maid | 5.6.2 | `eu.thedarken.sdm` | 安卓5+ · 8.8MB |
| SD Speed Increase | 1.5 | `com.sdincrease.it` | 安卓1.6+ · 32位 · 334KB |
| Scene4 | 4.7.3 | `com.omarea.vtools` | 安卓5+ · 10.7MB |
| Shizuku | 13.6.0.r1086.2650830c | `moe.shizuku.privileged.api` | 安卓7+ · 2.5MB |
| Super Status Bar | 2.9.1 | `com.tombayley.statusbar` | 状态栏自定义 |
| ThinkFree Office | 2.0.120313 | `com.tf.thinkdroid.sschina` | 安卓2+ · 32位 · 6.0MB |
| Volume Man | 1.2.8 | `com.gzapp.volumeman` | 音量精细调节 |
| WiFi连接管理器 | 1.7.3 | `com.roamingsoft.manager` | 安卓5+ · 10.8MB |
| Wolfius | 0.1.1 | `io.github.gohoski.wolfius` | 安卓1.5+ · 32位 · 2.6MB |
| Z4ROOT | 999 | `com.NBRootwifl.urtws` | 安卓2.2+ · 32位 · 3.7MB |
| Zapya Go | 2.0.5 | `com.dewmobile.zapyago` | 安卓4.1+ · 13.5MB |
| apkExtractor | 1.0.3 | `net.sylark.apkextractor` | 安卓2.1+ · 32位 · 60KB |
| c001apk next | c001apk_next-V1.0.12-release | `com.example.c001apk` | 安卓7+ · 5.7MB |
| 一加天气 | 0.9.43 | `net.oneplus.weather.beta` | 安卓4.3+ · 32位 · 3.4MB |
| 万能悬浮球 | V1.0.5 | `com.mulin.mlsuperfloat` | 自定义悬浮菜单 |
| 任务栏 | 6.2 | `com.farmerbb.taskbar` | 桌面模式任务栏 |
| 内存杀手 | 1.0.2 | `com.magicalstory.MemoryKiller` | 安卓5+ · 2.6MB |
| 功夫木马专杀 | 20120517 | `com.app.kf` | 安卓2.1+ · 32位 · 65KB |
| 哔哩终端 | 2.9.3-fix | `com.RobinNotBad.BiliClient` | 安卓4+ · 32位 · 9.6MB |
| 天气 1.0.6 | 1.0.6 | `com.tianqiwhite` | 安卓4.1+ · 32位 · 6.2MB |
| 字体缩放器 | 2.1 | `com.cz.mfs` | 免 root 改字体大小 |
| 安卓优化大师 | 3.4.0 | `cn.opda.a.phonoalbumshoushou` | 安卓1.6+ · 32位 · 1.0MB |
| 安卓悬浮球 | 1.0.0 | `com.qznet.floatball` | 快捷操作悬浮球 |
| 安狗狗管家 | 3.5.15 | `com.zxly.assist` | 安卓2.3+ · 6.4MB |
| 局域网分享 | 4.4 | `top.fols.aapp.socketfilelistserver` | 安卓4.4+ · 2.0MB |
| 底部导航栏 | 8.4.3.9 | `com.bulapps.buttonapppro` | 虚拟导航栏替代 |
| 开机加速 | 6.11.23.18.06.01 | `cn.com.opda.android.cleanup` | 安卓1.6+ · 32位 · 1.0MB |
| 弦 - 安装器 | V1.3 | `moye.installer.sine` | 安卓4.2+ · 1.2MB |
| 影虫 | 1.0 | `com.videodecoder.app` | 安卓1.5+ · 32位 · 48KB |
| 悬浮球 | 1.2 | `com.yezi.ball` | 仿 Flyme 悬浮球 |
| 悬浮音量 | 1.2 | `com.floatvolume` | 安卓4.4+ · 32位 · 28KB |
| 文件助手 | 1.2 | `com.plus.filemanager` | 安卓5+ · 5.2MB |
| 文件管理 | 1.2.23 | `cn.mobgo.filego` | 安卓1.6+ · 652KB |
| 点心省电 | 4.3.0 | `com.dianxinos.powermanager` | 安卓2.1+ · 32位 · 4.8MB |
| 百度WebPad | 1.8.0 | `com.baidu.padweb` | 安卓6+ · 13.8MB |
| 知维文件管理器 | 1.0 | `com.zhiwei.filemanager` | 安卓1.5+ · 196KB |
| 磁盘详情 | 3.8.0 | `com.google.android.diskusage` | 安卓1+ · 204KB |
| 程序卸载器 | 4.1 | `com.yxlk.uninstall` | 安卓2.2+ · 32位 · 978KB |
| 粘贴板 | 1.7 | `com.jiantieban.app` | 安卓2.3+ · 76KB |
| 系统工具箱 | 3.7 | `com.lidroid.toolbox` | 安卓2.2+ · 32位 · 911KB |
| 终端模拟器 | 1.0.70 | `jackpal.androidterm` | 安卓1.6+ · 32位 · 551KB |
| 节电助手 | 1.1 | `cn.com.opda.android.battery` | 安卓2.1+ · 32位 · 353KB |
| 节省电池器 | 1.0.2 | `com.edroidapps.savebattery.pro` | 安卓1.6+ · 32位 · 729KB |
| 蓝云 | 1.3.2.9 | `com.tooyoung.lanzou` | 安卓5+ · 4.3MB |
| 超级任务管理 | 1.4.1 | `cn.com.android.opda.taskman` | 安卓1.5+ · 32位 · 361KB |
| 钛备份 | 8.4.0.2 | `com.keramidas.TitaniumBackup` | 安卓1.5+ · 32位 · 7.8MB |

### 网络（22）

| 应用 | 版本 | 包名 | 说明 |
| --- | --- | --- | --- |
| 360手机助手 | 5.1.91 | `com.qihoo.appstore` | 安卓2.3+ · 32位 · 6.3MB |
| AIDA64 | 1.98 | `com.finalwire.aida64` | 安卓2.1+ · 32位 · 5.5MB |
| Bedlam | 1.7.1 | `ru.shapovalov.bedlam` | 代理客户端 · 订阅 · 分流 |
| Cellmapper基站地图 | 5.6.5 | `cellmapper.net.cellmapper` | 安卓7+ · 7.2MB |
| Coverage | 6.3.0 | `net.pinpointglobal.surveyapp` | 安卓4.4+ · 10.0MB |
| Hiddify Next | 0.1.0 | `app.hiddify.com` | 代理 · 多协议 · 订阅 |
| NekoBox | 1.4.2 | `moe.nb4a` | sing-box 内核 · 多协议 · 分应用 |
| Shadowsocks | 5.3.4 | `com.github.shadowsocks` | 代理 · 分应用 · 订阅 |
| Shadowsocks TV | 5.3.4 | `com.github.shadowsocks.tv` | 电视版 · 遥控器操作 · 官方签名 |
| WIFI密码查看器 | 4.6 | `com.alex.lookwifipassword` | 安卓2.2+ · 32位 · 6.4MB |
| WSProxy | 2.5.3 | `com.wsproxy.app` | 代理客户端 · 网络自检 |
| WiFi万能钥匙 | 4.2.12 | `com.snda.wifilocating` | 安卓2.2+ · 32位 · 10.7MB |
| 云析 | 1.2.6 | `com.yunx.app` | 安卓6+ · 17.2MB |
| 华为应用市场 | 7.2.3.303 | `com.huawei.appmarket` | 安卓4+ · 32位 · 7.0MB |
| 天气通 | 3.25 | `sina.mobile.tianqitong` | 安卓2.1+ · 5.1MB |
| 快速記事本 | 1.4.4 | `com.taxaly.noteme` | 安卓1.6+ · 32位 · 351KB |
| 掌上百度 | 3.0.0.3 | `bdmobile.android.app` | 安卓2.1+ · 32位 · 7.6MB |
| 掌閱iReader | 4.1.0 | `com.chaozh.iReaderBJFY` | 安卓2.3+ · 32位 · 9.1MB |
| 旧聊 | 1.4.22 | `com.mcl.oldchat` | 安卓4+ · 32位 · 1.6MB |
| 绿色守护 | 4.1 | `com.oasisfeng.greenify` | 安卓4.4+ · 3.8MB |
| 翻译 | 3.0.15 | `com.google.android.apps.translate` | 安卓2.3+ · 3.3MB |
| 老豆荚 | 1.1.7 | `com.oldpods.app` | 安卓0.9+ · 1.5MB |

### 浏览（25）

| 应用 | 版本 | 包名 | 说明 |
| --- | --- | --- | --- |
| 360浏览器 | 6.9.9.14 | `com.qihoo.browser` | 安卓2.2+ · 8.8MB |
| 360浏览器 1.1.0 | 1.1.0 | `com.qihoo.padbrowser` | 安卓4+ · 688KB |
| Alook DLNA投屏 | 1.2 | `alook.browser.dlna` | 安卓4.2+ · 32位 · 17.1MB |
| Firefox | 68.12.0 | `org.mozilla.firefox` | 开源浏览器 · 广告拦截 |
| Firefox 4.8 | 4.8 | `org.mozilla.tv.firefox` | 安卓5.1+ · 32位 · 11.3MB |
| Little File Explorer | 4.15 | `com.martinmimigames.simplefileexplorer` | 安卓1+ · 32位 · 35KB |
| Median Browser | 2.3.0 | `com.xinyv.median.compat` | 安卓8+ · 214KB |
| Microsoft Edge | 93.0.961.69 | `com.microsoft.emmx` | 浏览器 · 同步 · 阅读模式 |
| Opera Mini | 7.6.4 | `com.opera.mini.android` | 安卓1.5+ · 32位 · 1.2MB |
| Opera Mini Next | 7.0 | `com.opera.mini.next.android` | 安卓1.5+ · 32位 · 841KB |
| QQ浏览器 | 4.3.2.452 | `com.tencent.mtt` | 安卓1.5+ · 32位 · 9.0MB |
| Safari | 2.0.2 | `com.apple.safari` | 安卓4.4+ · 3.3MB |
| UC 浏览器 | 11.9.2.972 | `com.UCMobile` | 小说 · 视频 · 下载 |
| UC瀏覽器 | 7.0.3 | `com.uc.browser` | 安卓1.5+ · 32位 · 1.4MB |
| Via | 6.9.0.beta | `mark.via.gp` | 安卓4+ · 3.9MB |
| Via 浏览器 | 7.3.3 | `mark.via` | 极简浏览器 · 广告拦截 |
| X浏览器 | 5.5.0 | `com.xbrowser.play` | 安卓7+ · 2.8MB |
| 冒泡浏览器 | 4.0.10 | `com.skymobi.browser` | 安卓2.2+ · 32位 · 1.8MB |
| 微服器 | 1.0.17 | `com.micro.server` | 安卓4.4+ · 32位 · 10.7MB |
| 快手内置Ks浏览器 | 2.1.0 | `com.ksweb.browser` | 安卓6+ · 13.7MB |
| 极速浏览器 | 1.0.100.1080 | `com.qihoo.contents` | 安卓4.1+ · 32位 · 12.9MB |
| 殆尽工具箱v1.0.2 | 1.0.0 | `com.w2a.a7dq` | 安卓6+ · 11.4MB |
| 浏览器 | 5.2.2 | `com.b300.xrz.web` | 安卓5+ · 14.6MB |
| 百度浏览器 | 5.6.4.201 | `com.baidu.browser.apps_sj` | 安卓2.1+ · 8.1MB |
| 飞视浏览器 | 4.41 | `com.ifacetv.browser` | 安卓4.1+ · 9.8MB |

### 办公（12）

| 应用 | 版本 | 包名 | 说明 |
| --- | --- | --- | --- |
| Microsoft Outlook | 4.2044.3 | `com.microsoft.office.outlook` | 邮件 · 日历 · 附件 |
| Outlook Lite | 3.59.0-minApi22 | `com.microsoft.outlooklite` | 轻量邮件客户端 |
| WPS Office | 11.0 | `cn.wps.moffice_eng` | 安卓4+ · 32位 · 17.4MB |
| 手表办公 | 1.53.0 | `com.watchoffice.suite` | WPS 三件套 · 离线编辑 |
| 日历 | 1.4.50.Develop_AW_Calendar_J31_Gcceb332_D24bc90fd | `com.xtc.calendar` | 安卓4.4+ · 32位 · 3.7MB |
| 智器阅读 | 7.4.1 | `com.smartdevices` | 安卓2.3+ · 32位 · 7.7MB |
| 极简日历 | 1.0.20151008.8f20263 | `com.jeejen.calendar` | 安卓2.2+ · 32位 · 2.4MB |
| 腕上办公 | 1.8.0 | `com.watch.office` | 日历 · 日程 · 图表 · 联系人 |
| 蓝奏云 | 0.0.15 | `com.lanzou.gwa` | 安卓2.3+ · 32位 · 1.1MB |
| 锤子日历 | 1.8 | `com.chuizirili.SS` | 安卓4+ · 32位 · 6.7MB |
| 電子郵件 | 2.403 | `com.fsck.k9` | 安卓1.5+ · 747KB |
| 静读天下专业版 | 6.5 | `com.flyersoft.moonreaderp` | 安卓2.2+ · 32位 · 8.2MB |

### 学习（19）

| 应用 | 版本 | 包名 | 说明 |
| --- | --- | --- | --- |
| DN计算器 | 2.3 | `com.dn.calculator` | 安卓1+ · 37KB |
| FBI教你读心术 | 2.6 | `com.pingshu.fbi` | 安卓2.1+ · 32位 · 5.3MB |
| GeoGebra | 5.4.925.3 | `org.geogebra.android.calculator.suite` | 图形计算器套件 |
| Lithium | 0.24.5.1 | `com.faultexception.reader` | 安卓4.1+ · 32位 · 7.2MB |
| Shake Calc | 2.5 | `de.underflow.calc` | 安卓1.6+ · 32位 · 237KB |
| 七猫免费小说 | 2.5.9 | `com.kmxs.reader` | 安卓4.4+ · 32位 · 11.8MB |
| 三角函数单位圆 | 3.26 | `processing.test.trigonometrycircleandroid` | 安卓4.4+ · 3.7MB |
| 中国法律法规 | 9.6.0 | `com.zhaozhao.zhang.chinalaw` | 法规查询 · 离线 |
| 初音電卓 | 2.7 | `biz.showten.mikcalc` | 安卓2.2+ · 32位 · 649KB |
| 学生公式大全 | 3.3.6 | `com.agiopaweg.cmkvjxbd` | 安卓3+ · 10.4MB |
| 掌阅iReader | 5.0.0.8 | `com.chaozh.iReaderFree` | 安卓2.3+ · 32位 · 10.7MB |
| 新浪新闻 | 4.2.0 | `com.sina.news` | 安卓2.3+ · 32位 · 9.3MB |
| 炫酷锁屏 | 16.5.6 | `com.vlocker.coollocker` | 安卓4+ · 32位 · 2.1MB |
| 物理实验室 | 1.1 | `com.doubao.physicslab` | 19 个离线实验场景 |
| 知乎日报 | 2.5.4 | `com.zhihu.daily.android` | 安卓4+ · 32位 · 5.1MB |
| 英汉手表词典 | 1.0 | `com.doubao.watchdict` | 离线英汉 · 手表版 |
| 计算器 | 1.12 | `com.dream.calculator` | 安卓4.4+ · 286KB |
| 金山词霸 | 2.1.0 | `com.kingsoft` | 安卓2.1+ · 7.7MB |
| 锤子计算器 | 1.0 | `com.smartisan.calculator` | 安卓4+ · 32位 · 4.1MB |

### 输入（12）

| 应用 | 版本 | 包名 | 说明 |
| --- | --- | --- | --- |
| 云游戏输入法 | 1.0.5 | `com.netease.android.inputmethod.pinyin` | 安卓4.1+ · 1.9MB |
| 唱歌合成器 | 1.1 | `com.xieyan.sing` | 安卓1.5+ · 7.2MB |
| 天行输入法 | 3.7.7 | `com.sinovoice.tianxinginput` | 安卓2.2+ · 32位 · 13.2MB |
| 搜狗输入法 | 10.11.4 | `com.sohu.inputmethod.sogou` | 26 键 · 手写 · 语音 |
| 百度输入法 | 6.8.1.4 | `com.baidu.input` | 26 键 · 手写 · 语音 |
| 百度输入法 PAD 版 | 3.0.5.6 | `com.baidu.padinput` | 平板布局 · 悬浮键盘 |
| 腕语输入法 | 1.10.1 | `com.wanyu.ime` | 26 键拼音 · 词库 · 主题 |
| 触宝输入法V5 | 5.1.3 | `com.cootek.smartinputv5` | 安卓1.6+ · 32位 · 4.2MB |
| 讯飞输入法 | 8.1.7413 | `com.iflytek.inputmethod` | 安卓2+ · 32位 · 9.0MB |
| 讯飞输入法 | 4.0.1419-CMCC | `com.iflytek.inputmethod.oem` | 安卓1.5+ · 32位 · 6.2MB |
| 讯飞输入法ColorOS版 | 4.1.1541 | `com.iflytek.inputmethod.oppo` | 安卓1.6+ · 32位 · 8.9MB |
| 谷歌拼音输入法 | 4.5.2.193126728-armeabi-v7a | `com.google.android.inputmethod.pinyin` | 安卓4.2+ · 32位 · 17.7MB |

### 图像（24）

| 应用 | 版本 | 包名 | 说明 |
| --- | --- | --- | --- |
| Apktool | 2.4.0-190516 | `com.a4455jkjh.apktool` | 安卓4.4+ · 7.2MB |
| ChatYUE | 3.0 | `com.chatyue.app` | 安卓1.5+ · 2.5MB |
| Cloudy Sky Live Wallpaper | 1.9.2 | `de.anormalmedia.android.lw.cits` | 安卓2.1+ · 32位 · 1.1MB |
| Device Info HW | 5.26.1 | `ru.andr7e.deviceinfohw` | 安卓4.1+ · 3.6MB |
| MaryJane Free | 1.15 | `fishnoodle.maryjane_free` | 安卓2.1+ · 32位 · 832KB |
| RE：哔哩终端 | 26.11.23 | `com.RobinNotBad.BiliClient.coexist` | 安卓4.4+ · 13.1MB |
| SD Maid SE | 2.1.0-rc0 | `eu.darken.sdmse` | 安卓8+ · 18.0MB |
| UniCalc | 1.0 | `com.tdrvg52.unicalc` | 安卓1+ · 246KB |
| 休闲神器 | 1.0 | `com.xiuxian.shenqi` | 安卓1+ · 390KB |
| 光影工坊 | 3.29.1 | `com.lightforge.photo` | 滤镜 · 调色 · 裁剪 · 贴纸 |
| 公式 | 8.0 | `com.nsc.mf` | 安卓3+ · 16.7MB |
| 图库 | 1.1.40030 | `com.android.gallery3d` | 安卓4+ · 5.5MB |
| 图库相册 | 1.0 | `com.poco.womens` | 安卓2.2+ · 2.6MB |
| 墨跡天氣 | 5.8.4.02 | `com.moji.mjweather` | 安卓3+ · 32位 · 13.7MB |
| 屏幕录制 | 1.4.6 | `com.miui.screenrecorder` | 安卓5+ · 32位 · 671KB |
| 录屏大师 | 2.2.8.18 | `com.screeclibinvoke` | 安卓4.1+ · 32位 · 13.3MB |
| 快拍二维码 | 2.0 | `com.lingdong.client.android` | 安卓1.5+ · 32位 · 2.0MB |
| 时间大师 | 1.1.90.Develop_AW_TimeManager_J123_Geae0fe7_Da6765e37 | `com.xtc.timemanager` | 安卓4.4+ · 32位 · 5.7MB |
| 星光動態桌布 | 5.1.3 | `com.driftwood.wallpaper.starlight.free` | 安卓2.3+ · 32位 · 6.5MB |
| 漫画人 | 2.0.0.6 | `com.ilike.cartoon` | 安卓2.3+ · 12.3MB |
| 相机 | 4.2.4.2 | `tool.android.hd.camera` | 轻量相机 · 扫码 |
| 美图看看 | 0.9.1 | `com.meitu.kankan` | 安卓1.6+ · 32位 · 3.8MB |
| 茄子快传 | 2.8.8_ww | `com.lenovo.anyshare.gps` | 安卓2.3+ · 32位 · 6.3MB |
| 豆莢盒子 | 1.7.10 | `com.doujia.box` | 安卓1.5+ · 798KB |

### 社区（15）

| 应用 | 版本 | 包名 | 说明 |
| --- | --- | --- | --- |
| BT | 0.9.29 | `com.chinasoul.bt` | 安卓4.4+ · 2.8MB |
| MaterialSM | 1.1.31 | `com.chat.sm.material` | 安卓5+ · 1.0MB |
| Old AI Chat Open 1.4 | 1.4 | `com.oac.nazhiyazi.op` | 安卓2.3+ · 32位 · 998KB |
| QQ影音 | 2.1.436 | `com.tencent.research.drop` | 安卓2.1+ · 32位 · 7.0MB |
| dpmiao | v0.0.21 | `com.rpawdev.dpmiao` | 安卓5+ · 229KB |
| 今日头条 | 6.1.7 | `com.ss.android.article.news` | 安卓4+ · 32位 · 14.4MB |
| 哔哩经典 | 0.5.2 | `tv.biliclassic` | 安卓1.6+ · 32位 · 8.7MB |
| 微博HD | 2.3.2 | `com.sina.weibotab` | 安卓3+ · 32位 · 12.3MB |
| 手机安全专家正式版 | 1.04 | `com.superdroid.security2` | 安卓1.6+ · 32位 · 842KB |
| 旧聊 | 1.3.61 | `com.im.oldchat` | 安卓2.3+ · 3.3MB |
| 漂流瓶 | 2.8 | `com.xiaoyunsha.driftbottle` | 安卓8+ · 1.9MB |
| 米游社手表版 | 2.2.00 | `com.miyoushe.watch` | 社区 · 签到 · 消息 · 游戏中心 |
| 贴吧 Lite | 4.0.0-beta.2+a6b8539 | `com.huanchengfly.tieba.post` | 安卓6+ · 14.6MB |
| 贴吧极速版 | 9.1.0.0 | `com.baidu.tieba_mini` | 安卓4.2+ · 32位 · 10.3MB |
| 超级无敌雷霆霹雳聊天 | 2.23.1 | `com.chat.sm` | 安卓2.2+ · 709KB |

