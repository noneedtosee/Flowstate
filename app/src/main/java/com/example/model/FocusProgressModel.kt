package com.example.model

enum class FocusIntensity(
    val code: String,
    val displayName: String,
    val subtitle: String,
    val focusMultiplier: Float
) {
    LIGHT("1.0x", "Calm", "Gentle block", 1.0f),
    STANDARD("1.25x", "Focused", "Balanced depth", 1.25f),
    DEEP("1.5x", "Deep", "Full immersion", 1.5f)
}

enum class CrystalCutShape {
    OCTAHEDRAL_SOLITAIRE,
    MARQUISE_TEARDROP,
    EMERALD_BAGUETTE,
    HEXAGONAL_OBELISK,
    RADIANT_STAR,
    SUNBURST_CUSHION,
    LOTUS_SHIELD,
    ASSCHER_OCTAGON,
    TWIN_SPEAR,
    IMPERIAL_TRILLIANT,
    CRESCENT_HALO,
    KITE_DIAMOND,
    CROWNED_PEAR,
    TWIN_CLUSTER,
    COMPASS_STAR,
    DOUBLE_PYRAMID,
    MONOLITH_BLADE,
    ASTRAL_LOTUS_CROWN
}

enum class FocusTier(
    val tierName: String,
    val thresholdPoints: Int,
    val gemName: String,
    val gemSubtitle: String,
    val cutShape: CrystalCutShape
) {
    INITIATE("Mindful Starter", 0, "Quartz Pearl", "Starter Mineral", CrystalCutShape.OCTAHEDRAL_SOLITAIRE),
    PRACTITIONER("Steady Focus", 150, "Aqua Chalcedony", "Tide Crystal", CrystalCutShape.MARQUISE_TEARDROP),
    ARCHITECT("Deep Worker", 350, "Deep Sapphire", "Celestial Prism", CrystalCutShape.EMERALD_BAGUETTE),
    MASTER("Monochrome Master", 750, "Amethyst Prism", "Obsidian Aura", CrystalCutShape.HEXAGONAL_OBELISK),
    APEX("Apex Clarity", 1500, "Iridescent Opal", "Crown Spectrum", CrystalCutShape.RADIANT_STAR),
    SOLAR_CITRINE("Solar Vanguard", 1900, "Solar Citrine", "Helios Shard", CrystalCutShape.SUNBURST_CUSHION),
    ROSE_MORGANITE("Dawn Keeper", 2350, "Rose Morganite", "Dawn Quartz", CrystalCutShape.LOTUS_SHIELD),
    EMERALD_VERIDIAN("Verdant Warden", 2850, "Emerald Veridian", "Verdant Core", CrystalCutShape.ASSCHER_OCTAGON),
    OBSIDIAN_ONYX("Void Walker", 3400, "Obsidian Onyx", "Void Basalt", CrystalCutShape.TWIN_SPEAR),
    CRIMSON_GARNET("Ember Sentinel", 4000, "Crimson Garnet", "Ember Relic", CrystalCutShape.IMPERIAL_TRILLIANT),
    CELESTIAL_MOONSTONE("Lunar Sage", 4650, "Moonstone Halo", "Lunar Pearl", CrystalCutShape.CRESCENT_HALO),
    COBALT_TANZANITE("Nebula Weaver", 5350, "Cobalt Tanzanite", "Nebula Prism", CrystalCutShape.KITE_DIAMOND),
    AMBER_TOPAZ("Solar Alchemist", 6100, "Amber Topaz", "Solar Resin", CrystalCutShape.CROWNED_PEAR),
    JADE_NEBULA("Zenith Mystic", 6900, "Jade Nebula", "Zenith Mineral", CrystalCutShape.TWIN_CLUSTER),
    RUBY_STARLIGHT("Nova Sovereign", 7750, "Ruby Starlight", "Nova Heart", CrystalCutShape.COMPASS_STAR),
    PRISMATIC_ALEXANDRITE("Prism Adept", 8650, "Alexandrite", "Twin Spectrum", CrystalCutShape.DOUBLE_PYRAMID),
    VOID_TOURMALINE("Event Horizon", 9600, "Void Tourmaline", "Singularity Core", CrystalCutShape.MONOLITH_BLADE),
    ASTRAL_DIAMOND("Astral Sovereign", 10600, "Astral Diamond", "Final Crown", CrystalCutShape.ASTRAL_LOTUS_CROWN);

    fun nextTierOrNull(): FocusTier? = values().getOrNull(ordinal + 1)

    fun tierSpanEndPoints(): Int = nextTierOrNull()?.thresholdPoints ?: (thresholdPoints + 1000)
}

const val GEM_GROWTH_LEVELS_PER_TIER = 5
const val ASTEROID_CAPTURE_MIN_SCORE = 97
const val ASTEROID_OVERDRIVE_MIN_SCORE = 99
const val ASTEROID_CAPTURE_BASE_POINTS = 35
const val ASTEROID_CAPTURE_OVERDRIVE_BONUS_POINTS = 25
const val SPECIMEN_POINTS_PER_LEVEL = 30
const val SPECIMEN_MAX_POINTS = SPECIMEN_POINTS_PER_LEVEL * (GEM_GROWTH_LEVELS_PER_TIER - 1)

data class GemEvolutionState(
    val tier: FocusTier,
    val growthLevel: Int,
    val maxGrowthLevel: Int = GEM_GROWTH_LEVELS_PER_TIER,
    val levelProgress: Float,
    val tierProgress: Float,
    val pointsInLevel: Int,
    val levelSpanPoints: Int,
    val pointsToNextLevel: Int,
    val pointsToNextGem: Int,
    val nextGemTier: FocusTier?,
    val isAllUnlocked: Boolean,
    val isMaxedOut: Boolean
)

data class CapturedAsteroidGem(
    val id: String,
    val tier: FocusTier,
    val capturedDateKey: String,
    val capturedAtMillis: Long,
    val capturedFocusScore: Int,
    val specimenPoints: Int = 0
) {
    val isOverdriveCapture: Boolean
        get() = capturedFocusScore >= ASTEROID_OVERDRIVE_MIN_SCORE

    val growthLevel: Int
        get() {
            val safe = specimenPoints.coerceIn(0, SPECIMEN_MAX_POINTS)
            return ((safe / SPECIMEN_POINTS_PER_LEVEL) + 1).coerceIn(1, GEM_GROWTH_LEVELS_PER_TIER)
        }

    val isMaxLevel: Boolean
        get() = specimenPoints >= SPECIMEN_MAX_POINTS

    val levelProgress: Float
        get() {
            if (isMaxLevel) return 1f
            val intoLevel = specimenPoints.coerceAtLeast(0) % SPECIMEN_POINTS_PER_LEVEL
            return (intoLevel.toFloat() / SPECIMEN_POINTS_PER_LEVEL.toFloat()).coerceIn(0f, 1f)
        }

    val overallProgress: Float
        get() = (specimenPoints.coerceIn(0, SPECIMEN_MAX_POINTS).toFloat() / SPECIMEN_MAX_POINTS.toFloat()).coerceIn(0f, 1f)

    val pointsToNextLevel: Int
        get() {
            if (isMaxLevel) return 0
            val intoLevel = specimenPoints.coerceAtLeast(0) % SPECIMEN_POINTS_PER_LEVEL
            return (SPECIMEN_POINTS_PER_LEVEL - intoLevel).coerceAtLeast(1)
        }

    val pointsToMaxLevel: Int
        get() = (SPECIMEN_MAX_POINTS - specimenPoints.coerceAtLeast(0)).coerceAtLeast(0)

    fun formattedCaptureDate(): String {
        return try {
            val date = java.time.LocalDate.parse(capturedDateKey)
            date.format(
                java.time.format.DateTimeFormatter.ofPattern("MMM d, yyyy", java.util.Locale.getDefault())
            )
        } catch (_: Exception) {
            capturedDateKey
        }
    }
}

data class ActiveFocusGemState(
    val tier: FocusTier,
    val growthLevel: Int,
    val maxGrowthLevel: Int = GEM_GROWTH_LEVELS_PER_TIER,
    val levelProgress: Float,
    val overallProgress: Float,
    val pointsToNextLevel: Int,
    val pointsToMaxOrNextTier: Int,
    val nextGemTier: FocusTier?,
    val isMaxedOut: Boolean,
    val equippedAsteroid: CapturedAsteroidGem?
) {
    val isUsingVaultSpecimen: Boolean
        get() = equippedAsteroid != null

    val displayName: String
        get() = tier.gemName
}

data class AsteroidProximityState(
    val focusScore: Int,
    val proximityFraction: Float,
    val asteroidScale: Float,
    val distanceKm: Int,
    val zoneLabel: String,
    val isInCaptureRange: Boolean,
    val isOverdriveBonus: Boolean,
    val capturedToday: Boolean,
    val canCapture: Boolean,
    val rewardPoints: Int,
    val bonusPoints: Int,
    val targetTier: FocusTier
)

fun computeAsteroidProximity(
    focusScore: Int,
    focusProgress: FocusProgressState,
    nowMillis: Long = System.currentTimeMillis()
): AsteroidProximityState {
    val clampedScore = focusScore.coerceIn(20, 99)
    val linearNorm = ((clampedScore - 20f) / 79f).coerceIn(0f, 1f)
    // Gentle non-linear ease-in curve so climbing from 80 -> 97 -> 99 feels dramatic
    val proximity = (linearNorm * 0.62f + (linearNorm * linearNorm) * 0.38f).coerceIn(0f, 1f)
    val asteroidScale = (0.44f + proximity * 0.58f).coerceIn(0.44f, 1.02f)

    val isInRange = clampedScore >= ASTEROID_CAPTURE_MIN_SCORE
    val isOverdrive = clampedScore >= ASTEROID_OVERDRIVE_MIN_SCORE
    val capturedToday = focusProgress.hasCapturedAsteroidToday(nowMillis)
    val distanceKm = if (isInRange) {
        0
    } else {
        (((ASTEROID_CAPTURE_MIN_SCORE - clampedScore).toFloat() / (ASTEROID_CAPTURE_MIN_SCORE - 20f)) * 54_000f)
            .toInt()
            .coerceAtLeast(320)
    }

    val zoneLabel = when {
        capturedToday -> "VAULTED TODAY"
        isOverdrive -> "OVERDRIVE • 99+"
        isInRange -> "CAPTURE RANGE"
        clampedScore >= 82 -> "APPROACHING"
        else -> "DEEP ORBIT"
    }

    val bonusPoints = if (isOverdrive) ASTEROID_CAPTURE_OVERDRIVE_BONUS_POINTS else 0
    val rewardPoints = if (isInRange) ASTEROID_CAPTURE_BASE_POINTS + bonusPoints else 0

    return AsteroidProximityState(
        focusScore = clampedScore,
        proximityFraction = proximity,
        asteroidScale = asteroidScale,
        distanceKm = distanceKm,
        zoneLabel = zoneLabel,
        isInCaptureRange = isInRange,
        isOverdriveBonus = isOverdrive,
        capturedToday = capturedToday,
        canCapture = isInRange && !capturedToday,
        rewardPoints = rewardPoints,
        bonusPoints = bonusPoints,
        targetTier = focusProgress.currentTier
    )
}

data class FocusPointEvent(
    val id: String,
    val timestamp: Long,
    val pointsDelta: Int,
    val reason: String,
    val category: String // "SESSION", "STREAK", "GOAL", "ASTEROID"
)

data class FocusMilestone(
    val id: String,
    val title: String,
    val description: String,
    val isUnlocked: Boolean = false
)

val defaultMilestones = listOf(
    FocusMilestone("M1", "First Deep Block", "Completed an uninterrupted 25-minute focus session.", false),
    FocusMilestone("M2", "Digital Minimalist", "Kept daily distracting time under budget.", false),
    FocusMilestone("M3", "Streak Architect", "Earned 250 focus points in daily clarity goals.", false),
    FocusMilestone("M4", "Apex Clarity", "Reached 1,500 lifetime focus points.", false)
)

val defaultFocusEvents: List<FocusPointEvent> = emptyList()

const val DEFAULT_DAILY_BREAK_PASSES = 6

fun currentLocalDateKey(nowMillis: Long = System.currentTimeMillis()): String {
    val zone = java.time.ZoneId.systemDefault()
    return java.time.Instant.ofEpochMilli(nowMillis).atZone(zone).toLocalDate().toString()
}

data class FocusProgressState(
    val careerPoints: Int = 0,
    val pointsEarnedToday: Int = 0,
    val dailyGoalPoints: Int = 100,
    val dailyFocusGoalMinutes: Int = 30,
    val consecutiveDayStreak: Int = 0,
    val currentIntensity: FocusIntensity = FocusIntensity.STANDARD,
    val milestones: List<FocusMilestone> = defaultMilestones,
    val recentPointEvents: List<FocusPointEvent> = defaultFocusEvents,
    val lastCheckInTimestamp: Long = 0L,
    val emergencySnoozePasses: Int = DEFAULT_DAILY_BREAK_PASSES,
    val dailyResetDateKey: String = currentLocalDateKey(),
    val temptationsResistedToday: Int = 0,
    val lifetimeTemptationsResisted: Int = 0,
    val shieldsTriggeredToday: Int = 0,
    val activeShieldPresetId: String = ShieldPreset.CUSTOM.id,
    val lastAsteroidCaptureDateKey: String = "",
    val capturedAsteroids: List<CapturedAsteroidGem> = emptyList(),
    val equippedAsteroidId: String? = null,
    val emergencyOverridesUsedToday: Int = 0,
    val mathChallengesSolvedTotal: Int = 0,
    /**
     * Separate bonus pool for the annual birthday gift (+1,000 pts).
     * Intentionally excluded from careerPoints so birthday points NEVER unlock gems
     * or advance gem growth levels. Every other earned point goes to careerPoints.
     */
    val birthdayBonusPoints: Int = 0,
    val lastBirthdayRewardYear: Int = 0
) {
    /** Combined total shown to users; gem unlocks/tiers strictly read [careerPoints]. */
    val displayTotalPoints: Int
        get() = (careerPoints + birthdayBonusPoints).coerceAtLeast(0)

    val currentTier: FocusTier
        get() = FocusTier.values().lastOrNull { careerPoints >= it.thresholdPoints } ?: FocusTier.INITIATE

    val remainingEmergencyOverridesToday: Int
        get() = (DEFAULT_DAILY_EMERGENCY_OVERRIDES - emergencyOverridesUsedToday)
            .coerceIn(0, DEFAULT_DAILY_EMERGENCY_OVERRIDES)

    fun hasCapturedAsteroidToday(nowMillis: Long = System.currentTimeMillis()): Boolean {
        return lastAsteroidCaptureDateKey.isNotEmpty() &&
            lastAsteroidCaptureDateKey == currentLocalDateKey(nowMillis)
    }

    fun equippedAsteroidOrNull(): CapturedAsteroidGem? {
        val equippedId = equippedAsteroidId ?: return null
        return capturedAsteroids.firstOrNull { it.id == equippedId }
    }

    fun activeFocusGem(): ActiveFocusGemState {
        val equipped = equippedAsteroidOrNull()
        if (equipped != null) {
            return ActiveFocusGemState(
                tier = equipped.tier,
                growthLevel = equipped.growthLevel,
                maxGrowthLevel = GEM_GROWTH_LEVELS_PER_TIER,
                levelProgress = equipped.levelProgress,
                overallProgress = equipped.overallProgress,
                pointsToNextLevel = equipped.pointsToNextLevel,
                pointsToMaxOrNextTier = equipped.pointsToMaxLevel,
                nextGemTier = null,
                isMaxedOut = equipped.isMaxLevel,
                equippedAsteroid = equipped
            )
        }
        val evolution = gemEvolution()
        return ActiveFocusGemState(
            tier = evolution.tier,
            growthLevel = evolution.growthLevel,
            maxGrowthLevel = evolution.maxGrowthLevel,
            levelProgress = evolution.levelProgress,
            overallProgress = evolution.tierProgress,
            pointsToNextLevel = evolution.pointsToNextLevel,
            pointsToMaxOrNextTier = evolution.pointsToNextGem,
            nextGemTier = evolution.nextGemTier,
            isMaxedOut = evolution.isMaxedOut,
            equippedAsteroid = null
        )
    }

    fun gemEvolution(): GemEvolutionState {
        val safePoints = careerPoints.coerceAtLeast(0)
        val tier = currentTier
        val nextTier = tier.nextTierOrNull()
        val spanStart = tier.thresholdPoints
        val spanEnd = tier.tierSpanEndPoints()
        val totalSpan = (spanEnd - spanStart).coerceAtLeast(GEM_GROWTH_LEVELS_PER_TIER)
        val levelSpan = (totalSpan / GEM_GROWTH_LEVELS_PER_TIER).coerceAtLeast(1)
        val rawIntoTier = (safePoints - spanStart).coerceAtLeast(0)
        val cappedIntoTier = rawIntoTier.coerceAtMost(totalSpan)
        val rawLevel = (cappedIntoTier / levelSpan) + 1
        val growthLevel = rawLevel.coerceIn(1, GEM_GROWTH_LEVELS_PER_TIER)
        val isMaxedOut = nextTier == null && rawIntoTier >= totalSpan
        val pointsIntoLevel = if (isMaxedOut) {
            levelSpan
        } else {
            cappedIntoTier - ((growthLevel - 1) * levelSpan)
        }
        val levelProgress = if (isMaxedOut) {
            1f
        } else {
            (pointsIntoLevel.toFloat() / levelSpan.toFloat()).coerceIn(0f, 1f)
        }
        val tierProgress = (cappedIntoTier.toFloat() / totalSpan.toFloat()).coerceIn(0f, 1f)
        val pointsToNextLevel = if (isMaxedOut) 0 else (levelSpan - pointsIntoLevel).coerceAtLeast(1)
        val pointsToNextGem = if (nextTier != null) {
            (nextTier.thresholdPoints - safePoints).coerceAtLeast(1)
        } else {
            0
        }

        return GemEvolutionState(
            tier = tier,
            growthLevel = growthLevel,
            maxGrowthLevel = GEM_GROWTH_LEVELS_PER_TIER,
            levelProgress = levelProgress,
            tierProgress = tierProgress,
            pointsInLevel = pointsIntoLevel,
            levelSpanPoints = levelSpan,
            pointsToNextLevel = pointsToNextLevel,
            pointsToNextGem = pointsToNextGem,
            nextGemTier = nextTier,
            isAllUnlocked = tier == FocusTier.values().last(),
            isMaxedOut = isMaxedOut
        )
    }

    val dailyGoalProgress: Float
        get() = if (dailyGoalPoints <= 0) 1f
        else (pointsEarnedToday.toFloat() / dailyGoalPoints.toFloat()).coerceIn(0f, 1f)

    val isDailyGoalReached: Boolean
        get() = pointsEarnedToday >= dailyGoalPoints

    val baselineAveragePoints: Int = 0

    val deltaFromBaseline: Int
        get() = careerPoints - baselineAveragePoints

    val focusPercentileLabel: String
        get() = when {
            careerPoints >= 350 -> "TOP 1% CLARITY"
            careerPoints >= 240 -> "TOP 5% FOCUS"
            careerPoints >= 140 -> "TOP 15% STEADY"
            careerPoints >= 75 -> "TOP 35% ACTIVE"
            else -> "RISING FOCUS"
        }

    fun hasClaimedDailyCheckInToday(nowMillis: Long = System.currentTimeMillis()): Boolean {
        if (lastCheckInTimestamp <= 0L) return false
        val zone = java.time.ZoneId.systemDefault()
        val lastDate = java.time.Instant.ofEpochMilli(lastCheckInTimestamp).atZone(zone).toLocalDate()
        val currentDate = java.time.Instant.ofEpochMilli(nowMillis).atZone(zone).toLocalDate()
        return lastDate == currentDate
    }
}

data class FocusStreakDayStatus(
    val dateKey: String,
    val dayInitial: String,
    val focusedSeconds: Int,
    val goalSeconds: Int,
    val isGoalMet: Boolean,
    val isToday: Boolean
)

data class FocusStreakSummary(
    val currentStreakDays: Int = 0,
    val bestStreakDays: Int = 0,
    val todayFocusedSeconds: Int = 0,
    val dailyGoalMinutes: Int = 30,
    val isGoalMetToday: Boolean = false,
    val isStreakAtRiskToday: Boolean = false,
    val last7Days: List<FocusStreakDayStatus> = emptyList()
) {
    val goalSeconds: Int
        get() = dailyGoalMinutes.coerceAtLeast(1) * 60

    val todayProgress: Float
        get() = if (goalSeconds <= 0) 1f
        else (todayFocusedSeconds.toFloat() / goalSeconds.toFloat()).coerceIn(0f, 1f)

    val remainingSecondsToday: Int
        get() = (goalSeconds - todayFocusedSeconds).coerceAtLeast(0)
}

fun computeFocusDurationStreak(
    focusEntries: List<FocusTimerHistoryEntry>,
    dailyGoalMinutes: Int,
    liveElapsedTodaySeconds: Int = 0,
    nowMillis: Long = System.currentTimeMillis()
): FocusStreakSummary {
    val safeGoalMinutes = dailyGoalMinutes.coerceIn(5, 360)
    val goalSeconds = safeGoalMinutes * 60
    val zone = java.time.ZoneId.systemDefault()
    val today = java.time.Instant.ofEpochMilli(nowMillis).atZone(zone).toLocalDate()
    val yesterday = today.minusDays(1)

    val secondsByDate = mutableMapOf<java.time.LocalDate, Int>()
    for (entry in focusEntries) {
        val actualSecs = entry.actualDurationSeconds.coerceAtLeast(0)
        if (actualSecs <= 0) continue
        val refMillis = if (entry.startedAtMillis > 0L) entry.startedAtMillis else entry.endedAtMillis
        if (refMillis <= 0L) continue
        val date = java.time.Instant.ofEpochMilli(refMillis).atZone(zone).toLocalDate()
        secondsByDate[date] = (secondsByDate[date] ?: 0) + actualSecs
    }

    if (liveElapsedTodaySeconds > 0) {
        secondsByDate[today] = (secondsByDate[today] ?: 0) + liveElapsedTodaySeconds
    }

    val todayFocusedSeconds = secondsByDate[today] ?: 0
    val isGoalMetToday = todayFocusedSeconds >= goalSeconds
    val isGoalMetYesterday = (secondsByDate[yesterday] ?: 0) >= goalSeconds

    // Current consecutive streak: includes today if met, otherwise preserves run through yesterday
    var currentStreak = 0
    var cursor: java.time.LocalDate? = when {
        isGoalMetToday -> today
        isGoalMetYesterday -> yesterday
        else -> null
    }
    while (cursor != null && (secondsByDate[cursor] ?: 0) >= goalSeconds) {
        currentStreak++
        cursor = cursor.minusDays(1)
    }

    // Best historical streak across all qualifying dates
    val qualifyingDates = secondsByDate.entries
        .filter { it.value >= goalSeconds }
        .map { it.key }
        .sorted()
    var bestStreak = currentStreak
    var run = 0
    var prevDate: java.time.LocalDate? = null
    for (date in qualifyingDates) {
        run = if (prevDate != null && prevDate.plusDays(1) == date) {
            run + 1
        } else {
            1
        }
        if (run > bestStreak) {
            bestStreak = run
        }
        prevDate = date
    }

    val last7Days = (6L downTo 0L).map { offset ->
        val day = today.minusDays(offset)
        val focused = secondsByDate[day] ?: 0
        val initial = day.dayOfWeek
            .getDisplayName(java.time.format.TextStyle.NARROW, java.util.Locale.getDefault())
            .uppercase(java.util.Locale.getDefault())
        FocusStreakDayStatus(
            dateKey = day.toString(),
            dayInitial = initial,
            focusedSeconds = focused,
            goalSeconds = goalSeconds,
            isGoalMet = focused >= goalSeconds,
            isToday = day == today
        )
    }

    return FocusStreakSummary(
        currentStreakDays = currentStreak,
        bestStreakDays = bestStreak,
        todayFocusedSeconds = todayFocusedSeconds,
        dailyGoalMinutes = safeGoalMinutes,
        isGoalMetToday = isGoalMetToday,
        isStreakAtRiskToday = !isGoalMetToday && currentStreak > 0,
        last7Days = last7Days
    )
}
