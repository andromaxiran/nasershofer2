package com.example.data

object GameCatalog {

    val liveries: List<TruckLivery> = listOf(
        TruckLivery("saffron_classic", "نارنجی متالیک زعفرانی", 0xFFE87A14.toInt(), 0xFF14B8A6.toInt(), 0, metallic = 0.84f, roughness = 0.16f, flakeIntensity = 0.82f),
        TruckLivery("turquoise_yazd", "فیروزه‌ای متالیک یزد", 0xFF0E9F9A.toInt(), 0xFFFFC845.toInt(), 2500000, metallic = 0.86f, roughness = 0.15f, flakeIntensity = 0.85f),
        TruckLivery("crimson_tabriz", "زرشکی متالیک تبریز", 0xFFB8293D.toInt(), 0xFFF4EFE6.toInt(), 3800000, metallic = 0.88f, roughness = 0.14f, flakeIntensity = 0.88f),
        TruckLivery("lapis_isfahan", "لاجوردی متالیک اصفهان", 0xFF1D4E89.toInt(), 0xFFFFA62B.toInt(), 4600000, metallic = 0.90f, roughness = 0.14f, flakeIntensity = 0.90f),
        TruckLivery("emerald_caspian", "سبز متالیک کاسپین", 0xFF1B7F5C.toInt(), 0xFFEAE2B7.toInt(), 5400000, metallic = 0.86f, roughness = 0.15f, flakeIntensity = 0.84f),
        TruckLivery("silver_chrome_salar", "نقره‌ای کروم سالار", 0xFFBFC8D4.toInt(), 0xFF0E9F9A.toInt(), 6200000, metallic = 0.95f, roughness = 0.10f, flakeIntensity = 0.92f),
        TruckLivery("obsidian_gold", "مشکی متالیک سلطنتی", 0xFF23222E.toInt(), 0xFFFFBE2E.toInt(), 7500000, metallic = 0.91f, roughness = 0.12f, flakeIntensity = 0.92f),
        TruckLivery("gold_persepolis", "طلایی متالیک تخت جمشید", 0xFFD49B2A.toInt(), 0xFF23222E.toInt(), 8800000, metallic = 0.93f, roughness = 0.12f, flakeIntensity = 0.96f)
    )

    val contracts: List<CargoContract> = listOf(
        CargoContract(
            id = "c_sand_zagros",
            titleFa = "حمل شن طلایی به کارگاه پل",
            cargoType = CargoType.SAND,
            originFa = "معدن خرم‌آباد",
            destinationFa = "پروژه پل زاگرس",
            biome = RouteBiome.ZAGROS_PASS,
            routeLengthMeters = 1450f,
            weightTons = 22,
            rewardTomans = 5000000,
            timeLimitSec = 230,
            difficultyStars = 1,
            comedyIntroFa = "یا علی! بار شن آماده است، فقط حواست به پلیس راه و چاله‌ها باشه!"
        ),
        CargoContract(
            id = "c_agri_shiraz",
            titleFa = "میوه و صیفی‌جات تازه باغ",
            cargoType = CargoType.AGRICULTURAL,
            originFa = "باغستان شیراز",
            destinationFa = "میدان بار مرودشت",
            biome = RouteBiome.SHIRAZ_VILLAGE,
            routeLengthMeters = 1680f,
            weightTons = 16,
            rewardTomans = 5800000,
            timeLimitSec = 250,
            difficultyStars = 1,
            comedyIntroFa = "پرتقال و هندوانه داریم! اگه سالم برسونی یه هندونه هم مهمون خودم!"
        ),
        CargoContract(
            id = "c_steel_isfahan",
            titleFa = "تیرآهن سنگین ذوب‌آهن",
            cargoType = CargoType.STEEL,
            originFa = "ترمینال اصفهان",
            destinationFa = "سوله صنعتی کاشان",
            biome = RouteBiome.ISFAHAN_TERMINAL,
            routeLengthMeters = 1950f,
            weightTons = 34,
            rewardTomans = 6900000,
            timeLimitSec = 280,
            difficultyStars = 2,
            comedyIntroFa = "این تیرآهنا سنگین‌تر از قسطای عقب‌افتاده‌ی منن! با احتیاط گاز بده!"
        ),
        CargoContract(
            id = "c_cement_isfahan",
            titleFa = "سیمان صادراتی پروژه برج",
            cargoType = CargoType.CEMENT,
            originFa = "کارخانه سیمان سپاهان",
            destinationFa = "ترمینال مرکزی",
            biome = RouteBiome.ISFAHAN_TERMINAL,
            routeLengthMeters = 2100f,
            weightTons = 32,
            rewardTomans = 7500000,
            timeLimitSec = 300,
            difficultyStars = 2,
            comedyIntroFa = "این سیمان‌ها به قدری خشکن که اگه آب بخورن، کامیونم مجسمه می‌شه!"
        ),
        CargoContract(
            id = "c_timber_caspian",
            titleFa = "الوار جنگلی برای کارگاه نجاری",
            cargoType = CargoType.TIMBER,
            originFa = "پایانه جنگلی رشت",
            destinationFa = "کارخانه چوب لاهیجان",
            biome = RouteBiome.CASPIAN_FOREST,
            routeLengthMeters = 2280f,
            weightTons = 25,
            rewardTomans = 8400000,
            timeLimitSec = 320,
            difficultyStars = 2,
            comedyIntroFa = "بوی بارون و جنگل شمال اومد! فقط چوب‌ها رو با تصادف پرت نکن تو کابین!"
        ),
        CargoContract(
            id = "c_container_kavir",
            titleFa = "کانتینر ترانزیتی بندرعباس",
            cargoType = CargoType.CONTAINER,
            originFa = "ایستگاه یزد",
            destinationFa = "انبار مرکزی کویر",
            biome = RouteBiome.KAVIR_DESERT,
            routeLengthMeters = 2520f,
            weightTons = 28,
            rewardTomans = 9600000,
            timeLimitSec = 350,
            difficultyStars = 2,
            comedyIntroFa = "آفتاب کویر داغه اما کرایه ۹ میلیونی آدمو سر حال میاره!"
        ),
        CargoContract(
            id = "c_gravel_zagros",
            titleFa = "مصالح بیس گردنه‌های مرتفع",
            cargoType = CargoType.GRAVEL,
            originFa = "سنگ‌شکن ایلام",
            destinationFa = "ایستگاه راهداری",
            biome = RouteBiome.ZAGROS_PASS,
            routeLengthMeters = 2780f,
            weightTons = 36,
            rewardTomans = 11200000,
            timeLimitSec = 380,
            difficultyStars = 3,
            comedyIntroFa = "گردنه زاگرس شوخی نداره رفیق! سرعتتو پیش پلیس کم کن جریمه نشیم!"
        ),
        CargoContract(
            id = "c_construction_kavir",
            titleFa = "تجهیزات عمرانی ایستگاه سوخت",
            cargoType = CargoType.CONSTRUCTION,
            originFa = "پایانه سمنان",
            destinationFa = "پروژه بزرگراه شرق",
            biome = RouteBiome.KAVIR_DESERT,
            routeLengthMeters = 2950f,
            weightTons = 38,
            rewardTomans = 12800000,
            timeLimitSec = 400,
            difficultyStars = 3,
            comedyIntroFa = "میکسر و ژنراتور بار زدیم! تو این مسافت طولانی حواست به باک هم باشه!"
        ),
        CargoContract(
            id = "c_machinery_caspian",
            titleFa = "توربین و ماشین‌آلات نیروگاه",
            cargoType = CargoType.MACHINERY,
            originFa = "بندر انزلی",
            destinationFa = "نیروگاه مرکزی",
            biome = RouteBiome.CASPIAN_FOREST,
            routeLengthMeters = 3200f,
            weightTons = 42,
            rewardTomans = 14800000,
            timeLimitSec = 430,
            difficultyStars = 3,
            comedyIntroFa = "این ماشین‌آلات ۱۴ میلیونی اندازه کل کوچه ما می‌ارزه! آروم برون!"
        )
    )

    val storySlides: List<StorySlide> = listOf(
        StorySlide(
            chapterTitleFa = "فصل اول: خاور خسته، شوفرِ سرحال!",
            sceneImageIndex = 0,
            speakerFa = "ناصر شوفر",
            roleBadgeFa = "راننده پایه یک",
            dialogueFa = "باز این پرایدا و نیسان‌ آبی‌ها وسط جاده سبقت می‌گیرن! چایی‌م رو داشبرد یخ کرد، یه بار نون‌دار پیدا نشه قسط‌های این خاور بنز رو بدیم؟"
        ),
        StorySlide(
            chapterTitleFa = "فصل دوم: زنگِ خوش‌خبر از ترمینال",
            sceneImageIndex = 1,
            speakerFa = "رحمان (مسئول باربری)",
            roleBadgeFa = "انبار مرکزی",
            dialogueFa = "سلام ناصر پهلون! بیا پایانه که بارهای ۵ تا ۱۵ میلیون تومانی رو برات کنار گذاشتم؛ از شن زاگرس تا توربین شمال!",
            isRahman = true
        ),
        StorySlide(
            chapterTitleFa = "فصل سوم: شرط و شروط رحمان خان",
            sceneImageIndex = 1,
            speakerFa = "رحمان (مسئول باربری)",
            roleBadgeFa = "بارنامه و ترازو",
            dialogueFa = "فقط یادت باشه مسیرها طولانی‌تر شده! هم مراقب ماشین‌های جاده باش نزنی بهشون، هم سرِ پست پلیس راه پات رو بذار رو ترمز وگرنه جریمه می‌شی!",
            isRahman = true
        ),
        StorySlide(
            chapterTitleFa = "فصل چهارم: قول مردانه‌ی ناصر",
            sceneImageIndex = 0,
            speakerFa = "ناصر شوفر",
            roleBadgeFa = "سلطان جاده",
            dialogueFa = "خیالت تخت رحمان خان! چشم‌زخم رو آویزون کردم، عکس برج آزادی هم رو داشبرده! الان می‌رم بار رو می‌بندم و با اکبر مکانیکم هماهنگ می‌کنم، بزن بریم!"
        )
    )

    val hornLines = listOf(
        "بیب بیییب! راه باز کن، ناصر شوفر داره میاد!",
        "آقا بکش کنار، چایی‌مون سرد نشه!",
        "این بوق نه، آهنگ شب‌نشینی جاده‌ست!",
        "برو کنار عموجان، سالار ترمزش داغه!"
    )

    val speedLines = listOf(
        "به به! توربو بیدار شد! چه شتابی!",
        "کمربندو سفت کن، الان می‌ریم رو ابرها!",
        "موتور مثل ساعت سوییس کار می‌کنه… البته از نوع مشهدی‌ش!"
    )

    val bumpLines = listOf(
        "ای وای! سیبیلم لرزید! تصادف کردیم!",
        "اوه اوه! سپر داغون شد و بار تکون خورد!",
        "یا حضرت جاده! حواست به ترافیک باشه!",
        "بزن کنار! یه کم با لطافت و فاصله برون!"
    )

    val policeFineLines = listOf(
        "ای داد! دوربین پلیس راه مچمونو گرفت! ۴۵۰ هزار تومان جریمه!",
        "نگفتم سر پست پلیس سرعتتو کم کن؟ قبض جریمه اومد تو حساب!"
    )

    val pickupLines = listOf(
        "چشم‌به‌هم بزنی بارگیری تمومه! یه بررسی فنی بزنم…",
        "طناب‌ها محکمه، بسم‌الله بریم جاده!",
        "بار درجه یکه، حالا نوبت هنر رانندگیه!"
    )

    val fuelLines = listOf(
        "ایول! سوخت‌گیری شد، باک پر و جیب گرم!",
        "گازوئیل تازه رسید به رگ‌های سالار!"
    )

    val deliveryWinLines = listOf(
        "دمت گرم رفیق! بار سالم و سرحال رسید، چایی می‌چسبه!",
        "ناصر شوفر هیچ‌وقت ناامید نمی‌کنه! میلیون‌ها تومان اومد تو حساب!",
        "شاهکار بود! حتی یه دونه پیچ هم از جای خودش تکون نخورد!"
    )

    val akbarMechanicLines = listOf(
        "به به ناصر خان! باز چاله چوله‌های جاده زیربندی سالارو داغون کرد؟",
        "اوه اوه! موتور چه صدایی میده! بیا یه سرویس مشتی برات بزنم!",
        "ناصر جان این ترمزا دیگه با صلوات نگه می‌دارن، بیا ارتقاشون بدیم!"
    )

    val naserReplyMechanicLines = listOf(
        "ای اکبر! دست طلا، فقط مثل دفعه قبل پیچ و مهره اضافه نیاد ته کار!",
        "جان ناصر یه دستی بهش بکش که تو گردنه زاگرس آبروداری کنه!"
    )

    val potholeLines = listOf(
        "آخ کمرم! این چاله نبود، چاه نفت بود!",
        "ای وای! چرخ افتاد تو چاله، سیبیلم کج شد!",
        "شهرداری کجایی که چاله‌های جاده داره سالارو قورت میده!",
        "یا حضرت جاده! این چه دست‌اندازی بود وسط آسفالت؟",
        "کمک‌فنرا جیغ زدن! یکم فرمانو بپیچ دور این چاله‌ها!"
    )

    val startDriveLines = listOf(
        "بسم‌الله! یا علی مدد، بریم که جاده منتظرمونه!",
        "کمربندا بسته، چایی تو لیوان… بزن بریم جاده رفیق!",
        "یا ضامن آهو! سالار روشن شد، بریم بارو برسونیم!"
    )

    val rahmanLines = listOf(
        "سلام ناصر جان! بارنامه‌ت حاضره، این بارو مثل چشمات مواظب باش!",
        "به به پهلون! بارو بستیم رو تریلی، فقط تو جاده با احتیاط برون!",
        "ناصر خان تحویل بده بره! مشتری پای بار نشسته، سالم برسونی انعامت با من!",
        "رحمان هستم، مسوول باربری! طناب و چادرو چک کردم، یا علی بفرما!",
        "بار درجه یک و سنگینه داداش! حواست به چاله و دست‌اندازهای جاده باشه!"
    )

    val lowFuelLines = listOf(
        "ای وای! آمپر گازوئیل داره چشمک می‌زنه، یه پمپ‌بنزین پیدا کن!",
        "باک داره ته می‌کشه رفیق! قبل اینکه وسط بیابون بمونیم سوخت بزن!"
    )

    val nightLines = listOf(
        "چراغارو روشن کن! تو این تونل و تاریکی شب، نور بالا لازمه!",
        "شب و جاده کوهستانی صفای خاص خودش رو داره، فقط چشماتو وا کن!"
    )

    val brakeLines = listOf(
        "ترمز بادی چه سوتی کشید! نزدیک بود کله‌م بخوره تو شیشه!",
        "اوه اوه چه ترمز ناگهانی! بار پشتمون تکون خورد!"
    )

    fun liveryById(id: String): TruckLivery =
        liveries.firstOrNull { it.id == id } ?: liveries.first()
}
