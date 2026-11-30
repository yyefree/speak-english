# 更新日志

版本号规则：`versionName` 面向用户，`versionCode` 单调递增（当前 26）。所有版本**同签名**，可直接覆盖安装。
更细的排查过程见各版本发布说明与仓库 Release。

---

## v1.5.8 · 2026-11-30（versionCode 26）

- 版本号递增包，用来跑 1.5.7 → 1.5.8 的完整应用内升级实测（下载 → 验签 → 系统「更新」→ 版本变化、进度与收藏保留）

## v1.5.7 · 2026-11-30（versionCode 25）

- 下载线路顺序反转：**加速前缀优先、GitHub 直连放最后**（国内直连常常能连上但只有 30 多 KB/s，比不通更坑）
- 换源判定改成滚动窗口：每 8 秒结算一次，窗口内不到 200KB 就切下一条，慢速线路不会再拖到十几分钟
- 界面线路序号从 1 开始（之前显示「线路 0/4」）

## v1.5.6 · 2026-11-30（versionCode 24）

- 版本号递增包，用来实测 1.5.5 → 1.5.6 的完整应用内升级：下载 → 验签 → 系统「更新」→ 版本变成 1.5.6，进度与收藏保留

## v1.5.5 · 2026-11-30（versionCode 23）

修掉「装完版本没变」的坑。

- 安装器调用补上 `ClipData`：Android 13 之后只给 `FLAG_GRANT_READ_URI_PERMISSION` 不够，系统安装器拿不到文件句柄，表现为提示已安装、实际版本不变
- 点击「立即安装」后提示「按系统提示点更新」，不再假装已装好

## v1.5.4 · 2026-11-30（versionCode 22）

- 只做一件事：验证 `PackageInstaller` 会话升级在真机/模拟器上能一路走通（下载 → 验签 → 系统「更新」确认 → 版本变化，进度与收藏保留）
- 版本号小步递增，用来实测 1.5.3 → 1.5.4 的应用内升级链路

## v1.5.3 · 2026-11-30（versionCode 21）

两点改进，都是为了让「检查更新 → 下载 → 安装」在国内网络下真的能走完。

- 下载界面显示**当前线路域名**和**实时速度**，不再只看到一个百分比
- 线路判定更细：除了「8 秒不到 250KB」，新增「8 秒没有新字节就换源」，卡死的线路能立刻切走
- 线路顺序按实测重排：安装包优先 ghfast.top（实测约 1 MB/s），其次 gh-proxy.com（约 570 KB/s），最后 ghproxy.net
- 请求头换成普通浏览器 UA，去掉 GitHub 专用 Accept 头——实测同一网络下应用内下载从约 40 KB/s 提升到 200~600 KB/s
- 安装改用 `PackageInstaller` 会话提交，结果通过 `InstallReceiver` 回传；成功/失败都有明确提示，不再依赖「未知来源」开关

## v1.5.2 · 2026-11-30（versionCode 20）

按国内网络实测，把升级的备用线路定下来。

- 清单 `docs/version.json`（约 1KB）依次从 GitHub API → gh-proxy.com → ghfast.top → 官方 raw 取，任一条通即可
- 安装包依次从 GitHub 原链 → gh-proxy.com → ghfast.top → ghproxy.net 下载；单条 8 秒内不到 250KB 判定不通，自动切下一条，已下部分续传
- 国内实测：gh-proxy.com 清单 0.99s、资产 Range 206；ghfast.top 清单 2.4s、Range 206；ghproxy.net 对 GitHub 返回 502 排最后；jsDelivr 因仓库超 50MB 限制不可用，已弃用
- 新增 `tools/make_version_json.py`，发版后跑一次自动写清单

## v1.5.1 · 2026-11-30（versionCode 19）

- 检查更新与下载首次加入多线路回退（该版清单顺序未按实测排序，1.5.2 修正）
- 全部线路都不通时提示「所有线路都不通：…」，不再只说「连不上 GitHub」

## v1.5.0 · 2026-11-30（versionCode 18）

把安装包从 185MB 压到 71MB，功能不变。

- 649 条知识库的 1298 段示范音由 16k PCM wav 改成 16k 单声道 32kbps mp3：100MB → 16MB
- 主页那套 176 句练习音频（原来的 wav 32MB）改为只留已有 mp3 版本并删掉重复的 wav 目录
- `WavPlayer` 从 AudioTrack 直出 PCM 改为 MediaPlayer 播 mp3（先拷到缓存再播，兼容性最好）；mp3 里没有 PCM 可算 RMS，波形改为按节拍的电平示意
- 剩余大头是 Vosk 离线识别模型 40MB，识别仍完全离线

## v1.4.2 · 2026-11-30（versionCode 17）

修一个会让「检查更新」永远报有新版本的比较 bug。

- 之前是拿 Release 的 `v1.4.0` 折算成 10400 去比 `versionCode`(15/16)，量纲完全不同，结果永远「有新版本」
- 现在两边统一按版本名折算（`v1.4.1` ↔ 当前 1.4.1），已是最新时按钮回到「🔄 检查更新 · vX」，不再误报
- `parseCode` 顺带忽略 `-dev`/`-beta` 之类后缀；安装校验同时要求版本名与 versionCode 都更新
## v1.4.1 · 2026-11-30（versionCode 16）

在线升级端到端实测后的收尾。

- 升级装完、应用重新启动时自动清掉 `cacheDir/update/` 里那份 185MB 安装包（只有缓存包版本仍高于已装版本时才保留，用于断点续传）
- 实测链路已跑通：静默检查 → 发现 v1.4.0 → 弹窗 → 下载 185MB（进度条）→ 验签通过 → 系统安装器「更新」→ 版本变 1.4.0、收藏数据保留

## v1.4.0 · 2026-11-30（versionCode 15）

新增**在线升级**：不用再手动找 APK。

- 主页新增「🔄 检查更新 · vX」按钮，显示当前版本；启动时静默检查（一天最多一次，失败不打扰）
- 数据源是 GitHub Release 的 latest 接口，只认 `*.apk` 资产；版本号 `v1.4.0` → 10400 比较，比 versionCode 大的才提示
- 发现新版弹窗写清楚：当前版本 → 新版本、安装包体积、更新说明，避免一上来偷偷下 185MB
- 下载带进度、支持 **Range 断点续传**（取消/失败后再点会接着下），存 `cacheDir/update/`
- 装之前三段校验：包名 `com.talkid.app`、versionCode 必须比当前新、**签名 SHA-256 必须与当前版本一致**，任一条不满足直接丢弃并提示
- 安装走自己实现的只读 `ApkProvider`（`content://com.talkid.app.fileprovider/...`），不额外引入 AndroidX
- Android 8+ 未开「安装未知应用」时，引导跳到本应用的授权页再回来点一次
- 权限新增 `INTERNET` 与 `REQUEST_INSTALL_PACKAGES`；除升级外不做任何联网（识别、音频仍然全离线）

## v1.3.3 · 2026-11-30（versionCode 14）

修「明明读全了却提示漏读」的两类原因。

- **主因：Vosk 分段结果被后者覆盖**。说一句话中间停顿 >1.5s 时，Kaldi 会把一句切成 2~3 个 final，旧代码每段都覆盖 `lastText`，最后只剩最后一段参与评分（实测同一句 29% / 5 个词被判漏 → 现在 86% / 只漏 1 个真错词）。`VoskASR` 增加累积缓冲，final 与 final-result 都追加而非替换。
- **次因：逐词严格 equals**。Vosk 小模型常输出同音词或数字：`two→to`、`four→for`、`see→sea`、`eight→8`、`I'm` 折成 `i am`。`Content.words()` 增加阿拉伯数字→英文读法；`SpeechScore` 增加同音表、「长度 ≥5 且编辑距离 =1」、单复数词尾 s、3~4 字母短词只差元音（big/beg）四层容忍；`cat/car` 这类辅音差异仍判错。
- 提示文案从「漏了：」改成「没听出来的：」并加一句「如果确实读了，读慢一点，词与词之间留半拍再试」，避免把识别偏差说成孩子漏读。

## v1.3.2 · 2026-11-30（versionCode 13）

Android 13 模拟器实测后修一个交互 bug。

- 修复：在条目详情页收藏/取消收藏后返回列表，列表行星标与顶部「收藏 N」不刷新（数据其实已写入 SharedPreferences，只是列表页缺 `onResume` 重绘）
- `KnowledgeListActivity` 增加 `onResume()` → `render()`

## v1.3.1 · 2026-11-30（versionCode 12）

给知识库补上**预生成示范音**，并把词量扩到每段 23~40 个。

- 全部 649 条（413 词 · 224 句 · 12 文）配齐 `_normal` / `_slow` 两条音频，共 1298 段
- 音频规格：16kHz / 16bit / 单声道 PCM WAV（`AudioTrack` 直读，不依赖机型解码器）
- 音色 `en-US-JennyNeural`，慢速 -20%，正常 0%
- 新增 `tools/gen_audio.py`：并发 4、超时 30s、失败重试 3 次、断点续跑，本次 0 失败
- 新增 `tools/extra_words.py`：给 12 个学段各补一批常用词（word 条目 160 → 413）
- 体积提醒：APK 从 88MB 涨到 185MB，全是音频

## v1.3.0 · 2026-11-30（versionCode 11）

新增**离线知识库**，课程之外多了一条从小学到大学的跟读线；课程进度与知识库互不干扰。

**知识库**
- 12 个学段：小学三年级→六年级、初一→初三、高一→高三、CET4、CET6
- 共 396 条：160 词 · 224 句 · 12 篇短文（小学 176 句直接复用已有课程，其余为项目自编素材）
- 数据结构：`assets/knowledge/<学段>/{words,sentences,texts}.json`，新增学段只加文件夹与 json，不用改代码
- 列表页四档筛选（全部/单词/句子/短文），全局搜索支持英文与中文释义
- 详情页：听一听 / 慢速 / 跟读评分（复用 Vosk + SpeechScore）/ 上一条·下一条
- 音频：优先播 `assets/knowledge/<学段>/audio/<id>_normal.wav`，没有则退回系统英文 TTS

**收藏**
- 条目级收藏（只存 id，题库更新不丢），我的收藏页可筛选、清空、导出/导入 txt 清单
- 知识库星级独立存储，与课程星级的 unit/index 体系分开

**工程**
- 新增 `Cards.java`（卡片/条目行外观）、`Knowledge.java`（资产加载）、`KnowledgeStore.java`（收藏+星级）
- 新增 `tools/gen_knowledge.py`：从 Content.java 抽 176 句 + 自编素材，一键生成 36 个 json
- 清单新增 5 个 Activity；主页顶部加「📖 知识库」「⭐ 我的收藏」入口

## v1.2.7 · 2026-11-29（versionCode 10）

按《代码审查报告》的 P0/P1 清单修复，改动 7 个文件，内容与语音不变。

**崩溃修复**
- 识别器关闭与录音线程存在竞态（native use-after-free）：`stopAndGetText()` / `cancel()` 改为 `join(2500)`，线程仍存活时不再释放 native 对象，直接返回最后一次 partial
- `lastIndex` / `unit` 越界导致闪退：写入侧裁剪 + 读取侧兜底 + 导入统一走 `setLast()`
- `CrashLog.install()` 每个 Activity 套一层导致泄漏：改为进程内只注册一次

**体验修复**
- 缩写归一：新增 22 条缩写表（`I'm → i am`、`don't → do not`…），并把结果映射回原文词，高亮不再错位；实测 `I'm fine, thank you.` 由 2 星纠正为 3 星
- 慢速开关真正生效（按钮文案随状态切换），不再影响「听一听」
- 快照落盘移出主线程，300ms 内多次写入合并为一次 `fsync`
- 麦克风打开去掉 400ms 阻塞重试
- 「重试加载模型」先回收旧识别器，避免两份 40MB 模型并存
- 录音前先停掉外放，避免把自己的声音录进去

**健壮性**
- 导入校验 `schema/app/version`，非本 App 的进度文件明确报错
- 导入键白名单 + 1MB 上限；`readText()` 循环读满
- 模型解压加 zip-slip 校验，成功后删除临时 zip

**工程卫生**
- 清单移除未使用的 `INTERNET`、`WAKE_LOCK` 与 `usesCleartextTraffic`
- `build.sh` 版本号改为单一变量注入

## v1.2.6 · 2026-11-29（versionCode 9）

进度持久化：每句星级（只升不降）、每句练习次数、连续天数、今日句数、上次学到哪句，全部落 `SharedPreferences` 分键存储，跨天自动归零。

## v1.2.5 · 2026-11-29（versionCode 8）

- 修「麦克风打不开」：`16000/48000/44100` × `VOICE_RECOGNITION/MIC/DEFAULT` 九种组合逐个尝试，可用即用
- 只能拿到 48k/44.1k 时，录音期间线性插值实时降到 16k 再喂 Vosk
- 首次占用失败等 400ms 重试一次；点话筒前先检查 `RECORD_AUDIO`

## v1.2.4 · 2026-11-29（versionCode 7）

修「点话筒闪退」：v1.2.3 给 Vosk 传 grammar 约束，而 `vosk-model-small-en-us-0.15` 不带 dynamic graph，native 层直接 abort（Java 捕获不到）。撤掉 grammar 约束。

## v1.2.3 · 2026-11-29（versionCode 6）

「听」重做：弃用 `MediaPlayer` 解码 mp3，352 段语音改生成为 16kHz/16bit/单声道 **PCM WAV**，用 `AudioTrack` 直接写裸 PCM，绕开 ROM 解码器差异；新增录音波形显示。

## v1.2.2 · 2026-11-29（versionCode 5）

修「听一听无声」：旧代码 `afd.close()` 在 `prepare()` 之前调用，fd 已失效。改为保持 fd 生命周期或在关闭前完成准备。

## v1.2.1 · 2026-11-29（versionCode 4）

内部重建版本，无对外功能变化（APK 体积与 v1.2.0 一致）。

## v1.2.0 · 2026-11-29（versionCode 3）

课程从 6 主题 48 句扩展到 **22 主题 176 句**（三到六年级），示范音同步补齐到 352 段。

## v1.1.0 · 2026-11-29（versionCode 2）

不再依赖系统英文 TTS：用 `en-US-AnaNeural` 离线预生成 48 句 × 2 档示范音并打包进 assets；系统 TTS 降级为兜底。

## v1.0.0 · 2026-11-29（versionCode 1）

首个可用版本：6 单元 48 句、听/说/评分闭环、三星制、离线 Vosk 识别（模型打包在 assets）、纯命令行构建、进度本地存储。
