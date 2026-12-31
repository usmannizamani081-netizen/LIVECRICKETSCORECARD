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

    fun applyEvent(state: MatchState, event: BallEvent): MatchState {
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
        val targetReached = state.inningsNumber >= 2 && state.targetRuns > 0 && (state.runs + totalBallRuns) >= state.targetRuns
        val allOut = (state.wickets + if (actualWicket) 1 else 0) >= 10
        val oversFinished = newLegalBalls >= maxBalls

        val nextStatus = when {
            state.inningsNumber >= 2 && (targetReached || allOut || oversFinished) -> MatchStatus.COMPLETED.name
            else -> MatchStatus.LIVE.name
        }

        val nextResult = when {
            nextStatus != MatchStatus.COMPLETED.name -> state.resultSummary
            targetReached -> "${state.battingTeam} won by ${10 - (state.wickets + if (actualWicket) 1 else 0)} wkts"
            (state.runs + totalBallRuns) < state.targetRuns - 1 -> "${state.bowlingTeam} won by ${(state.targetRuns - 1) - (state.runs + totalBallRuns)} runs"
            else -> "Match Tied"
        }

        return state.copy(
            runs = state.runs + totalBallRuns,
            wickets = state.wickets + if (actualWicket) 1 else 0,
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
            status = nextStatus,
            resultSummary = nextResult,
            updatedAt = System.currentTimeMillis()
        )
    }

    fun undo(history: ArrayDeque<MatchState>, current: MatchState): Pair<MatchState, Boolean> {
        val prev = history.removeLastOrNull() ?: return current to false
        return prev to true
    }
}
