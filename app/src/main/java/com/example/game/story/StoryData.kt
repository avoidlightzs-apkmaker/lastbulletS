package com.example.game.story

enum class CutsceneCameraPreset {
    MEHMET_CLOSEUP,
    CITY_PAN,
    HORDE_APPROACH,
    SAFEHOUSE_WALL,
    DAWN_SKYLINE
}

enum class MehmetMood {
    FURIOUS,
    MANIC,
    UNHINGED,
    STEALTH
}

data class CutsceneBeat(
    val speaker: String,
    val lineEn: String,
    val lineTr: String,
    val cameraPreset: CutsceneCameraPreset,
    val mood: MehmetMood,
    val showTarikPortrait: Boolean = false,
    val showQuestGiverPortrait: Boolean = false
) {
    fun text(lang: String): String = if (lang == "TR") lineTr else lineEn
}

enum class TarikVariant(
    val displayTitle: String,
    val maxHp: Float,
    val speed: Float,
    val damage: Float,
    val scale: Float,
    val scrapReward: Int,
    val cashReward: Int
) {
    SHAMBLER("Tarık", 90f, 2.3f, 12f, 1.0f, 14, 10),
    RUNNER("Feral Tarık", 70f, 4.4f, 14f, 0.95f, 18, 15),
    ARMORED("Riot Tarık", 185f, 1.9f, 18f, 1.12f, 28, 25),
    BRUTE("Brute Tarık", 340f, 1.65f, 26f, 1.38f, 48, 45)
}

data class StoryChapter(
    val number: Int,
    val title: String,
    val subtitle: String,
    val objectiveTextEn: String,
    val objectiveTextTr: String,
    val isNightFog: Boolean,
    val dawnGlow: Float,
    val shamblerCount: Int,
    val runnerCount: Int,
    val armoredCount: Int,
    val bruteCount: Int,
    val rewardScrap: Int,
    val rewardTech: Int,
    val rewardCash: Int,
    val introBeats: List<CutsceneBeat>,
    val outroBeats: List<CutsceneBeat>
) {
    fun objective(lang: String): String = if (lang == "TR") objectiveTextTr else objectiveTextEn
}

object StoryCatalog {
    val chapters: List<StoryChapter> = listOf(
        StoryChapter(
            number = 1,
            title = "RAGE & BUCKSHOT",
            subtitle = "SECTOR 01 — KARAKOY OVERPASS",
            objectiveTextEn = "Blast the Tarık horde, build cover & visit Emre in the Safe Zone",
            objectiveTextTr = "Tarık sürüsünü dağıt, siper kur ve Güvenli Bölgedeki Emre'ye uğra",
            isNightFog = true,
            dawnGlow = 0.05f,
            shamblerCount = 8,
            runnerCount = 3,
            armoredCount = 0,
            bruteCount = 0,
            rewardScrap = 80,
            rewardTech = 12,
            rewardCash = 100,
            introBeats = listOf(
                CutsceneBeat(
                    speaker = "MEHMET",
                    lineEn = "Tattered clothes, ugly groans, and EVERY single zombie in this dead city is named Tarık?! Haha! Oh, I am going to enjoy turning them into confetti!",
                    lineTr = "Yırtık kıyafetler, iğrenç hırıltılar ve bu ölü şehirdeki HER zombinin adı Tarık mı?! Haha! Onları konfetiye çevirmekten zevk alacağım!",
                    cameraPreset = CutsceneCameraPreset.MEHMET_CLOSEUP,
                    mood = MehmetMood.FURIOUS
                ),
                CutsceneBeat(
                    speaker = "MEHMET",
                    lineEn = "Look at those ragged fools stumbling out of the fog! My glasses are crooked, my trigger finger is twitching, and the MAG-7 is hungry. HAHAHA!",
                    lineTr = "Sisten çıkan şu paçavralara bak! Gözlüğüm yamulmuş, tetik parmağım kaşınıyor ve MAG-7 aç! HAHAHA!",
                    cameraPreset = CutsceneCameraPreset.HORDE_APPROACH,
                    mood = MehmetMood.MANIC,
                    showTarikPortrait = true
                ),
                CutsceneBeat(
                    speaker = "EMRE (SAFE ZONE)",
                    lineEn = "Mehmet! You lunatic—I'm stationed in both Safe Zones across the map. Drop those Tarık clones, bring me proof, and I'll pay you cold cash!",
                    lineTr = "Mehmet! Deli herif—haritanın iki ucundaki Güvenli Bölgelerdeyim. Şu Tarık klonlarını indir, bana kanıt getir, sana nakit para ödeyeyim!",
                    cameraPreset = CutsceneCameraPreset.SAFEHOUSE_WALL,
                    mood = MehmetMood.UNHINGED,
                    showQuestGiverPortrait = true
                )
            ),
            outroBeats = listOf(
                CutsceneBeat(
                    speaker = "MEHMET",
                    lineEn = "AHAHAHA! Ten down and I didn't even break a sweat! Infinite stamina, baby! Who's next?!",
                    lineTr = "AHAHAHA! On tanesi gitti ve terlemedim bile! Sınırsız enerji, bebeğim! Sırada kim var?!",
                    cameraPreset = CutsceneCameraPreset.MEHMET_CLOSEUP,
                    mood = MehmetMood.MANIC
                )
            )
        ),
        StoryChapter(
            number = 2,
            title = "CONCRETE & CHAOS",
            subtitle = "SECTOR 02 — ASHEN BOULEVARD",
            objectiveTextEn = "Build Fortnite-style ramps, crush the blockade & collect Safe Zone cash",
            objectiveTextTr = "Rampa ve duvar inşa et, barikatı kır ve Güvenli Bölgeden ödülünü al",
            isNightFog = true,
            dawnGlow = 0.12f,
            shamblerCount = 9,
            runnerCount = 5,
            armoredCount = 2,
            bruteCount = 0,
            rewardScrap = 110,
            rewardTech = 18,
            rewardCash = 140,
            introBeats = listOf(
                CutsceneBeat(
                    speaker = "MEHMET",
                    lineEn = "They built a blockade on the boulevard? Cute! Wait until I slap down a steel ramp right in front of their faces and rain buckshot from above! HAHA!",
                    lineTr = "Bulvara barikat mı kurmuşlar? Şirin! Yüzlerinin önünde rampa kurup yukarıdan saçma yağdırdığımda görecekler! HAHA!",
                    cameraPreset = CutsceneCameraPreset.CITY_PAN,
                    mood = MehmetMood.UNHINGED
                ),
                CutsceneBeat(
                    speaker = "MEHMET",
                    lineEn = "Riot Tarık in torn armor! Hey Tarık—your outfit looks garbage! Let me blast a few extra holes in it!",
                    lineTr = "Yırtık zırhlı Tarık! Hey Tarık—kıyafetin berbat görünüyor! Birkaç delik de ben açayım!",
                    cameraPreset = CutsceneCameraPreset.HORDE_APPROACH,
                    mood = MehmetMood.FURIOUS,
                    showTarikPortrait = true
                )
            ),
            outroBeats = listOf(
                CutsceneBeat(
                    speaker = "MEHMET",
                    lineEn = "Haha! Scrap piled high and cash jingling in my pocket! Time to visit Emre and buy more shells!",
                    lineTr = "Haha! Hurdalar yığıldı, cepler nakit doldu! Emre'ye uğrayıp daha fazla fişek alma zamanı!",
                    cameraPreset = CutsceneCameraPreset.SAFEHOUSE_WALL,
                    mood = MehmetMood.MANIC
                )
            )
        ),
        StoryChapter(
            number = 3,
            title = "GHOST WITH A SHOTGUN",
            subtitle = "SECTOR 03 — BLACKOUT DISTRICT",
            objectiveTextEn = "Pop 10s Phantom Cloak & ambush Feral Tarık from behind",
            objectiveTextTr = "10s Görünmezlik Pelerinini aç ve Vahşi Tarık'ı arkadan avla",
            isNightFog = true,
            dawnGlow = 0.18f,
            shamblerCount = 8,
            runnerCount = 9,
            armoredCount = 3,
            bruteCount = 0,
            rewardScrap = 140,
            rewardTech = 25,
            rewardCash = 180,
            introBeats = listOf(
                CutsceneBeat(
                    speaker = "MEHMET",
                    lineEn = "Ten seconds of total invisibility! You know what's funnier than shooting Tarık? Walking right past his stupid nose while he sniffs the air like a lost dog! HAHAHA!",
                    lineTr = "On saniye tam görünmezlik! Tarık'ı vurmaktan daha komik ne var biliyor musun? Aptal burnunun dibinden geçerken onun kaybolmuş köpek gibi havayı koklaması! HAHAHA!",
                    cameraPreset = CutsceneCameraPreset.MEHMET_CLOSEUP,
                    mood = MehmetMood.STEALTH
                ),
                CutsceneBeat(
                    speaker = "MEHMET",
                    lineEn = "BOO! Wait till the cloak drops and they hear the MAG-7 rack right behind their ears!",
                    lineTr = "BÖ! Pelerin kapanıp kulaklarının dibinde MAG-7 kurma sesini duyduklarında görecekler!",
                    cameraPreset = CutsceneCameraPreset.HORDE_APPROACH,
                    mood = MehmetMood.MANIC,
                    showTarikPortrait = true
                )
            ),
            outroBeats = listOf(
                CutsceneBeat(
                    speaker = "MEHMET",
                    lineEn = "They never even saw me coming! AHAHAHA! I'm a ghost with a 12-gauge!",
                    lineTr = "Geldiğimi bile görmediler! AHAHAHA! 12 kalibreli bir hayaletim ben!",
                    cameraPreset = CutsceneCameraPreset.MEHMET_CLOSEUP,
                    mood = MehmetMood.MANIC
                )
            )
        ),
        StoryChapter(
            number = 4,
            title = "FORTRESS OF MADNESS",
            subtitle = "SECTOR 04 — SAFEHOUSE PERIMETER",
            objectiveTextEn = "Fortify with walls & turrets against Brute Tarık",
            objectiveTextTr = "Duvar ve taretlerle savunmayı kur, Vahşi Dev Tarık'ı yok et",
            isNightFog = false,
            dawnGlow = 0.35f,
            shamblerCount = 10,
            runnerCount = 8,
            armoredCount = 5,
            bruteCount = 2,
            rewardScrap = 180,
            rewardTech = 32,
            rewardCash = 240,
            introBeats = listOf(
                CutsceneBeat(
                    speaker = "MEHMET",
                    lineEn = "You want to raid MY base?! I've got sentry turrets humming, spike walls welded, and zero chill left in my veins!",
                    lineTr = "BENİM üssümü mü basacaksınız?! Taretlerim hazır, dikenli duvarlarım kaynaklı ve damarlarımda zerre merhamet kalmadı!",
                    cameraPreset = CutsceneCameraPreset.SAFEHOUSE_WALL,
                    mood = MehmetMood.FURIOUS
                ),
                CutsceneBeat(
                    speaker = "MEHMET",
                    lineEn = "Bring out your Brute Tarık giants! Bigger target just means more pellets land at once! HAHAHAHA!",
                    lineTr = "Dev Tarık'larınızı getirin! Daha büyük hedef, daha çok saçma isabeti demek! HAHAHAHA!",
                    cameraPreset = CutsceneCameraPreset.HORDE_APPROACH,
                    mood = MehmetMood.MANIC,
                    showTarikPortrait = true
                )
            ),
            outroBeats = listOf(
                CutsceneBeat(
                    speaker = "MEHMET",
                    lineEn = "Look at that pile of Tarık! My shoulder hurts from recoil and I'm grinning ear to ear! One last wave!",
                    lineTr = "Şu Tarık yığınına bak! Tepmeden omzum ağrıyor ama kulaklarım ağzımda sırıtıyorum! Son bir dalga kaldı!",
                    cameraPreset = CutsceneCameraPreset.DAWN_SKYLINE,
                    mood = MehmetMood.UNHINGED
                )
            )
        ),
        StoryChapter(
            number = 5,
            title = "THE LAST SHELL",
            subtitle = "SECTOR 05 — DAWN OVER ASHES",
            objectiveTextEn = "Laugh through the final Tarık mega-horde & rule the city",
            objectiveTextTr = "Son Tarık mega sürüsünü gülerek dağıt ve şehre hükmet",
            isNightFog = false,
            dawnGlow = 0.72f,
            shamblerCount = 12,
            runnerCount = 10,
            armoredCount = 6,
            bruteCount = 4,
            rewardScrap = 260,
            rewardTech = 50,
            rewardCash = 400,
            introBeats = listOf(
                CutsceneBeat(
                    speaker = "MEHMET",
                    lineEn = "Sunrise! Perfect lighting to watch four Brute Tarık explode into scrap! Let's turn the volume to maximum!",
                    lineTr = "Gün doğumu! Dört Dev Tarık'ın parçalanışını izlemek için mükemmel ışık! Sesi sonuna kadar açalım!",
                    cameraPreset = CutsceneCameraPreset.DAWN_SKYLINE,
                    mood = MehmetMood.MANIC
                ),
                CutsceneBeat(
                    speaker = "MEHMET",
                    lineEn = "No mercy, no tears, infinite sprint, and a fully upgraded MAG-7! COME GET ME, TARIK! AHAHAHAHA!",
                    lineTr = "Merhamet yok, gözyaşı yok, sınırsız koşu ve tam yüklü MAG-7! GELİN BAKALIM TARIK! AHAHAHAHA!",
                    cameraPreset = CutsceneCameraPreset.MEHMET_CLOSEUP,
                    mood = MehmetMood.UNHINGED
                )
            ),
            outroBeats = listOf(
                CutsceneBeat(
                    speaker = "MEHMET",
                    lineEn = "City cleared! Every Tarık wiped off the pavement! Hey Emre—count my cash, I'm going into Endless Siege for fun! HAHAHA!",
                    lineTr = "Şehir temizlendi! Her Tarık asfalta gömüldü! Hey Emre—paramı say, eğlencesine Sonsuz Kuşatma'ya giriyorum! HAHAHA!",
                    cameraPreset = CutsceneCameraPreset.DAWN_SKYLINE,
                    mood = MehmetMood.MANIC
                )
            )
        )
    )

    fun chapter(number: Int): StoryChapter {
        return chapters.firstOrNull { it.number == number } ?: chapters.first()
    }

    fun scaleFactorForPlayers(playerCount: Int): Float = when (playerCount.coerceIn(1, 4)) {
        1 -> 1.0f
        2 -> 1.45f
        3 -> 1.95f
        else -> 2.50f
    }

    fun beatsForPlayerCount(chapterNumber: Int, isOutro: Boolean, playerCount: Int): List<CutsceneBeat> {
        val ch = chapter(chapterNumber)
        val base = if (isOutro) ch.outroBeats else ch.introBeats
        val count = playerCount.coerceIn(1, 4)
        if (count == 1) return base

        val coopBeat = if (!isOutro) {
            when (count) {
                2 -> CutsceneBeat(
                    speaker = "BERK (2P CO-OP)",
                    lineEn = "Two of us against a 1.45x Tarık horde?! Save some headshots for me, Mehmet! AHAHA!",
                    lineTr = "İkimiz 1.45x Tarık sürüsüne karşı ha?! Bana da kafadan vuruş bırak Mehmet! AHAHA!",
                    cameraPreset = CutsceneCameraPreset.CITY_PAN,
                    mood = MehmetMood.MANIC
                )
                3 -> CutsceneBeat(
                    speaker = "ARDA (3P CO-OP)",
                    lineEn = "Three-man squad synced on IP! Nearly double Tarık waves inbound—watch those angles and keep laughing!",
                    lineTr = "Üç kişilik takım IP ile bağlandı! Neredeyse iki kat Tarık dalgası geliyor—açıları tutun ve gülmeye devam!",
                    cameraPreset = CutsceneCameraPreset.HORDE_APPROACH,
                    mood = MehmetMood.FURIOUS
                )
                else -> CutsceneBeat(
                    speaker = "DENIZ (4P FULL SQUAD)",
                    lineEn = "ALL FOUR OF US ARE HERE?! 2.5x MEGA-HORDE ACTIVATED! BUILD FORTS, TURN ON CLOAKS, AND PAINT THE STREETS! HAHAHAHA!",
                    lineTr = "DÖRDÜMÜZ DE BURADAYIZ! 2.5x MEGA SÜRÜ AÇILDI! KALE KURUN, GÖRÜNMEZLİĞİ BASIN VE SOKAKLARI BOYAYIN! HAHAHAHA!",
                    cameraPreset = CutsceneCameraPreset.DAWN_SKYLINE,
                    mood = MehmetMood.UNHINGED
                )
            }
        } else {
            CutsceneBeat(
                speaker = "SQUAD (${count}P ONLINE)",
                lineEn = "${count}-player online campaign sector crushed! Bonus squad cash & scrap deposited—ready for the next wave!",
                lineTr = "${count} oyunculu online hikaye bölümü ezildi! Ekstra takım parası ve hurda eklendi—sonraki dalgaya hazır!",
                cameraPreset = CutsceneCameraPreset.SAFEHOUSE_WALL,
                mood = MehmetMood.MANIC
            )
        }
        return base + coopBeat
    }
}
