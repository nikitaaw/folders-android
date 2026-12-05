package app.folders.data;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Категории авто-раскладки и дерево папок по умолчанию (из owl-виджета folders 4.1). */
public final class FoldersData {

    public static final class Category {
        public final String id, name;
        public final String[] keywords;
        Category(String id, String name, String[] keywords) {
            this.id = id; this.name = name; this.keywords = keywords;
        }
    }

    public static final String FALLBACK_ID = "13";
    public static final int MAX_DEPTH = 3;

    public static final List<Category> CATEGORIES = new ArrayList<Category>();
    static {
        CATEGORIES.add(new Category("1", "💼 работа", new String[]{"работа", "вакан", "резюме", "hh.", "hh ", "job search", "jobs", "career", "hrlink", "рекрут"}));
        CATEGORIES.add(new Category("20", "🧑‍💻 разработка", new String[]{"android studio", "github", "gitlab", "bitbucket", "code editor", "терминал", "termux", "apk editor", "apkeditor", "mt manager", "trebedit", "sublime", "python", "kotlin", "shizuku", "magisk", "keystore", "apktool", "ssh", "vps", "server", "nginx", "portainer", "сервер", "docker", "postman", "jira", "trello", "asana", "miro"}));
        CATEGORIES.add(new Category("23", "🤖 AI", new String[]{"claude", "deepseek", "chatgpt", "gpt", "gemini", "grok", "perplexity", "copilot", "anthropic", "openai"}));
        CATEGORIES.add(new Category("21", "📞 звонки", new String[]{"dialer", "phone", "телефон", "звонк", "sms", "mms", "truecaller", "who calls", "caller"}));
        CATEGORIES.add(new Category("24", "✉️ почта", new String[]{"gmail", "bluemail", "blue mail", "protonmail", "outlook", "thunderbird", "k9 mail", "mail", "почт"}));
        CATEGORIES.add(new Category("25", "💬 сообщения", new String[]{"whatsapp", "telegram", "viber", "signal", "element", "forta", "faraday", "мессенджер", "messenger", "chat", "discord", "slack", "teams", "zoom", "meet", "imoim", "imo.android", "vector.app", "skype", "zalo", "wechat", "сообщ"}));
        CATEGORIES.add(new Category("22", "📄 документы", new String[]{"office", "word", "excel", "powerpoint", "docs", "sheets", "pdf", "scan", "сканер", "notes", "note", "заметк", "keep", "notion", "obsidian", "табель"}));
        CATEGORIES.add(new Category("9", "💬 связь", new String[]{"contacts", "контакт", "phonebook", "телефонн", "temp number", "dsh"}));
        CATEGORIES.add(new Category("28", "🎛 редактирование", new String[]{"snapseed", "lightroom", "retouch", "ретуш", "picsart", "canva", "capcut", "inshot", "filmora", "movavi", "premiere", "photoshop", "фотошоп", "фоторедактор", "photo editor", "video editor", "редактор видео", "редактор фото", "kine master", "kinemaster", "viva video", "vllo", "quik"}));
        CATEGORIES.add(new Category("27", "📷 фото", new String[]{"photo", "фото", "gallery", "галерея", "camera", "камера", "immich", "объектив"}));
        CATEGORIES.add(new Category("26", "🎵 музыка", new String[]{"spotify", "soundcloud", "deezer", "shazam", "music", "музык", "плеер", "player", "audiobook", "аудиокниг", "подкаст", "podcast", "радио", "radio", "boom", "pulsar", "nuclear", "mp3", "эквалайзер", "метроном", "аудио"}));
        CATEGORIES.add(new Category("29", "🎬 видео", new String[]{"youtube", "видео", "video", "netflix", "kinopoisk", "кинопоиск", "ivi.android", "twitch", "vlc", "kodi", "кино", "megogo", "okko", "wink", "tube", "google tv", "смотрёш", "известия tv"}));
        CATEGORIES.add(new Category("4", "🔐 VPN", new String[]{"vpn", "wireguard", "amnezia", "byedpi", "dpi", "karing", "netcraze", "hiddify", "netguard", "outline", "v2ray", "uncom", "happ", "proxy", "прокси", "1.1.1.1", "warp"}));
        CATEGORIES.add(new Category("8", "⚙️ ПО", new String[]{"launcher", "лаунчер", "apk", "apkpure", "aurora", "fdroid", "obtainium", "play store", "google play", "appmanager", "goodlock", "good lock", "gboard", "клавиатур", "keyboard", "vending", "ntfy", "bitwarden", "pearpass", "keepass", "lastpass", "password", "пароль", "store"}));
        CATEGORIES.add(new Category("32", "🌐 браузеры", new String[]{"browser", "браузер", "chrome", "firefox", "opera", "vivaldi", "duckduckgo", "edge"}));
        CATEGORIES.add(new Category("30", "⚙️ система", new String[]{"settings", "настройк", "систем", "system", "update", "обновлен", "security", "безопасн", "антивирус", "guard", "adguard", "router", "роутер", "simtoolkit", "оператор", "мтс", "megafon", "мегафон", "beeline", "билайн", "tele2", "yota", "госуслуг", "решаем", "моя москва", "портал", "честный", "canta", "assistant", "ассистент", "layout", "тем"}));
        CATEGORIES.add(new Category("31", "🧰 разное", new String[]{"file", "файл", "проводник", "calculator", "калькул", "flash", "фонар", "ruler", "линейк", "compass", "компас", "weather", "погод", "clock", "час", "timer", "таймер", "qr", "drive", "disk", "x-plore", "конверт", "recorder", "запис", "image", "icon pack", "localsend", "bambu", "pastebin", "clean", "облако", "cloud", "скачать", "downloader", "загрузчик", "calendar", "календар"}));
        CATEGORIES.add(new Category("34", "🎮 игры", new String[]{"game", "игр", "supercell", "playrix", "roblox", "minecraft", "genshin", "pubg", "standoff", "brawl", "clash", "candy", "puzzle", "arcade", "steam", "epicgames", "unity", "poker", "шахмат", "нарды", "mahjong", "casual", "quiz", "викторин", "ребус", "судоку", "пасьянс", "solitaire", "anubis", "marazm", "solver", "cube", "hexa", "magic war"}));
        CATEGORIES.add(new Category("33", "👥 соцсети", new String[]{"vkontakte", "vk.", "instagram", "facebook", "twitter", "x.android", "threads", "snapchat", "tiktok", "reddit", "pinterest", "ok.android", "одноклассник", "linkedin", "mastodon", "bluesky", "tinder", "badoo", "clubhouse", "соцсет"}));
        CATEGORIES.add(new Category("35", "📚 книги", new String[]{"book", "книг", "litres", "литрес", "читалк", "reader", "ebook", "fbreader", "forpda", "bookmate", "wikipedia", "википеди", "dictionary", "словар", "translate", "перевод", "duolingo", "edu", "учёб", "learn", "school", "школ", "coursera", "stepik", "skillbox", "coding", "freecodecamp", "chinese", "китай"}));
        CATEGORIES.add(new Category("5", "🎮 развлечения", new String[]{"news", "новост", "дзен", "пикабу", "известия", "habr", "хабр"}));
        CATEGORIES.add(new Category("6", "🏦 финансы", new String[]{"bank", "банк", "sber", "сбер", "tinkoff", "тинькофф", "alfabank", "альфа", "vtb", "втб", "gazprom", "газпром", "wallet", "кошел", "платеж", "payment", "paypal", "google pay", "samsung pay", "mir pay", "raiffeisen", "raif", "sovcom", "совком", "otkritie", "открытие", "хоум кредит", "invest", "инвест", "согаз", "страхов", "exodus", "mycelium", "passes", "flip", "рокет", "мтс деньги", "мтс pay", "pay"}));
        CATEGORIES.add(new Category("37", "🍔 съедобное", new String[]{"delivery", "доставк", "еда", "food", "lavka", "лавка", "перекрест", "пятероч", "магнит", "yandex.eda", "яндекс.ед", "kuper", "купер", "sbermarket", "сбермаркет", "burger", "kfc", "pizza", "додо", "теремок", "вкусно", "вкусвилл", "дикси", "верный", "спар", "ашан", "четыре", "лента", "самокат", "продукт", "супермаркет", "гипермаркет"}));
        CATEGORIES.add(new Category("36", "🧦 несъедобное", new String[]{"аптек", "ostin", "ситилинк", "dns", "ламода", "lamoda", "м.видео", "техник", "ювелир", "бонус"}));
        CATEGORIES.add(new Category("7", "🛒 маркет", new String[]{"shop", "магазин", "market", "маркет", "ozon", "озон", "wildberries", "вайлдберриз", "avito", "авито", "aliexpress", "алиэкспресс", "amazon", "ebay", "мегамаркет", "kufar", "юла", "mall"}));
        CATEGORIES.add(new Category("10", "🚕 транспорт", new String[]{"maps", "карт", "навигат", "navigat", "taxi", "такси", "transport", "транспорт", "metro", "метро", "railway", "ржд", "aviasales", "авиа", "citymapper", "gps", "yandex go", "яндекс go", "whoosh", "юрент", "автобус", "электричк", "2gis", "dgis", "dublgis", "авто", "гделетит", "летит"}));
        CATEGORIES.add(new Category("11", "🏠 дом и быт", new String[]{"ai life", "smart home", "xiaomi home", "mi home", "умный дом", "smartlife", "tuya", "home assistant", "умный город", "health", "здоров", "fitness", "фитнес", "workout", "трениров", "sleep", "медит", "meditation", "steps", "шагомер", "калор", "быт", "уборк"}));
        CATEGORIES.add(new Category("13", "📦 прочее", new String[]{}));
    }

    /** id, имя, id родителя. Порядок — как в виджете. */
    public static final String[][] DEFAULT_TREE = {
        {"1", "работа", ""},
        {"20", "разработка", "1"},
        {"21", "звонки", "1"},
        {"22", "документы", "1"},
        {"23", "AI", "1"},
        {"24", "почта", "1"},
        {"25", "сообщения", "1"},
        {"2", "медиа", ""},
        {"26", "музыка", "2"},
        {"27", "фото", "2"},
        {"28", "редактирование", "2"},
        {"29", "видео", "2"},
        {"3", "инструменты", ""},
        {"32", "браузеры", "3"},
        {"30", "система", "3"},
        {"31", "разное", "3"},
        {"4", "VPN", ""},
        {"5", "развлечения", ""},
        {"33", "соцсети", "5"},
        {"34", "игры", "5"},
        {"35", "книги", "5"},
        {"6", "финансы", ""},
        {"7", "маркет", ""},
        {"8", "ПО", ""},
        {"9", "связь", ""},
        {"10", "транспорт", ""},
        {"11", "дом и быт", ""},
        {"12", "магазины", ""},
        {"37", "съедобное", "12"},
        {"36", "несъедобное", "12"},
        {"13", "прочее", ""},
    };

    /** Первая подошедшая категория; иначе — прочее. */
    public static String classify(String haystack) {
        String hay = haystack.toLowerCase(Locale.ROOT);
        for (Category c : CATEGORIES) {
            for (String k : c.keywords) {
                if (hay.contains(k.toLowerCase(Locale.ROOT))) return c.id;
            }
        }
        return FALLBACK_ID;
    }

    public static String categoryName(String id) {
        for (Category c : CATEGORIES) if (c.id.equals(id)) return c.name;
        return "прочее";
    }

    private FoldersData() {}
}
