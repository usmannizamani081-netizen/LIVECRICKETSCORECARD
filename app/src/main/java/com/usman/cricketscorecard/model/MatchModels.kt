package com.usman.cricketscorecard.model

enum class MatchType(val label: String) {
    TOURNAMENT("Tournament"),
    SERIES("Series"),
    ONE_V_ONE("1v1 Match")
}

enum class MatchStatus(val label: String) {
    UPCOMING("UPCOMING"),
    LIVE("LIVE"),
    COMPLETED("COMPLETED")
}

data class PlayerStats(
    val name: String = "",
    val runs: Int = 0,
    val balls: Int = 0,
    val fours: Int = 0,
    val sixes: Int = 0,
    val isOut: Boolean = false,
    val isRetiredHurt: Boolean = false
) {
    val strikeRate: Double
        get() = if (balls == 0) 0.0 else (runs.toDouble() / balls.toDouble()) * 100.0
}

data class BowlerStats(
    val name: String = "",
    val legalBalls: Int = 0,
    val runsConceded: Int = 0,
    val wickets: Int = 0
) {
    val oversText: String
        get() = "${legalBalls / 6}.${legalBalls % 6}"

    val economy: Double
        get() = if (legalBalls == 0) 0.0 else runsConceded.toDouble() / (legalBalls / 6.0)
}

data class MatchState(
    val matchId: String = "",
    val matchType: String = MatchType.TOURNAMENT.name,
    val eventName: String = "Sanghar Premier League",
    val matchLabel: String = "Match 1",
    val scheduleText: String = "Today • 08:00 PM",
    val isFinal: Boolean = false,
    val teamA: String = "Team A",
    val teamB: String = "Team B",
    val battingTeam: String = "Team A",
    val bowlingTeam: String = "Team B",
    val totalOversLimit: Int = 20,
    val runs: Int = 0,
    val wickets: Int = 0,
    val legalBalls: Int = 0,
    val extras: Int = 0,
    val byes: Int = 0,
    val legByes: Int = 0,
    val wides: Int = 0,
    val noBalls: Int = 0,
    val isFreeHit: Boolean = false,
    val strikerName: String = "Batter 1",
    val nonStrikerName: String = "Batter 2",
    val bowlerName: String = "Bowler 1",
    val recentBalls: List<String> = emptyList(),
    val batters: Map<String, PlayerStats> = emptyMap(),
    val bowlers: Map<String, BowlerStats> = emptyMap(),
    val status: String = MatchStatus.UPCOMING.name,
    val updatedAt: Long = 0L
) {
    val oversText: String
        get() = "${legalBalls / 6}.${legalBalls % 6}"

    val crr: Double
        get() = if (legalBalls == 0) 0.0 else runs.toDouble() / (legalBalls / 6.0)
}
