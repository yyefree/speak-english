package com.talkid.app;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/** 小学口语课程内容：按年级分 4 段，共 22 个主题、176 句 */
public class Content {

    public static class Sentence {
        public final String en;
        public final String cn;
        public final String tip;
        public Sentence(String en, String cn, String tip) {
            this.en = en; this.cn = cn; this.tip = tip;
        }
    }

    public static class Unit {
        public final String emoji;
        public final String title;
        public final String en;
        public final String grade;
        public final int color;
        public final List<Sentence> sentences = new ArrayList<>();
        public Unit(String emoji, String title, String en, String grade, int color) {
            this.emoji = emoji; this.title = title; this.en = en;
            this.grade = grade; this.color = color;
        }
        public Unit add(String e, String c, String tip) {
            sentences.add(new Sentence(e, c, tip));
            return this;
        }
    }

    private static List<Unit> units;

    public static List<Unit> units() {
        if (units != null) return units;
        List<Unit> u = new ArrayList<>();
        String g3 = "三年级", g4 = "四年级", g5 = "五年级", g6 = "六年级";

        // ===== 三年级 =====
        Unit greet = new Unit("👋", "打招呼", "Greetings", g3, 0xFF4C8DFF);
        greet.add("Hello!", "你好！", "最简单的问候，咧嘴笑一下")
             .add("Good morning!", "早上好！", "morning 的 or 要卷舌")
             .add("How are you?", "你好吗？", "语调往上扬，像在关心朋友")
             .add("I'm fine, thank you.", "我很好，谢谢。", "fine 的 f 要轻轻吹气")
             .add("Nice to meet you.", "很高兴认识你。", "meet 的 t 轻一点")
             .add("What's your name?", "你叫什么名字？", "name 的 m 闭嘴发音")
             .add("My name is Lily.", "我叫莉莉。", "把 Lily 换成你的英文名")
             .add("Goodbye! See you!", "再见！回头见！", "bye 音要拖长一点点");
        u.add(greet);

        Unit num = new Unit("🔢", "数字", "Numbers", g3, 0xFFFF9F43);
        num.add("How old are you?", "你几岁了？", "old 的 o 要圆唇")
           .add("I'm eight years old.", "我八岁了。", "eight 的 t 几乎不发音")
           .add("Let's count together.", "我们一起数数。", "count 的 ou 发 /aʊ/")
           .add("One, two, three!", "一、二、三！", "三连读要有节奏")
           .add("I have two apples.", "我有两个苹果。", "apples 的 s 发 /z/")
           .add("It's number five.", "是数字五。", "five 的 v 咬唇")
           .add("Ten little fingers.", "十根小手指。", "fingers 的 g 要发出来")
           .add("What time is it?", "现在几点了？", "time 的 ai 要饱满");
        u.add(num);

        Unit color = new Unit("🎨", "颜色", "Colors", g3, 0xFFE0567A);
        color.add("What color is it?", "这是什么颜色？", "color 的 or 卷舌")
             .add("It's red.", "是红色的。", "red 的 r 舌尖后卷")
             .add("I like blue.", "我喜欢蓝色。", "blue 的 b 要爆破")
             .add("The sky is blue.", "天空是蓝色的。", "sky 的 k 轻吐气")
             .add("My bag is green.", "我的书包是绿色的。", "green 的 gr 连读")
             .add("Do you like yellow?", "你喜欢黄色吗？", "yellow 的 ll 发 /l/")
             .add("Yes, I do.", "是的，我喜欢。", "do 要读得干脆")
             .add("The apple is red.", "苹果是红色的。", "apple 的 p 轻爆破");
        u.add(color);

        Unit animal = new Unit("🐼", "动物", "Animals", g3, 0xFF27AE60);
        animal.add("What's this?", "这是什么？", "this 的 th 咬舌尖")
              .add("It's a cat.", "是一只猫。", "cat 的 a 张大嘴")
              .add("I like dogs.", "我喜欢狗。", "dogs 的 s 发 /z/")
              .add("The bird can fly.", "鸟会飞。", "bird 的 ir 卷舌")
              .add("Look at the panda.", "看那只熊猫。", "panda 的两个 a 发音不同")
              .add("It's very cute.", "它非常可爱。", "cute 的 u 发 /juː/")
              .add("Can you see the tiger?", "你能看到老虎吗？", "tiger 的 g 要发出来")
              .add("The rabbit is white.", "兔子是白色的。", "white 的 wh 轻吹气");
        u.add(animal);

        Unit food = new Unit("🍎", "食物", "Food", g3, 0xFF8E6CEF);
        food.add("I'm hungry.", "我饿了。", "hungry 的 h 要吐气")
            .add("I want some rice.", "我想要一些米饭。", "rice 的 c 发 /s/")
            .add("Do you like apples?", "你喜欢苹果吗？", "likes 的 s 发 /s/")
            .add("Yes, I like apples.", "是的，我喜欢苹果。", "整句要连贯")
            .add("This is my lunch.", "这是我的午餐。", "lunch 的 ch 发 /tʃ/")
            .add("The milk is cold.", "牛奶是凉的。", "milk 的 l 要发出来")
            .add("Have some bread.", "吃些面包吧。", "bread 的 ea 发 /e/")
            .add("It's delicious!", "真好吃！", "delicious 重音在中间");
        u.add(food);

        Unit family = new Unit("👨‍👩‍👧", "家庭", "Family", g3, 0xFF00A8A8);
        family.add("This is my family.", "这是我的家人。", "family 重音在最前")
              .add("This is my mother.", "这是我妈妈。", "mother 的 th 咬舌尖")
              .add("She is a teacher.", "她是一位老师。", "teacher 的 ch 发 /tʃ/")
              .add("My father is tall.", "我爸爸很高。", "tall 的 ll 发 /l/")
              .add("I love my family.", "我爱我的家人。", "love 的 v 咬唇")
              .add("How many people are there?", "那里有几个人？", "people 的 p 爆破")
              .add("There are four people.", "有四个人。", "four 的 f 吹气")
              .add("We are happy.", "我们很开心。", "happy 的 h 要吐气");
        u.add(family);

        // ===== 四年级 =====
        Unit school = new Unit("🏫", "学校生活", "School Life", g4, 0xFF3D7BF7);
        school.add("This is my school.", "这是我的学校。", "school 的 ch 发 /k/")
              .add("I am in Class Three.", "我在三班。", "Class 的 a 短促")
              .add("My classroom is big.", "我的教室很大。", "classroom 连读")
              .add("Open your book, please.", "请打开书。", "open 的 o 圆唇")
              .add("May I come in?", "我可以进来吗？", "May I 连读成 /meɪaɪ/")
              .add("I like my English teacher.", "我喜欢我的英语老师。", "English 重音在前")
              .add("Let's read together.", "我们一起读。", "together 的 th 咬舌")
              .add("See you tomorrow.", "明天见。", "tomorrow 重音在 mor");
        u.add(school);

        Unit body = new Unit("🖐", "身体", "My Body", g4, 0xFFFF7A59);
        body.add("Touch your head.", "摸摸你的头。", "head 的 ea 发 /e/")
            .add("This is my nose.", "这是我的鼻子。", "nose 的 o 发 /oʊ/")
            .add("I have two eyes.", "我有两只眼睛。", "eyes 的 s 发 /z/")
            .add("My hands are clean.", "我的手很干净。", "clean 的 ea 发 /iː/")
            .add("Wash your face, please.", "请洗脸。", "wash 的 sh 发 /ʃ/")
            .add("My hair is black.", "我的头发是黑色的。", "hair 的 ai 要饱满")
            .add("Open your mouth.", "张开嘴。", "mouth 的 th 咬舌")
            .add("My legs are long.", "我的腿很长。", "legs 的 g 要发出来");
        u.add(body);

        Unit weather = new Unit("☀️", "天气", "Weather", g4, 0xFFFFB020);
        weather.add("How is the weather today?", "今天天气怎么样？", "weather 的 th 发 /ð/")
               .add("It's sunny today.", "今天是晴天。", "sunny 的 u 短促")
               .add("It's raining outside.", "外面在下雨。", "raining 的 ai 饱满")
               .add("It's cold in winter.", "冬天很冷。", "winter 的 t 轻读")
               .add("Take your umbrella.", "带上你的雨伞。", "umbrella 重音在 bre")
               .add("The wind is strong.", "风很大。", "wind 的 i 短")
               .add("I like snowy days.", "我喜欢下雪天。", "snowy 的 ow 发 /oʊ/")
               .add("It's a beautiful day.", "今天天气真好。", "beautiful 重音在 ti");
        u.add(weather);

        Unit routine = new Unit("⏰", "日常作息", "Daily Routines", g4, 0xFF8E6CEF);
        routine.add("I get up at seven.", "我七点起床。", "get up 连读")
               .add("I brush my teeth every day.", "我每天刷牙。", "teeth 的 th 咬舌")
               .add("I have breakfast at seven thirty.", "我七点半吃早饭。", "thirty 的 th 发 /θ/")
               .add("I go to school by bus.", "我坐公交车上学。", "by bus 连读")
               .add("I do my homework after school.", "放学后我做作业。", "homework 的 or 卷舌")
               .add("I have dinner with my parents.", "我和父母一起吃晚饭。", "parents 的 t 轻读")
               .add("I go to bed at nine.", "我九点睡觉。", "bed 的 e 短")
               .add("I am busy but happy.", "我很忙但很开心。", "busy 的 u 发 /ɪ/");
        u.add(routine);

        Unit hobby = new Unit("⚽", "兴趣爱好", "Hobbies", g4, 0xFF27AE60);
        hobby.add("What do you like to do?", "你喜欢做什么？", "like to 连读")
             .add("I like playing football.", "我喜欢踢足球。", "playing 的 ing 要清楚")
             .add("I can draw pictures.", "我会画画。", "draw 的 dr 连读")
             .add("She likes singing songs.", "她喜欢唱歌。", "songs 的 s 发 /z/")
             .add("Let's fly a kite.", "我们去放风筝吧。", "kite 的 k 送气")
             .add("I read books every evening.", "我每天晚上看书。", "evening 重音在前")
             .add("My hobby is swimming.", "我的爱好是游泳。", "swimming 双 m 短促")
             .add("It's fun to play with friends.", "和朋友玩很有趣。", "friends 的 fr 连读");
        u.add(hobby);

        Unit clothes = new Unit("👕", "衣服", "Clothes", g4, 0xFFE0567A);
        clothes.add("What are you wearing?", "你穿着什么？", "wearing 的 ear 卷舌")
               .add("I am wearing a red T-shirt.", "我穿着红色T恤。", "T-shirt 的 sh 发 /ʃ/")
               .add("This dress is beautiful.", "这条裙子很漂亮。", "dress 的 dr 连读")
               .add("My shoes are new.", "我的鞋是新的。", "shoes 的 sh 发 /ʃ/")
               .add("Put on your coat.", "穿上外套。", "put on 连读")
               .add("The hat is too big.", "帽子太大了。", "hat 的 a 张大嘴")
               .add("I need a pair of socks.", "我需要一双袜子。", "socks 的 o 短")
               .add("Your jacket looks nice.", "你的夹克很好看。", "jacket 的 t 轻读");
        u.add(clothes);

        // ===== 五年级 =====
        Unit shop = new Unit("🛒", "购物", "Shopping", g5, 0xFF00A8A8);
        shop.add("How much is it?", "这个多少钱？", "much 的 u 短促")
            .add("It's ten yuan.", "十元。", "yuan 不要读成 /jʊən/")
            .add("I want to buy this book.", "我想买这本书。", "buy 的 y 发音饱满")
            .add("Can I have a discount?", "可以便宜一点吗？", "discount 重音在 count")
            .add("Here is your change.", "这是您的找零。", "change 的 ch 发 /tʃ/")
            .add("Do you have a smaller size?", "有小一点的尺码吗？", "smaller 的 er 卷舌")
            .add("I will take this one.", "我要这个。", "take 的 a 饱满")
            .add("Thank you for your help.", "谢谢你的帮助。", "thank 的 th 咬舌");
        u.add(shop);

        Unit way = new Unit("🗺", "问路", "Directions", g5, 0xFF3D7BF7);
        way.add("Excuse me, where is the bank?", "打扰一下，银行在哪里？", "Excuse 的 x 发 /ks/")
           .add("Go straight ahead.", "一直往前走。", "straight 的 ai 饱满")
           .add("Turn left at the corner.", "在拐角处左转。", "corner 的 or 卷舌")
           .add("It's next to the post office.", "在邮局旁边。", "next to 连读")
           .add("How far is it from here?", "离这里有多远？", "far 的 ar 卷舌")
           .add("It's about five minutes on foot.", "走路大约五分钟。", "minutes 的 t 轻读")
           .add("You can take the bus number two.", "你可以坐二路公交。", "number 的 b 爆破")
           .add("Thank you very much.", "非常感谢。", "very 的 v 咬唇");
        u.add(way);

        Unit phone = new Unit("📞", "打电话", "On the Phone", g5, 0xFFFFB020);
        phone.add("Hello, may I speak to Tom?", "你好，我能和汤姆通话吗？", "speak to 连读")
             .add("This is Tom speaking.", "我是汤姆。", "speaking 重音在前")
             .add("Hold on, please.", "请稍等。", "hold on 连读")
             .add("Can you call back later?", "你能稍后再打吗？", "call back 连读")
             .add("Sorry, you have the wrong number.", "抱歉，你打错号码了。", "wrong 的 w 不发音")
             .add("I will leave a message.", "我会留个口信。", "message 重音在前")
             .add("Please tell him to call me.", "请让他给我回电话。", "tell 的 ll 发 /l/")
             .add("Goodbye, have a nice day.", "再见，祝你愉快。", "nice day 连读");
        u.add(phone);

        Unit festival = new Unit("🎉", "节日", "Festivals", g5, 0xFFE0567A);
        festival.add("Happy New Year!", "新年快乐！", "Happy New Year 连读")
                .add("Spring Festival is my favorite.", "春节是我最喜欢的。", "favorite 重音在 fa")
                .add("We eat mooncakes at Mid-Autumn.", "中秋节我们吃月饼。", "mooncakes 的 oo 长")
                .add("I got a red packet.", "我收到了一个红包。", "packet 的 t 轻读")
                .add("Let's watch the dragon boat race.", "我们去看龙舟赛吧。", "dragon 的 a 张大嘴")
                .add("We say Merry Christmas.", "我们说圣诞快乐。", "Christmas 的 t 不发音")
                .add("It's a time for family.", "这是家人团聚的时刻。", "family 重音在前")
                .add("The fireworks are beautiful.", "烟花很漂亮。", "fireworks 连读");
        u.add(festival);

        Unit sport = new Unit("🏀", "运动", "Sports", g5, 0xFF27AE60);
        sport.add("Let's play basketball.", "我们打篮球吧。", "basketball 重音在 bas")
             .add("I can jump very high.", "我能跳得很高。", "high 的 gh 不发音")
             .add("He runs fast.", "他跑得快。", "runs 的 s 发 /s/")
             .add("I am good at swimming.", "我擅长游泳。", "good at 连读")
             .add("Pass the ball to me.", "把球传给我。", "pass 的 a 短")
             .add("We won the game!", "我们赢了！", "won 的 o 发 /ʌ/")
             .add("Practice makes perfect.", "熟能生巧。", "practice 重音在前")
             .add("Sports make me strong.", "运动让我强壮。", "strong 的 str 连读");
        u.add(sport);

        Unit health = new Unit("🩺", "健康", "Health", g5, 0xFF8E6CEF);
        health.add("What's the matter?", "怎么了？", "matter 的 tt 轻读")
              .add("I have a headache.", "我头疼。", "headache 的 ch 发 /k/")
              .add("You should drink more water.", "你应该多喝水。", "should 的 l 不发音")
              .add("I feel much better now.", "我现在感觉好多了。", "better 的 tt 轻读")
              .add("Go to see a doctor.", "去看医生。", "doctor 的 or 卷舌")
              .add("Take this medicine twice a day.", "这药一天吃两次。", "medicine 重音在前")
              .add("Don't eat too much candy.", "别吃太多糖。", "candy 的 a 短")
              .add("Early to bed, early to rise.", "早睡早起。", "rise 的 s 发 /z/");
        u.add(health);

        // ===== 六年级 =====
        Unit travel = new Unit("✈️", "旅行", "Travel", g6, 0xFF3D7BF7);
        travel.add("Where are you going this summer?", "今年夏天你去哪儿？", "summer 的 er 卷舌")
              .add("I am going to Beijing.", "我要去北京。", "going to 口语里常读成 gonna")
              .add("How long will you stay?", "你会待多久？", "stay 的 ay 饱满")
              .add("I will stay for a week.", "我会待一周。", "week 的 ee 长音")
              .add("The Great Wall is amazing.", "长城太壮观了。", "amazing 重音在 ma")
              .add("Don't forget your passport.", "别忘了护照。", "passport 的 ss 发 /s/")
              .add("I want to try local food.", "我想尝尝当地美食。", "local 的 o 发 /oʊ/")
              .add("Have a nice trip!", "旅途愉快！", "trip 的 tr 连读");
        u.add(travel);

        Unit feel = new Unit("😊", "情绪", "Feelings", g6, 0xFFE0567A);
        feel.add("How do you feel today?", "你今天感觉怎么样？", "feel 的 ee 长音")
            .add("I feel very happy.", "我觉得很开心。", "happy 的 h 吐气")
            .add("I am a little nervous.", "我有点紧张。", "nervous 的 v 咬唇")
            .add("Don't be sad.", "别难过。", "sad 的 a 短")
            .add("I am proud of myself.", "我为自己骄傲。", "proud 的 ou 发 /aʊ/")
            .add("That makes me angry.", "那让我很生气。", "angry 的 g 要发出来")
            .add("Take a deep breath.", "深呼吸。", "breath 的 ea 发 /iː/")
            .add("Everything will be fine.", "一切都会好起来的。", "everything 的 th 咬舌");
        u.add(feel);

        Unit job = new Unit("👩‍⚕️", "职业梦想", "Jobs", g6, 0xFFFFB020);
        job.add("What do you want to be?", "你长大想做什么？", "want to 连读")
           .add("I want to be a doctor.", "我想当医生。", "doctor 的 or 卷舌")
           .add("My mother is a nurse.", "我妈妈是护士。", "nurse 的 ur 卷舌")
           .add("He works in a hospital.", "他在医院工作。", "hospital 的 h 吐气")
           .add("I like to help people.", "我喜欢帮助别人。", "help 的 l 发 /l/")
           .add("Being a teacher is great.", "当老师很棒。", "teacher 的 ch 发 /tʃ/")
           .add("I will study hard for my dream.", "我会为梦想努力学习。", "study 的 u 发 /ʌ/")
           .add("Dreams can come true.", "梦想可以实现。", "true 的 tr 连读");
        u.add(job);

        Unit green = new Unit("🌱", "环保", "Environment", g6, 0xFF27AE60);
        green.add("We should protect the earth.", "我们应该保护地球。", "earth 的 th 发 /θ/")
             .add("Don't throw rubbish everywhere.", "不要乱扔垃圾。", "rubbish 的 sh 发 /ʃ/")
             .add("Turn off the lights.", "关灯。", "turn off 连读")
             .add("Save water every day.", "每天节约用水。", "save 的 v 咬唇")
             .add("Plant more trees.", "多种树。", "trees 的 tr 连读")
             .add("Use both sides of the paper.", "纸要双面用。", "sides 的 s 发 /z/")
             .add("Ride a bike to school.", "骑车上学。", "bike 的 k 送气")
             .add("The earth is our home.", "地球是我们的家。", "earth 的 th 咬舌");
        u.add(green);

        units = u;
        return u;
    }

    public static Sentence sentence(int unit, int index) {
        return units().get(unit).sentences.get(index);
    }

    /** 年级分组顺序 */
    public static List<String> grades() {
        List<String> gs = new ArrayList<>();
        for (Unit u : units()) if (!gs.contains(u.grade)) gs.add(u.grade);
        return gs;
    }

    /**
     * 目标句分词（去掉标点、小写、缩写展开），用于跟读评分。
     * 缩写统一展开成完整形式：Vosk 常把 "I'm" 识别成 "i am"，
     * 不展开会出现「读对了却少一颗星」。
     */
    public static List<String> words(String sentence) {
        String s = sentence.toLowerCase().replace("\u2019", "'");
        // 先把数字原样切出来（Vosk 常把 "eight" 输出成 "8"，直接按 [^a-z'] 过滤会把整词丢掉）
        String[] toks = s.split("[^a-z0-9']+");
        List<String> out = new ArrayList<>();
        for (String tok : toks) {
            if (tok.isEmpty()) continue;
            if (tok.matches("\\d+")) {
                for (String part : numberWords(Long.parseLong(tok)).split(" ")) {
                    if (!part.isEmpty()) out.add(part);
                }
                continue;
            }
            String exp = CONTRACT.get(tok);
            if (exp != null) {
                for (String part : exp.split(" ")) {
                    if (!part.isEmpty()) out.add(part);
                }
            } else {
                out.add(tok);
            }
        }
        return out;
    }

    private static final String[] NUM_SMALL = {
            "zero", "one", "two", "three", "four", "five", "six", "seven", "eight", "nine",
            "ten", "eleven", "twelve", "thirteen", "fourteen", "fifteen", "sixteen",
            "seventeen", "eighteen", "nineteen"};
    private static final String[] NUM_TENS = {
            "", "", "twenty", "thirty", "forty", "fifty", "sixty", "seventy", "eighty", "ninety"};

    /** 阿拉伯数字 → 英文读法，和题库里 "eight / twenty one" 这种写法对齐 */
    public static String numberWords(long n) {
        if (n < 0) return "";
        if (n < 20) return NUM_SMALL[(int) n];
        if (n < 100) {
            int t = (int) (n / 10), u = (int) (n % 10);
            return NUM_TENS[t] + (u == 0 ? "" : " " + NUM_SMALL[u]);
        }
        if (n < 1000) {
            long h = n / 100, rest = n % 100;
            return NUM_SMALL[(int) h] + " hundred" + (rest == 0 ? "" : " " + numberWords(rest));
        }
        if (n < 1000000) {
            long k = n / 1000, rest = n % 1000;
            return numberWords(k) + " thousand" + (rest == 0 ? "" : " " + numberWords(rest));
        }
        return String.valueOf(n);
    }

    /** 课文里出现过的缩写 → 完整形式 */
    private static final java.util.Map<String, String> CONTRACT = new java.util.HashMap<>();
    static {
        CONTRACT.put("i'm", "i am");
        CONTRACT.put("it's", "it is");
        CONTRACT.put("that's", "that is");
        CONTRACT.put("what's", "what is");
        CONTRACT.put("who's", "who is");
        CONTRACT.put("he's", "he is");
        CONTRACT.put("she's", "she is");
        CONTRACT.put("there's", "there is");
        CONTRACT.put("let's", "let us");
        CONTRACT.put("don't", "do not");
        CONTRACT.put("doesn't", "does not");
        CONTRACT.put("didn't", "did not");
        CONTRACT.put("can't", "cannot");
        CONTRACT.put("won't", "will not");
        CONTRACT.put("isn't", "is not");
        CONTRACT.put("aren't", "are not");
        CONTRACT.put("wasn't", "was not");
        CONTRACT.put("you're", "you are");
        CONTRACT.put("we're", "we are");
        CONTRACT.put("they're", "they are");
        CONTRACT.put("i'll", "i will");
        CONTRACT.put("you'll", "you will");
        CONTRACT.put("we'll", "we will");
        CONTRACT.put("i've", "i have");
        CONTRACT.put("we've", "we have");
        CONTRACT.put("you've", "you have");
    }
}
