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
        hidingSpotsCount = 12,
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
        hidingSpotsCount = 14,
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
        hidingSpotsCount = 13,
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
        hidingSpotsCount = 15,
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
        hidingSpotsCount = 14,
        difficultyRu = "Сложная"
    ),
    MALL(
        titleRu = "Торговый центр",
        emoji = "🏬",
        subtitleRu = "Магазины, эскалаторы и склады",
        badgeColor = Color(0xFFE879F9),
        secondaryColor = Color(0xFF86198F),
        fogHex = 0xFFF3E5FF,
        skyTopHex = 0xFF9333EA,
        skyBottomHex = 0xFFFAE8FF,
        hidingSpotsCount = 16,
        difficultyRu = "Эксперт"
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

enum class CharacterArchetype {
    FOX, CAT, BUNNY, BEAR, PANDA, FROG, PENGUIN, ROBOT, NINJA, ASTRONAUT, PIRATE, WIZARD, DRAGON, UNICORN, ALIEN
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
    val accentColor: Int
)

data class AccessoryDef(
    val id: String,
    val nameRu: String,
    val emoji: String,
    val price: Int,
    val color: Int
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
        GameCharacter("fox", "Лисёнок", "🦊", CharacterArchetype.FOX, 0, 0xFFFF8C42.toInt(), "#FF6B35", 0xFF2B3A67.toInt(), 0xFFFFF5E6.toInt()),
        GameCharacter("cat", "Котик", "🐱", CharacterArchetype.CAT, 0, 0xFFFFD166.toInt(), "#00B4D8", 0xFF334155.toInt(), 0xFFFF8FA3.toInt()),
        GameCharacter("bunny", "Зайка", "🐰", CharacterArchetype.BUNNY, 0, 0xFFFDE2E4.toInt(), "#C084FC", 0xFF475569.toInt(), 0xFFFF99C8.toInt()),
        GameCharacter("bear", "Медвежонок", "🐻", CharacterArchetype.BEAR, 0, 0xFFA47148.toInt(), "#10B981", 0xFF3E2723.toInt(), 0xFFE6CCB2.toInt()),
        GameCharacter("panda", "Панда", "🐼", CharacterArchetype.PANDA, 150, 0xFFF8FAFC.toInt(), "#22C55E", 0xFF1E293B.toInt(), 0xFF111827.toInt()),
        GameCharacter("frog", "Лягушонок", "🐸", CharacterArchetype.FROG, 180, 0xFF4ADE80.toInt(), "#FACC15", 0xFF166534.toInt(), 0xFFFEF08A.toInt()),
        GameCharacter("penguin", "Пингвин", "🐧", CharacterArchetype.PENGUIN, 200, 0xFF334155.toInt(), "#38BDF8", 0xFF0F172A.toInt(), 0xFFFB923C.toInt()),
        GameCharacter("robot", "Робот", "🤖", CharacterArchetype.ROBOT, 250, 0xFF94A3B8.toInt(), "#00E5FF", 0xFF475569.toInt(), 0xFF22D3EE.toInt()),
        GameCharacter("ninja", "Ниндзя", "🥷", CharacterArchetype.NINJA, 280, 0xFF1E293B.toInt(), "#EF4444", 0xFF0F172A.toInt(), 0xFFF43F5E.toInt()),
        GameCharacter("astronaut", "Космонавт", "🧑‍🚀", CharacterArchetype.ASTRONAUT, 320, 0xFFE2E8F0.toInt(), "#FFFFFF", 0xFFCBD5E1.toInt(), 0xFF38BDF8.toInt()),
        GameCharacter("pirate", "Пират", "🏴‍☠️", CharacterArchetype.PIRATE, 350, 0xFFF5CBA7.toInt(), "#E11D48", 0xFF1F2937.toInt(), 0xFFFBBF24.toInt()),
        GameCharacter("wizard", "Маг", "🧙", CharacterArchetype.WIZARD, 400, 0xFFF6D5B0.toInt(), "#7C3AED", 0xFF312E81.toInt(), 0xFFFDE047.toInt()),
        GameCharacter("dragon", "Дракончик", "🐲", CharacterArchetype.DRAGON, 450, 0xFF10B981.toInt(), "#F97316", 0xFF065F46.toInt(), 0xFFFACC15.toInt()),
        GameCharacter("unicorn", "Единорог", "🦄", CharacterArchetype.UNICORN, 500, 0xFFFFFFFF.toInt(), "#F472B6", 0xFFA855F7.toInt(), 0xFF38BDF8.toInt()),
        GameCharacter("alien", "Пришелец", "👽", CharacterArchetype.ALIEN, 600, 0xFF84CC16.toInt(), "#8B5CF6", 0xFF1E1B4B.toInt(), 0xFF00E5FF.toInt())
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

    fun parseColorInt(hex: String, fallback: Int = 0xFF00E5FF.toInt()): Int = try {
        android.graphics.Color.parseColor(hex)
    } catch (_: Exception) {
        fallback
    }
}
