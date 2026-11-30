#!/usr/bin/env python3
"""题库扩容（第二批）：只追加，不改动已有条目、不改 UI。

- 读 assets/knowledge/<学段>/{words,sentences,texts}.json
- 追加本文件里的素材，id 接着现有最大序号往后编
- 按 en 去重（同一学段内英文重复的直接跳过）
- 写完打印每个学段的增量与总量，并生成 tools/knowledge_report.csv

用法：python3 tools/expand_bank_2.py
"""
import csv, json, os, re

BASE = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
KN = os.path.join(BASE, "assets", "knowledge")
CTX = "gaokao"

# en | cn | tip
DATA = {
    "grade3": {
        "words": [
            ("apple", "n. 苹果", "/ˈæpl/"),
            ("banana", "n. 香蕉", "/bəˈnɑːnə/"),
            ("orange", "n. 橙子", "/ˈɔːrɪndʒ/"),
            ("grape", "n. 葡萄", "/ɡreɪp/"),
            ("bread", "n. 面包", "/bred/"),
            ("milk", "n. 牛奶", "/mɪlk/"),
            ("water", "n. 水", "/ˈwɔːtər/"),
            ("rice", "n. 米饭", "/raɪs/"),
            ("cat", "n. 猫", "/kæt/"),
            ("dog", "n. 狗", "/dɔːɡ/"),
            ("bird", "n. 鸟", "/bɜːrd/"),
            ("fish", "n. 鱼", "/fɪʃ/"),
            ("duck", "n. 鸭子", "/dʌk/"),
            ("rabbit", "n. 兔子", "/ˈræbɪt/"),
            ("tree", "n. 树", "/triː/"),
            ("flower", "n. 花", "/ˈflaʊər/"),
            ("sun", "n. 太阳", "/sʌn/"),
            ("moon", "n. 月亮", "/muːn/"),
            ("star", "n. 星星", "/stɑːr/"),
            ("rain", "n. 雨；v. 下雨", "/reɪn/"),
        ],
        "sentences": [
            ("I like apples very much.", "我非常喜欢苹果。", "like + 名词复数"),
            ("This is my new schoolbag.", "这是我的新书包。", "this is 指近处单数"),
            ("My mother is a teacher.", "我妈妈是一名老师。", "第三人称单数用 is"),
            ("The cat is under the table.", "猫在桌子下面。", "under 表示在……下面"),
            ("I can swim very well.", "我游泳游得很好。", "can + 动词原形"),
            ("Let us go to the park.", "我们去公园吧。", "Let us 后面跟动词原形"),
            ("How many books do you have?", "你有多少本书？", "How many + 可数名词复数"),
            ("What color is your bag?", "你的包是什么颜色？", "What color 问颜色"),
            ("It is sunny today.", "今天天气晴朗。", "It is + 天气形容词"),
            ("I have two brothers.", "我有两个兄弟。", "复数 brother 加 s"),
            ("She likes reading books.", "她喜欢读书。", "第三人称单数 like 加 s"),
            ("We play football after school.", "放学后我们踢足球。", "after school 放学后"),
            ("The bird can fly high.", "这只鸟能飞得很高。", "can fly 能飞"),
            ("Please close the door.", "请关门。", "祈使句用动词原形"),
            ("I am hungry now.", "我现在饿了。", "I am + 形容词"),
            ("Good morning, Miss Li.", "早上好，李老师。", "对老师用 Miss/Mr + 姓"),
        ],
        "texts": [
            ("My Family\nI have a small family. There are four people in my family: my father, my mother, my sister and me. My father is a doctor. My mother is a nurse. My sister is only five years old. We often go to the park on Sundays. I love my family very much.",
             "我的家\n我有个小家庭，家里有四个人：爸爸、妈妈、姐姐和我。爸爸是医生，妈妈是护士，姐姐只有五岁。我们常在周日去公园。我很爱我的家。",
             "三年级短文，家庭成员主题"),
            ("My Day\nI get up at six every morning. I wash my face and brush my teeth. Then I have breakfast with my parents. I go to school at seven thirty. In the afternoon, I play games with my friends. I go to bed at nine.",
             "我的一天\n我每天早上六点起床，洗脸刷牙，然后和爸爸妈妈一起吃早饭。七点半我去上学。下午我和朋友一起玩游戏。九点我上床睡觉。",
             "三年级短文，日常作息"),
            ("The Little Cat\nA little cat lives in my garden. It is white and black. It likes fish and milk. When I come home, it runs to me. I give it some food. Now it is my best friend.",
             "小猫\n一只小猫住在我家花园里，它的毛是黑白相间的。它喜欢鱼和牛奶。我回家时，它会跑向我。我给它一些食物。现在它是我最好的朋友。",
             "三年级短文，动物主题"),
        ],
    },
    "grade4": {
        "words": [
            ("teacher", "n. 老师", "/ˈtiːtʃər/"),
            ("student", "n. 学生", "/ˈstuːdənt/"),
            ("doctor", "n. 医生", "/ˈdɑːktər/"),
            ("nurse", "n. 护士", "/nɜːrs/"),
            ("farmer", "n. 农民", "/ˈfɑːrmər/"),
            ("driver", "n. 司机", "/ˈdraɪvər/"),
            ("police", "n. 警察", "/ˈpoʊlɪs/"),
            ("kitchen", "n. 厨房", "/ˈkɪtʃən/"),
            ("bedroom", "n. 卧室", "/ˈbedruːm/"),
            ("garden", "n. 花园", "/ˈɡɑːrdn/"),
            ("library", "n. 图书馆", "/ˈlaɪbreri/"),
            ("playground", "n. 操场", "/ˈpleɪɡraʊnd/"),
            ("weekend", "n. 周末", "/ˈwiːkend/"),
            ("holiday", "n. 假日", "/ˈhɑːlədeɪ/"),
            ("weather", "n. 天气", "/ˈweðər/"),
            ("windy", "adj. 有风的", "/ˈwɪndi/"),
            ("cloudy", "adj. 多云的", "/ˈklaʊdi/"),
            ("snowy", "adj. 下雪的", "/ˈsnoʊi/"),
            ("delicious", "adj. 美味的", "/dɪˈlɪʃəs/"),
            ("friendly", "adj. 友好的", "/ˈfrendli/"),
        ],
        "sentences": [
            ("My father works in a hospital.", "我爸爸在医院工作。", "第三人称单数动词加 s"),
            ("There are many books in the library.", "图书馆里有很多书。", "There are + 复数"),
            ("It is windy and cold today.", "今天风大又冷。", "天气用 it 作主语"),
            ("I usually get up at seven.", "我通常七点起床。", "usually 表示习惯"),
            ("What does your mother do?", "你妈妈是做什么的？", "问职业用 What does ... do"),
            ("She is cooking in the kitchen.", "她正在厨房做饭。", "现在进行时 be + doing"),
            ("We will visit my grandma this weekend.", "这个周末我们要去看奶奶。", "will + 动词原形"),
            ("The playground is behind the classroom.", "操场在教学楼后面。", "behind 表示在……后面"),
            ("These apples are very delicious.", "这些苹果非常美味。", "these + 复数名词"),
            ("Can you help me, please?", "你能帮我一下吗？", "Can you ... please 礼貌请求"),
            ("I am going to buy a new bike.", "我打算买一辆新自行车。", "be going to 表示打算"),
            ("He does his homework every evening.", "他每天晚上做作业。", "does 第三人称单数"),
            ("The weather is nice in autumn.", "秋天天气很好。", "in + 季节"),
            ("My sister is two years older than me.", "我姐姐比我大两岁。", "比较级 older than"),
            ("Please be quiet in the library.", "在图书馆请保持安静。", "be + 形容词 祈使句"),
            ("There is a bird in the tree.", "树上有一只鸟。", "There is + 单数"),
        ],
        "texts": [
            ("A Busy Weekend\nLast weekend I was very busy. On Saturday morning, I cleaned my room and watered the flowers. In the afternoon, I went shopping with my mother. On Sunday, I visited my grandparents and helped them cook dinner. I was tired but happy.",
             "忙碌的周末\n上个周末我很忙。周六上午我打扫房间、给花浇水；下午和妈妈去购物。周日我去看爷爷奶奶，还帮他们做晚饭。我很累但很开心。",
             "四年级短文，一般过去时"),
            ("My Good Friend\nMy good friend is Tom. He is eleven years old. He is tall and has short hair. He likes playing basketball and reading stories. He is friendly to everyone. We often do homework together.",
             "我的好朋友\n我的好朋友是汤姆，他十一岁，个子高，短头发。他喜欢打篮球和读故事。他对每个人都很友好。我们常一起做作业。",
             "四年级短文，人物描写"),
            ("The Four Seasons\nThere are four seasons in a year. Spring is warm and the flowers are beautiful. Summer is hot, and we can swim. Autumn is cool and the leaves turn yellow. Winter is cold, and we can make snowmen.",
             "四季\n一年有四季。春天温暖，花儿很美；夏天炎热，我们可以游泳；秋天凉爽，树叶变黄；冬天寒冷，我们可以堆雪人。",
             "四年级短文，季节主题"),
        ],
    },
    "grade5": {
        "words": [
            ("important", "adj. 重要的", "/ɪmˈpɔːrtnt/"),
            ("difficult", "adj. 困难的", "/ˈdɪfɪkəlt/"),
            ("careful", "adj. 仔细的", "/ˈkerfl/"),
            ("dangerous", "adj. 危险的", "/ˈdeɪndʒərəs/"),
            ("excited", "adj. 兴奋的", "/ɪkˈsaɪtɪd/"),
            ("surprised", "adj. 惊讶的", "/sərˈpraɪzd/"),
            ("remember", "v. 记得", "/rɪˈmembər/"),
            ("practice", "v. 练习", "/ˈpræktɪs/"),
            ("improve", "v. 提高", "/ɪmˈpruːv/"),
            ("prepare", "v. 准备", "/prɪˈper/"),
            ("decide", "v. 决定", "/dɪˈsaɪd/"),
            ("describe", "v. 描述", "/dɪˈskraɪb/"),
            ("protect", "v. 保护", "/prəˈtekt/"),
            ("environment", "n. 环境", "/ɪnˈvaɪrənmənt/"),
            ("volunteer", "n. 志愿者", "/ˌvɑːlənˈtɪr/"),
            ("competition", "n. 比赛", "/ˌkɑːmpəˈtɪʃən/"),
            ("knowledge", "n. 知识", "/ˈnɑːlɪdʒ/"),
            ("experience", "n. 经历", "/ɪkˈspɪriəns/"),
            ("progress", "n. 进步", "/ˈprɑːɡres/"),
            ("habit", "n. 习惯", "/ˈhæbɪt/"),
        ],
        "sentences": [
            ("It is important to learn English well.", "学好英语很重要。", "It is + adj + to do"),
            ("I am excited about the school trip.", "我对这次学校旅行感到兴奋。", "be excited about"),
            ("She practices speaking English every day.", "她每天练习说英语。", "practice doing"),
            ("We should protect the environment.", "我们应该保护环境。", "should + 动词原形"),
            ("Remember to close the window.", "记得关窗。", "remember to do 记得去做"),
            ("The math problem is too difficult for me.", "这道数学题对我来说太难了。", "too ... for sb"),
            ("He decided to join the reading club.", "他决定加入读书俱乐部。", "decide to do"),
            ("My English has improved a lot this term.", "这学期我的英语进步很大。", "现在完成时 has improved"),
            ("Can you describe what you saw?", "你能描述一下你看到的吗？", "describe 后接宾语从句"),
            ("We are preparing for the singing competition.", "我们正在为歌唱比赛做准备。", "prepare for"),
            ("Reading good books is a useful habit.", "读好书是一个有用的习惯。", "动名词作主语"),
            ("There are more and more volunteers in our city.", "我们城市的志愿者越来越多。", "more and more 越来越"),
            ("Please be careful when you cross the road.", "过马路时要小心。", "when 引导时间状语从句"),
            ("I was surprised to see him here.", "在这里看到他让我很惊讶。", "be surprised to do"),
            ("Learning from mistakes is a kind of progress.", "从错误中学习也是一种进步。", "动名词主语 + is"),
            ("It took me two hours to finish the work.", "完成这项工作花了我两小时。", "It takes sb + 时间 + to do"),
        ],
        "texts": [
            ("How I Learn English\nI learn English in three ways. First, I listen to English songs and read after them. Second, I keep a small notebook and write down new words every day. Third, I talk with my classmates in simple English. Little by little, I find English easier and more interesting.",
             "我怎样学英语\n我用三种方式学英语。第一，听英文歌并跟着读；第二，准备小本子，每天记下新单词；第三，和同学用简单英语交谈。渐渐地，我发现英语更容易、更有趣了。",
             "五年级短文，学习方法"),
            ("A Helpful Volunteer\nLast summer, I worked as a volunteer in the community library. I helped children find books and taught them how to read new words. Although I was busy every day, I felt very happy. I learned that helping others is also helping ourselves.",
             "热心的志愿者\n去年夏天，我在社区图书馆当志愿者，帮孩子们找书、教他们读新单词。虽然每天很忙，我却很开心。我明白了帮助别人也是帮助自己。",
             "五年级短文，志愿服务"),
            ("Protect Our Earth\nOur earth is in trouble. Too much rubbish makes rivers and soil dirty. We can do small things to help: use both sides of paper, take a cloth bag when shopping, and turn off the lights when we leave a room. If everyone does a little, the earth will be much better.",
             "保护我们的地球\n我们的地球遇到了麻烦，太多垃圾让河流和土壤变脏。我们可以做小事来帮忙：纸两面用、购物带布袋、离开房间关灯。如果每个人都做一点，地球会好很多。",
             "五年级短文，环保主题"),
        ],
    },
    "grade6": {
        "words": [
            ("achieve", "v. 实现，达到", "/əˈtʃiːv/"),
            ("provide", "v. 提供", "/prəˈvaɪd/"),
            ("require", "v. 需要，要求", "/rɪˈkwaɪər/"),
            ("suggest", "v. 建议", "/səˈdʒest/"),
            ("imagine", "v. 想象", "/ɪˈmædʒɪn/"),
            ("express", "v. 表达", "/ɪkˈspres/"),
            ("support", "v. 支持", "/səˈpɔːrt/"),
            ("encourage", "v. 鼓励", "/ɪnˈkɜːrɪdʒ/"),
            ("challenge", "n. 挑战", "/ˈtʃælɪndʒ/"),
            ("opportunity", "n. 机会", "/ˌɑːpərˈtuːnəti/"),
            ("confidence", "n. 自信", "/ˈkɑːnfɪdəns/"),
            ("attention", "n. 注意力", "/əˈtenʃən/"),
            ("pressure", "n. 压力", "/ˈpreʃər/"),
            ("balance", "n. 平衡；v. 平衡", "/ˈbæləns/"),
            ("independent", "adj. 独立的", "/ˌɪndɪˈpendənt/"),
            ("patient", "adj. 有耐心的", "/ˈpeɪʃənt/"),
            ("curious", "adj. 好奇的", "/ˈkjʊriəs/"),
            ("creative", "adj. 有创造力的", "/kriˈeɪtɪv/"),
            ("responsible", "adj. 有责任的", "/rɪˈspɑːnsəbl/"),
            ("valuable", "adj. 有价值的", "/ˈvæljuəbl/"),
        ],
        "sentences": [
            ("If you work hard, you will achieve your goal.", "如果你努力，就会实现目标。", "if 引导条件状语从句，主句用 will"),
            ("The book provides useful information for us.", "这本书为我们提供了有用的信息。", "provide sth for sb"),
            ("My teacher encouraged me to speak in public.", "老师鼓励我当众发言。", "encourage sb to do"),
            ("Nothing is impossible if you keep trying.", "只要不断尝试，没有什么不可能。", "if 从句用一般现在时"),
            ("I suggest that we start earlier tomorrow.", "我建议我们明天早点出发。", "suggest that + 主语 + 动词原形"),
            ("Reading widely helps us express our ideas clearly.", "广泛阅读有助于我们清楚表达想法。", "help sb do sth"),
            ("We should learn to balance study and rest.", "我们应该学会平衡学习与休息。", "balance A and B"),
            ("It is valuable to listen to different opinions.", "倾听不同意见是有价值的。", "It is + adj + to do"),
            ("He is responsible for cleaning the classroom.", "他负责打扫教室。", "be responsible for"),
            ("Being patient is the first step to success.", "耐心是成功的第一步。", "动名词作主语"),
            ("We are curious about the world around us.", "我们对周围的世界充满好奇。", "be curious about"),
            ("Don't be afraid of making mistakes.", "不要害怕犯错。", "be afraid of doing"),
            ("The competition gave me a chance to grow.", "这次比赛给了我成长的机会。", "give sb a chance to do"),
            ("Learning a language requires time and practice.", "学一门语言需要时间和练习。", "require + 名词"),
            ("Try to imagine life without the Internet.", "试着想象没有互联网的生活。", "imagine + 名词/动名词"),
            ("Keep a diary and write down your feelings.", "坚持写日记，记录你的感受。", "write down 记下"),
        ],
        "texts": [
            ("A Letter to My Future Self\nDear future me, I hope you are healthy and happy. Right now I am a student in Grade Six. I am a little afraid of the new school, but I am also excited. I will work hard and make new friends. Please remember: be kind, be brave, and never give up.",
             "写给未来的自己\n亲爱的未来的我，希望你健康快乐。现在的我是六年级学生，对新学校有点害怕，但也很兴奋。我会努力学习、交新朋友。请记住：善良、勇敢、永不放弃。",
             "六年级短文，书信体"),
            ("Small Habits, Big Change\nNobody can change the world in one day, but everyone can change a little every day. Getting up ten minutes earlier gives you a calm morning. Reading for twenty minutes adds up to over a hundred hours a year. Small habits are like seeds: invisible today, powerful tomorrow.",
             "小习惯，大改变\n没有人能一天改变世界，但每个人都能每天改变一点。早起床十分钟，你就有从容的早晨；每天读二十分钟书，一年就是一百多个小时。小习惯像种子：今天看不见，明天很有力。",
             "六年级短文，习惯与坚持"),
            ("The Power of Teamwork\nLast term our class had a singing competition. At first we argued about the song. Then we decided to vote. Everyone practiced at noon and helped each other. On the day of the competition, we sang together and won second prize. I learned that teamwork makes ordinary people do extraordinary things.",
             "团队合作的力量\n上学期我们班参加歌唱比赛。起初大家为选歌争论，后来决定投票。每个人中午都练习、互相帮助。比赛那天我们一起唱，得了二等奖。我明白了团队合作能让普通人做出不平凡的事。",
             "六年级短文，团队合作"),
            ("Why We Should Read\nReading opens a window to the world. It takes us to places we have never been and lets us meet people we will never know. Reading also makes us patient, because a good story needs time. When you feel bored, pick up a book; when you feel sad, a book can be a quiet friend.",
             "为什么要读书\n阅读为我们打开一扇看世界的窗，带我们去没去过的地方，遇见不会认识的人。阅读也让我们变得有耐心，因为好故事需要时间。无聊时拿起一本书，难过时书是安静的朋友。",
             "六年级短文，阅读主题"),
        ],
    },
}

# 初高中、四六级素材放在同目录另一个文件里，避免单文件过长
EXTRA = os.path.join(BASE, "tools", "expand_bank_2_extra.py")


def next_index(items, prefix):
    mx = 0
    for it in items:
        m = re.search(re.escape(prefix) + r"(\d+)$", it.get("id", ""))
        if m:
            mx = max(mx, int(m.group(1)))
    return mx + 1


def append(grade, kind, rows):
    path = os.path.join(KN, grade, kind + ".json")
    items = json.load(open(path, encoding="utf-8")) if os.path.exists(path) else []
    tag = {"words": "w", "sentences": "s", "texts": "t"}[kind]
    typ = {"words": "word", "sentences": "sentence", "texts": "text"}[kind]
    seen = {it["en"].strip().lower() for it in items}
    idx = next_index(items, f"{grade}_{tag}")
    added = 0
    for row in rows:
        en, cn, tip = row
        key = en.strip().lower()
        if key in seen:
            continue
        iid = f"{grade}_{tag}{idx:03d}"
        items.append({
            "id": iid,
            "type": typ,
            "en": en,
            "cn": cn,
            "tip": tip,
            "grade": grade,
            "audio_slow": f"{iid}_slow.mp3",
            "audio_normal": f"{iid}_normal.mp3",
        })
        seen.add(key)
        idx += 1
        added += 1
    json.dump(items, open(path, "w", encoding="utf-8"), ensure_ascii=False, indent=2)
    open(path, "a", encoding="utf-8").write("\n")
    return added, len(items)


def main():
    extra = {}
    if os.path.exists(EXTRA):
        ns = {}
        exec(open(EXTRA, encoding="utf-8").read(), ns)
        extra = ns.get("DATA", {})
    all_data = dict(DATA)
    for g, v in extra.items():
        all_data.setdefault(g, {})
        for k, rows in v.items():
            all_data[g].setdefault(k, [])
            all_data[g][k] = all_data[g][k] + rows

    report = []
    total_add = 0
    for grade, v in all_data.items():
        for kind in ("words", "sentences", "texts"):
            rows = v.get(kind) or []
            if not rows:
                continue
            added, total = append(grade, kind, rows)
            total_add += added
            report.append([grade, kind, len(rows), added, total])
            print(f"{grade:8s} {kind:10s} 计划 {len(rows):3d} 新增 {added:3d} 现有总量 {total:4d}")

    with open(os.path.join(BASE, "tools", "knowledge_report.csv"), "w", newline="", encoding="utf-8") as f:
        w = csv.writer(f)
        w.writerow(["学段", "类型", "计划条数", "本次新增", "扩容后总量"])
        w.writerows(report)
        w.writerow(["合计", "-", sum(r[2] for r in report), total_add, sum(r[4] for r in report)])
    print(f"\n本次新增合计 {total_add} 条，报告见 tools/knowledge_report.csv")


if __name__ == "__main__":
    main()
