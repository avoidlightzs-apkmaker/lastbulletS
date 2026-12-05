package com.example.game.story

data class SubtitleEntry(
    val id: Long,
    val isSoundEffect: Boolean,
    val speaker: String,
    val textEn: String,
    val textTr: String,
    var remainingSec: Float
) {
    fun formatted(lang: String): String {
        val raw = if (lang == "TR") textTr else textEn
        return if (isSoundEffect) {
            "(**$raw**)"
        } else {
            if (speaker.isNotBlank()) "$speaker: $raw" else raw
        }
    }
}

enum class CalloutKind {
    RELOAD,
    KILL_LAUGH,
    HEADSHOT_LAUGH,
    CLOAK,
    SCAVENGE,
    BUILD,
    HURT,
    TURRET_KILL,
    QUEST_ZONE
}

enum class VoicePersona(
    val id: Int,
    val label: String,
    val pitch: Float,
    val speechRate: Float
) {
    MEHMET_BOSS(0, "MEHMET (Deep Baritone)", 0.72f, 1.06f),
    BERK_PYRO(1, "BERK (Gruff Raspy)", 0.85f, 1.15f),
    ARDA_SNIPER(2, "ARDA (Cold Bass)", 0.62f, 0.96f),
    DENIZ_BERSERKER(3, "DENIZ (Heavy Growl)", 0.78f, 1.20f);

    companion object {
        const val EMRE_VOICE_ID = 4
        const val EMRE_PITCH = 0.67f
        const val EMRE_RATE = 1.00f

        fun fromId(id: Int): VoicePersona = entries.firstOrNull { it.id == id } ?: MEHMET_BOSS

        fun personaIdForSpeaker(speaker: String): Int {
            val upper = speaker.uppercase()
            return when {
                "BERK" in upper -> BERK_PYRO.id
                "ARDA" in upper -> ARDA_SNIPER.id
                "DENIZ" in upper -> DENIZ_BERSERKER.id
                "EMRE" in upper -> EMRE_VOICE_ID
                "SQUAD" in upper -> ARDA_SNIPER.id
                else -> MEHMET_BOSS.id
            }
        }
    }
}

object CalloutCatalog {

    private val reloadLines = listOf(
        // Persona 0: Mehmet
        listOf(
            "RELOADING! HOLD ON!" to "ŞARJÖR DEĞİŞTİRİYORUM! BEKLEYİN!",
            "RELOADING THE MAG-7! DON'T BLINK!" to "MAG-7 DOLDURUYORUM! GÖZ KIRPMAYIN!"
        ),
        // Persona 1: Berk
        listOf(
            "SHOVING FRESH SHELLS IN! STAY DEAD!" to "TAZE FİŞEKLERİ BASIYORUM! ÖLÜ KALIN!",
            "RELOADING! WATCH THE FIREWORKS NEXT!" to "DOLDURUYORUM! SONRAKİ HAVAI FİŞEĞİ İZLEYİN!"
        ),
        // Persona 2: Arda
        listOf(
            "SWAP MAG! GIVE ME TWO SECONDS!" to "ŞARJÖR DEĞİŞİYOR! İKİ SANİYE VERİN!",
            "CHAMBERING NEXT ROUND! NOBODY MOVE!" to "YENİ MERMİYİ SÜRÜYORUM! KİMSE KIPIRDAMASIN!"
        ),
        // Persona 3: Deniz
        listOf(
            "OUTTA SHELLS! CRAMMING MORE IN! RAAAH!" to "MERMİ BİTTİ! DAHA FAZLA TIKIYORUM! RAAAH!",
            "RELOADING FAST! COME BACK HERE TARIK!" to "HIZLI DOLDURUYORUM! BURAYA GEL TARIK!"
        )
    )

    private val killLaughsLow = listOf(
        listOf(
            "HAHA! DOWN GOES TARIK!" to "HAHA! BİR TARIK DAHA YATTI!",
            "AHAHA! EAT BUCKSHOT!" to "AHAHA! SAÇMA TADINA BAK!"
        ),
        listOf(
            "HEHEHE! SPLATTERED LIKE A WATERMELON!" to "HEHEHE! KARPUZ GİBİ DAĞILDI!",
            "HAHAHA! SMELLS LIKE BURNT TARIK!" to "HAHAHA! YANMIŞ TARIK KOKUYOR!"
        ),
        listOf(
            "HMPH... HAHA! TARGET ERASED!" to "HMPH... HAHA! HEDEF SİLİNDİ!",
            "HAHA! CLEAN ELIMINATION!" to "HAHA! TEMİZ İNFAZ!"
        ),
        listOf(
            "WOOHOO! SMASHED ANOTHER ONE! HAHA!" to "VUHUU! BİRİNİ DAHA EZDİM! HAHA!",
            "AHAHA! PAPER ZOMBIE! NEXT!" to "AHAHA! KAĞIT ZOMBİ! SIRADAKİ!"
        )
    )

    private val killLaughsHigh = listOf(
        listOf(
            "AHAHAHAHA! I CAN'T STOP LAUGHING! KEEP COMING!" to "AHAHAHAHA! GÜLMEKTEN DURAMIYORUM! GELİN!",
            "MWAHAHAHA! MY GLASSES ARE SPLATTERED AND I LOVE IT!" to "MWAHAHAHA! GÖZLÜKLERİM BATTI AMA BAYILIYORUM!"
        ),
        listOf(
            "AHAHAHA! LOOK AT THE PILE! WE'RE UNSTOPPABLE!" to "AHAHAHA! YIĞINA BAK! DURDURULAMAZIZ!",
            "HAHAHA! RAIN SHELLS TILL THE SUN COMES UP!" to "HAHAHA! GÜNEŞ DOĞANA KADAR KOVAN YAĞSIN!"
        ),
        listOf(
            "HAHAHA... PATHETIC HORDE! LINE UP FASTER!" to "HAHAHA... ACINASI SÜRÜ! DAHA HIZLI SIRAYA GİRİN!",
            "MWAHAHA! NOTHING SURVIVES THIS SQUAD!" to "MWAHAHA! BU TAKIMDAN KİMSE KURTULAMAZ!"
        ),
        listOf(
            "AHAHAHAHAHA! INFINITE ENERGY! INFINITE CARNAGE!" to "AHAHAHAHAHA! SINIRSIZ ENERJİ! SINIRSIZ KATLİAM!",
            "YEAHHH! HAHAHAHA! WHO WANTS MORE BUCKSHOT?!" to "EVETTT! HAHAHAHA! KİM DAHA ÇOK SAÇMA İSTİYOR?!"
        )
    )

    private val headshotLaughs = listOf(
        listOf("BOOM! RIGHT BETWEEN THE EYES! HAHAHA!" to "GÜM! TAM ALNINDAN! HAHAHA!"),
        listOf("POP GOES THE TARIK SKULL! AHAHA!" to "TARIK'IN KAFASI PATLADI! AHAHA!"),
        listOf("PRECISION HEADSHOT! TOO EASY! HAHA!" to "NOKTA ATIŞI KAFADAN! ÇOK KOLAY! HAHA!"),
        listOf("LIGHTS OUT, UGLY! AHAHAHAHA!" to "IŞIKLAR SÖNDÜ ÇİRKİN! AHAHAHAHA!")
    )

    private val cloakLines = listOf(
        listOf("PHANTOM MODE! TRY FINDING ME NOW, IDIOTS! HAHA!" to "HAYALET MODU! ŞİMDİ BULUN BAKALIM APTALLAR! HAHA!"),
        listOf("VANISHING ACT! NOW I'M BEHIND YOU! HEHE!" to "KAYBOLMA NUMARASI! ŞİMDİ ARKANDAYIM! HEHE!"),
        listOf("10 SECONDS INVISIBLE! HUNTING MODE ENGAGED!" to "10 SANİYE GÖRÜNMEZİM! AV MODU AÇILDI!"),
        listOf("BOO! YOU CAN'T SEE ME FOR 10 SECONDS! HAHA!" to "BÖ! 10 SANİYE BENİ GÖREMEZSİNİZ! HAHA!")
    )

    private val scavengeLines = listOf(
        listOf("MINE NOW! HAHA!" to "ARTIK BENİM! HAHA!"),
        listOf("JACKPOT! MORE TOYS!" to "BÜYÜK İKRAMİYE! DAHA ÇOK OYUNCAK!"),
        listOf("SUPPLIES SECURED. MOVING ON!" to "İKMAL ALINDI. DEVAM EDİYORUZ!"),
        listOf("SNATCHED THAT LOOT! YEEHAW!" to "GANİMETİ KAPTIM! HAYDİ!")
    )

    private val buildLines = listOf(
        listOf("WALL UP! BREAK THIS IF YOU CAN!" to "DUVAR HAZIR! KIRABİLİYORSANIZ KIRIN!"),
        listOf("FORTRESS GOING UP! CATCH THIS RAMP!" to "KALE YÜKSELİYOR! ŞU RAMPAYA BAK!"),
        listOf("FORTIFICATION DEPLOYED! HOLD THE LINE!" to "TAHKİMAT KURULDU! HATTI TUTUN!"),
        listOf("RUST STYLE WALL DOWN! TRY JUMPING THAT!" to "RUST USULÜ DUVAR! ATLAYIN BAKALIM!")
    )

    private val hurtLines = listOf(
        listOf("OW—YOU ROTTEN BASTARD! NOW I'M REALLY MAD!" to "AH—SENİ ÇÜRÜK PİSLİK! ŞİMDİ GERÇEKTEN KIZDIM!"),
        listOf("NICE SCRATCH! WATCH ME BLOW YOUR HEAD OFF!" to "GÜZEL ÇİZİK! ŞİMDİ KAFANI UÇURUYORUM!"),
        listOf("YOU'LL REGRET TOUCHING MY JACKET!" to "CEKETİME DOKUNDUĞUNA PİŞMAN OLACAKSIN!"),
        listOf("HA! THAT DIDN'T EVEN HURT! MY TURN!" to "HA! ACIMADI BİLE! SIRA BENDE!")
    )

    private val turretLines = listOf(
        listOf("HAHA! GOOD BOY, TURRET! SHRED 'EM!" to "HAHA! AFERİN TARET! DOĞRA ONLARI!"),
        listOf("AUTO-SENTRY GOING BRRR! AHAHA!" to "OTOMATİK TARET TARAMAYA BAŞLADI! AHAHA!")
    )

    fun pick(kind: CalloutKind, streak: Int, personaIndex: Int = 0): Pair<String, String> {
        val p = ((personaIndex % 4) + 4) % 4
        return when (kind) {
            CalloutKind.RELOAD -> reloadLines[p].random()
            CalloutKind.KILL_LAUGH -> if (streak >= 4) killLaughsHigh[p].random() else killLaughsLow[p].random()
            CalloutKind.HEADSHOT_LAUGH -> headshotLaughs[p].random()
            CalloutKind.CLOAK -> cloakLines[p].random()
            CalloutKind.SCAVENGE -> scavengeLines[p].random()
            CalloutKind.BUILD -> buildLines[p].random()
            CalloutKind.HURT -> hurtLines[p].random()
            CalloutKind.TURRET_KILL -> turretLines[p % turretLines.size].random()
            CalloutKind.QUEST_ZONE -> when (p) {
                1 -> "YO EMRE! PAY UP SO I CAN BUY SHELLS!" to "HEY EMRE! PARAYI VER DE FİŞEK ALAYIM!"
                2 -> "EMRE, SHOW ME THE CONTRACTS AND CASH." to "EMRE, KONTRATLARI VE NAKDİ GÖSTER."
                3 -> "EMRE! GOT BIG JOBS FOR BIG BUCKSHOT?!" to "EMRE! BÜYÜK İŞ VE BÜYÜK PARA VAR MI?!"
                else -> "HEY EMRE! GOT JOBS AND CASH FOR ME?!" to "HEY EMRE! BANA GÖREV VE PARA VAR MI?!"
            }
        }
    }
}
