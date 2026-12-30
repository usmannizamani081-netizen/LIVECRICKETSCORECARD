package com.usman.cricketscorecard.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.usman.cricketscorecard.engine.BallEvent
import com.usman.cricketscorecard.model.MatchState
import com.usman.cricketscorecard.model.MatchStatus
import com.usman.cricketscorecard.model.MatchType
import java.util.Locale

private val StadiumGreen = Color(0xFF0B3D2E)
private val TurfGreen = Color(0xFF166534)
private val GoldAccent = Color(0xFFF59E0B)

@Composable
fun RoleHomeScreen(
    matches: List<MatchState>,
    onSelectViewer: () -> Unit,
    onCreateNewMatch: (MatchState) -> Unit,
    onOpenMatchScorer: (MatchState) -> Unit
) {
    var showCreate by remember { mutableStateOf(false) }
    var matchType by remember { mutableStateOf(MatchType.TOURNAMENT) }
    var eventName by remember { mutableStateOf("Sanghar Premier League") }
    var matchLabel by remember { mutableStateOf("Match 1") }
    var scheduleText by remember { mutableStateOf("Today • 08:00 PM") }
    var isFinal by remember { mutableStateOf(false) }
    var teamA by remember { mutableStateOf("Eagles XI") }
    var teamB by remember { mutableStateOf("Falcons XI") }
    var overs by remember { mutableStateOf("20") }
    var striker by remember { mutableStateOf("Batter 1") }
    var nonStriker by remember { mutableStateOf("Batter 2") }
    var bowler by remember { mutableStateOf("Bowler 1") }

    val liveCount = matches.count { it.status == MatchStatus.LIVE.name }
    val upcomingCount = matches.count { it.status == MatchStatus.UPCOMING.name }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(StadiumGreen, Color(0xFF071A14))))
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text("LIVE CRICKET SCORECARD", color = GoldAccent, fontWeight = FontWeight.ExtraBold, style = MaterialTheme.typography.headlineSmall)
        Text("Live: $liveCount  •  Upcoming: $upcomingCount  •  Total: ${matches.size}", color = Color.White.copy(alpha = 0.9f))

        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
            Button(
                onClick = onSelectViewer,
                colors = ButtonDefaults.buttonColors(containerColor = GoldAccent, contentColor = Color.Black),
                modifier = Modifier.weight(1f)
            ) { Text("Live Watching", fontWeight = FontWeight.Bold) }

            Button(
                onClick = { showCreate = !showCreate },
                colors = ButtonDefaults.buttonColors(containerColor = TurfGreen, contentColor = Color.White),
                modifier = Modifier.weight(1f)
            ) { Text(if (showCreate) "Close Setup" else "Create Match") }
        }

        if (showCreate) {
            Card(shape = RoundedCornerShape(16.dp)) {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        MatchType.entries.forEach { t ->
                            FilterChip(
                                selected = matchType == t,
                                onClick = { matchType = t },
                                label = { Text(t.label) }
                            )
                        }
                    }
                    OutlinedTextField(eventName, { eventName = it }, label = { Text("Tournament / Series / Event") }, singleLine = true)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(matchLabel, { matchLabel = it }, label = { Text("Match No / Stage") }, modifier = Modifier.weight(1f))
                        OutlinedTextField(scheduleText, { scheduleText = it }, label = { Text("Date & Time") }, modifier = Modifier.weight(1f))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(teamA, { teamA = it }, label = { Text("Team A") }, modifier = Modifier.weight(1f))
                        OutlinedTextField(teamB, { teamB = it }, label = { Text("Team B") }, modifier = Modifier.weight(1f))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(overs, { overs = it }, label = { Text("Overs") }, modifier = Modifier.weight(1f))
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            Checkbox(checked = isFinal, onCheckedChange = { isFinal = it })
                            Text("Final Match")
                        }
                    }
                    OutlinedTextField(striker, { striker = it }, label = { Text("Striker") }, singleLine = true)
                    OutlinedTextField(nonStriker, { nonStriker = it }, label = { Text("Non-Striker") }, singleLine = true)
                    OutlinedTextField(bowler, { bowler = it }, label = { Text("Opening Bowler") }, singleLine = true)
                    Button(onClick = {
                        val id = "match_${System.currentTimeMillis()}"
                        val m = MatchState(
                            matchId = id,
                            matchType = matchType.name,
                            eventName = eventName.trim().ifEmpty { "Cricket Event" },
                            matchLabel = matchLabel.trim().ifEmpty { "Match 1" },
                            scheduleText = scheduleText.trim().ifEmpty { "Today" },
                            isFinal = isFinal,
                            teamA = teamA.trim().ifEmpty { "Team A" },
                            teamB = teamB.trim().ifEmpty { "Team B" },
                            battingTeam = teamA.trim().ifEmpty { "Team A" },
                            bowlingTeam = teamB.trim().ifEmpty { "Team B" },
                            totalOversLimit = overs.toIntOrNull()?.coerceAtLeast(1) ?: 20,
                            strikerName = striker.trim().ifEmpty { "Batter 1" },
                            nonStrikerName = nonStriker.trim().ifEmpty { "Batter 2" },
                            bowlerName = bowler.trim().ifEmpty { "Bowler 1" },
                            status = MatchStatus.LIVE.name,
                            updatedAt = System.currentTimeMillis()
                        )
                        onCreateNewMatch(m)
                        showCreate = false
                    }) { Text("Save & Start Scoring") }
                }
            }
        }

        Text("All Matches (Tap to Score)", color = Color.White, fontWeight = FontWeight.Bold)
        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(matches, key = { it.matchId }) { m ->
                MatchSummaryCard(match = m, onClick = { onOpenMatchScorer(m) })
            }
        }
    }
}

@Composable
fun ViewerMatchesScreen(
    matches: List<MatchState>,
    onBack: () -> Unit,
    onOpenScorecard: (MatchState) -> Unit
) {
    var filter by remember { mutableStateOf("ALL") }
    val filtered = remember(matches, filter) {
        when (filter) {
            "LIVE" -> matches.filter { it.status == MatchStatus.LIVE.name }
            "UPCOMING" -> matches.filter { it.status == MatchStatus.UPCOMING.name }
            "COMPLETED" -> matches.filter { it.status == MatchStatus.COMPLETED.name }
            else -> matches
        }
    }

    Column(Modifier.fillMaxSize().padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
            Text("Live Matches Feed", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            TextButton(onClick = onBack) { Text("Role Menu") }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf("ALL", "LIVE", "UPCOMING", "COMPLETED").forEach { tab ->
                FilterChip(selected = filter == tab, onClick = { filter = tab }, label = { Text(tab) })
            }
        }
        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(filtered, key = { it.matchId }) { m ->
                MatchSummaryCard(match = m, onClick = { onOpenScorecard(m) })
            }
        }
    }
}

@Composable
private fun MatchSummaryCard(match: MatchState, onClick: () -> Unit) {
    Card(
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick)
    ) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            val badge = if (match.isFinal) "FINAL • ${match.status}" else match.status
            Text("${match.eventName} • ${match.matchLabel} • $badge", style = MaterialTheme.typography.labelMedium, color = TurfGreen, fontWeight = FontWeight.Bold)
            Text("${match.teamA} vs ${match.teamB}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Text(
                "${match.battingTeam}: ${match.runs}/${match.wickets} (${match.oversText}/${match.totalOversLimit} ov)  •  ${match.scheduleText}",
                style = MaterialTheme.typography.bodyMedium
            )
        }
    }
}

@Composable
fun ScorecardScreen(
    state: MatchState,
    isScorer: Boolean,
    canUndo: Boolean,
    onBack: () -> Unit,
    onEvent: (BallEvent) -> Unit,
    onUndo: () -> Unit,
    onSwapStrike: () -> Unit,
    onUpdatePlayers: (nextBatter: String?, nextBowler: String?, status: String) -> Unit
) {
    var nextBatter by remember { mutableStateOf("") }
    var nextBowler by remember { mutableStateOf("") }
    var extraMode by remember { mutableStateOf("NORMAL") }

    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Card(colors = CardDefaults.cardColors(containerColor = StadiumGreen, contentColor = Color.White)) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                        Text("${state.eventName} • ${state.matchLabel}", color = GoldAccent, fontWeight = FontWeight.Bold)
                        TextButton(onClick = onBack) { Text("Back", color = Color.White) }
                    }
                    Text("${state.teamA} vs ${state.teamB}", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    Text(
                        "${state.battingTeam}: ${state.runs}/${state.wickets} (${state.oversText}/${state.totalOversLimit} ov)  •  CRR ${String.format(Locale.US, "%.2f", state.crr)}",
                        style = MaterialTheme.typography.titleMedium
                    )
                    Text(
                        "Extras: ${state.extras} (Wd ${state.wides}, NB ${state.noBalls}, B ${state.byes}, LB ${state.legByes})  •  ${state.scheduleText}",
                        style = MaterialTheme.typography.bodySmall
                    )
                    if (state.isFreeHit) {
                        Text("FREE HIT ACTIVE", color = GoldAccent, fontWeight = FontWeight.ExtraBold)
                    }
                    Text("This Over / Recent: ${state.recentBalls.joinToString("  ").ifEmpty { "-" }}")
                }
            }
        }

        item {
            Text("Batting", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
            state.batters.values.forEach { p ->
                val tag = when {
                    p.name == state.strikerName -> "*"
                    p.isRetiredHurt -> " (ret hurt)"
                    p.isOut -> " (out)"
                    else -> ""
                }
                Row(Modifier.fillMaxWidth().padding(vertical = 3.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("${p.name}$tag", Modifier.weight(2f))
                    Text("${p.runs}(${p.balls})", Modifier.weight(1f))
                    Text("${p.fours}x4 ${p.sixes}x6", Modifier.weight(1f))
                    Text("SR ${String.format(Locale.US, "%.1f", p.strikeRate)}")
                }
            }
        }

        item {
            Text("Bowling", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
            state.bowlers.values.forEach { b ->
                val mark = if (b.name == state.bowlerName) "*" else ""
                Row(Modifier.fillMaxWidth().padding(vertical = 3.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("${b.name}$mark", Modifier.weight(2f))
                    Text("O:${b.oversText}", Modifier.weight(1f))
                    Text("R:${b.runsConceded} W:${b.wickets}", Modifier.weight(1.2f))
                    Text("Eco ${String.format(Locale.US, "%.2f", b.economy)}")
                }
            }
        }

        if (isScorer) {
            item {
                Card {
                    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf("NORMAL", "WD", "NB", "LB", "B").forEach { mode ->
                                FilterChip(selected = extraMode == mode, onClick = { extraMode = mode }, label = { Text(mode) })
                            }
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            listOf(0, 1, 2, 3, 4, 5, 6).forEach { r ->
                                Button(
                                    onClick = {
                                        val ev = when (extraMode) {
                                            "WD" -> BallEvent(runsOffBat = r, isWide = true)
                                            "NB" -> BallEvent(runsOffBat = r, isNoBall = true)
                                            "LB" -> BallEvent(runsOffBat = r, isLegBye = true)
                                            "B" -> BallEvent(runsOffBat = r, isBye = true)
                                            else -> BallEvent(runsOffBat = r)
                                        }
                                        onEvent(ev)
                                        extraMode = "NORMAL"
                                    },
                                    modifier = Modifier.weight(1f),
                                    contentPadding = PaddingValues(horizontal = 2.dp)
                                ) { Text("$r") }
                            }
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Button(
                                onClick = { onEvent(BallEvent(isWicket = true, nextBatterName = nextBatter.ifBlank { null })) },
                                modifier = Modifier.weight(1f)
                            ) { Text("Wicket") }
                            OutlinedButton(
                                onClick = { onEvent(BallEvent(isRetiredHurt = true, nextBatterName = nextBatter.ifBlank { null })) },
                                modifier = Modifier.weight(1f)
                            ) { Text("Ret Hurt") }
                            OutlinedButton(onClick = onSwapStrike, modifier = Modifier.weight(1f)) { Text("Swap") }
                            Button(onClick = onUndo, enabled = canUndo, modifier = Modifier.weight(1f)) { Text("Undo") }
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            OutlinedTextField(nextBatter, { nextBatter = it }, label = { Text("Next Batter") }, modifier = Modifier.weight(1f), singleLine = true)
                            OutlinedTextField(nextBowler, { nextBowler = it }, label = { Text("Next Bowler") }, modifier = Modifier.weight(1f), singleLine = true)
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Button(onClick = {
                                onUpdatePlayers(nextBatter.ifBlank { null }, nextBowler.ifBlank { null }, state.status)
                                nextBatter = ""
                                nextBowler = ""
                            }) { Text("Apply Players") }
                            OutlinedButton(onClick = {
                                onUpdatePlayers(null, null, MatchStatus.COMPLETED.name)
                            }) { Text("End Match") }
                        }
                    }
                }
            }
        }
    }
}
