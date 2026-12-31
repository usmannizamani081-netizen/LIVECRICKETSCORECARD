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
    val outReason: String = "",
    val isRetiredHurt: Boolean = false
) {
    val strikeRate: Double
        get() = if (balls == 0) 0.0 else (runs.toDouble() / balls.toDouble()) * 100.0
}

data class BowlerStats(
    val name: String = "",
    val legalBalls: Int = 0,
    val maidens: Int = 0,
    val runsConceded: Int = 0,
    val wickets: Int = 0
) {
    val oversText: String
        get() = "${legalBalls / 6}.${legalBalls % 6}"

    val economy: Double
        get() = if (legalBalls == 0) 0.0 else runsConceded.toDouble() / (legalBalls / 6.0)
}

data class OverRecord(
    val inningsNumber: Int = 1,
    val overNumber: Int = 1,
    val battingTeam: String = "",
    val bowlerName: String = "",
    val runsInOver: Int = 0,
    val wicketsInOver: Int = 0,
    val balls: List<String> = emptyList()
)

data class TeamStanding(
    val teamName: String = "",
    val played: Int = 0,
    val won: Int = 0,
    val lost: Int = 0,
    val tied: Int = 0,
    val points: Int = 0,
    val runsFor: Int = 0,
    val oversBowledByOpp: Double = 0.0,
    val runsAgainst: Int = 0,
    val oversFaced: Double = 0.0
) {
    val nrr: Double
        get() {
            val forRate = if (oversFaced <= 0.0) 0.0 else runsFor.toDouble() / oversFaced
            val againstRate = if (oversBowledByOpp <= 0.0) 0.0 else runsAgainst.toDouble() / oversBowledByOpp
            return forRate - againstRate
        }
}

data class MatchState(
    val matchId: String = "",
    val matchType: String = MatchType.TOURNAMENT.name,
    val eventName: String = "",
    val matchLabel: String = "Match 1",
    val tournamentStage: String = "",
    val tossWonBy: String = "",
    val venue: String = "",
    val scheduleText: String = "Today • 08:00 PM",
    val isFinal: Boolean = false,
    val teamA: String = "Team A",
    val teamB: String = "Team B",
    val battingTeam: String = "Team A",
    val bowlingTeam: String = "Team B",
    val totalOversLimit: Int = 20,
    val targetRuns: Int = 0,
    val inningsNumber: Int = 1,
    val innings1Runs: Int = 0,
    val innings1Balls: Int = 0,
    val innings1BattingTeam: String = "",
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
    val currentOverBalls: List<String> = emptyList(),
    val currentOverRuns: Int = 0,
    val currentOverWickets: Int = 0,
    val overHistory: List<OverRecord> = emptyList(),
    val batters: Map<String, PlayerStats> = emptyMap(),
    val bowlers: Map<String, BowlerStats> = emptyMap(),
    val status: String = MatchStatus.UPCOMING.name,
    val resultSummary: String = "",
    val updatedAt: Long = 0L
) {
    val oversText: String
        get() = "${legalBalls / 6}.${legalBalls % 6}"

    val crr: Double
        get() = if (legalBalls == 0) 0.0 else runs.toDouble() / (legalBalls / 6.0)

    val rrr: Double
        get() {
            if (inningsNumber < 2 || targetRuns <= 0) return 0.0
            val remainingBalls = (totalOversLimit * 6 - legalBalls).coerceAtLeast(1)
            val needed = (targetRuns - runs).coerceAtLeast(0)
            return (needed.toDouble() / remainingBalls.toDouble()) * 6.0
        }
}

object LeagueCalculator {
    fun buildStandings(matches: List<MatchState>, leagueName: String? = null): List<TeamStanding> {
        val scoped = if (leagueName.isNullOrBlank()) {
            matches
        } else {
            matches.filter { it.eventName.equals(leagueName, ignoreCase = true) }
        }
        val map = mutableMapOf<String, TeamStanding>()

        fun ensureTeam(name: String) {
            if (name.isNotBlank() && name !in map) {
                map[name] = TeamStanding(teamName = name)
            }
        }

        scoped.forEach { m ->
            ensureTeam(m.teamA)
            ensureTeam(m.teamB)

            val inn1Bat = m.innings1BattingTeam.ifBlank { m.battingTeam }
            val inn1Bowl = if (inn1Bat == m.teamA) m.teamB else m.teamA
            val inn1Runs = if (m.inningsNumber == 1) m.runs else m.innings1Runs
            val inn1Overs = (if (m.inningsNumber == 1) m.legalBalls else m.innings1Balls) / 6.0

            val inn2Bat = if (m.inningsNumber >= 2) m.battingTeam else ""
            val inn2Bowl = if (inn2Bat == m.teamA) m.teamB else m.teamA
            val inn2Runs = if (m.inningsNumber >= 2) m.runs else 0
            val inn2Overs = if (m.inningsNumber >= 2) m.legalBalls / 6.0 else 0.0

            if (inn1Bat in map) {
                val cur = map.getValue(inn1Bat)
                map[inn1Bat] = cur.copy(
                    runsFor = cur.runsFor + inn1Runs,
                    oversFaced = cur.oversFaced + inn1Overs
                )
            }
            if (inn1Bowl in map) {
                val cur = map.getValue(inn1Bowl)
                map[inn1Bowl] = cur.copy(
                    runsAgainst = cur.runsAgainst + inn1Runs,
                    oversBowledByOpp = cur.oversBowledByOpp + inn1Overs
                )
            }
            if (m.inningsNumber >= 2 && inn2Bat in map) {
                val cur = map.getValue(inn2Bat)
                map[inn2Bat] = cur.copy(
                    runsFor = cur.runsFor + inn2Runs,
                    oversFaced = cur.oversFaced + inn2Overs
                )
                if (inn2Bowl in map) {
                    val bCur = map.getValue(inn2Bowl)
                    map[inn2Bowl] = bCur.copy(
                        runsAgainst = bCur.runsAgainst + inn2Runs,
                        oversBowledByOpp = bCur.oversBowledByOpp + inn2Overs
                    )
                }
            }

            if (m.status == MatchStatus.COMPLETED.name) {
                val a = map[m.teamA] ?: return@forEach
                val b = map[m.teamB] ?: return@forEach
                val scoreA = if (m.battingTeam == m.teamA && m.inningsNumber >= 2) m.runs else if (inn1Bat == m.teamA) inn1Runs else m.targetRuns - 1
                val scoreB = if (m.battingTeam == m.teamB && m.inningsNumber >= 2) m.runs else if (inn1Bat == m.teamB) inn1Runs else m.targetRuns - 1

                when {
                    scoreA > scoreB -> {
                        map[m.teamA] = a.copy(played = a.played + 1, won = a.won + 1, points = a.points + 2)
                        map[m.teamB] = b.copy(played = b.played + 1, lost = b.lost + 1)
                    }
                    scoreB > scoreA -> {
                        map[m.teamB] = b.copy(played = b.played + 1, won = b.won + 1, points = b.points + 2)
                        map[m.teamA] = a.copy(played = a.played + 1, lost = a.lost + 1)
                    }
                    else -> {
                        map[m.teamA] = a.copy(played = a.played + 1, tied = a.tied + 1, points = a.points + 1)
                        map[m.teamB] = b.copy(played = b.played + 1, tied = b.tied + 1, points = b.points + 1)
                    }
                }
            }
        }

        return map.values.sortedWith(
            compareByDescending<TeamStanding> { it.points }.thenByDescending { it.nrr }
        )
    }
}
