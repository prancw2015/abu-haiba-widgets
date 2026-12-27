package com.abuhaiba.widgets.data

enum class WidgetCategory(val labelAr: String) {
    ALL("الكل"),
    PRAYER("مواقيت"),
    CLOCK("ساعة"),
    WEATHER("طقس"),
    ISLAMIC("إسلامية"),
    DEVICE("الجهاز"),
    MEDIA_PHOTO("صور وميديا")
}

enum class WidgetSlotSize(val labelAr: String, val defaultW: Int, val defaultH: Int) {
    SIZE_2X2("مربع 2×2", 360, 360),
    SIZE_4X1("شريط 4×1", 720, 180),
    SIZE_4X2("مستطيل 4×2", 720, 360),
    SIZE_4X3("كبير 4×3", 720, 520)
}

enum class GlassStyle(val labelAr: String) {
    SOLID("لون صلب"),
    FROSTED_GLASS("زجاجي موحّد"),
    GLASS_GRADIENT("زجاجي متدرج الشفافية")
}

enum class DayCalligraphyStyle(val labelAr: String, val groupAr: String = "مخطوط") {
    RUQAA("رقعة تقليدي", "مخطوط"),
    RUQAA_INK("رقعة بالحبر", "مخطوط"),
    AMIRI_KASHIDA("نسخ أميري", "كلاسيكي"),
    SCHEHERAZADE("نسخ شهرزاد", "كلاسيكي"),
    GULZAR("نستعليق جلزار", "مخطوط"),
    RAKKAS("رقّاص فني", "عريض"),
    LALEZAR("لاليزار بارز", "عريض"),
    KATIBEH("كتيبة انسيابي", "مخطوط"),
    VIBES("فايبز مزخرف", "مخطوط"),
    ALKALAMI("القلم التقليدي", "كلاسيكي"),
    LATEEF("لطيف هادئ", "كلاسيكي"),
    HARMATTAN("هرمتان ناعم", "كلاسيكي"),
    REEM_KUFI("كوفي هندسي", "كوفي"),
    REEM_KUFI_FUN("كوفي عصري", "كوفي"),
    QAHIRI("قاهري هندسي", "كوفي"),
    JOMHURIA("جمهورية طولي", "عريض"),
    EL_MESSIRI("المسيري أنيق", "حديث"),
    CAIRO("كايرو حديث", "حديث"),
    TAJAWAL("تجوّل ناعم", "حديث"),
    CHANGA("شانجا عريض", "حديث"),
    MARHEY("مرحي يدوي", "مرح"),
    LEMONADA("ليمونادة مرح", "مرح"),
    MODERN_PLEX("حديث عريض", "حديث"),
    ENGLISH_BADGE("إنجليزي أنيق", "إنجليزي")
}

enum class ThemeMode(val labelAr: String) {
    DARK("داكن"),
    LIGHT("فاتح"),
    SCHEDULED("حسب الوقت"),
    SYSTEM("تلقائي")
}

enum class PrayerCalcMethod(val labelAr: String, val fajrAngle: Double, val ishaAngle: Double, val ishaMinutes: Int = 0) {
    EGYPT("الهيئة المصرية للمساحة", 19.5, 17.5),
    UMM_AL_QURA("أم القرى (مكة)", 18.5, 0.0, 90),
    MWL("رابطة العالم الإسلامي", 18.0, 17.0),
    ISNA("أمريكا الشمالية (ISNA)", 15.0, 15.0)
}

data class CityPreset(
    val nameAr: String,
    val countryAr: String,
    val lat: Double,
    val lon: Double,
    val method: PrayerCalcMethod = PrayerCalcMethod.EGYPT
)

object CityPresets {
    val list = listOf(
        CityPreset("القاهرة", "مصر", 30.0444, 31.2357, PrayerCalcMethod.EGYPT),
        CityPreset("الإسكندرية", "مصر", 31.2001, 29.9187, PrayerCalcMethod.EGYPT),
        CityPreset("الجيزة", "مصر", 30.0131, 31.2089, PrayerCalcMethod.EGYPT),
        CityPreset("المنصورة", "مصر", 31.0409, 31.3785, PrayerCalcMethod.EGYPT),
        CityPreset("أسيوط", "مصر", 27.1809, 31.1837, PrayerCalcMethod.EGYPT),
        CityPreset("أسوان", "مصر", 24.0889, 32.8998, PrayerCalcMethod.EGYPT),
        CityPreset("مكة المكرمة", "السعودية", 21.3891, 39.8579, PrayerCalcMethod.UMM_AL_QURA),
        CityPreset("الرياض", "السعودية", 24.7136, 46.6753, PrayerCalcMethod.UMM_AL_QURA),
        CityPreset("دبي", "الإمارات", 25.2048, 55.2708, PrayerCalcMethod.MWL),
        CityPreset("عمّان", "الأردن", 31.9454, 35.9284, PrayerCalcMethod.MWL)
    )
}

enum class WidgetTemplateId(
    val code: String,
    val titleAr: String,
    val subtitleAr: String,
    val category: WidgetCategory,
    val recommendedSlot: WidgetSlotSize
) {
    PRAYER_ARC_CRESCENT("W01", "قوس الأيام والمواقيت", "أيام الأسبوع على قوس + هلال + 6 مواقيت", WidgetCategory.PRAYER, WidgetSlotSize.SIZE_4X2),
    PRAYER_RAMADAN_DEPTH("W02", "عدّاد رمضان واليوم", "باقي على رمضان + ساعة خلفية + مواقيت", WidgetCategory.PRAYER, WidgetSlotSize.SIZE_4X2),
    PRAYER_CLASSIC_KASHIDA("W03", "كارت الكشيدة والزخرفة", "اليوم بالكشيدة + زخارف + باقي على الأذان", WidgetCategory.PRAYER, WidgetSlotSize.SIZE_4X2),
    PRAYER_MONTH_KASHIDA("W04", "الشهر الهجري بالكشيدة", "الشهر الهجري ممتد + عدّاد الأذان + 6 مواقيت", WidgetCategory.PRAYER, WidgetSlotSize.SIZE_4X2),
    PRAYER_NEXT_RING("W05", "حلقة الصلاة القادمة", "عداد دائري منقّط للصلاة القادمة والوقت المتبقي", WidgetCategory.PRAYER, WidgetSlotSize.SIZE_2X2),
    PRAYER_HIJRI_BADGE("W06", "شارة الشهر الهجري", "اليوم الهجري + اسم الشهر بخط عربي أنيق", WidgetCategory.PRAYER, WidgetSlotSize.SIZE_2X2),
    PRAYER_DAY_CALLIGRAPHY("W07", "اليوم والتاريخ المخطوط", "اسم اليوم بخط فني + التاريخ الميلادي والهجري", WidgetCategory.PRAYER, WidgetSlotSize.SIZE_2X2),

    CLOCK_GEOMETRIC_2X2("W08", "الساعة الهندسية الضخمة", "أرقام كبيرة مقسّمة 2×2 عصرية", WidgetCategory.CLOCK, WidgetSlotSize.SIZE_2X2),
    CLOCK_TALL_CONDENSED("W09", "الساعة الطولية", "ساعة رقمية طولية واضحة وعصرية", WidgetCategory.CLOCK, WidgetSlotSize.SIZE_2X2),
    CLOCK_PLAYFUL_BADGE("W10", "الساعة المائلة واليوم", "ساعة مائلة + شارة اليوم والشهر", WidgetCategory.CLOCK, WidgetSlotSize.SIZE_2X2),
    CLOCK_ANALOG_HYBRID("W11", "الساعة الهجينة + الطقس", "عقارب + رقمي + حالة الطقس", WidgetCategory.CLOCK, WidgetSlotSize.SIZE_4X2),
    CLOCK_HELLO_CALENDAR("W12", "تقويم Hello الدائري", "أمس / اليوم / غداً بتصميم حبوب ملونة", WidgetCategory.CLOCK, WidgetSlotSize.SIZE_2X2),

    WEATHER_TIMELINE("W13", "مسطرة الطقس والحرارة", "ساعة + حالة الطقس + مسطرة 7 أيام ومقياس حرارة", WidgetCategory.WEATHER, WidgetSlotSize.SIZE_4X2),
    WEATHER_5DAY_CLOCK("W14", "ساعة + طقس 5 أيام", "الساعة مع AM/PM وتوقعات 5 أيام", WidgetCategory.WEATHER, WidgetSlotSize.SIZE_2X2),

    ISLAMIC_TASBIH("W15", "المسبحة الإلكترونية", "تسبيح تفاعلي (+1 وتصفير) من الشاشة الرئيسية", WidgetCategory.ISLAMIC, WidgetSlotSize.SIZE_2X2),
    ISLAMIC_AZKAR("W16", "أذكار وأدعية متجددة", "ذكر أو دعاء يتجدد بالضغط عليه", WidgetCategory.ISLAMIC, WidgetSlotSize.SIZE_4X1),

    DEVICE_STORAGE_RING("W17", "مساحة التخزين", "حلقة منقّطة توضح نسبة التخزين والمساحة المتبقية", WidgetCategory.DEVICE, WidgetSlotSize.SIZE_2X2),
    DEVICE_BATTERY_RING("W18", "نسبة البطارية", "حلقة منقّطة للبطارية وحالة الشحن", WidgetCategory.DEVICE, WidgetSlotSize.SIZE_2X2),
    DEVICE_RAM_RING("W19", "الذاكرة العشوائية RAM", "نسبة استخدام الرام والمساحة الحرة", WidgetCategory.DEVICE, WidgetSlotSize.SIZE_2X2),
    DEVICE_BLUETOOTH_RING("W20", "أجهزة البلوتوث", "حالة السماعات والأجهزة المتصلة", WidgetCategory.DEVICE, WidgetSlotSize.SIZE_2X2),
    DEVICE_STEPS_RING("W21", "عدّاد الخطوات", "حساب الخطوات اليومية ونسبة الهدف", WidgetCategory.DEVICE, WidgetSlotSize.SIZE_2X2),

    PHOTO_FRAME("W22", "إطار الصور المخصص", "اعرض صورتك المفضلة بحواف دائرية وتأثير زجاجي", WidgetCategory.MEDIA_PHOTO, WidgetSlotSize.SIZE_2X2),
    MEDIA_NOW_PLAYING("W23", "مشغّل الميديا الحي", "اسم المقطع الحالي وأزرار التحكم", WidgetCategory.MEDIA_PHOTO, WidgetSlotSize.SIZE_4X1),
    FAMILY_LAUNCHER("W24", "اختصارات عائلة أبو هيبة", "وصول سريع إلى Saver وPlayer وSender", WidgetCategory.DEVICE, WidgetSlotSize.SIZE_4X1),
    CUSTOM_STUDIO("W25", "ستوديو مخصص", "صمّم ويدجت من الصفر بالطبقات الحرة", WidgetCategory.CLOCK, WidgetSlotSize.SIZE_4X2)
}

enum class CustomLayerType(val labelAr: String) {
    DAY("اسم اليوم"),
    DATE_GREG("التاريخ الميلادي"),
    DATE_HIJRI("التاريخ الهجري"),
    CLOCK_DIGITAL("ساعة رقمية"),
    CLOCK_ANALOG("ساعة عقارب"),
    NEXT_PRAYER("الصلاة القادمة"),
    WEATHER("الطقس"),
    BATTERY("البطارية"),
    STORAGE("التخزين"),
    RAM("الذاكرة RAM"),
    CUSTOM_TEXT("نص حر")
}

data class CustomLayer(
    val id: String,
    val type: CustomLayerType,
    val text: String = "نص مخصص",
    val x: Float = 0.5f,                    // 0..1 normalized center X
    val y: Float = 0.5f,                    // 0..1 normalized center Y
    val scale: Float = 1.0f,                // 0.4..2.5
    val fontStyle: DayCalligraphyStyle = DayCalligraphyStyle.RUQAA,
    val colorHex: Long = 0xFFFFFFFF,
    val strokeEnabled: Boolean = false,
    val strokeWidth: Float = 2f,            // 0.5..12f
    val strokeColorHex: Long = 0xFF000000,
    val shadowRadius: Float = 6f,           // 0..28f
    val shadowOffsetX: Float = 0f,          // -20..20f
    val shadowOffsetY: Float = 3f,          // -20..20f
    val kashidaLength: Int = 0,             // 0..24
    val showTashkeel: Boolean = false,
    val rotationDeg: Float = 0f,            // 0 = horizontal, 90/-90 = vertical, or free angle
    val visible: Boolean = true
)

data class WidgetInstanceConfig(
    val templateId: WidgetTemplateId = WidgetTemplateId.PRAYER_ARC_CRESCENT,
    val bgColorHex: Long = 0xFF131524,
    val bgSecondaryHex: Long = 0xFF1E293B,
    val textColorHex: Long = 0xFFFFFFFF,
    val clockColorHex: Long = 0xFFFFFFFF,
    val accentColorHex: Long = 0xFF2DD4BF,
    val glassStyle: GlassStyle = GlassStyle.GLASS_GRADIENT,
    val glassOpacityPercent: Int = 65,      // 10..100
    val glassGradientStrength: Int = 55,    // 0..100 gradient transparency falloff
    val cornerRadiusDp: Int = 28,           // 0..48
    val scalePercent: Int = 100,            // 65..100
    val kashidaLength: Int = 6,             // 0..24 tatweel count
    val dayStyle: DayCalligraphyStyle = DayCalligraphyStyle.RUQAA,
    val showTashkeel: Boolean = false,
    val dayFontScale: Int = 100,            // 60..160 percent
    val useCustomFontForClock: Boolean = false,
    val fontShadowEnabled: Boolean = true,
    val shadowRadius: Float = 8f,           // 0..28f
    val shadowOffsetX: Float = 0f,          // -20..20f
    val shadowOffsetY: Float = 3f,          // -20..20f
    val shadowColorHex: Long = 0xAA000000,
    val fontStrokeEnabled: Boolean = false,
    val fontStrokeWidth: Float = 2f,        // 0.5..12f
    val fontStrokeColorHex: Long = 0xFF000000,
    val dayOffsetX: Float = 0f,             // -0.45..0.45 fraction of card width
    val dayOffsetY: Float = 0f,             // -0.45..0.45 fraction of card height
    val clockOffsetX: Float = 0f,
    val clockOffsetY: Float = 0f,
    val dateOffsetX: Float = 0f,
    val dateOffsetY: Float = 0f,
    val dayInFrontOfClock: Boolean = true,  // Z-order toggle: Day in front of Clock vs behind
    val customLayers: List<CustomLayer> = emptyList(),
    val dynamicWallpaperColors: Boolean = false,
    val use24Hour: Boolean = false,
    val arabicNumerals: Boolean = false,
    val customPhotoUri: String? = null
)

data class AppGlobalSettings(
    val themeMode: ThemeMode = ThemeMode.SCHEDULED,
    val cityNameAr: String = "القاهرة",
    val countryNameAr: String = "مصر",
    val latitude: Double = 30.0444,
    val longitude: Double = 31.2357,
    val calcMethod: PrayerCalcMethod = PrayerCalcMethod.EGYPT,
    val previewWallpaperId: String = "purple_floral",
    val customPreviewWallpaperPath: String? = null,
    val favorites: Set<String> = emptySet(),
    val tasbihCount: Int = 0,
    val zikrIndex: Int = 0,
    val stepBaseline: Int = -1,
    val lastStepTotal: Int = 0,
    val pendingUpdateApkPath: String? = null,
    val pendingUpdateVersion: String? = null
)
