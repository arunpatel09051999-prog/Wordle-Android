package com.patel.wordle

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.time.LocalDate
import java.security.MessageDigest

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val valid = assets.open("words.txt").bufferedReader().readLines().toSet()
        val answers = assets.open("answers.txt").bufferedReader().readLines()
        setContent { WordleScreen(valid, answers) }
    }
}

private val Green = Color(0xFF538D4E)
private val Yellow = Color(0xFFB59F3B)
private val Gray = Color(0xFF787C7E)
private val Dark = Color(0xFF121213)
private val Key = Color(0xFF818384)

@Composable
fun WordleScreen(valid: Set<String>, answers: List<String>) {
    var target by remember { mutableStateOf(dailyAnswer(answers, LocalDate.now(), 0)) }
    var guesses by remember { mutableStateOf(listOf<String>()) }
    var current by remember { mutableStateOf("") }
    var message by remember { mutableStateOf("Guess the 5-letter word") }
    var finished by remember { mutableStateOf(false) }
    var hardReset by remember { mutableIntStateOf(0) }
    val colors = remember(guesses, target, hardReset) {
        val map = mutableMapOf<Char, Int>()
        guesses.forEach { word -> word.forEachIndexed { i, c ->
            val state = if (target[i] == c) 2 else if (c in target) 1 else 0
            if (state > (map[c] ?: -1)) map[c] = state
        } }
        map
    }
    fun submit() {
        if (finished) return
        if (current.length != 5) { message = "Enter 5 letters"; return }
        val word = current.lowercase()
        if (word !in valid) { message = "Not in word list"; return }
        guesses = guesses + current
        current = ""
        if (word.uppercase() == target) { message = "Brilliant! You got it."; finished = true }
        else if (guesses.size == 6) { message = "The word was $target"; finished = true }
        else message = "${6 - guesses.size} guesses remaining"
    }
    Column(Modifier.fillMaxSize().background(Dark).padding(horizontal = 16.dp, vertical = 10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text("WORDLE", color = Color.White, fontSize = 27.sp, fontWeight = FontWeight.Black, letterSpacing = 2.sp)
            Text("BY PATEL", color = Color.LightGray, fontSize = 12.sp, fontWeight = FontWeight.Bold)
        }
        HorizontalDivider(color = Gray, modifier = Modifier.padding(top = 10.dp, bottom = 12.dp))
        Text(message, color = Color.White, fontSize = 14.sp, modifier = Modifier.padding(bottom = 12.dp))
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            for (r in 0 until 6) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    for (c in 0 until 5) {
                        val letter = when {
                            r < guesses.size -> guesses[r][c].toString()
                            r == guesses.size && c < current.length -> current[c].toString()
                            else -> ""
                        }
                        val state = if (r < guesses.size) {
                            val g = guesses[r]
                            when { target[c] == g[c] -> 2; g[c] in target -> 1; else -> 0 }
                        } else -1
                        val bg = when(state) { 2 -> Green; 1 -> Yellow; 0 -> Gray; else -> Dark }
                        Box(Modifier.size(53.dp).background(bg, RoundedCornerShape(4.dp)).border(2.dp, if(state < 0 && letter.isNotEmpty()) Key else if(state < 0) Gray else bg, RoundedCornerShape(4.dp)), contentAlignment = Alignment.Center) {
                            Text(letter, color = Color.White, fontSize = 25.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
        Spacer(Modifier.weight(1f))
        val rows = listOf("QWERTYUIOP", "ASDFGHJKL", "ZXCVBNM")
        rows.forEachIndexed { index, row ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
                if (index == 2) KeyButton("⌫", Key, Modifier.weight(1.35f)) { if (!finished && current.isNotEmpty()) current = current.dropLast(1) }
                row.forEach { ch ->
                    val state = colors[ch.lowercaseChar()] ?: -1
                    val color = when(state) { 2 -> Green; 1 -> Yellow; 0 -> Gray; else -> Key }
                    KeyButton(ch.toString(), color, Modifier.weight(1f)) { if (!finished && current.length < 5) current += ch }
                }
                if (index == 2) KeyButton("ENTER", Green, Modifier.weight(1.6f)) { submit() }
            }
            Spacer(Modifier.height(7.dp))
        }
        if (finished) {
            Button(onClick = {
                guesses = emptyList(); current = ""; finished = false
                target = dailyAnswer(answers, LocalDate.now(), ++hardReset)
                message = "New game. Good luck!"
            }, colors = ButtonDefaults.buttonColors(containerColor = Green)) { Text("NEW GAME") }
        }
        Spacer(Modifier.height(12.dp))
        Text("A new daily word. Six chances.", color = Gray, fontSize = 11.sp)
    }
}

@Composable
private fun KeyButton(label: String, color: Color, modifier: Modifier, onClick: () -> Unit) {
    Box(modifier.padding(horizontal = 2.dp).height(48.dp).background(color, RoundedCornerShape(5.dp)).clickable { onClick() }, contentAlignment = Alignment.Center) {
        Text(label, color = Color.White, fontSize = if(label.length > 1) 11.sp else 15.sp, fontWeight = FontWeight.Bold)
    }
}

private fun dailyAnswer(answers: List<String>, date: LocalDate, gameNumber: Int): String {
    val seed = "wordle-by-patel-v2|$date|$gameNumber"
    val digest = MessageDigest.getInstance("SHA-256").digest(seed.toByteArray(Charsets.UTF_8))
    val number = digest.take(8).fold(0L) { value, byte -> (value shl 8) or (byte.toLong() and 0xffL) }
    val index = java.lang.Long.remainderUnsigned(number, answers.size.toLong()).toInt()
    return answers[index].uppercase()
}
