package com.example.model

import androidx.compose.ui.graphics.Color

enum class MapId(
    val titleRu: String,
    val emoji: String,
    val subtitleRu: String,
    val badgeColor: Color,
    val secondaryColor: Color,
    val fogHex: Long,
    val skyTopHex: Long,
    val skyBottomHex: Long,
    val hidingSpotsCount: Int,
    val difficultyRu: String
) {
    SCHOOL(
        titleRu = "Школа",
        emoji = "🏫",
        subtitleRu = "Классы, коридоры, спортзал и шкафчики",
        badgeColor = Color(0xFF38BDF8),
        secondaryColor = Color(0xFF0284C7),
        fogHex = 0xFFD9ECFF,
        skyTopHex = 0xFF4CA8FF,
        skyBottomHex = 0xFFE6F4FF,
        hidingSpotsCount = 18,
        difficultyRu = "Лёгкая"
    ),
    HOUSE(
        titleRu = "Большой дом",
        emoji = "🏠",
        subtitleRu = "Комнаты, кухня, подвал и чердак",
        badgeColor = Color(0xFFFFA726),
        secondaryColor = Color(0xFFE65100),
        fogHex = 0xFFFFE9CC,
        skyTopHex = 0xFFFF9B54,
        skyBottomHex = 0xFFFFF0DB,
        hidingSpotsCount = 20,
        difficultyRu = "Средняя"
    ),
    CITY(
        titleRu = "Город",
        emoji = "🏙️",
        subtitleRu = "Улицы, магазины, переулки и площадь",
        badgeColor = Color(0xFF818CF8),
        secondaryColor = Color(0xFF4338CA),
        fogHex = 0xFFCDE3FF,
        skyTopHex = 0xFF3A7BD5,
        skyBottomHex = 0xFFD8EBFF,
        hidingSpotsCount = 19,
        difficultyRu = "Средняя"
    ),
    FOREST(
        titleRu = "Лес",
        emoji = "🌲",
        subtitleRu = "Деревья, палатки и заброшенный дом",
        badgeColor = Color(0xFF34D399),
        secondaryColor = Color(0xFF047857),
        fogHex = 0xFFCDEEDB,
        skyTopHex = 0xFF2FA37C,
        skyBottomHex = 0xFFD9F7E4,
        hidingSpotsCount = 21,
        difficultyRu = "Сложная"
    ),
    FACTORY(
        titleRu = "Заброшенная фабрика",
        emoji = "🏭",
        subtitleRu = "Конвейеры, ящики и скрытые комнаты",
        badgeColor = Color(0xFFF43F5E),
        secondaryColor = Color(0xFF9F1239),
        fogHex = 0xFF3B3F52,
        skyTopHex = 0xFF2B2D42,
        skyBottomHex = 0xFF6B5B6E,
        hidingSpotsCount = 20,
        difficultyRu = "Сложная"
    ),
    MALL(
        titleRu = "Торговый центр",
        emoji = "🏬",
        subtitleRu = "Магазины, эскалаторы, склады и охрана",
        badgeColor = Color(0xFFE879F9),
        secondaryColor = Color(0xFF86198F),
        fogHex = 0xFFF3E5FF,
        skyTopHex = 0xFF9333EA,
        skyBottomHex = 0xFFFAE8FF,
        hidingSpotsCount = 24,
        difficultyRu = "Эксперт"
    ),
    CASTLE(
        titleRu = "Средневековый замок",
        emoji = "🏰",
        subtitleRu = "Башни, тронный зал, тайный ход и подземелье",
        badgeColor = Color(0xFFF59E0B),
        secondaryColor = Color(0xFF92400E),
        fogHex = 0xFFE5DFD3,
        skyTopHex = 0xFF4A6FA5,
        skyBottomHex = 0xFFEDE6D6,
        hidingSpotsCount = 26,
        difficultyRu = "Эксперт"
    ),
    MUSEUM(
        titleRu = "Музей тайн",
        emoji = "🏛️",
        subtitleRu = "Атриум, зал Египта, космос и тайное хранилище",
        badgeColor = Color(0xFF2DD4BF),
        secondaryColor = Color(0xFF0F766E),
        fogHex = 0xFFD9F2EE,
        skyTopHex = 0xFF134E4A,
        skyBottomHex = 0xFFCCFBF1,
        hidingSpotsCount = 24,
        difficultyRu = "Сложная"
    );

    companion object {
        fun fromId(raw: String): MapId = entries.firstOrNull { it.name == raw } ?: SCHOOL
    }
}

enum class GraphicsQuality(val titleRu: String, val descRu: String, val renderScale: Float, val shadowEnabled: Boolean, val drawDistance: Float, val particlesEnabled: Boolean) {
    LOW("Низкое", "Максимум FPS для слабых устройств", 0.65f, false, 48f, false),
    MEDIUM("Среднее", "Баланс красоты и плавности", 0.85f, true, 68f, true),
    HIGH("Высокое", "Чёткая картинка, тени и эффекты", 1.0f, true, 92f, true);

    companion object {
        fun fromId(raw: String): GraphicsQuality = entries.firstOrNull { it.name == raw } ?: MEDIUM
    }
}

enum class SkinRarity(val titleRu: String, val colorHex: Long) {
    COMMON("Обычный", 0xFF94A3B8),
    RARE("Редкий", 0xFF38BDF8),
    EPIC("Эпик", 0xFFA855F7),
    LEGENDARY("Легенда", 0xFFF59E0B),
    MYTHIC("Мифик", 0xFFFF2EE6)
}

enum class CharacterArchetype {
    FOX, CAT, BUNNY, BEAR, PANDA, FROG, PENGUIN, ROBOT, NINJA, ASTRONAUT,
    PIRATE, WIZARD, DRAGON, UNICORN, ALIEN,
    KNIGHT, SAMURAI, ANGEL, DEMON, CHEF, DETECTIVE, VIKING, GHOST, CYBERPUNK, KING,
    CELESTIAL
}

data class GameCharacter(
    val id: String,
    val nameRu: String,
    val emoji: String,
    val archetype: CharacterArchetype,
    val price: Int,
    val skinColor: Int,
    val defaultShirtHex: String,
    val pantsColor: Int,
    val accentColor: Int,
    val rarity: SkinRarity = SkinRarity.COMMON,
    val descRu: String = ""
)

data class AccessoryDef(
    val id: String,
    val nameRu: String,
    val emoji: String,
    val price: Int,
    val color: Int
)

data class SpecialItemDef(
    val id: String,
    val nameRu: String,
    val emoji: String,
    val price: Int,
    val color: Int,
    val durationSec: Int,
    val maxUsesPerRound: Int, // 0 = cooldown-based reusable
    val cooldownSec: Int,
    val descRu: String,
    val balanceHintRu: String
)

data class ShirtColorOption(
    val hex: String,
    val nameRu: String
)

data class DailyRewardDef(
    val day: Int,
    val coins: Int,
    val labelRu: String
)

object GameCatalog {
    val characters: List<GameCharacter> = listOf(
        GameCharacter("fox", "Лисёнок", "🦊", CharacterArchetype.FOX, 0, 0xFFFF8C42.toInt(), "#FF6B35", 0xFF2B3A67.toInt(), 0xFFFFF5E6.toInt(), SkinRarity.COMMON, "Ловкий и быстрый искатель приключений"),
        GameCharacter("cat", "Котик", "🐱", CharacterArchetype.CAT, 0, 0xFFFFD166.toInt(), "#00B4D8", 0xFF334155.toInt(), 0xFFFF8FA3.toInt(), SkinRarity.COMMON, "Мягкие лапки для тихих пряток"),
        GameCharacter("bunny", "Зайка", "🐰", CharacterArchetype.BUNNY, 0, 0xFFFDE2E4.toInt(), "#C084FC", 0xFF475569.toInt(), 0xFFFF99C8.toInt(), SkinRarity.COMMON, "Высокие прыжки и милые ушки"),
        GameCharacter("bear", "Медвежонок", "🐻", CharacterArchetype.BEAR, 0, 0xFFA47148.toInt(), "#10B981", 0xFF3E2723.toInt(), 0xFFE6CCB2.toInt(), SkinRarity.COMMON, "Добряк в уютной толстовке"),
        GameCharacter("panda", "Панда", "🐼", CharacterArchetype.PANDA, 150, 0xFFF8FAFC.toInt(), "#22C55E", 0xFF1E293B.toInt(), 0xFF111827.toInt(), SkinRarity.COMMON, "Мастер маскировки среди кустов"),
        GameCharacter("frog", "Лягушонок", "🐸", CharacterArchetype.FROG, 180, 0xFF4ADE80.toInt(), "#FACC15", 0xFF166534.toInt(), 0xFFFEF08A.toInt(), SkinRarity.COMMON, "Весёлый прыгун с большими глазами"),
        GameCharacter("penguin", "Пингвин", "🐧", CharacterArchetype.PENGUIN, 200, 0xFF334155.toInt(), "#38BDF8", 0xFF0F172A.toInt(), 0xFFFB923C.toInt(), SkinRarity.RARE, "Стильный северный разведчик"),
        GameCharacter("chef", "Шеф-повар", "👨‍🍳", CharacterArchetype.CHEF, 220, 0xFFFFD8B8.toInt(), "#FFFFFF", 0xFF1F2937.toInt(), 0xFFEF4444.toInt(), SkinRarity.RARE, "Высокий колпак и поварской шарф"),
        GameCharacter("robot", "Робот", "🤖", CharacterArchetype.ROBOT, 250, 0xFF94A3B8.toInt(), "#00E5FF", 0xFF475569.toInt(), 0xFF22D3EE.toInt(), SkinRarity.RARE, "Антенна и неоновый визор"),
        GameCharacter("ninja", "Ниндзя", "🥷", CharacterArchetype.NINJA, 280, 0xFF1E293B.toInt(), "#EF4444", 0xFF0F172A.toInt(), 0xFFF43F5E.toInt(), SkinRarity.RARE, "Алая повязка и теневой стиль"),
        GameCharacter("detective", "Детектив", "🕵️", CharacterArchetype.DETECTIVE, 310, 0xFFF5CBA7.toInt(), "#78350F", 0xFF292524.toInt(), 0xFFFBBF24.toInt(), SkinRarity.RARE, "Классическая шляпа и плащ сыщика"),
        GameCharacter("astronaut", "Космонавт", "🧑‍🚀", CharacterArchetype.ASTRONAUT, 320, 0xFFE2E8F0.toInt(), "#FFFFFF", 0xFFCBD5E1.toInt(), 0xFF38BDF8.toInt(), SkinRarity.RARE, "Шлем и скафандр для полётов"),
        GameCharacter("pirate", "Пират", "🏴‍☠️", CharacterArchetype.PIRATE, 350, 0xFFF5CBA7.toInt(), "#E11D48", 0xFF1F2937.toInt(), 0xFFFBBF24.toInt(), SkinRarity.RARE, "Треуголка и повязка капитана"),
        GameCharacter("viking", "Викинг", "🪓", CharacterArchetype.VIKING, 380, 0xFFF5CBA7.toInt(), "#9A3412", 0xFF44403C.toInt(), 0xFFE5E7EB.toInt(), SkinRarity.EPIC, "Рогатый шлем и густая борода"),
        GameCharacter("wizard", "Маг", "🧙", CharacterArchetype.WIZARD, 400, 0xFFF6D5B0.toInt(), "#7C3AED", 0xFF312E81.toInt(), 0xFFFDE047.toInt(), SkinRarity.EPIC, "Звёздная шляпа и волшебная борода"),
        GameCharacter("knight", "Рыцарь", "🛡️", CharacterArchetype.KNIGHT, 440, 0xFFCBD5E1.toInt(), "#475569", 0xFF334155.toInt(), 0xFFEF4444.toInt(), SkinRarity.EPIC, "Стальной шлем с алым гребнем"),
        GameCharacter("dragon", "Дракончик", "🐲", CharacterArchetype.DRAGON, 450, 0xFF10B981.toInt(), "#F97316", 0xFF065F46.toInt(), 0xFFFACC15.toInt(), SkinRarity.EPIC, "Рога, шипы и крылья дракона"),
        GameCharacter("ghost", "Призрак", "👻", CharacterArchetype.GHOST, 480, 0xFFE0F2FE.toInt(), "#BAE6FD", 0xFF7DD3FC.toInt(), 0xFF00E5FF.toInt(), SkinRarity.EPIC, "Парящий дух с ярким свечением"),
        GameCharacter("unicorn", "Единорог", "🦄", CharacterArchetype.UNICORN, 500, 0xFFFFFFFF.toInt(), "#F472B6", 0xFFA855F7.toInt(), 0xFF38BDF8.toInt(), SkinRarity.EPIC, "Золотой рог и радужная грива"),
        GameCharacter("samurai", "Самурай", "⚔️", CharacterArchetype.SAMURAI, 560, 0xFFF5CBA7.toInt(), "#991B1B", 0xFF1C1917.toInt(), 0xFFFBBF24.toInt(), SkinRarity.LEGENDARY, "Доспех кабуто с золотым полумесяцем"),
        GameCharacter("alien", "Пришелец", "👽", CharacterArchetype.ALIEN, 600, 0xFF84CC16.toInt(), "#8B5CF6", 0xFF1E1B4B.toInt(), 0xFF00E5FF.toInt(), SkinRarity.LEGENDARY, "Гость из другой галактики"),
        GameCharacter("cyberpunk", "Киберпанк", "🕶️", CharacterArchetype.CYBERPUNK, 680, 0xFFFDE2E4.toInt(), "#111827", 0xFF0F172A.toInt(), 0xFFEC4899.toInt(), SkinRarity.LEGENDARY, "Неоновый визор и футуристичный ирокез"),
        GameCharacter("demon", "Демон", "😈", CharacterArchetype.DEMON, 720, 0xFFDC2626.toInt(), "#450A0A", 0xFF1F2937.toInt(), 0xFFF59E0B.toInt(), SkinRarity.LEGENDARY, "Огненные рога и крылья тьмы"),
        GameCharacter("angel", "Ангел", "👼", CharacterArchetype.ANGEL, 750, 0xFFFFF7ED.toInt(), "#F8FAFC", 0xFFE2E8F0.toInt(), 0xFFFACC15.toInt(), SkinRarity.LEGENDARY, "Золотой нимб и белоснежные крылья"),
        GameCharacter("king", "Король", "🤴", CharacterArchetype.KING, 850, 0xFFF6D5B0.toInt(), "#B91C1C", 0xFF1E1B4B.toInt(), 0xFFFACC15.toInt(), SkinRarity.LEGENDARY, "Царская мантия и сияющая корона"),
        GameCharacter(
            id = "celestial_archon",
            nameRu = "Архонт Звёзд",
            emoji = "🌌",
            archetype = CharacterArchetype.CELESTIAL,
            price = 1_000_000,
            skinColor = 0xFF0B1026.toInt(),
            defaultShirtHex = "#1E1B4B",
            pantsColor = 0xFF090D1F.toInt(),
            accentColor = 0xFF00F5FF.toInt(),
            rarity = SkinRarity.MYTHIC,
            descRu = "Абсолютный скин: 6 крыльев серафима, живые кольца галактики, корона и вращающиеся звёзды"
        )
    )

    val starterCharIds = listOf("fox", "cat", "bunny", "bear")

    val accessories: List<AccessoryDef> = listOf(
        AccessoryDef("none", "Без аксессуара", "✖️", 0, 0xFFFFFFFF.toInt()),
        AccessoryDef("cap", "Кепка", "🧢", 100, 0xFFFF4D6D.toInt()),
        AccessoryDef("glasses", "Очки", "🕶️", 120, 0xFF111827.toInt()),
        AccessoryDef("headphones", "Наушники", "🎧", 160, 0xFF00E5FF.toInt()),
        AccessoryDef("backpack", "Рюкзак", "🎒", 180, 0xFFFF9800.toInt()),
        AccessoryDef("crown", "Корона", "👑", 300, 0xFFFFC107.toInt()),
        AccessoryDef("halo", "Нимб", "😇", 350, 0xFFFFF59D.toInt()),
        AccessoryDef("wings", "Крылья", "🪽", 450, 0xFF7DD3FC.toInt())
    )

    // Stored inside unlockedAccessories ("gadget_*") so existing Firestore rules accept them with zero changes.
    val specialItems: List<SpecialItemDef> = listOf(
        SpecialItemDef(
            id = "gadget_scanner",
            nameRu = "Сканер игроков",
            emoji = "📡",
            price = 5000,
            color = 0xFF00E5FF.toInt(),
            durationSec = 2,
            maxUsesPerRound = 1,
            cooldownSec = 0,
            descRu = "Подсвечивает местоположение всех игроков на карте и мини-карте световыми лучами на 2 сек.",
            balanceHintRu = "1 заряд за раунд • не видит невидимок"
        ),
        SpecialItemDef(
            id = "gadget_turbo",
            nameRu = "Турбо-ботинки",
            emoji = "⚡",
            price = 4500,
            color = 0xFFFACC15.toInt(),
            durationSec = 4,
            maxUsesPerRound = 0,
            cooldownSec = 40,
            descRu = "Даёт рывок скорости +35% на 4 сек. для быстрого побега или погони.",
            balanceHintRu = "Перезарядка 40 сек."
        ),
        SpecialItemDef(
            id = "gadget_cloak",
            nameRu = "Плащ-невидимка",
            emoji = "🫧",
            price = 5500,
            color = 0xFFA855F7.toInt(),
            durationSec = 4,
            maxUsesPerRound = 1,
            cooldownSec = 0,
            descRu = "Делает героя полупрозрачным и скрывает от радара и сканера на 4 сек.",
            balanceHintRu = "1 заряд за раунд • спадает при поимке"
        ),
        SpecialItemDef(
            id = "gadget_decoy",
            nameRu = "Дымовая приманка",
            emoji = "💨",
            price = 4800,
            color = 0xFF34D399.toInt(),
            durationSec = 5,
            maxUsesPerRound = 1,
            cooldownSec = 0,
            descRu = "Ставит облако дыма и ложную метку на радаре, чтобы запутать искателя.",
            balanceHintRu = "1 заряд за раунд"
        ),
        SpecialItemDef(
            id = "gadget_compass",
            nameRu = "Эхо-компас",
            emoji = "🧭",
            price = 5200,
            color = 0xFFFF6B35.toInt(),
            durationSec = 3,
            maxUsesPerRound = 0,
            cooldownSec = 35,
            descRu = "На 3 сек. указывает стрелкой точное направление и дистанцию до ближайшей цели.",
            balanceHintRu = "Перезарядка 35 сек."
        )
    )

    val shirtColors: List<ShirtColorOption> = listOf(
        ShirtColorOption("#FF6B35", "Оранжевый"),
        ShirtColorOption("#00E5FF", "Циан"),
        ShirtColorOption("#FF4D6D", "Коралл"),
        ShirtColorOption("#22C55E", "Изумруд"),
        ShirtColorOption("#A855F7", "Фиолетовый"),
        ShirtColorOption("#FFC107", "Золотой"),
        ShirtColorOption("#3B82F6", "Синий"),
        ShirtColorOption("#F472B6", "Розовый"),
        ShirtColorOption("#EF4444", "Красный"),
        ShirtColorOption("#14B8A6", "Бирюза"),
        ShirtColorOption("#FFFFFF", "Белый"),
        ShirtColorOption("#334155", "Графит")
    )

    val dailyRewards: List<DailyRewardDef> = listOf(
        DailyRewardDef(1, 50, "День 1"),
        DailyRewardDef(2, 75, "День 2"),
        DailyRewardDef(3, 100, "День 3"),
        DailyRewardDef(4, 150, "День 4"),
        DailyRewardDef(5, 200, "День 5"),
        DailyRewardDef(6, 250, "День 6"),
        DailyRewardDef(7, 400, "День 7")
    )

    fun characterById(id: String): GameCharacter = characters.firstOrNull { it.id == id } ?: characters.first()
    fun accessoryById(id: String): AccessoryDef = accessories.firstOrNull { it.id == id } ?: accessories.first()
    fun specialItemById(id: String): SpecialItemDef? = specialItems.firstOrNull { it.id == id }
    fun isGadgetId(id: String): Boolean = id.startsWith("gadget_")

    fun parseColorInt(hex: String, fallback: Int = 0xFF00E5FF.toInt()): Int = try {
        android.graphics.Color.parseColor(hex)
    } catch (_: Exception) {
        fallback
    }
}

