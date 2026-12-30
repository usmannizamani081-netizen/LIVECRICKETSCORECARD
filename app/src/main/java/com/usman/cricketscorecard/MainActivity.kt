package com.usman.cricketscorecard

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.*

private const val DB_URL = "https://cricket-live-scorecard-224be-default-rtdb.firebaseio.com"

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val auth = FirebaseAuth.getInstance()
        if (auth.currentUser == null) auth.signInAnonymously()

        setContent {
            MaterialTheme {
                LiveScoreApp(auth)
            }
        }
    }
}

@Composable
fun LiveScoreApp(auth: FirebaseAuth) {
    val db = remember { FirebaseDatabase.getInstance(DB_URL).reference.child("matches") }
    var matchCode by remember { mutableStateOf("") }
    var activeCode by remember { mutableStateOf<String?>(null) }

    var hostUid by remember { mutableStateOf("") }
    var runs by remember { mutableIntStateOf(0) }
    var wickets by remember { mutableIntStateOf(0) }
    var balls by remember { mutableIntStateOf(0) }

    val myUid = auth.currentUser?.uid ?: ""
    val isHost = activeCode != null && hostUid.isNotEmpty() && hostUid == myUid

    DisposableEffect(activeCode) {
        val code = activeCode ?: return@DisposableEffect onDispose {}
        val ref = db.child(code)
        val listener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                hostUid = snapshot.child("hostUid").getValue(String::class.java) ?: ""
                runs = snapshot.child("runs").getValue(Int::class.java) ?: 0
                wickets = snapshot.child("wickets").getValue(Int::class.java) ?: 0
                balls = snapshot.child("balls").getValue(Int::class.java) ?: 0
            }
            override fun onCancelled(error: DatabaseError) {}
        }
        ref.addValueEventListener(listener)
        onDispose { ref.removeEventListener(listener) }
    }

    fun pushScore(r: Int, w: Int, b: Int) {
        val code = activeCode ?: return
        if (!isHost) return
        db.child(code).updateChildren(mapOf("runs" to r, "wickets" to w, "balls" to b))
    }

    Column(
        modifier = Modifier.fillMaxSize().padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        if (activeCode == null) {
            Text("Live Cricket Scorecard", fontSize = 24.sp)
            Spacer(Modifier.height(16.dp))
            OutlinedTextField(
                value = matchCode,
                onValueChange = { matchCode = it.uppercase().trim() },
                label = { Text("Match Code (e.g. IND1)") }
            )
            Spacer(Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Button(onClick = {
                    val uid = auth.currentUser?.uid ?: return@Button
                    val code = matchCode.ifEmpty { (1000..9999).random().toString() }
                    db.child(code).setValue(mapOf("hostUid" to uid, "runs" to 0, "wickets" to 0, "balls" to 0))
                    activeCode = code
                }) { Text("Create Live") }

                Button(onClick = {
                    if (matchCode.isNotEmpty()) activeCode = matchCode
                }) { Text("Watch Live") }
            }
        } else {
            Text("Match: $activeCode", fontSize = 20.sp)
            Text(if (isHost) "Mode: Scorer (You)" else "Mode: Live Viewer", fontSize = 14.sp)
            Spacer(Modifier.height(12.dp))
            Text("$runs / $wickets", fontSize = 44.sp)
            Text("Overs: ${balls / 6}.${balls % 6}", fontSize = 20.sp)
            Spacer(Modifier.height(20.dp))

            if (isHost) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(onClick = { pushScore(runs + 1, wickets, balls + 1) }) { Text("+1") }
                    Button(onClick = { pushScore(runs + 4, wickets, balls + 1) }) { Text("4") }
                    Button(onClick = { pushScore(runs + 6, wickets, balls + 1) }) { Text("6") }
                }
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(onClick = { pushScore(runs, (wickets + 1).coerceAtMost(10), balls + 1) }) { Text("Wicket") }
                    Button(onClick = { pushScore(0, 0, 0) }) { Text("Reset") }
                }
            }
            Spacer(Modifier.height(16.dp))
            OutlinedButton(onClick = { activeCode = null }) { Text("Exit") }
        }
    }
}
