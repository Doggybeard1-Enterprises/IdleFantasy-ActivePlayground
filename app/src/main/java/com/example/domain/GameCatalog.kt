package com.example.domain

import com.example.data.local.ActivityCategory
import com.example.data.local.InventoryItemEntity
import com.example.data.local.RealmType
import com.example.data.local.SkillProgressEntity

data class ItemTemplate(
    val itemId: String,
    val name: String,
    val category: String,
    val sellValueGold: Int,
    val healAmount: Int = 0
)

data class ActivityDefinition(
    val id: String,
    val name: String,
    val subtitle: String,
    val category: String,
    val realm: String,
    val skillId: String,
    val requiredLevel: Int,
    val durationMs: Long,
    val actionIntervalMs: Long,
    val xpPerAction: Long,
    val goldPerAction: Long,
    val primaryDrop: ItemTemplate,
    val rareDrop: ItemTemplate,
    val ingredientCost: Pair<ItemTemplate, Int>? = null,
    val foodConsumedPerCycle: Int = 0,
    val enemyName: String? = null,
    val enemyMaxHp: Int = 0
)

object GameCatalog {
    val CopperOre = ItemTemplate("copper_ore", "Copper Ore", "ORE", 14)
    val IronwoodLog = ItemTemplate("ironwood_log", "Ironwood Log", "LOG", 16)
    val SilverTrout = ItemTemplate("silver_trout", "Silver Trout", "FOOD", 18, healAmount = 25)
    val BronzeIngot = ItemTemplate("bronze_ingot", "Bronze Ingot", "INGOT", 42)
    val VitalityElixir = ItemTemplate("vitality_elixir", "Vitality Elixir", "POTION", 55, healAmount = 45)
    val ArcaneRune = ItemTemplate("arcane_rune", "Arcane Rune", "RUNE", 35)
    val CryptRelic = ItemTemplate("crypt_relic", "Crypt Relic", "RELIC", 95)
    val CrimsonScale = ItemTemplate("crimson_scale", "Crimson Dragon Scale", "RELIC", 180)
    val AstralShard = ItemTemplate("astral_shard", "Astral Crystal Shard", "ELDER_CRYSTAL", 120)
    val TwilightSigil = ItemTemplate("twilight_sigil", "Twilight Rune Sigil", "ELDER_CRYSTAL", 210)
    val GoldenNugget = ItemTemplate("golden_nugget", "Sunfire Nugget", "ORE", 85)
    val SpiritSeed = ItemTemplate("spirit_seed", "Ancient Spirit Seed", "RELIC", 110)

    val activities: List<ActivityDefinition> = listOf(
        // --- MAINLAND GATHERING ---
        ActivityDefinition(
            id = "copper_mining",
            name = "Copper Vein Mining",
            subtitle = "Tap glowing veins for instant ore & Sunfire Nuggets",
            category = ActivityCategory.GATHERING,
            realm = RealmType.MAINLAND,
            skillId = "MINING",
            requiredLevel = 1,
            durationMs = 60_000L,
            actionIntervalMs = 3_000L,
            xpPerAction = 18L,
            goldPerAction = 4L,
            primaryDrop = CopperOre,
            rareDrop = GoldenNugget
        ),
        ActivityDefinition(
            id = "oak_woodcutting",
            name = "Ironwood Logging",
            subtitle = "Strike timber weak-points for bonus logs & Spirit Seeds",
            category = ActivityCategory.GATHERING,
            realm = RealmType.MAINLAND,
            skillId = "WOODCUTTING",
            requiredLevel = 1,
            durationMs = 75_000L,
            actionIntervalMs = 3_200L,
            xpPerAction = 22L,
            goldPerAction = 5L,
            primaryDrop = IronwoodLog,
            rareDrop = SpiritSeed
        ),
        ActivityDefinition(
            id = "river_fishing",
            name = "Silverstream Fishing",
            subtitle = "Hook bobber ripples for Silver Trout combat food",
            category = ActivityCategory.GATHERING,
            realm = RealmType.MAINLAND,
            skillId = "FISHING",
            requiredLevel = 1,
            durationMs = 70_000L,
            actionIntervalMs = 3_500L,
            xpPerAction = 24L,
            goldPerAction = 3L,
            primaryDrop = SilverTrout,
            rareDrop = SpiritSeed
        ),

        // --- MAINLAND CRAFTING ---
        ActivityDefinition(
            id = "bronze_smithing",
            name = "Bronze Ingot Forge",
            subtitle = "Rhythm-strike the anvil for 2.5x Speed Surge & ore preservation",
            category = ActivityCategory.CRAFTING,
            realm = RealmType.MAINLAND,
            skillId = "SMITHING",
            requiredLevel = 1,
            durationMs = 80_000L,
            actionIntervalMs = 4_000L,
            xpPerAction = 32L,
            goldPerAction = 8L,
            primaryDrop = BronzeIngot,
            rareDrop = GoldenNugget,
            ingredientCost = CopperOre to 1
        ),
        ActivityDefinition(
            id = "arcane_runecrafting",
            name = "Arcane Rune Altar",
            subtitle = "Weave Ironwood & Mana into Arcane Runes for combat spells",
            category = ActivityCategory.CRAFTING,
            realm = RealmType.MAINLAND,
            skillId = "RUNECRAFTING",
            requiredLevel = 1,
            durationMs = 85_000L,
            actionIntervalMs = 4_200L,
            xpPerAction = 38L,
            goldPerAction = 10L,
            primaryDrop = ArcaneRune,
            rareDrop = TwilightSigil,
            ingredientCost = IronwoodLog to 1
        ),
        ActivityDefinition(
            id = "vitality_herblore",
            name = "Vitality Elixir Brewing",
            subtitle = "Keep flame in the emerald band to brew healing elixirs",
            category = ActivityCategory.CRAFTING,
            realm = RealmType.MAINLAND,
            skillId = "HERBLORE",
            requiredLevel = 2,
            durationMs = 90_000L,
            actionIntervalMs = 4_500L,
            xpPerAction = 44L,
            goldPerAction = 12L,
            primaryDrop = VitalityElixir,
            rareDrop = SpiritSeed,
            ingredientCost = SilverTrout to 1
        ),

        // --- MAINLAND COMBAT (DUNGEONS & RAID BOSSES) ---
        ActivityDefinition(
            id = "goblin_crypt",
            name = "Goblin Crypt Dungeon",
            subtitle = "Parry bone-cleaver strikes to save Silver Trout & deal bursts",
            category = ActivityCategory.COMBAT,
            realm = RealmType.MAINLAND,
            skillId = "COMBAT",
            requiredLevel = 1,
            durationMs = 90_000L,
            actionIntervalMs = 3_000L,
            xpPerAction = 42L,
            goldPerAction = 16L,
            primaryDrop = CryptRelic,
            rareDrop = ArcaneRune,
            foodConsumedPerCycle = 1,
            enemyName = "Crypt Warchief",
            enemyMaxHp = 320
        ),
        ActivityDefinition(
            id = "crimson_raid",
            name = "Crimson Warden Raid",
            subtitle = "High-stakes raid boss: tap weak-points & cast Arcane Surge",
            category = ActivityCategory.COMBAT,
            realm = RealmType.MAINLAND,
            skillId = "COMBAT",
            requiredLevel = 3,
            durationMs = 120_000L,
            actionIntervalMs = 3_500L,
            xpPerAction = 68L,
            goldPerAction = 28L,
            primaryDrop = CrimsonScale,
            rareDrop = TwilightSigil,
            foodConsumedPerCycle = 1,
            enemyName = "Ignis, Crimson Warden",
            enemyMaxHp = 580
        ),

        // --- ELDER ISLE (ISOLATED XP & REALM RULES) ---
        ActivityDefinition(
            id = "elder_crystal_mining",
            name = "Astral Crystal Spire",
            subtitle = "Elder Isle: isolated XP pool, mainland boosts disabled",
            category = ActivityCategory.GATHERING,
            realm = RealmType.ELDER_ISLE,
            skillId = "ELDER_HARVEST",
            requiredLevel = 1,
            durationMs = 100_000L,
            actionIntervalMs = 4_000L,
            xpPerAction = 52L,
            goldPerAction = 18L,
            primaryDrop = AstralShard,
            rareDrop = TwilightSigil
        ),
        ActivityDefinition(
            id = "elder_astral_weaving",
            name = "Twilight Shrine Loom",
            subtitle = "Elder Isle: weave Astral Shards into Twilight Rune Sigils",
            category = ActivityCategory.CRAFTING,
            realm = RealmType.ELDER_ISLE,
            skillId = "ELDER_WEAVING",
            requiredLevel = 1,
            durationMs = 110_000L,
            actionIntervalMs = 4_500L,
            xpPerAction = 64L,
            goldPerAction = 24L,
            primaryDrop = TwilightSigil,
            rareDrop = AstralShard,
            ingredientCost = AstralShard to 1
        )
    )

    fun findActivity(activityId: String): ActivityDefinition {
        return activities.firstOrNull { it.id == activityId } ?: activities.first()
    }

    fun xpForNextLevel(level: Int): Long {
        return (100L * level * level) + (50L * level)
    }

    fun initialSkills(): List<SkillProgressEntity> = listOf(
        SkillProgressEntity("MINING", "Mining", RealmType.MAINLAND, 1, 0L, xpForNextLevel(1)),
        SkillProgressEntity("WOODCUTTING", "Woodcutting", RealmType.MAINLAND, 1, 0L, xpForNextLevel(1)),
        SkillProgressEntity("FISHING", "Fishing", RealmType.MAINLAND, 1, 0L, xpForNextLevel(1)),
        SkillProgressEntity("SMITHING", "Smithing", RealmType.MAINLAND, 1, 0L, xpForNextLevel(1)),
        SkillProgressEntity("HERBLORE", "Herblore", RealmType.MAINLAND, 1, 0L, xpForNextLevel(1)),
        SkillProgressEntity("RUNECRAFTING", "Runecrafting", RealmType.MAINLAND, 1, 0L, xpForNextLevel(1)),
        SkillProgressEntity("COMBAT", "Combat", RealmType.MAINLAND, 1, 0L, xpForNextLevel(1)),
        SkillProgressEntity("ELDER_HARVEST", "Elder Harvest", RealmType.ELDER_ISLE, 1, 0L, xpForNextLevel(1)),
        SkillProgressEntity("ELDER_WEAVING", "Elder Weaving", RealmType.ELDER_ISLE, 1, 0L, xpForNextLevel(1))
    )

    fun starterInventory(): List<InventoryItemEntity> = listOf(
        InventoryItemEntity(CopperOre.itemId, CopperOre.name, CopperOre.category, 14, CopperOre.sellValueGold),
        InventoryItemEntity(IronwoodLog.itemId, IronwoodLog.name, IronwoodLog.category, 10, IronwoodLog.sellValueGold),
        InventoryItemEntity(SilverTrout.itemId, SilverTrout.name, SilverTrout.category, 16, SilverTrout.sellValueGold, SilverTrout.healAmount),
        InventoryItemEntity(ArcaneRune.itemId, ArcaneRune.name, ArcaneRune.category, 6, ArcaneRune.sellValueGold)
    )
}
