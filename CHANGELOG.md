# 更新日志

版本号规则：`versionName` 面向用户，`versionCode` 单调递增（当前 10）。所有版本**同签名**，可直接覆盖安装。
更细的排查过程见各版本发布说明与仓库 Release。

---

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
