package com.example.data

object GameCatalog {

    val liveries: List<TruckLivery> = listOf(
        TruckLivery("saffron_classic", "نارنجی زعفرانی", 0xFFE87A14.toInt(), 0xFF14B8A6.toInt(), 0),
        TruckLivery("turquoise_yazd", "فیروزه‌ای یزد", 0xFF0E9F9A.toInt(), 0xFFFFC845.toInt(), 90000),
        TruckLivery("crimson_tabriz", "زرشکی تبریز", 0xFFB8293D.toInt(), 0xFFF4EFE6.toInt(), 120000),
        TruckLivery("lapis_isfahan", "لاجوردی اصفهان", 0xFF1D4E89.toInt(), 0xFFFFA62B.toInt(), 145000),
        TruckLivery("emerald_caspian", "سبز کاسپین", 0xFF1B7F5C.toInt(), 0xFFEAE2B7.toInt(), 160000),
        TruckLivery("obsidian_gold", "مشکی سلطنتی", 0xFF23222E.toInt(), 0xFFFFBE2E.toInt(), 240000)
    )

    val contracts: List<CargoContract> = listOf(
        CargoContract(
            id = "c_sand_zagros",
            titleFa = "حمل شن طلایی به کارگاه پل",
            cargoType = CargoType.SAND,
            originFa = "معدن خرم‌آباد",
            destinationFa = "پروژه پل زاگرس",
            biome = RouteBiome.ZAGROS_PASS,
            routeLengthMeters = 520f,
            weightTons = 22,
            rewardTomans = 95000,
            timeLimitSec = 140,
            difficultyStars = 1,
            comedyIntroFa = "یا علی! بار شن آماده است، فقط تند نرو توی پیچ که نصفش بریزه تو کوه!"
        ),
        CargoContract(
            id = "c_steel_isfahan",
            titleFa = "تیرآهن سنگین ذوب‌آهن",
            cargoType = CargoType.STEEL,
            originFa = "ترمینال اصفهان",
            destinationFa = "سوله صنعتی کاشان",
            biome = RouteBiome.ISFAHAN_TERMINAL,
            routeLengthMeters = 640f,
            weightTons = 34,
            rewardTomans = 145000,
            timeLimitSec = 160,
            difficultyStars = 2,
            comedyIntroFa = "این تیرآهنا سنگین‌تر از قسطای عقب‌افتاده‌ی منن! گاز بده بریم!"
        ),
        CargoContract(
            id = "c_agri_shiraz",
            titleFa = "میوه و صیفی‌جات تازه باغ",
            cargoType = CargoType.AGRICULTURAL,
            originFa = "باغستان شیراز",
            destinationFa = "میدان بار مرودشت",
            biome = RouteBiome.SHIRAZ_VILLAGE,
            routeLengthMeters = 580f,
            weightTons = 16,
            rewardTomans = 115000,
            timeLimitSec = 135,
            difficultyStars = 1,
            comedyIntroFa = "پرتقال و هندوانه داریم! اگه سالم برسونی یه هندونه هم مهمون خودم!"
        ),
        CargoContract(
            id = "c_container_kavir",
            titleFa = "کانتینر ترانزیتی بندرعباس",
            cargoType = CargoType.CONTAINER,
            originFa = "ایستگاه یزد",
            destinationFa = "انبار مرکزی کویر",
            biome = RouteBiome.KAVIR_DESERT,
            routeLengthMeters = 740f,
            weightTons = 28,
            rewardTomans = 175000,
            timeLimitSec = 170,
            difficultyStars = 2,
            comedyIntroFa = "آفتاب کویر داغه اما کولر سالار ما که مثل یخچال کار می‌کنه… تقریباً!"
        ),
        CargoContract(
            id = "c_timber_caspian",
            titleFa = "الوار جنگلی برای کارگاه نجاری",
            cargoType = CargoType.TIMBER,
            originFa = "پایانه جنگلی رشت",
            destinationFa = "کارخانه چوب لاهیجان",
            biome = RouteBiome.CASPIAN_FOREST,
            routeLengthMeters = 680f,
            weightTons = 25,
            rewardTomans = 160000,
            timeLimitSec = 155,
            difficultyStars = 2,
            comedyIntroFa = "بوی بارون و جنگل شمال اومد! فقط چوب‌ها رو با ترمز ناگهانی پرت نکن تو کابین!"
        ),
        CargoContract(
            id = "c_cement_isfahan",
            titleFa = "سیمان صادراتی پروژه برج",
            cargoType = CargoType.CEMENT,
            originFa = "کارخانه سیمان سپاهان",
            destinationFa = "ترمینال مرکزی",
            biome = RouteBiome.ISFAHAN_TERMINAL,
            routeLengthMeters = 660f,
            weightTons = 32,
            rewardTomans = 158000,
            timeLimitSec = 165,
            difficultyStars = 2,
            comedyIntroFa = "این سیمان‌ها به قدری خشکن که اگه آب بخورن، کامیونم تبدیل به مجسمه می‌شه!"
        ),
        CargoContract(
            id = "c_gravel_zagros",
            titleFa = "مصالح بیس گردنه‌های مرتفع",
            cargoType = CargoType.GRAVEL,
            originFa = "سنگ‌شکن ایلام",
            destinationFa = "ایستگاه راهداری",
            biome = RouteBiome.ZAGROS_PASS,
            routeLengthMeters = 780f,
            weightTons = 36,
            rewardTomans = 205000,
            timeLimitSec = 185,
            difficultyStars = 3,
            comedyIntroFa = "گردنه زاگرس شوخی نداره رفیق! دست به فرمان باش، ناصر هوای بارو داره!"
        ),
        CargoContract(
            id = "c_construction_kavir",
            titleFa = "تجهیزات عمرانی ایستگاه سوخت",
            cargoType = CargoType.CONSTRUCTION,
            originFa = "پایانه سمنان",
            destinationFa = "پروژه بزرگراه شرق",
            biome = RouteBiome.KAVIR_DESERT,
            routeLengthMeters = 820f,
            weightTons = 38,
            rewardTomans = 230000,
            timeLimitSec = 195,
            difficultyStars = 3,
            comedyIntroFa = "میکسر و ژنراتور بار زدیم! یه دست‌انداز کوچیک، یه سکته‌ی بزرگ!"
        ),
        CargoContract(
            id = "c_machinery_caspian",
            titleFa = "توربین و ماشین‌آلات نیروگاه",
            cargoType = CargoType.MACHINERY,
            originFa = "بندر انزلی",
            destinationFa = "نیروگاه مرکزی",
            biome = RouteBiome.CASPIAN_FOREST,
            routeLengthMeters = 880f,
            weightTons = 42,
            rewardTomans = 285000,
            timeLimitSec = 215,
            difficultyStars = 3,
            comedyIntroFa = "این ماشین‌آلات اندازه قیمت کل کوچه ما می‌ارزه! آروم و باکلاس برون!"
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
        "ای وای! سیبیلم لرزید! آروم‌تر برون!",
        "اوه اوه! بار رو تکون دادی، الان صاحبش غش می‌کنه!",
        "یا حضرت جاده! این چه گاردریلی بود؟",
        "چرخ‌ها جیغ زدن! یه کم با لطافت بپیچ!"
    )

    val pickupLines = listOf(
        "چشم‌به‌هم بزنی بارگیـری تمومه! یه بررسی فنی بزنم…",
        "طناب‌ها محکمه، بسم‌الله بریم جاده!",
        "بار درجه یکه، حالا نوبت هنر رانندگیه!"
    )

    val fuelLines = listOf(
        "ایول! سوخت‌گیری شد، باک پر و جیب گرم!",
        "گازوئیل تازه رسید به رگ‌های سالار!"
    )

    val deliveryWinLines = listOf(
        "دمت گرم رفیق! بار سالم و سرحال رسید، چایی می‌چسبه!",
        "ناصر شوفر هیچ‌وقت ناامید نمی‌کنه! پولش اومد تو حساب!",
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
