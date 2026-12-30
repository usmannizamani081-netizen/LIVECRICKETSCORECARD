package com.usman.cricketscorecard

import android.os.Bundle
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
import com.usman.cricketscorecard.model.PlayerStats
import com.usman.cricketscorecard.ui.RoleHomeScreen
import com.usman.cricketscorecard.ui.ScorecardScreen
import com.usman.cricketscorecard.ui.ViewerMatchesScreen

private enum class ScreenMode { HOME, VIEWER_LIST, SCORER_MATCH, VIEWER_MATCH }

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val matchesRef = FirebaseDatabase.getInstance().getReference("matches")

        setContent {
            MaterialTheme {
                var matches by remember { mutableStateOf<List<MatchState>>(emptyList()) }
                var screen by remember { mutableStateOf(ScreenMode.HOME) }
                var activeMatchId by remember { mutableStateOf<String?>(null) }
                val undoStacks = remember { mutableStateMapOf<String, ArrayDeque<MatchState>>() }

                DisposableEffect(Unit) {
                    val listener = object : ValueEventListener {
                        override fun onDataChange(snapshot: DataSnapshot) {
                            val list = snapshot.children.mapNotNull { child ->
                                child.getValue(MatchState::class.java)?.copy(
                                    matchId = child.key ?: ""
                                )
                            }.sortedByDescending { it.updatedAt }
                            matches = list
                        }

                        override fun onCancelled(error: DatabaseError) = Unit
                    }
                    matchesRef.addValueEventListener(listener)
                    onDispose { matchesRef.removeEventListener(listener) }
                }

                val activeMatch = matches.find { it.matchId == activeMatchId }

                fun pushAndSave(matchId: String, next: MatchState) {
                    val current = matches.find { it.matchId == matchId }
                    if (current != null) {
                        val stack = undoStacks.getOrPut(matchId) { ArrayDeque() }
                        stack.addLast(current)
                    }
                    matchesRef.child(matchId).setValue(next.copy(matchId = matchId))
                }

                when (screen) {
                    ScreenMode.HOME -> RoleHomeScreen(
                        matches = matches,
                        onSelectViewer = { screen = ScreenMode.VIEWER_LIST },
                        onCreateNewMatch = { newMatch ->
                            val seeded = newMatch.copy(
                                batters = mapOf(
                                    newMatch.strikerName to PlayerStats(name = newMatch.strikerName),
                                    newMatch.nonStrikerName to PlayerStats(name = newMatch.nonStrikerName)
                                ),
                                bowlers = mapOf(
                                    newMatch.bowlerName to BowlerStats(name = newMatch.bowlerName)
                                )
                            )
                            matchesRef.child(seeded.matchId).setValue(seeded)
                            activeMatchId = seeded.matchId
                            screen = ScreenMode.SCORER_MATCH
                        },
                        onOpenMatchScorer = { m ->
                            activeMatchId = m.matchId
                            screen = ScreenMode.SCORER_MATCH
                        }
                    )

                    ScreenMode.VIEWER_LIST -> ViewerMatchesScreen(
                        matches = matches,
                        onBack = { screen = ScreenMode.HOME },
                        onOpenScorecard = { m ->
                            activeMatchId = m.matchId
                            screen = ScreenMode.VIEWER_MATCH
                        }
                    )

                    ScreenMode.SCORER_MATCH -> {
                        val current = activeMatch
                        if (current == null) {
                            screen = ScreenMode.HOME
                        } else {
                            val canUndo = undoStacks[current.matchId]?.isNotEmpty() == true
                            ScorecardScreen(
                                state = current,
                                isScorer = true,
                                canUndo = canUndo,
                                onBack = { screen = ScreenMode.HOME },
                                onEvent = { ev: BallEvent ->
                                    val next = ScoreEngine.applyEvent(current, ev)
                                    pushAndSave(current.matchId, next)
                                },
                                onUndo = {
                                    val stack = undoStacks[current.matchId]
                                    if (stack != null) {
                                        val (prev, ok) = ScoreEngine.undo(stack, current)
                                        if (ok) {
                                            matchesRef.child(current.matchId).setValue(prev.copy(matchId = current.matchId))
                                        }
                                    }
                                },
                                onSwapStrike = {
                                    val swapped = current.copy(
                                        strikerName = current.nonStrikerName,
                                        nonStrikerName = current.strikerName,
                                        updatedAt = System.currentTimeMillis()
                                    )
                                    pushAndSave(current.matchId, swapped)
                                },
                                onUpdatePlayers = { nextBatter, nextBowler, status ->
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

                                    val updated = current.copy(
                                        strikerName = updatedStriker,
                                        bowlerName = updatedBowler,
                                        batters = battersMap,
                                        bowlers = bowlersMap,
                                        status = status,
                                        updatedAt = System.currentTimeMillis()
                                    )
                                    pushAndSave(current.matchId, updated)
                                }
                            )
                        }
                    }

                    ScreenMode.VIEWER_MATCH -> {
                        val current = activeMatch
                        if (current == null) {
                            screen = ScreenMode.VIEWER_LIST
                        } else {
                            ScorecardScreen(
                                state = current,
                                isScorer = false,
                                canUndo = false,
                                onBack = { screen = ScreenMode.VIEWER_LIST },
                                onEvent = {},
                                onUndo = {},
                                onSwapStrike = {},
                                onUpdatePlayers = { _, _, _ -> }
                            )
                        }
                    }
                }
            }
        }
    }
}
