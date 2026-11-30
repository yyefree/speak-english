#!/usr/bin/env python3
"""生成 assets/knowledge 分层题库。

- 三年级~六年级：直接复用 Content.java 里已有的 176 句课程（按年级拆分）
- 初一~高三、CET4/CET6：项目自编教学素材（词 + 句 + 短文）
输出：assets/knowledge/<grade>/{words,sentences,texts}.json
"""
import json, os, re, sys

BASE = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
ROOT = os.path.join(BASE, "assets", "knowledge")
SRC = os.path.join(BASE, "java", "com", "talkid", "app", "Content.java")

GRADES = {
    "grade3": "小学三年级", "grade4": "小学四年级", "grade5": "小学五年级", "grade6": "小学六年级",
    "junior1": "初一", "junior2": "初二", "junior3": "初三",
    "senior1": "高一", "senior2": "高二", "senior3": "高三",
    "cet4": "大学四级", "cet6": "大学六级",
}


def parse_content():
    """从 Content.java 抽出年级 3~6 的句子，按年级分组。"""
    src = open(SRC, encoding="utf-8").read()
    var2grade = {"g3": "grade3", "g4": "grade4", "g5": "grade5", "g6": "grade6"}
    out = {k: [] for k in var2grade.values()}

    # 单元声明：new Unit("👋", "打招呼", "Greetings", g3, 0xFF...);
    decl = re.compile(r'new Unit\("([^"]*)",\s*"([^"]*)",\s*"([^"]*)",\s*(g\d)\s*,')
    add = re.compile(r'\.add\("((?:[^"\\]|\\.)*)",\s*"((?:[^"\\]|\\.)*)",\s*"((?:[^"\\]|\\.)*)"\)')
    decls = list(decl.finditer(src))
    for i, m in enumerate(decls):
        emoji, title, english, gvar = m.group(1), m.group(2), m.group(3), m.group(4)
        start, end = m.end(), (decls[i + 1].start() if i + 1 < len(decls) else len(src))
        gk = var2grade[gvar]
        for am in add.finditer(src, start, end):
            en, cn, tip = (x.replace('\\"', '"') for x in am.groups())
            out[gk].append({"topic": title, "en": en, "cn": cn, "tip": tip})
    return out


# ============ 自编素材（初中~大学） ============
CURATED = {
    "junior1": {
        "words": [("subject", "n. 科目", "/ˈsʌbdʒɪkt/"), ("favorite", "adj. 最喜欢的", "/ˈfeɪvərɪt/"),
                  ("because", "conj. 因为", "/bɪˈkɒz/"), ("lesson", "n. 课；教训", "/ˈlesn/"),
                  ("different", "adj. 不同的", "/ˈdɪfrənt/"), ("important", "adj. 重要的", "/ɪmˈpɔːtnt/"),
                  ("remember", "v. 记得", "/rɪˈmembə/"), ("borrow", "v. 借入", "/ˈbɒrəʊ/"),
                  ("library", "n. 图书馆", "/ˈlaɪbrəri/"), ("careful", "adj. 小心的", "/ˈkeəfl/"),
                  ("answer", "v./n. 回答", "/ˈɑːnsə/"), ("question", "n. 问题", "/ˈkwestʃən/"),
                  ("between", "prep. 在…之间", "/bɪˈtwiːn/"), ("during", "prep. 在…期间", "/ˈdjʊərɪŋ/"),
                  ("finish", "v. 完成", "/ˈfɪnɪʃ/"), ("prepare", "v. 准备", "/prɪˈpeə/")],
        "sentences": [("My favorite subject is English.", "我最喜欢的科目是英语。", "favorite 修饰名词时放前面"),
                      ("I like it because it is interesting.", "我喜欢它，因为它很有趣。", "because 引导原因状语从句"),
                      ("How do you go to school every day?", "你每天怎么去学校？", "How 引导方式提问"),
                      ("I usually go to school by bike.", "我通常骑自行车上学。", "by + 交通工具，不加冠词"),
                      ("Let's meet at the library after class.", "我们下课后在图书馆见吧。", "Let's 后接动词原形"),
                      ("Don't be late for the first lesson.", "第一节课别迟到。", "be late for 是固定搭配")],
        "texts": [("Hello, I am Li Ming. I am a middle school student. I get up at six thirty every morning. I go to school by bike. My favorite subject is English, because it is interesting. After school, I often read books in the library.", "你好，我是李明。我是一名中学生。我每天早上六点半起床。我骑自行车上学。我最喜欢的科目是英语，因为它很有趣。放学后，我经常在图书馆读书。", "自我介绍 + 日常作息")],
    },
    "junior2": {
        "words": [("improve", "v. 提高，改善", "/ɪmˈpruːv/"), ("suggestion", "n. 建议", "/səˈdʒestʃən/"),
                  ("communicate", "v. 交流", "/kəˈmjuːnɪkeɪt/"), ("compare", "v. 比较", "/kəmˈpeə/"),
                  ("although", "conj. 尽管", "/ɔːlˈðəʊ/"), ("unless", "conj. 除非", "/ənˈles/"),
                  ("instead", "adv. 代替，反而", "/ɪnˈsted/"), ("suppose", "v. 假设，认为", "/səˈpəʊz/"),
                  ("succeed", "v. 成功", "/səkˈsiːd/"), ("distance", "n. 距离", "/ˈdɪstəns/"),
                  ("prefer", "v. 更喜欢", "/prɪˈfɜː/"), ("advice", "n. 建议（不可数）", "/ədˈvaɪs/"),
                  ("experience", "n. 经验，经历", "/ɪkˈspɪəriəns/"), ("influence", "v./n. 影响", "/ˈɪnfluəns/"),
                  ("reduce", "v. 减少", "/rɪˈdjuːs/"), ("progress", "n. 进步", "/ˈprəʊɡres/")],
        "sentences": [("How can I improve my spoken English?", "我该怎么提高我的英语口语？", "spoken English 是固定搭配"),
                      ("It is helpful to communicate with others.", "和别人交流是有帮助的。", "It is + adj. + to do 句型"),
                      ("Unless you practise, you will not make progress.", "除非你练习，否则不会进步。", "unless 引导条件状语从句"),
                      ("I prefer reading to watching TV.", "比起看电视，我更喜欢读书。", "prefer A to B 中 to 是介词"),
                      ("Although it was raining, we went out.", "尽管下雨，我们还是出门了。", "although 不与 but 连用"),
                      ("My teacher gave me some useful advice.", "老师给了我一些有用的建议。", "advice 不可数")],
        "texts": [("Reading aloud is a good way to learn English. It helps us improve pronunciation and remember new words. We can also write down useful sentences and review them every week. If we keep practising, we will make progress step by step.", "大声朗读是学英语的好方法。它能帮助我们改善发音、记住生词。我们也可以记下有用的句子，每周复习。只要坚持练习，我们就会一步步进步。", "学习方法类短文，含定语从句")],
    },
    "junior3": {
        "words": [("challenge", "n. 挑战", "/ˈtʃælɪndʒ/"), ("realize", "v. 意识到；实现", "/ˈrɪəlaɪz/"),
                  ("responsibility", "n. 责任", "/rɪˌspɒnsəˈbɪləti/"), ("achievement", "n. 成就", "/əˈtʃiːvmənt/"),
                  ("determined", "adj. 坚定的", "/dɪˈtɜːmɪnd/"), ("opportunity", "n. 机会", "/ˌɒpəˈtjuːnəti/"),
                  ("independent", "adj. 独立的", "/ˌɪndɪˈpendənt/"), ("confident", "adj. 自信的", "/ˈkɒnfɪdənt/"),
                  ("effort", "n. 努力", "/ˈefət/"), ("attitude", "n. 态度", "/ˈætɪtjuːd/"),
                  ("manage", "v. 设法完成", "/ˈmænɪdʒ/"), ("encourage", "v. 鼓励", "/ɪnˈkʌrɪdʒ/"),
                  ("support", "v./n. 支持", "/səˈpɔːt/"), ("pressure", "n. 压力", "/ˈpreʃə/"),
                  ("balanced", "adj. 平衡的", "/ˈbælənst/"), ("value", "n./v. 价值；重视", "/ˈvæljuː/")],
        "sentences": [("Life is full of challenges and chances.", "生活充满挑战与机会。", "be full of 后接名词"),
                      ("I have realized that nothing is impossible.", "我意识到一切皆有可能。", "that 引导宾语从句"),
                      ("We should take responsibility for our choices.", "我们应该为自己的选择负责。", "take responsibility for 固定搭配"),
                      ("It is our effort that makes us stronger.", "是我们的努力让我们更强大。", "强调句 It is … that …"),
                      ("Keep a balanced attitude towards exams.", "以平衡的心态对待考试。", "attitude towards 对…的态度"),
                      ("Never give up, whatever happens.", "无论发生什么，都不要放弃。", "whatever 引导让步状语从句")],
        "texts": [("As teenagers, we face many challenges. Sometimes we feel stressed because of exams. However, pressure can also push us forward. What we need is a positive attitude and steady effort. Remember: success belongs to those who never give up.", "作为青少年，我们面对许多挑战。有时会因考试感到压力。然而压力也能推动我们前进。我们需要的是积极的态度和持续的努力。记住：成功属于永不放弃的人。", "议论文风格，中考作文常见话题")],
    },
    "senior1": {
        "words": [("explore", "v. 探索", "/ɪkˈsplɔː/"), ("persuade", "v. 说服", "/pəˈsweɪd/"),
                  ("disadvantage", "n. 缺点", "/ˌdɪsədˈvɑːntɪdʒ/"), ("curious", "adj. 好奇的", "/ˈkjʊəriəs/"),
                  ("solution", "n. 解决方案", "/səˈluːʃn/"), ("consequence", "n. 结果，后果", "/ˈkɒnsɪkwəns/"),
                  ("approach", "n./v. 方法；接近", "/əˈprəʊtʃ/"), ("typical", "adj. 典型的", "/ˈtɪpɪkl/"),
                  ("arrange", "v. 安排", "/əˈreɪndʒ/"), ("inspire", "v. 激励，启发", "/ɪnˈspaɪə/"),
                  ("independent", "adj. 独立的", "/ˌɪndɪˈpendənt/"), ("obviously", "adv. 显然", "/ˈɒbviəsli/"),
                  ("variety", "n. 多样，种类", "/vəˈraɪəti/"), ("benefit", "n./v. 好处；受益", "/ˈbenɪfɪt/"),
                  ("require", "v. 需要，要求", "/rɪˈkwaɪə/"), ("achieve", "v. 达成", "/əˈtʃiːv/")],
        "sentences": [("We should explore the world with an open mind.", "我们应以开放的心态探索世界。", "with + 抽象名词作方式状语"),
                      ("Every coin has two sides.", "凡事都有两面。", "英语谚语，议论文常用"),
                      ("Traveling broadens our horizons.", "旅行拓宽我们的视野。", "broaden horizons 固定搭配"),
                      ("It is said that practice makes perfect.", "据说熟能生巧。", "It is said that 句型"),
                      ("What matters most is how we face difficulties.", "最重要的是我们如何面对困难。", "主语从句 + 表语从句"),
                      ("Compared with the past, life is much easier.", "与过去相比，生活容易多了。", "compared with 作状语")],
        "texts": [("Traveling allows us to explore new places and different cultures. It broadens our horizons and helps us understand people who live in other parts of the world. However, traveling also requires planning and patience. In my opinion, the best journey is the one that changes the way we see the world.", "旅行让我们探索新地方与不同文化，拓宽视野，理解世界其他地方的人。但旅行也需要计划与耐心。在我看来，最好的旅程是能改变我们看世界的方式的那一次。", "高一议论文，含定语从句与插入语")],
    },
    "senior2": {
        "words": [("circumstance", "n. 情况，环境", "/ˈsɜːkəmstəns/"), ("accomplish", "v. 完成", "/əˈkʌmplɪʃ/"),
                  ("significant", "adj. 重大的", "/sɪɡˈnɪfɪkənt/"), ("consequence", "n. 后果", "/ˈkɒnsɪkwəns/"),
                  ("contribute", "v. 贡献；促成", "/kənˈtrɪbjuːt/"), ("emphasize", "v. 强调", "/ˈemfəsaɪz/"),
                  ("maintain", "v. 维持；坚持", "/meɪnˈteɪn/"), ("potential", "n./adj. 潜力；潜在的", "/pəˈtenʃl/"),
                  ("reluctant", "adj. 不情愿的", "/rɪˈlʌktənt/"), ("sufficient", "adj. 充足的", "/səˈfɪʃnt/"),
                  ("tendency", "n. 趋势", "/ˈtendənsi/"), ("transform", "v. 转变", "/trænsˈfɔːm/"),
                  ("initial", "adj. 最初的", "/ɪˈnɪʃl/"), ("identify", "v. 识别，确认", "/aɪˈdentɪfaɪ/"),
                  ("sustain", "v. 维持", "/səˈsteɪn/"), ("priority", "n. 优先事项", "/praɪˈɒrəti/")],
        "sentences": [("We can accomplish our goals if we keep trying.", "只要坚持努力就能实现目标。", "条件状语从句"),
                      ("Self-discipline contributes to success.", "自律有助于成功。", "contribute to 后接名词"),
                      ("It is significant to maintain a healthy lifestyle.", "保持健康的生活方式很重要。", "It is + adj. + to do"),
                      ("People tend to ignore small problems.", "人们往往忽视小问题。", "tend to do 表示倾向"),
                      ("Not only does reading help us think, but it also widens our view.", "阅读不仅帮助我们思考，也拓宽视野。", "Not only 置于句首需部分倒装"),
                      ("We should place education above other priorities.", "我们应把教育放在其他优先事项之上。", "place A above B")],
        "texts": [("Self-discipline is the key to success. It helps us form good habits and stay focused. Those who can control themselves are more likely to accomplish what they want. Nevertheless, self-discipline is not something we are born with; it requires daily practice and steady effort.", "自律是成功的关键。它帮助我们养成好习惯、保持专注。能掌控自己的人更容易达成目标。不过自律并非天生，它需要每天练习与持续努力。", "高二议论文，含 Nevertheless 转折")],
    },
    "senior3": {
        "words": [("sacrifice", "n./v. 牺牲", "/ˈsækrɪfaɪs/"), ("perspective", "n. 视角", "/pəˈspektɪv/"),
                  ("nevertheless", "adv. 然而", "/ˌnevəðəˈles/"), ("inevitable", "adj. 不可避免的", "/ɪnˈevɪtəbl/"),
                  ("sustainable", "adj. 可持续的", "/səˈsteɪnəbl/"), ("advocate", "v. 提倡", "/ˈædvəkeɪt/"),
                  ("acknowledge", "v. 承认", "/əkˈnɒlɪdʒ/"), ("priority", "n. 优先", "/praɪˈɒrəti/"),
                  ("fundamental", "adj. 根本的", "/ˌfʌndəˈmentl/"), ("dilemma", "n. 两难", "/dɪˈlemə/"),
                  ("compromise", "n./v. 妥协", "/ˈkɒmprəmaɪz/"), ("essential", "adj. 必要的", "/ɪˈsenʃl/"),
                  ("motivate", "v. 激励", "/ˈməʊtɪveɪt/"), ("perceive", "v. 察觉，认为", "/pəˈsiːv/"),
                  ("resilient", "adj. 有韧性的", "/rɪˈzɪliənt/"), ("outcome", "n. 结果", "/ˈaʊtkʌm/")],
        "sentences": [("We should view things from a long-term perspective.", "我们应从长远角度看待事物。", "from a … perspective 固定搭配"),
                      ("The task was difficult; nevertheless, we finished it on time.", "任务很难，不过我们按时完成了。", "nevertheless 表转折，书面语"),
                      ("It is inevitable that we will meet setbacks.", "遇到挫折是不可避免的。", "It is inevitable that 主语从句"),
                      ("Only by working together can we solve the problem.", "只有合作才能解决问题。", "Only by 置于句首需部分倒装"),
                      ("What we need is not complaint but action.", "我们需要的不是抱怨而是行动。", "not … but … 并列结构"),
                      ("Reading enables us to perceive the world differently.", "阅读让我们以不同方式感知世界。", "enable sb. to do sth.")],
        "texts": [("Life is a journey rather than a destination. What truly matters is not the result, but the courage and effort we put in along the way. Setbacks are inevitable, yet they make us resilient. As long as we keep moving forward, every step counts.", "人生是旅程而非终点。真正重要的不是结果，而是一路上付出的勇气与努力。挫折不可避免，却让我们更有韧性。只要一直向前，每一步都算数。", "高考读后续写/演讲稿风格")],
    },
    "cet4": {
        "words": [("abandon", "v. 抛弃，放弃", "/əˈbændən/"), ("adequate", "adj. 充足的", "/ˈædɪkwət/"),
                  ("analyze", "v. 分析", "/ˈænəlaɪz/"), ("capacity", "n. 容量；能力", "/kəˈpæsəti/"),
                  ("consequence", "n. 后果", "/ˈkɒnsɪkwəns/"), ("efficient", "adj. 高效的", "/ɪˈfɪʃnt/"),
                  ("emphasize", "v. 强调", "/ˈemfəsaɪz/"), ("establish", "v. 建立", "/ɪˈstæblɪʃ/"),
                  ("evidence", "n. 证据", "/ˈevɪdəns/"), ("fundamental", "adj. 基本的", "/ˌfʌndəˈmentl/"),
                  ("generate", "v. 产生", "/ˈdʒenəreɪt/"), ("impact", "n./v. 影响", "/ˈɪmpækt/"),
                  ("maintain", "v. 维持；主张", "/meɪnˈteɪn/"), ("obtain", "v. 获得", "/əbˈteɪn/"),
                  ("participate", "v. 参与", "/pɑːˈtɪsɪpeɪt/"), ("significant", "adj. 显著的", "/sɪɡˈnɪfɪkənt/")],
        "sentences": [("We need adequate time to analyze this problem.", "我们需要充足的时间分析这个问题。", "adequate 修饰不可数名词"),
                      ("Online learning provides flexible ways to gain knowledge.", "在线学习提供灵活的知识获取方式。", "way to do sth. 不定式作定语"),
                      ("It is widely acknowledged that education matters.", "人们普遍认为教育很重要。", "It is acknowledged that 句型"),
                      ("The policy has a significant impact on young people.", "这项政策对年轻人有显著影响。", "have an impact on"),
                      ("Students are encouraged to participate in social activities.", "鼓励学生参与社会活动。", "be encouraged to do"),
                      ("Never abandon your dreams even when facing difficulties.", "即使面对困难也不要放弃梦想。", "even when 引导让步状语")],
        "texts": [("Online learning has become increasingly popular. It provides flexible ways for people to gain knowledge. However, learners need self-discipline to avoid distraction. Therefore, a clear study plan is essential if we want to benefit from this new form of education.", "在线学习越来越普及，为人们获取知识提供了灵活方式。但学习者需要自律来避免分心。因此，若想从这种新形式的教育中受益，清晰的学习计划是必要的。", "四级阅读/写作风格")],
    },
    "cet6": {
        "words": [("ambiguous", "adj. 模棱两可的", "/æmˈbɪɡjuəs/"), ("dilemma", "n. 两难境地", "/dɪˈlemə/"),
                  ("facilitate", "v. 促进，使便利", "/fəˈsɪlɪteɪt/"), ("coherent", "adj. 连贯的", "/kəʊˈhɪərənt/"),
                  ("comprehensive", "adj. 全面的", "/ˌkɒmprɪˈhensɪv/"), ("constitute", "v. 构成", "/ˈkɒnstɪtjuːt/"),
                  ("diminish", "v. 减少，削弱", "/dɪˈmɪnɪʃ/"), ("elaborate", "adj./v. 详尽的；阐述", "/ɪˈlæbərət/"),
                  ("inevitable", "adj. 不可避免的", "/ɪnˈevɪtəbl/"), ("integrate", "v. 整合", "/ˈɪntɪɡreɪt/"),
                  ("perceive", "v. 感知，认为", "/pəˈsiːv/"), ("preliminary", "adj. 初步的", "/prɪˈlɪmɪnəri/"),
                  ("sustain", "v. 维持", "/səˈsteɪn/"), ("transmit", "v. 传输", "/trænzˈmɪt/"),
                  ("underlying", "adj. 潜在的，根本的", "/ˌʌndəˈlaɪɪŋ/"), ("viable", "adj. 可行的", "/ˈvaɪəbl/")],
        "sentences": [("New technologies facilitate communication across the globe.", "新技术促进全球交流。", "facilitate 后直接接名词"),
                      ("Many young people face the dilemma between career and family.", "许多年轻人面临事业与家庭的两难。", "the dilemma between A and B"),
                      ("Cultural diversity enriches our world.", "文化多样性丰富我们的世界。", "抽象名词作主语，谓语用单数"),
                      ("It is essential to integrate theory with practice.", "把理论与实践结合是必要的。", "integrate A with B"),
                      ("The underlying cause deserves comprehensive analysis.", "根本原因值得全面分析。", "deserve + 名词"),
                      ("Only a viable plan can sustain long-term growth.", "只有可行的方案才能维持长期增长。", "viable 常修饰 plan/solution")],
        "texts": [("Cultural diversity enriches our world. It reminds us that no single way of life is superior. Mutual respect helps different groups coexist harmoniously. In an increasingly connected world, the ability to understand other cultures constitutes a significant advantage for both individuals and societies.", "文化多样性丰富我们的世界，提醒我们不存在哪种生活方式高人一等。相互尊重有助于不同群体和谐共存。在日益互联的世界里，理解他者文化的能力，对个人与社会都构成显著优势。", "六级阅读/作文话题，学术书面语")],
    },
}


def build_items(grade, typ, rows, prefix):
    items = []
    for i, r in enumerate(rows, 1):
        if typ == "word":
            en, cn, phon = r
            tip = phon
            item = {"id": f"{grade}_{prefix}{i:03d}", "type": "word", "en": en, "cn": cn, "tip": tip}
        else:
            en, cn, tip = r
            item = {"id": f"{grade}_{prefix}{i:03d}", "type": typ, "en": en, "cn": cn, "tip": tip}
        item["grade"] = grade
        item["audio_slow"] = f"{item['id']}_slow.mp3"
        item["audio_normal"] = f"{item['id']}_normal.mp3"
        items.append(item)
    return items


def main():
    content = parse_content()
    for gk, gname in GRADES.items():
        d = os.path.join(ROOT, gk)
        os.makedirs(os.path.join(d, "audio"), exist_ok=True)
        words, sentences, texts = [], [], []

        if gk in content:
            rows = content[gk]
            for i, r in enumerate(rows, 1):
                sentences.append({
                    "id": f"{gk}_s{i:03d}", "grade": gk, "type": "sentence",
                    "en": r["en"], "cn": r["cn"],
                    "tip": (r["topic"] + " · " + r["tip"]) if r["tip"] else r["topic"],
                    "audio_slow": f"{gk}_s{i:03d}_slow.mp3",
                    "audio_normal": f"{gk}_s{i:03d}_normal.mp3",
                })
            # 小学阶段的 words 用课程高频词（每句抽一个关键词，避免与句子重复）
            words = build_items(gk, "word", KEYWORDS.get(gk, []), "w")
            texts = build_items(gk, "text", SIMPLE_TEXTS.get(gk, []), "t")
        else:
            data = CURATED[gk]
            words = build_items(gk, "word", data["words"], "w")
            sentences = build_items(gk, "sentence", data["sentences"], "s")
            texts = build_items(gk, "text", data["texts"], "t")

        words = merge_extra(gk, words)
        for name, arr in (("words", words), ("sentences", sentences), ("texts", texts)):
            with open(os.path.join(d, name + ".json"), "w", encoding="utf-8") as f:
                json.dump(arr, f, ensure_ascii=False, indent=2)
        print(f"{gk:8s} words={len(words):3d} sentences={len(sentences):3d} texts={len(texts)}")


KEYWORDS = {
    "grade3": [("hello", "int. 你好", "/həˈləʊ/"), ("morning", "n. 早晨", "/ˈmɔːnɪŋ/"),
               ("name", "n. 名字", "/neɪm/"), ("apple", "n. 苹果", "/ˈæpl/"),
               ("cat", "n. 猫", "/kæt/"), ("red", "adj. 红色的", "/red/"),
               ("two", "num. 二", "/tuː/"), ("happy", "adj. 快乐的", "/ˈhæpi/")],
    "grade4": [("school", "n. 学校", "/skuːl/"), ("teacher", "n. 老师", "/ˈtiːtʃə/"),
               ("student", "n. 学生", "/ˈstjuːdnt/"), ("weather", "n. 天气", "/ˈweðə/"),
               ("sunny", "adj. 晴朗的", "/ˈsʌni/"), ("favourite", "adj. 最喜欢的", "/ˈfeɪvərɪt/"),
               ("draw", "v. 画", "/drɔː/"), ("music", "n. 音乐", "/ˈmjuːzɪk/")],
    "grade5": [("festival", "n. 节日", "/ˈfestɪvl/"), ("country", "n. 国家", "/ˈkʌntri/"),
               ("visit", "v. 参观", "/ˈvɪzɪt/"), ("museum", "n. 博物馆", "/mjuˈziːəm/"),
               ("weekend", "n. 周末", "/ˌwiːkˈend/"), ("delicious", "adj. 美味的", "/dɪˈlɪʃəs/"),
               ("travel", "v./n. 旅行", "/ˈtrævl/"), ("ticket", "n. 票", "/ˈtɪkɪt/")],
    "grade6": [("hobby", "n. 爱好", "/ˈhɒbi/"), ("collect", "v. 收集", "/kəˈlekt/"),
               ("environment", "n. 环境", "/ɪnˈvaɪrənmənt/"), ("protect", "v. 保护", "/prəˈtekt/"),
               ("future", "n. 未来", "/ˈfjuːtʃə/"), ("plan", "n./v. 计划", "/plæn/"),
               ("different", "adj. 不同的", "/ˈdɪfrənt/"), ("together", "adv. 一起", "/təˈɡeðə/")],
}

SIMPLE_TEXTS = {
    "grade3": [("I see a cat. The cat is black. I like it very much.", "我看见一只猫。它是黑色的。我很喜欢它。", "三句短段落，适合第一次跟读")],
    "grade4": [("This is my school. It is big and beautiful. I have many friends here. We play together every day.", "这是我的学校。它又大又漂亮。我在这里有很多朋友。我们每天一起玩。", "介绍学校，一般现在时")],
    "grade5": [("Last weekend, I visited a museum with my family. There were many old things. We had a wonderful time.", "上周末，我和家人参观了博物馆。那里有很多古老的东西。我们度过了愉快的时光。", "一般过去时，过去式动词注意")],
    "grade6": [("Everyone has hobbies. Some like reading, and some like sports. Hobbies make our life colourful and help us relax after school.", "每个人都有爱好。有人喜欢阅读，有人喜欢运动。爱好让生活多彩，也帮我们放学后放松。", "议论文小段落")],
}


from extra_words import EXTRA


def merge_extra(gk, words):
    """把补充词表按 id 追加到 words（去重：已存在的英文不重复加）"""
    have = {w["en"].lower() for w in words}
    start = len(words) + 1
    for i, (en, cn, tip) in enumerate(EXTRA.get(gk, []), start):
        if en.lower() in have:
            continue
        words.append({
            "id": f"{gk}_w{i:03d}", "grade": gk, "type": "word",
            "en": en, "cn": cn, "tip": tip,
            "audio_slow": f"{gk}_w{i:03d}_slow.mp3",
            "audio_normal": f"{gk}_w{i:03d}_normal.mp3",
        })
        have.add(en.lower())
    return words


if __name__ == "__main__":
    main()
