# 开口说英语（Talk English）

给小学生练口语的原生 Android App：**听示范 → 跟读 → 本地离线识别 → 逐词评分 → 亮星星**。全程离线，录音不上传。

- 包名 `com.talkid.app`｜minSdk 23｜targetSdk 33｜语言：Java（无 Gradle，纯命令行构建）
- 识别引擎：Vosk 0.3.47 + `vosk-model-small-en-us-0.15`（离线，模型打包在 assets）
- 当前版本：**v1.2.7**

## 截图

| 主页：22 主题 176 句、继续上次 | 按年级分节 |
| --- | --- |
| ![主页](docs/screenshots/home.png) | ![分节](docs/screenshots/grades.png) |

| 三星：整句读对 | 两星：标红漏读的词（漏了 where） |
| --- | --- |
| ![三星](docs/screenshots/score-3star.png) | ![漏词](docs/screenshots/score-miss.png) |

> 截图取自 Android 10 x86 模拟器。该 ABI 跑不了 Vosk 离线识别（页面会提示可切打字模式），所以练习页只保留了上半部分的评分结果区；真机识别正常。

## 功能

1. **22 个主题 176 句**，覆盖小学三到六年级：
   - 三年级：打招呼 / 数字 / 颜色 / 动物 / 食物 / 家庭（48 句）
   - 四年级：学校生活 / 身体 / 天气 / 日常作息 / 兴趣爱好 / 衣服（48 句）
   - 五年级：购物 / 问路 / 打电话 / 节日 / 运动 / 健康（48 句）
   - 六年级：旅行 / 情绪 / 职业梦想 / 环保（32 句）
   每句带中文与发音小贴士

2. **在线升级**：主页点「检查更新」，直接从 GitHub Release 拉新包，带进度、可断点续传，装前验签
3. **离线知识库（12 个学段、1427 条）**：小学三年级→六年级、初一→初三、高一→高三、四六级，
   分「单词 / 句子 / 短文」三类（885 词 · 491 句 · 51 文），1427 条全部配好预生成音频（正常/慢速共 2854 段），可筛选、全局搜索、收藏、跟读评分
3. **收藏与备份**：条目级收藏，支持清空、导出/导入 txt 清单，全部本地
4. **听**：TTS / 预生成音频朗读，正常、慢速两档
5. **说**：点麦克风开始，再点结束，实时显示「听到：…」中间结果
6. **评分**：识别结果与目标句做词级对齐（LCS + 动态规划），逐词染色（读到绿、漏读红），三星制（≥85% 三星 / ≥60% 两星 / ≥30% 一星），并提示漏了哪些词
7. **激励**：星星动画与提示音、单元进度、总星星、连续练习天数、今日已练句数
8. **兜底**：麦克风或识别引擎不可用时，可切「打字」模式照样评分
9. **隐私**：识别与评分全在本地，`RECORD_AUDIO` 只用于当次跟读，代码里没有任何上传逻辑

## 目录结构

```
AndroidManifest.xml        清单（唯一权限 RECORD_AUDIO，无网络权限）
build.sh                   一键构建脚本（aapt2 + javac + d8 + zipalign + apksigner）
java/com/talkid/app/       全部 Java 源码（15 个类，含知识库 5 个）
res/                       图标与字符串
assets/audio/              预生成的示范音 352 段（176 句 × 正常/慢速，mp3）
assets/knowledge/          分层知识库：<学段>/{words,sentences,texts}.json + audio/（1427 条、2854 段 mp3）
assets/vosk-model.zip      离线识别模型（首次进入练习页解压到私有目录）
tools/gen_knowledge.py     题库生成脚本（复用课程 176 句 + 自编素材）
tools/gen_audio.py         音频批量生成（edge-tts → 16k mono 32kbps mp3，断点续跑）
vosk.aar / jna.aar         Vosk 与 JNA 依赖
```

## 怎么构建

前置：JDK 11+、Android SDK（`platforms/android-33`、`build-tools/33.0.2`）、`zip`。

```bash
export JAVA_HOME=/path/to/jdk11
export ANDROID_SDK_ROOT=~/android-sdk
bash build.sh          # 产物：build/… 与根目录 开口说英语-v<版本>.apk
```

签名用自己生成的 keystore（仓库里**不含**任何签名密钥），`build.sh` 会在缺失时自动生成一个自用密钥。

## 已知边界

- 评分是「识别结果与目标句的词级重合度」，**不是音素级发音评分**，不做精度夸大
- 模型为英文小模型（约 40MB），识别对安静环境更友好；嘈杂环境建议用打字模式兜底
- 仅 Android，未适配 iOS / 平板横屏

## 许可证

本项目以 **Apache License 2.0** 发布，全文见 [LICENSE](LICENSE)，版权与第三方归属见 [NOTICE](NOTICE)。

选 Apache-2.0 而不是 MIT 的原因：它带**明确的专利授权条款**（贡献者不因你使用本项目而对你主张专利），商用、公司内部分发都更稳；代价是要保留 NOTICE、并在修改文件时标注变更。

第三方组件与其授权（各自保留原许可，均已列在 NOTICE）：

| 组件 | 用途 | 许可 |
| --- | --- | --- |
| [alphacep/vosk-api](https://github.com/alphacep/vosk-api)（`vosk.aar`） | 离线语音识别 | Apache-2.0 |
| [vosk-model-small-en-us-0.15](https://alphacephei.com/vosk/models) | 英文识别模型 | Apache-2.0 |
| [java-native-access/jna](https://github.com/java-native-access/jna)（`jna.aar`） | Vosk 的原生调用绑定 | LGPL-2.1 / Apache-2.0 双许可（本项目按 Apache-2.0 用） |

> 二次分发请保留 [LICENSE](LICENSE) 与 [NOTICE](NOTICE)；`assets/audio` 与 `assets/knowledge/*/audio` 下的示范音为本项目自制素材，随本许可证一并授权。

## 参与贡献

改代码前请先读 [CONTRIBUTING.md](CONTRIBUTING.md)：构建方式、提交前自测清单、许可与禁止事项都写在那里。

## 反馈

遇到闪退可看 App 内「运行自检」面板的日志；提 issue 时附上机型、Android 版本、复现步骤。
