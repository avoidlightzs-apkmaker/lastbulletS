package com.example.game.model

enum class ClothingSkin(
    val displayName: String,
    val subtitle: String,
    val jacketR: Float,
    val jacketG: Float,
    val jacketB: Float,
    val pantsR: Float,
    val pantsG: Float,
    val pantsB: Float,
    val accentR: Float,
    val accentG: Float,
    val accentB: Float,
    val emissive: Float = 0.0f
) {
    MEHMET_CLASSIC("Midnight Parka", "Standard survivor coat", 0.15f, 0.16f, 0.19f, 0.12f, 0.14f, 0.18f, 0.22f, 0.24f, 0.28f),
    CRIMSON_VIPER("Crimson Viper", "Blood-stained tactical hoodie", 0.68f, 0.10f, 0.12f, 0.10f, 0.10f, 0.12f, 0.90f, 0.18f, 0.18f, 0.12f),
    DESERT_NOMAD("Desert Nomad", "Sandstorm plate carrier", 0.64f, 0.52f, 0.34f, 0.38f, 0.32f, 0.22f, 0.82f, 0.68f, 0.40f),
    NEON_PHANTOM("Neon Phantom", "Stealth rig + cyan stripes", 0.08f, 0.12f, 0.18f, 0.07f, 0.09f, 0.14f, 0.15f, 0.90f, 1.00f, 0.35f),
    OLIVE_SPECOPS("Olive Spec-Ops", "Heavy military fatigues", 0.22f, 0.34f, 0.18f, 0.16f, 0.22f, 0.14f, 0.45f, 0.55f, 0.30f),
    HAZMAT_YELLOW("Bio-Hazard Suit", "Quarantine yellow armor", 0.88f, 0.72f, 0.10f, 0.72f, 0.58f, 0.08f, 0.14f, 0.14f, 0.16f, 0.10f),
    ROYAL_GOLD("Cartel 24K", "Gold-plated survivor jacket", 0.86f, 0.68f, 0.18f, 0.14f, 0.12f, 0.12f, 1.00f, 0.84f, 0.25f, 0.28f),
    ARCTIC_GHOST("Arctic Whiteout", "Frost camo tactical coat", 0.84f, 0.88f, 0.92f, 0.62f, 0.66f, 0.72f, 0.40f, 0.78f, 0.95f, 0.08f),
    RUST_WELDER("Rust Welder", "Salvaged iron & orange vest", 0.78f, 0.36f, 0.10f, 0.24f, 0.20f, 0.18f, 0.95f, 0.48f, 0.12f, 0.15f),
    TOXIC_VENOM("Toxic Venom", "Radioactive lime hazard rig", 0.12f, 0.16f, 0.12f, 0.10f, 0.12f, 0.10f, 0.25f, 0.96f, 0.28f, 0.32f)
}

enum class GunSkin(
    val displayName: String,
    val subtitle: String,
    val bodyR: Float,
    val bodyG: Float,
    val bodyB: Float,
    val barrelR: Float,
    val barrelG: Float,
    val barrelB: Float,
    val accentR: Float,
    val accentG: Float,
    val accentB: Float,
    val emissive: Float = 0.0f
) {
    FACTORY_STEEL("Factory Gunmetal", "Classic brushed steel", 0.22f, 0.24f, 0.27f, 0.14f, 0.15f, 0.17f, 0.58f, 0.36f, 0.14f),
    GOLD_CARTEL("24K Solid Gold", "Gleaming golden receiver", 0.92f, 0.72f, 0.18f, 0.75f, 0.56f, 0.12f, 1.00f, 0.88f, 0.32f, 0.22f),
    CRIMSON_TIGER("Crimson Tiger", "Blood-red & obsidian finish", 0.72f, 0.10f, 0.12f, 0.16f, 0.10f, 0.10f, 0.96f, 0.22f, 0.18f, 0.18f),
    CYBER_NEON("Cyberpunk Neon", "Carbon frame + cyan rails", 0.10f, 0.12f, 0.18f, 0.08f, 0.22f, 0.28f, 0.18f, 0.92f, 1.00f, 0.38f),
    ASIIMOV_PRO("Pulse Whiteout", "White tactical + orange trim", 0.90f, 0.90f, 0.92f, 0.18f, 0.18f, 0.20f, 0.98f, 0.45f, 0.08f, 0.12f),
    EMERALD_SCALE("Emerald Dragon", "Anodized metallic green", 0.12f, 0.58f, 0.32f, 0.08f, 0.36f, 0.20f, 0.28f, 0.95f, 0.52f, 0.22f),
    TOXIC_ACID("Acid Meltdown", "Radioactive lime finish", 0.22f, 0.26f, 0.18f, 0.12f, 0.16f, 0.12f, 0.48f, 1.00f, 0.18f, 0.34f),
    COBALT_BLUE("Cobalt Sapphire", "Deep royal anodized blue", 0.14f, 0.34f, 0.82f, 0.10f, 0.22f, 0.56f, 0.38f, 0.72f, 1.00f, 0.20f),
    DAMASCUS_VIOLET("Damascus Violet", "Shadow steel & amethyst", 0.34f, 0.14f, 0.58f, 0.16f, 0.10f, 0.26f, 0.76f, 0.32f, 0.98f, 0.28f),
    ARCTIC_DIGITAL("Arctic Digital", "Frost white & glacier alloy", 0.82f, 0.88f, 0.95f, 0.52f, 0.62f, 0.74f, 0.32f, 0.80f, 0.98f, 0.10f),
    OBSIDIAN_EMBER("Molten Obsidian", "Lava-forged dark alloy", 0.12f, 0.10f, 0.10f, 0.22f, 0.10f, 0.08f, 1.00f, 0.38f, 0.05f, 0.36f)
}

object SkinCatalog {
    fun clothing(name: String): ClothingSkin {
        return ClothingSkin.entries.firstOrNull { it.name == name } ?: ClothingSkin.MEHMET_CLASSIC
    }

    fun gun(name: String): GunSkin {
        return GunSkin.entries.firstOrNull { it.name == name } ?: GunSkin.FACTORY_STEEL
    }
}
