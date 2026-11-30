#!/usr/bin/env python3
"""为知识库生成预置示范音（正常 / 慢速各一条，24kHz 单声道 48kbps MP3）。

- 读 assets/knowledge/<学段>/{words,sentences,texts}.json
- 输出 assets/knowledge/<学段>/audio/<id>_normal.mp3 / <id>_slow.mp3
- 断点续跑：已存在且非空就跳过
- 结束时打印成功/跳过/失败统计，失败清单写 tools/audio_failed.txt
"""
import asyncio, json, os, subprocess, sys

FORCE = "--force" in sys.argv

BASE = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
KN = os.path.join(BASE, "assets", "knowledge")
VOICES = [os.environ.get("TTS_VOICE", "en-US-AvaMultilingualNeural"),
          "en-US-AriaNeural", "en-US-AndrewMultilingualNeural", "en-US-JennyNeural"]
SAMPLE_RATE = "24000"
BITRATE = "48k"
CONCURRENCY = 4
TIMEOUT = 30

def list_items():
    items = []
    for grade in sorted(os.listdir(KN)):
        d = os.path.join(KN, grade)
        if not os.path.isdir(d):
            continue
        for f in ("words.json", "sentences.json", "texts.json"):
            p = os.path.join(d, f)
            if not os.path.exists(p):
                continue
            for it in json.load(open(p, encoding="utf-8")):
                items.append((grade, it))
    return items

async def synth(text, out_mp3, rate, sem, stat, item_id):
    tmp = out_mp3 + ".raw.mp3"
    async with sem:
        for attempt in range(4):
            voice = VOICES[attempt % len(VOICES)]
            try:
                import edge_tts
                await asyncio.wait_for(
                    edge_tts.Communicate(text, voice, rate=rate).save(tmp), TIMEOUT)
                subprocess.run(["ffmpeg", "-y", "-loglevel", "error", "-i", tmp,
                                "-af", "loudnorm=I=-16:TP=-1.5:LRA=11",
                                "-ar", SAMPLE_RATE, "-ac", "1", "-b:a", BITRATE,
                                "-c:a", "libmp3lame", "-q:a", "2", out_mp3],
                               check=True, timeout=60)
                if os.path.getsize(out_mp3) < 800:
                    raise ValueError("mp3 too small")
                os.remove(tmp)
                stat["ok"] += 1
                return True
            except Exception as e:
                if attempt == 3:
                    stat["fail"].append(f"{item_id} | {text} | {e}")
                    return False
                await asyncio.sleep(2)

async def main():
    if not any(s for s in ["ffmpeg"]) or subprocess.run(["which", "ffmpeg"], capture_output=True).returncode != 0:
        print("缺少 ffmpeg，安装后再跑")
        return
    items = list_items()
    print(f"待处理条目：{len(items)}，计划生成 {len(items)*2} 个 mp3")
    sem = asyncio.Semaphore(CONCURRENCY)
    stat = {"ok": 0, "skip": 0, "fail": []}
    tasks = []
    for grade, it in items:
        adir = os.path.join(KN, grade, "audio")
        os.makedirs(adir, exist_ok=True)
        for suffix, rate in (("_normal", "+0%"), ("_slow", "-20%")):
            out = os.path.join(adir, it["id"] + suffix + ".mp3")
            if os.path.exists(out) and os.path.getsize(out) > 1000:
                if not FORCE:
                    stat["skip"] += 1
                    continue
                os.remove(out)
            tasks.append(synth(it["en"], out, rate, sem, stat, it["id"] + suffix))

    done = [0]
    async def runner(t):
        await t
        done[0] += 1
        if done[0] % 50 == 0:
            print(f"  进度 {done[0]}/{len(tasks)}  ok={stat['ok']} fail={len(stat['fail'])}", flush=True)
    await asyncio.gather(*[runner(t) for t in tasks])

    print(f"\n完成：生成 {stat['ok']} · 跳过 {stat['skip']} · 失败 {len(stat['fail'])}")
    if stat["fail"]:
        with open(os.path.join(BASE, "tools", "audio_failed.txt"), "w", encoding="utf-8") as f:
            f.write("\n".join(stat["fail"]))
        print("失败清单：tools/audio_failed.txt")

asyncio.run(main())
