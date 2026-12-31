package com.usman.cricketscorecard.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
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
import com.usman.cricketscorecard.model.*
import java.util.Locale

private val StadiumBg = Color(0xFF05261C)
private val StadiumDark = Color(0xFF02120D)
private val EmeraldCard = Color(0xFF0D4E39)
private val Gold = Color(0xFFF59E0B)
private val GoldLight = Color(0xFFFDE68A)
private val SurfaceSoft = Color(0xFFF1F7F4)

data class MatchDraft(
    val eventName: String = "",
    val tournamentStage: String = "",
    val battingTeam: String = "",
    val bowlingTeam: String = "",
    val tossWonBy: String = "",
    val venue: String = "",
    val matchType: MatchType = MatchType.TOURNAMENT,
    val overs: String = "20",
    val isFinal: Boolean = false
)

@Composable
fun RoleHomeScreen(
    matches: List<MatchState>,
    isSyncing: Boolean,
    onOpenLive: () -> Unit,
    onStartNewMatch: () -> Unit,
    onOpenScorecard: () -> Unit,
    onResumeMatch: () -> Unit,
    onLoadHistory: () -> Unit,
    onOpenPointsTable: () -> Unit,
    onManageTeams: () -> Unit
) {
    val liveMatches = matches.filter { it.status == MatchStatus.LIVE.name }
    val completedCount = matches.count { it.status == MatchStatus.COMPLETED.name }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(StadiumBg, StadiumDark)))
            .padding(horizontal = 18.dp, vertical = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = EmeraldCard,
            border = BorderStroke(1.8.dp, Gold),
            modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp)
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 18.dp, vertical = 14.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text("LIVE CRICKET STADIUM", color = Gold, fontWeight = FontWeight.ExtraBold, style = MaterialTheme.typography.titleMedium)
                Text("SCORECARD • NRR • ARCHIVE", color = GoldLight, style = MaterialTheme.typography.labelMedium)
                Spacer(Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    AssistChip(onClick = onOpenLive, label = { Text("LIVE: ${liveMatches.size}") })
                    AssistChip(onClick = onLoadHistory, label = { Text("SAVED: $completedCount") })
                }
                if (isSyncing) {
                    Text("Syncing live matches...", color = Color.White.copy(alpha = 0.75f), style = MaterialTheme.typography.labelSmall)
                }
            }
        }

        val items = listOf(
            "LIVE MATCHES & SCOREBOARD" to onOpenLive,
            "START NEW MATCH (ANY OVERS)" to onStartNewMatch,
            "SCORER CONSOLE" to onOpenScorecard,
            "POINTS TABLE & NRR" to onOpenPointsTable,
            "RESUME LIVE MATCH" to onResumeMatch,
            "MATCH ARCHIVE / HISTORY" to onLoadHistory,
            "TEAMS & SETUP" to onManageTeams
        )

        Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            items.forEachIndexed { idx, (label, action) ->
                val highlight = idx in listOf(0, 1, 3)
                OutlinedButton(
                    onClick = action,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.5.dp, if (highlight) Gold else Color.White.copy(alpha = 0.45f)),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = if (highlight) Gold.copy(alpha = 0.16f) else EmeraldCard.copy(alpha = 0.55f),
                        contentColor = if (highlight) GoldLight else Color.White
                    ),
                    modifier = Modifier.fillMaxWidth().height(48.dp)
                ) {
                    Text(label, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
fun MatchDetailsScreen(
    draft: MatchDraft,
    onDraftChange: (MatchDraft) -> Unit,
    onBack: () -> Unit,
    onNext: () -> Unit
) {
    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = EmeraldCard,
        unfocusedBorderColor = Color(0xFF94A3B8),
        focusedLabelColor = EmeraldCard,
        focusedContainerColor = Color.White,
        unfocusedContainerColor = Color.White
    )

    Column(modifier = Modifier.fillMaxSize().background(SurfaceSoft)) {
        Surface(color = StadiumBg, modifier = Modifier.fillMaxWidth()) {
            Row(modifier = Modifier.padding(horizontal = 12.dp, vertical = 14.dp), verticalAlignment = Alignment.CenterVertically) {
                TextButton(onClick = onBack) { Text("Back", color = Gold, fontWeight = FontWeight.Bold) }
                Text("Match Setup", color = Color.White, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            }
        }

        Column(modifier = Modifier.weight(1f).padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(draft.eventName, { onDraftChange(draft.copy(eventName = it)) }, label = { Text("League / Tournament") }, colors = fieldColors, modifier = Modifier.fillMaxWidth(), singleLine = true)
            OutlinedTextField(draft.tournamentStage, { onDraftChange(draft.copy(tournamentStage = it)) }, label = { Text("Match Label / Stage") }, colors = fieldColors, modifier = Modifier.fillMaxWidth(), singleLine = true)
            OutlinedTextField(draft.battingTeam, { onDraftChange(draft.copy(battingTeam = it)) }, label = { Text("Team A (1st Batting)") }, colors = fieldColors, modifier = Modifier.fillMaxWidth(), singleLine = true)
            OutlinedTextField(draft.bowlingTeam, { onDraftChange(draft.copy(bowlingTeam = it)) }, label = { Text("Team B (2nd Batting)") }, colors = fieldColors, modifier = Modifier.fillMaxWidth(), singleLine = true)
            OutlinedTextField(draft.tossWonBy, { onDraftChange(draft.copy(tossWonBy = it)) }, label = { Text("Toss Won By") }, colors = fieldColors, modifier = Modifier.fillMaxWidth(), singleLine = true)
            OutlinedTextField(draft.venue, { onDraftChange(draft.copy(venue = it)) }, label = { Text("Venue") }, colors = fieldColors, modifier = Modifier.fillMaxWidth(), singleLine = true)

            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
                MatchType.entries.forEach { t ->
                    FilterChip(selected = draft.matchType == t, onClick = { onDraftChange(draft.copy(matchType = t)) }, label = { Text(t.label) })
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
                listOf(5, 10, 20, 50).forEach { preset ->
                    FilterChip(selected = draft.overs == preset.toString(), onClick = { onDraftChange(draft.copy(overs = preset.toString())) }, label = { Text("$preset Ov") })
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(draft.overs, { onDraftChange(draft.copy(overs = it)) }, label = { Text("Overs (Custom)") }, colors = fieldColors, modifier = Modifier.weight(1f), singleLine = true)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = draft.isFinal, onCheckedChange = { onDraftChange(draft.copy(isFinal = it)) })
                    Text("Final", color = StadiumBg, fontWeight = FontWeight.SemiBold)
                }
            }

            Spacer(Modifier.weight(1f))
            Button(
                onClick = onNext,
                shape = RoundedCornerShape(10.dp),
                colors = ButtonDefaults.buttonColors(containerColor = StadiumBg, contentColor = Gold),
                modifier = Modifier.fillMaxWidth().height(50.dp)
            ) { Text("NEXT: PLAYERS XI", fontWeight = FontWeight.Bold) }
        }
    }
}

@Composable
fun PlayersSetupScreen(
    battingTeam: String,
    bowlingTeam: String,
    onBack: () -> Unit,
    onStartMatch: (striker: String, nonStriker: String, bowler: String) -> Unit
) {
    var striker by remember { mutableStateOf("") }
    var nonStriker by remember { mutableStateOf("") }
    var bowler by remember { mutableStateOf("") }

    Column(modifier = Modifier.fillMaxSize().background(SurfaceSoft)) {
        Surface(color = StadiumBg, modifier = Modifier.fillMaxWidth()) {
            Row(modifier = Modifier.padding(horizontal = 12.dp, vertical = 14.dp), verticalAlignment = Alignment.CenterVertically) {
                TextButton(onClick = onBack) { Text("Back", color = Gold, fontWeight = FontWeight.Bold) }
                Text("Opening Players", color = Color.White, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            }
        }
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text("$battingTeam Openers", color = StadiumBg, fontWeight = FontWeight.Bold)
            OutlinedTextField(striker, { striker = it }, label = { Text("Striker (Facing)") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
            OutlinedTextField(nonStriker, { nonStriker = it }, label = { Text("Non-Striker") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
            Text("$bowlingTeam Opening Bowler", color = StadiumBg, fontWeight = FontWeight.Bold)
            OutlinedTextField(bowler, { bowler = it }, label = { Text("Bowler Name") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
            Button(
                onClick = {
                    onStartMatch(
                        striker.trim().ifEmpty { "Batter 1" },
                        nonStriker.trim().ifEmpty { "Batter 2" },
                        bowler.trim().ifEmpty { "Bowler 1" }
                    )
                },
                shape = RoundedCornerShape(10.dp),
                colors = ButtonDefaults.buttonColors(containerColor = StadiumBg, contentColor = Gold),
                modifier = Modifier.fillMaxWidth().height(50.dp)
            ) { Text("START LIVE MATCH", fontWeight = FontWeight.Bold) }
        }
    }
}

@Composable
fun ViewerMatchesScreen(
    matches: List<MatchState>,
    isSyncing: Boolean,
    initialFilter: String = "ALL",
    onBack: () -> Unit,
    onOpenScorecard: (MatchState) -> Unit,
    onOpenPointsTable: () -> Unit
) {
    var filter by remember(initialFilter) { mutableStateOf(initialFilter) }
    val filtered = remember(matches, filter) {
        when (filter) {
            "LIVE" -> matches.filter { it.status == MatchStatus.LIVE.name }
            "COMPLETED" -> matches.filter { it.status == MatchStatus.COMPLETED.name }
            else -> matches
        }
    }

    Column(modifier = Modifier.fillMaxSize().background(SurfaceSoft)) {
        Surface(color = StadiumBg, modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Live & Saved Matches", color = Color.White, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                Row {
                    TextButton(onClick = onOpenPointsTable) { Text("Points", color = Gold, fontWeight = FontWeight.Bold) }
                    TextButton(onClick = onBack) { Text("Home", color = Color.White) }
                }
            }
        }

        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf("ALL", "LIVE", "COMPLETED").forEach { tab ->
                    FilterChip(selected = filter == tab, onClick = { filter = tab }, label = { Text(tab) })
                }
            }

            if (filtered.isEmpty()) {
                Card(shape = RoundedCornerShape(12.dp)) {
                    Text(
                        if (isSyncing) "Loading matches from Firebase..." else "Is filter mein abhi koi match nahi hai.",
                        modifier = Modifier.padding(16.dp)
                    )
                }
            } else {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(filtered, key = { it.matchId }) { m ->
                        val isLive = m.status == MatchStatus.LIVE.name
                        Card(
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(if (isLive) 1.6.dp else 1.dp, if (isLive) Gold else StadiumBg.copy(alpha = 0.2f)),
                            modifier = Modifier.fillMaxWidth().clickable { onOpenScorecard(m) }
                        ) {
                            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    if (isLive) Box(Modifier.size(8.dp).background(Color(0xFFEF4444), CircleShape))
                                    Text(
                                        "${m.eventName.ifBlank { "League" }} • Inn ${m.inningsNumber} • ${if (m.isFinal) "FINAL " else ""}${m.status}",
                                        color = EmeraldCard,
                                        fontWeight = FontWeight.Bold,
                                        style = MaterialTheme.typography.labelMedium
                                    )
                                }
                                Text("${m.teamA} vs ${m.teamB}", fontWeight = FontWeight.ExtraBold, style = MaterialTheme.typography.titleMedium)
                                Text("${m.battingTeam}: ${m.runs}/${m.wickets} (${m.oversText}/${m.totalOversLimit} ov)", fontWeight = FontWeight.SemiBold)
                                if (m.resultSummary.isNotBlank()) {
                                    Text(m.resultSummary, color = Gold, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodySmall)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun PointsTableScreen(
    matches: List<MatchState>,
    onBack: () -> Unit
) {
    val leagues = remember(matches) {
        listOf("ALL LEAGUES") + matches.map { it.eventName.ifBlank { "League" } }.distinct()
    }
    var selectedLeague by remember { mutableStateOf("ALL LEAGUES") }
    val standings = remember(matches, selectedLeague) {
        LeagueCalculator.buildStandings(matches, if (selectedLeague == "ALL LEAGUES") null else selectedLeague)
    }

    Column(modifier = Modifier.fillMaxSize().background(SurfaceSoft)) {
        Surface(color = StadiumBg, modifier = Modifier.fillMaxWidth()) {
            Row(modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("Points Table & NRR", color = Color.White, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                TextButton(onClick = onBack) { Text("Home", color = Gold, fontWeight = FontWeight.Bold) }
            }
        }
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
                leagues.forEach { lg ->
                    FilterChip(selected = selectedLeague == lg, onClick = { selectedLeague = lg }, label = { Text(lg) })
                }
            }
            Surface(color = StadiumBg, shape = RoundedCornerShape(10.dp), modifier = Modifier.fillMaxWidth()) {
                Row(modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)) {
                    Text("TEAM", color = Gold, fontWeight = FontWeight.Bold, modifier = Modifier.weight(2.2f))
                    Text("P", color = Color.White, modifier = Modifier.weight(0.6f))
                    Text("W", color = Color.White, modifier = Modifier.weight(0.6f))
                    Text("L", color = Color.White, modifier = Modifier.weight(0.6f))
                    Text("PTS", color = Gold, fontWeight = FontWeight.Bold, modifier = Modifier.weight(0.8f))
                    Text("NRR", color = Color.White, modifier = Modifier.weight(1.1f))
                }
            }
            LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                items(standings) { row ->
                    Card(shape = RoundedCornerShape(10.dp)) {
                        Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 10.dp)) {
                            Text(row.teamName, fontWeight = FontWeight.Bold, modifier = Modifier.weight(2.2f))
                            Text("${row.played}", modifier = Modifier.weight(0.6f))
                            Text("${row.won}", modifier = Modifier.weight(0.6f))
                            Text("${row.lost}", modifier = Modifier.weight(0.6f))
                            Text("${row.points}", fontWeight = FontWeight.ExtraBold, color = EmeraldCard, modifier = Modifier.weight(0.8f))
                            Text(String.format(Locale.US, "%+.2f", row.nrr), modifier = Modifier.weight(1.1f))
                        }
                    }
                }
            }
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
    onUpdatePlayers: (nextBatter: String?, nextBowler: String?, status: String, switchInnings: Boolean) -> Unit
) {
    var extraMode by remember { mutableStateOf("NORMAL") }
    var nextBatter by remember { mutableStateOf("") }
    var nextBowler by remember { mutableStateOf("") }
    var showPlayerDialog by remember { mutableStateOf(false) }
    var viewTab by remember { mutableStateOf("LIVE") }

    Column(modifier = Modifier.fillMaxSize().background(SurfaceSoft)) {
        Surface(color = StadiumBg, modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    TextButton(onClick = onBack) { Text("Back", color = Gold, fontWeight = FontWeight.Bold) }
                    Text("${state.battingTeam} • Inn ${state.inningsNumber} • ${state.status}", color = Color.White, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleSmall)
                }
                if (isScorer) {
                    TextButton(onClick = { showPlayerDialog = true }) { Text("Players", color = Gold) }
                }
            }
        }

        LazyColumn(modifier = Modifier.weight(1f).padding(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = StadiumBg, contentColor = Color.White),
                    border = BorderStroke(1.4.dp, Gold),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("${state.eventName.ifBlank { "Match" }} • ${state.teamA} vs ${state.teamB}", color = Gold, fontWeight = FontWeight.Bold)
                        Text("${state.battingTeam}: ${state.runs}/${state.wickets} (${state.oversText}/${state.totalOversLimit} ov)", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.ExtraBold)
                        if (state.inningsNumber >= 2 && state.targetRuns > 0) {
                            Text("1st Inn: ${state.innings1BattingTeam} ${state.innings1Runs}  •  Target: ${state.targetRuns}", color = GoldLight, style = MaterialTheme.typography.bodySmall)
                        }
                        Text("CRR ${String.format(Locale.US, "%.2f", state.crr)}  •  RRR ${String.format(Locale.US, "%.2f", state.rrr)}  •  Extras ${state.extras}", style = MaterialTheme.typography.bodySmall)
                        if (state.resultSummary.isNotBlank()) {
                            Text(state.resultSummary, color = Gold, fontWeight = FontWeight.ExtraBold)
                        }
                    }
                }
            }

            item {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("LIVE" to "Scorecard", "OVERS" to "Overs (${state.overHistory.size})", "FULL" to "All Stats").forEach { (key, title) ->
                        FilterChip(selected = viewTab == key, onClick = { viewTab = key }, label = { Text(title) })
                    }
                }
            }

            if (viewTab == "OVERS") {
                if (state.overHistory.isEmpty()) {
                    item { Text("Abhi koi over complete nahi hua.") }
                } else {
                    items(state.overHistory.reversed()) { ov ->
                        Card(shape = RoundedCornerShape(12.dp)) {
                            Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Text("Inn ${ov.inningsNumber} • Over ${ov.overNumber} • ${ov.bowlerName}", fontWeight = FontWeight.Bold, color = EmeraldCard)
                                Text("Runs: ${ov.runsInOver}  •  Wkts: ${ov.wicketsInOver}  •  Balls: ${ov.balls.joinToString(" ")}")
                            }
                        }
                    }
                }
            } else {
                item {
                    Text("Batting", fontWeight = FontWeight.Bold, color = StadiumBg)
                    val list = if (viewTab == "FULL") state.batters.values.toList() else state.batters.values.toList().takeLast(4)
                    list.forEach { p ->
                        val mark = if (p.name == state.strikerName) "● " else if (p.name == state.nonStrikerName) "○ " else ""
                        val statusTag = if (p.isOut) " (out: ${p.outReason})" else if (p.isRetiredHurt) " (RH)" else ""
                        Row(Modifier.fillMaxWidth().padding(vertical = 2.dp)) {
                            Text("$mark${p.name}$statusTag", Modifier.weight(2.4f), maxLines = 1)
                            Text("${p.runs}(${p.balls})", Modifier.weight(1f))
                            Text("${p.fours}x4 ${p.sixes}x6", Modifier.weight(1.1f))
                            Text("SR ${String.format(Locale.US, "%.1f", p.strikeRate)}", Modifier.weight(1f))
                        }
                    }
                }

                item {
                    Text("Bowling", fontWeight = FontWeight.Bold, color = StadiumBg)
                    val list = if (viewTab == "FULL") state.bowlers.values.toList() else state.bowlers.values.toList().takeLast(3)
                    list.forEach { b ->
                        val mark = if (b.name == state.bowlerName) "* " else ""
                        Row(Modifier.fillMaxWidth().padding(vertical = 2.dp)) {
                            Text("$mark${b.name}", Modifier.weight(2.2f), maxLines = 1)
                            Text("O:${b.oversText}", Modifier.weight(0.9f))
                            Text("R:${b.runsConceded} W:${b.wickets}", Modifier.weight(1.3f))
                            Text("Eco ${String.format(Locale.US, "%.2f", b.economy)}", Modifier.weight(1.1f))
                        }
                    }
                }

                item {
                    Text("Current Over: ${state.currentOverBalls.joinToString(" ").ifEmpty { "-" }} (${state.currentOverRuns} runs)", fontWeight = FontWeight.SemiBold)
                }
            }
        }

        if (isScorer && state.status != MatchStatus.COMPLETED.name) {
            val padShape = RoundedCornerShape(8.dp)
            Column(modifier = Modifier.fillMaxWidth().padding(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                    listOf("7", "5", "6", "4", "1").forEach { label ->
                        val r = label.toInt()
                        val bg = when (r) {
                            6 -> StadiumBg
                            4 -> Color(0xFF65A30D)
                            else -> Color(0xFF64748B)
                        }
                        Button(
                            onClick = { onEvent(makeEvent(extraMode, r)); extraMode = "NORMAL" },
                            shape = padShape,
                            colors = ButtonDefaults.buttonColors(containerColor = bg, contentColor = Color.White),
                            modifier = Modifier.weight(1f).height(46.dp),
                            contentPadding = PaddingValues(0.dp)
                        ) { Text(label, fontWeight = FontWeight.Bold) }
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                    Button(
                        onClick = { onEvent(BallEvent(isWicket = true, nextBatterName = nextBatter.ifBlank { null })) },
                        shape = padShape,
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFEF4444), contentColor = Color.White),
                        modifier = Modifier.weight(1f).height(46.dp),
                        contentPadding = PaddingValues(0.dp)
                    ) { Text("W", fontWeight = FontWeight.Bold) }

                    listOf("3", "2", "0").forEach { label ->
                        val r = label.toInt()
                        Button(
                            onClick = { onEvent(makeEvent(extraMode, r)); extraMode = "NORMAL" },
                            shape = padShape,
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF64748B), contentColor = Color.White),
                            modifier = Modifier.weight(1f).height(46.dp),
                            contentPadding = PaddingValues(0.dp)
                        ) { Text(label, fontWeight = FontWeight.Bold) }
                    }

                    Button(
                        onClick = onSwapStrike,
                        shape = padShape,
                        colors = ButtonDefaults.buttonColors(containerColor = StadiumBg, contentColor = Gold),
                        modifier = Modifier.weight(1f).height(46.dp),
                        contentPadding = PaddingValues(0.dp)
                    ) { Text("SWAP", fontWeight = FontWeight.Bold) }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                    Button(
                        onClick = onUndo,
                        enabled = canUndo,
                        shape = padShape,
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF475569), contentColor = Color.White),
                        modifier = Modifier.weight(1f).height(46.dp),
                        contentPadding = PaddingValues(0.dp)
                    ) { Text("UNDO", fontWeight = FontWeight.Bold) }

                    listOf("LB", "B", "NB", "WD").forEach { mode ->
                        val selected = extraMode == mode
                        Button(
                            onClick = { extraMode = if (selected) "NORMAL" else mode },
                            shape = padShape,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (selected) Gold else if (mode == "NB") Color(0xFFEF4444) else Color(0xFF94A3B8),
                                contentColor = Color.White
                            ),
                            modifier = Modifier.weight(1f).height(46.dp),
                            contentPadding = PaddingValues(0.dp)
                        ) { Text(mode, fontWeight = FontWeight.Bold) }
                    }
                }
            }
        }
    }

    if (showPlayerDialog) {
        AlertDialog(
            onDismissRequest = { showPlayerDialog = false },
            title = { Text("Players & Innings") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(nextBatter, { nextBatter = it }, label = { Text("Next Batter") }, singleLine = true)
                    OutlinedTextField(nextBowler, { nextBowler = it }, label = { Text("Next Bowler") }, singleLine = true)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = {
                            onUpdatePlayers(null, null, MatchStatus.LIVE.name, true)
                            showPlayerDialog = false
                        }) { Text("2nd Innings") }
                        OutlinedButton(onClick = {
                            onUpdatePlayers(null, null, MatchStatus.COMPLETED.name, false)
                            showPlayerDialog = false
                        }) { Text("Finish Match") }
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    onUpdatePlayers(nextBatter.ifBlank { null }, nextBowler.ifBlank { null }, state.status, false)
                    nextBatter = ""
                    nextBowler = ""
                    showPlayerDialog = false
                }) { Text("Apply") }
            }
        )
    }
}

private fun makeEvent(extraMode: String, runs: Int): BallEvent = when (extraMode) {
    "WD" -> BallEvent(runsOffBat = runs, isWide = true)
    "NB" -> BallEvent(runsOffBat = runs, isNoBall = true)
    "LB" -> BallEvent(runsOffBat = runs, isLegBye = true)
    "B" -> BallEvent(runsOffBat = runs, isBye = true)
    else -> BallEvent(runsOffBat = runs)
}
