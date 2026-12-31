package com.usman.cricketscorecard.engine

import com.usman.cricketscorecard.model.BowlerStats
import com.usman.cricketscorecard.model.MatchState
import com.usman.cricketscorecard.model.MatchStatus
import com.usman.cricketscorecard.model.OverRecord
import com.usman.cricketscorecard.model.PlayerStats

data class BallEvent(
    val runsOffBat: Int = 0,
    val isWide: Boolean = false,
    val isNoBall: Boolean = false,
    val isBye: Boolean = false,
    val isLegBye: Boolean = false,
    val isWicket: Boolean = false,
    val wicketType: String = "Bowled",
    val isRetiredHurt: Boolean = false,
    val nextBatterName: String? = null,
    val nextBowlerName: String? = null
)

object ScoreEngine {

    fun startSecondInnings(state: MatchState): MatchState {
        val nextBat = if (state.battingTeam == state.teamA) state.teamB else state.teamA
        val nextBowl = if (state.battingTeam == state.teamA) state.teamA else state.teamB
        val target = state.runs + 1
        return state.copy(
            inningsNumber = 2,
            innings1Runs = state.runs,
            innings1Balls = state.legalBalls,
            innings1BattingTeam = state.battingTeam,
            targetRuns = target,
            battingTeam = nextBat,
            bowlingTeam = nextBowl,
            runs = 0,
            wickets = 0,
            legalBalls = 0,
            extras = 0,
            byes = 0,
            legByes = 0,
            wides = 0,
            noBalls = 0,
            isFreeHit = false,
            recentBalls = emptyList(),
            currentOverBalls = emptyList(),
            currentOverRuns = 0,
            currentOverWickets = 0,
            status = MatchStatus.LIVE.name,
            resultSummary = "Target: $target in ${state.totalOversLimit} ov",
            updatedAt = System.currentTimeMillis()
        )
    }

    fun applyEvent(state: MatchState, event: BallEvent): MatchState {
        if (state.status == MatchStatus.COMPLETED.name) return state

        val batters = state.batters.toMutableMap()
        val bowlers = state.bowlers.toMutableMap()

        val striker = batters[state.strikerName] ?: PlayerStats(name = state.strikerName)
        val nonStriker = batters[state.nonStrikerName] ?: PlayerStats(name = state.nonStrikerName)
        val bowler = bowlers[state.bowlerName] ?: BowlerStats(name = state.bowlerName)

        val isLegalBall = !event.isWide && !event.isNoBall
        val wideRuns = if (event.isWide) 1 + event.runsOffBat else 0
        val noBallRuns = if (event.isNoBall) 1 + event.runsOffBat else 0
        val byeRuns = if (event.isBye) event.runsOffBat else 0
        val legByeRuns = if (event.isLegBye) event.runsOffBat else 0

        val batRuns = if (!event.isWide && !event.isNoBall && !event.isBye && !event.isLegBye) event.runsOffBat else 0
        val extraRuns = wideRuns + noBallRuns + byeRuns + legByeRuns
        val totalBallRuns = batRuns + extraRuns

        val actualWicket = event.isWicket && (!state.isFreeHit || event.wicketType == "Run Out")

        val updatedStriker = striker.copy(
            runs = striker.runs + batRuns,
            balls = striker.balls + if (isLegalBall) 1 else 0,
            fours = striker.fours + if (batRuns == 4) 1 else 0,
            sixes = striker.sixes + if (batRuns == 6) 1 else 0,
            isOut = striker.isOut || actualWicket,
            outReason = if (actualWicket) event.wicketType else striker.outReason,
            isRetiredHurt = striker.isRetiredHurt || event.isRetiredHurt
        )
        batters[state.strikerName] = updatedStriker
        if (nonStriker.name.isNotBlank()) batters.putIfAbsent(nonStriker.name, nonStriker)

        val bowlerRuns = batRuns + wideRuns + noBallRuns
        val updatedBowler = bowler.copy(
            legalBalls = bowler.legalBalls + if (isLegalBall) 1 else 0,
            runsConceded = bowler.runsConceded + bowlerRuns,
            wickets = bowler.wickets + if (actualWicket) 1 else 0
        )
        bowlers[state.bowlerName] = updatedBowler

        val tag = when {
            event.isRetiredHurt -> "RetH"
            actualWicket -> if (state.isFreeHit) "RO(FH)" else "W"
            event.isWide -> "Wd${if (event.runsOffBat > 0) "+${event.runsOffBat}" else ""}"
            event.isNoBall -> "NB${if (event.runsOffBat > 0) "+${event.runsOffBat}" else ""}"
            event.isBye -> "${event.runsOffBat}B"
            event.isLegBye -> "${event.runsOffBat}LB"
            batRuns == 4 -> "4"
            batRuns == 6 -> "6"
            else -> batRuns.toString()
        }

        val newRuns = state.runs + totalBallRuns
        val newWickets = state.wickets + if (actualWicket) 1 else 0
        val newLegalBalls = state.legalBalls + if (isLegalBall) 1 else 0
        val overDone = isLegalBall && (newLegalBalls % 6 == 0)

        val updatedOverBalls = state.currentOverBalls + tag
        val updatedOverRuns = state.currentOverRuns + totalBallRuns
        val updatedOverWickets = state.currentOverWickets + if (actualWicket) 1 else 0

        val overHistory = state.overHistory.toMutableList()
        var nextOverBalls = updatedOverBalls
        var nextOverRuns = updatedOverRuns
        var nextOverWickets = updatedOverWickets

        if (overDone) {
            overHistory.add(
                OverRecord(
                    inningsNumber = state.inningsNumber,
                    overNumber = newLegalBalls / 6,
                    battingTeam = state.battingTeam,
                    bowlerName = state.bowlerName,
                    runsInOver = updatedOverRuns,
                    wicketsInOver = updatedOverWickets,
                    balls = updatedOverBalls
                )
            )
            nextOverBalls = emptyList()
            nextOverRuns = 0
            nextOverWickets = 0
        }

        var newStriker = state.strikerName
        var newNonStriker = state.nonStrikerName

        if ((actualWicket || event.isRetiredHurt) && !event.nextBatterName.isNullOrBlank()) {
            newStriker = event.nextBatterName
            batters.putIfAbsent(event.nextBatterName, PlayerStats(name = event.nextBatterName))
        } else if (totalBallRuns % 2 == 1) {
            val tmp = newStriker
            newStriker = newNonStriker
            newNonStriker = tmp
        }

        var newBowler = state.bowlerName
        if (overDone) {
            val tmp = newStriker
            newStriker = newNonStriker
            newNonStriker = tmp
            if (!event.nextBowlerName.isNullOrBlank()) {
                newBowler = event.nextBowlerName
                bowlers.putIfAbsent(event.nextBowlerName, BowlerStats(name = event.nextBowlerName))
            }
        }

        val maxBalls = state.totalOversLimit.coerceAtLeast(1) * 6
        val allOut = newWickets >= 10
        val oversFinished = newLegalBalls >= maxBalls

        val baseState = state.copy(
            runs = newRuns,
            wickets = newWickets,
            legalBalls = newLegalBalls,
            extras = state.extras + extraRuns,
            byes = state.byes + byeRuns,
            legByes = state.legByes + legByeRuns,
            wides = state.wides + wideRuns,
            noBalls = state.noBalls + noBallRuns,
            isFreeHit = event.isNoBall,
            strikerName = newStriker,
            nonStrikerName = newNonStriker,
            bowlerName = newBowler,
            recentBalls = (state.recentBalls + tag).takeLast(12),
            currentOverBalls = nextOverBalls,
            currentOverRuns = nextOverRuns,
            currentOverWickets = nextOverWickets,
            overHistory = overHistory,
            batters = batters,
            bowlers = bowlers,
            updatedAt = System.currentTimeMillis()
        )

        if (state.inningsNumber == 1) {
            if (oversFinished || allOut) {
                return startSecondInnings(baseState)
            }
            return baseState.copy(status = MatchStatus.LIVE.name)
        }

        val target = state.targetRuns.coerceAtLeast(state.innings1Runs + 1)
        val targetReached = newRuns >= target
        val innings2Ended = targetReached || allOut || oversFinished

        if (!innings2Ended) {
            return baseState.copy(
                targetRuns = target,
                status = MatchStatus.LIVE.name,
                resultSummary = "Need ${(target - newRuns).coerceAtLeast(0)} in ${(maxBalls - newLegalBalls).coerceAtLeast(0)} balls"
            )
        }

        val result = when {
            newRuns >= target -> "${state.battingTeam} WON by ${10 - newWickets} wkts"
            newRuns == target - 1 -> "MATCH TIED (${newRuns}/${newWickets})"
            else -> "${state.bowlingTeam} WON by ${(target - 1) - newRuns} runs"
        }

        return baseState.copy(
            targetRuns = target,
            status = MatchStatus.COMPLETED.name,
            resultSummary = result
        )
    }

    fun undo(history: ArrayDeque<MatchState>, current: MatchState): Pair<MatchState, Boolean> {
        val prev = history.removeLastOrNull() ?: return current to false
        return prev to true
    }
}
