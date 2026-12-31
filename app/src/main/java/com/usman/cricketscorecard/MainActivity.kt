package com.usman.cricketscorecard

import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.*
import com.google.firebase.database.DataSnapshot
import com.google.firebase.database.DatabaseError
import com.google.firebase.database.FirebaseDatabase
import com.google.firebase.database.ValueEventListener
import com.usman.cricketscorecard.engine.BallEvent
import com.usman.cricketscorecard.engine.ScoreEngine
import com.usman.cricketscorecard.model.BowlerStats
import com.usman.cricketscorecard.model.MatchState
import com.usman.cricketscorecard.model.MatchStatus
import com.usman.cricketscorecard.model.PlayerStats
import com.usman.cricketscorecard.ui.*

private enum class ScreenMode {
    HOME,
    MATCH_DETAILS,
    PLAYERS_SETUP,
    VIEWER_LIST,
    POINTS_TABLE,
    SCORER_MATCH,
    VIEWER_MATCH
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val db = runCatching { FirebaseDatabase.getInstance() }.getOrNull()
        val matchesRef = db?.getReference("matches")

        setContent {
            MaterialTheme {
                var matches by remember { mutableStateOf<List<MatchState>>(emptyList()) }
                var screen by remember { mutableStateOf(ScreenMode.HOME) }
                var viewerFilter by remember { mutableStateOf("ALL") }
                var draft by remember { mutableStateOf(MatchDraft()) }
                var activeMatchId by remember { mutableStateOf<String?>(null) }
                val undoStacks = remember { mutableStateMapOf<String, ArrayDeque<MatchState>>() }

                DisposableEffect(Unit) {
                    val listener = object : ValueEventListener {
                        override fun onDataChange(snapshot: DataSnapshot) {
                            val remote = snapshot.children.mapNotNull { child ->
                                runCatching {
                                    child.getValue(MatchState::class.java)?.copy(matchId = child.key ?: "")
                                }.getOrNull()
                            }
                            if (remote.isNotEmpty()) {
                                matches = remote.sortedByDescending { it.updatedAt }
                            }
                        }

                        override fun onCancelled(error: DatabaseError) = Unit
                    }
                    matchesRef?.addValueEventListener(listener)
                    onDispose { listener.let { matchesRef?.removeEventListener(it) } }
                }

                fun upsertLocalAndRemote(next: MatchState, recordUndo: Boolean = false) {
                    val existing = matches.find { it.matchId == next.matchId }
                    if (recordUndo && existing != null) {
                        undoStacks.getOrPut(next.matchId) { ArrayDeque() }.addLast(existing)
                    }
                    matches = (matches.filterNot { it.matchId == next.matchId } + next)
                        .sortedByDescending { it.updatedAt }
                    runCatching { matchesRef?.child(next.matchId)?.setValue(next) }
                }

                val activeMatch = matches.find { it.matchId == activeMatchId } ?: matches.firstOrNull()

                when (screen) {
                    ScreenMode.HOME -> RoleHomeScreen(
                        matches = matches,
                        onOpenLive = { viewerFilter = "ALL"; screen = ScreenMode.VIEWER_LIST },
                        onStartNewMatch = { draft = MatchDraft(); screen = ScreenMode.MATCH_DETAILS },
                        onOpenScorecard = {
                            if (activeMatch != null) {
                                activeMatchId = activeMatch.matchId
                                screen = ScreenMode.SCORER_MATCH
                            } else {
                                draft = MatchDraft()
                                screen = ScreenMode.MATCH_DETAILS
                            }
                        },
                        onResumeMatch = {
                            val resume = matches.firstOrNull { it.status == MatchStatus.LIVE.name } ?: matches.firstOrNull()
                            if (resume != null) {
                                activeMatchId = resume.matchId
                                screen = ScreenMode.SCORER_MATCH
                            } else {
                                Toast.makeText(this@MainActivity, "No active match found", Toast.LENGTH_SHORT).show()
                            }
                        },
                        onLoadHistory = { viewerFilter = "COMPLETED"; screen = ScreenMode.VIEWER_LIST },
                        onOpenPointsTable = { screen = ScreenMode.POINTS_TABLE },
                        onManageTeams = { draft = MatchDraft(); screen = ScreenMode.MATCH_DETAILS }
                    )

                    ScreenMode.MATCH_DETAILS -> MatchDetailsScreen(
                        draft = draft,
                        onDraftChange = { draft = it },
                        onBack = { screen = ScreenMode.HOME },
                        onNext = { screen = ScreenMode.PLAYERS_SETUP }
                    )

                    ScreenMode.PLAYERS_SETUP -> {
                        val tA = draft.battingTeam.trim().ifEmpty { "Team A" }
                        val tB = draft.bowlingTeam.trim().ifEmpty { "Team B" }
                        val oversLimit = (draft.overs.toIntOrNull() ?: 20).coerceAtLeast(1)
                        PlayersSetupScreen(
                            battingTeam = tA,
                            bowlingTeam = tB,
                            onBack = { screen = ScreenMode.MATCH_DETAILS },
                            onStartMatch = { striker, nonStriker, bowler ->
                                val id = "match_${System.currentTimeMillis()}"
                                val created = MatchState(
                                    matchId = id,
                                    matchType = draft.matchType.name,
                                    eventName = draft.eventName.trim().ifEmpty { "League" },
                                    tournamentStage = draft.tournamentStage.trim(),
                                    tossWonBy = draft.tossWonBy.trim(),
                                    venue = draft.venue.trim(),
                                    matchLabel = draft.tournamentStage.trim().ifEmpty { "Match 1" },
                                    isFinal = draft.isFinal,
                                    teamA = tA,
                                    teamB = tB,
                                    battingTeam = tA,
                                    bowlingTeam = tB,
                                    innings1BattingTeam = tA,
                                    totalOversLimit = oversLimit,
                                    strikerName = striker,
                                    nonStrikerName = nonStriker,
                                    bowlerName = bowler,
                                    batters = mapOf(
                                        striker to PlayerStats(name = striker),
                                        nonStriker to PlayerStats(name = nonStriker)
                                    ),
                                    bowlers = mapOf(bowler to BowlerStats(name = bowler)),
                                    status = MatchStatus.LIVE.name,
                                    updatedAt = System.currentTimeMillis()
                                )
                                upsertLocalAndRemote(created, recordUndo = false)
                                activeMatchId = created.matchId
                                screen = ScreenMode.SCORER_MATCH
                            }
                        )
                    }

                    ScreenMode.VIEWER_LIST -> ViewerMatchesScreen(
                        matches = matches,
                        initialFilter = viewerFilter,
                        onBack = { screen = ScreenMode.HOME },
                        onOpenScorecard = { m -> activeMatchId = m.matchId; screen = ScreenMode.VIEWER_MATCH },
                        onOpenPointsTable = { screen = ScreenMode.POINTS_TABLE }
                    )

                    ScreenMode.POINTS_TABLE -> PointsTableScreen(
                        matches = matches,
                        onBack = { screen = ScreenMode.HOME }
                    )

                    ScreenMode.SCORER_MATCH -> {
                        val current = activeMatch
                        if (current == null) screen = ScreenMode.HOME else {
                            val canUndo = undoStacks[current.matchId]?.isNotEmpty() == true
                            ScorecardScreen(
                                state = current,
                                isScorer = true,
                                canUndo = canUndo,
                                onBack = { screen = ScreenMode.HOME },
                                onEvent = { ev: BallEvent -> upsertLocalAndRemote(ScoreEngine.applyEvent(current, ev), recordUndo = true) },
                                onUndo = {
                                    val stack = undoStacks[current.matchId]
                                    if (stack != null) {
                                        val (prev, ok) = ScoreEngine.undo(stack, current)
                                        if (ok) upsertLocalAndRemote(prev, recordUndo = false)
                                    }
                                },
                                onSwapStrike = {
                                    upsertLocalAndRemote(
                                        current.copy(
                                            strikerName = current.nonStrikerName,
                                            nonStrikerName = current.strikerName,
                                            updatedAt = System.currentTimeMillis()
                                        ),
                                        recordUndo = true
                                    )
                                },
                                onUpdatePlayers = { nextBatter, nextBowler, status, switchInnings ->
                                    val battersMap = current.batters.toMutableMap()
                                    val bowlersMap = current.bowlers.toMutableMap()
                                    val updatedStriker = if (!nextBatter.isNullOrBlank()) {
                                        battersMap.putIfAbsent(nextBatter, PlayerStats(name = nextBatter))
                                        nextBatter
                                    } else current.strikerName
                                    val updatedBowler = if (!nextBowler.isNullOrBlank()) {
                                        bowlersMap.putIfAbsent(nextBowler, BowlerStats(name = nextBowler))
                                        nextBowler
                                    } else current.bowlerName

                                    val updated = if (switchInnings) {
                                        current.copy(
                                            inningsNumber = 2,
                                            innings1Runs = current.runs,
                                            innings1Balls = current.legalBalls,
                                            innings1BattingTeam = current.battingTeam,
                                            targetRuns = current.runs + 1,
                                            battingTeam = if (current.battingTeam == current.teamA) current.teamB else current.teamA,
                                            bowlingTeam = if (current.battingTeam == current.teamA) current.teamA else current.teamB,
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
                                            status = status,
                                            updatedAt = System.currentTimeMillis()
                                        )
                                    } else {
                                        current.copy(
                                            strikerName = updatedStriker,
                                            bowlerName = updatedBowler,
                                            batters = battersMap,
                                            bowlers = bowlersMap,
                                            status = status,
                                            updatedAt = System.currentTimeMillis()
                                        )
                                    }
                                    upsertLocalAndRemote(updated, recordUndo = true)
                                }
                            )
                        }
                    }

                    ScreenMode.VIEWER_MATCH -> {
                        val current = activeMatch
                        if (current == null) screen = ScreenMode.VIEWER_LIST else {
                            ScorecardScreen(
                                state = current,
                                isScorer = false,
                                canUndo = false,
                                onBack = { screen = ScreenMode.VIEWER_LIST },
                                onEvent = {},
                                onUndo = {},
                                onSwapStrike = {},
                                onUpdatePlayers = { _, _, _, _ -> }
                            )
                        }
                    }
                }
            }
        }
    }
}
