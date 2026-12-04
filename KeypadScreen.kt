package com.kanhaiya.liquidglassdialer

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Backspace
import androidx.compose.material.icons.filled.Call
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

// T9 keypad — har digit ke saath uske akshar (2=ABC ... 9=WXYZ, 0=+)
private val KEYS = listOf(
    "1" to "", "2" to "ABC", "3" to "DEF",
    "4" to "GHI", "5" to "JKL", "6" to "MNO",
    "7" to "PQRS", "8" to "TUV", "9" to "WXYZ",
    "*" to "", "0" to "+", "#" to ""
)

@Composable
fun KeypadScreen(
    number: String,
    onNumberChange: (String) -> Unit,
    settings: AppSettings,
    theme: StyleTheme,
    dark: Boolean,
    contacts: List<Contact> = emptyList(),
    onSelectContact: (Contact) -> Unit = {},
    onCallContact: (Contact) -> Unit = {},
    onCall: () -> Unit
) {
    val context = LocalContext.current
    val textColor = if (dark) Color.White else Color(0xFF111827)

    // T9 suggestions — har digit dabte hi dobara bante hain
    val t9Matches = remember(number, contacts, settings.t9Search) {
        if (settings.t9Search) t9Search(contacts, number, limit = 5) else emptyList()
    }
    val topMatch = t9Matches.firstOrNull()?.contact

    Column(
        Modifier.fillMaxSize().padding(horizontal = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(Modifier.height(20.dp))
        Text(
            number.ifEmpty { " " },
            fontSize = 38.sp, fontWeight = FontWeight.Medium, color = textColor,
            maxLines = 1
        )
        when {
            number.isNotEmpty() && topMatch != null ->
                Text(topMatch.name, fontSize = 15.sp, fontWeight = FontWeight.SemiBold,
                    color = theme.callGreen, maxLines = 1)
            number.isNotEmpty() ->
                Text("Koi T9 match nahi mila", fontSize = 13.sp,
                    color = textColor.copy(alpha = 0.5f), maxLines = 1)
            settings.t9Search ->
                Text("T9 Smart Dial — naam ke digits dabao, contact aa jayega",
                    fontSize = 12.sp, color = textColor.copy(alpha = 0.5f), maxLines = 1)
            else -> Text(" ", fontSize = 13.sp)
        }
        Spacer(Modifier.height(4.dp))
        if (number.isNotEmpty()) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                TextButton(onClick = {
                    Haptics.tick(context, settings.hapticFeedback)
                    onNumberChange("")
                }) { Text("Clear", color = textColor.copy(alpha = 0.65f), fontSize = 13.sp) }
                IconButton(onClick = {
                    Haptics.tick(context, settings.hapticFeedback)
                    onNumberChange(number.dropLast(1))
                }) {
                    Icon(Icons.Filled.Backspace, "Delete", tint = textColor.copy(alpha = 0.7f))
                }
            }
        } else Spacer(Modifier.height(48.dp))

        // ---- T9 Suggestions (keypad ke upar) ----
        if (settings.t9Search && number.isNotEmpty() && t9Matches.isNotEmpty()) {
            LazyColumn(
                Modifier.fillMaxWidth().heightIn(max = 168.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                items(t9Matches, key = { it.contact.id }) { match ->
                    T9SuggestionRow(
                        match = match, theme = theme, settings = settings, dark = dark,
                        onSelect = {
                            Haptics.tick(context, settings.hapticFeedback)
                            onSelectContact(match.contact)
                        },
                        onCallDirect = {
                            Haptics.tick(context, settings.hapticFeedback, 30)
                            onCallContact(match.contact)
                        }
                    )
                }
            }
            Spacer(Modifier.height(6.dp))
            Text("Suggestion par tap = number bharo  •  Call icon = seedha call",
                fontSize = 11.sp, color = textColor.copy(alpha = 0.45f))
        }

        Spacer(Modifier.weight(1f))

        // Keypad grid — T9 aksharon ke saath bade gol liquid-glass keys
        KEYS.chunked(3).forEach { row ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                row.forEach { (digit, letters) ->
                    DialKey(digit, letters, theme, settings, dark,
                        onClick = {
                            Haptics.tick(context, settings.hapticFeedback)
                            onNumberChange(number + digit)
                        },
                        onLongClick = {
                            Haptics.tick(context, settings.hapticFeedback, 40)
                            if (digit == "0") onNumberChange(number + "+")
                            else onNumberChange(number + digit)
                        }
                    )
                }
            }
            Spacer(Modifier.height(10.dp))
        }

        Spacer(Modifier.height(8.dp))
        Box(
            Modifier.size(72.dp)
                .liquidFloat(settings.liquidGlass)
                .pressStretch(settings.bouncyEffect, settings.stretchEffect)
                .liquidGlass(theme.keyShape, dark, 0.9f),
            contentAlignment = Alignment.Center
        ) {
            Box(
                Modifier.fillMaxSize()
                    .clickable { Haptics.tick(context, settings.hapticFeedback, 30); onCall() },
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Filled.Call, "Call", tint = theme.callGreen, modifier = Modifier.size(34.dp))
            }
        }
        val topIsNameMatch = t9Matches.firstOrNull()?.matchedBy == T9MatchBy.NAME_WORD_START ||
            t9Matches.firstOrNull()?.matchedBy == T9MatchBy.NAME_CONTAINS
        if (topMatch != null && settings.t9Search && topIsNameMatch) {
            Spacer(Modifier.height(4.dp))
            Text("Call = ${topMatch.name} ko lagegi", fontSize = 11.sp,
                color = textColor.copy(alpha = 0.5f))
        }
        Spacer(Modifier.height(110.dp))
    }
}

@Composable
private fun T9SuggestionRow(
    match: T9Match,
    theme: StyleTheme,
    settings: AppSettings,
    dark: Boolean,
    onSelect: () -> Unit,
    onCallDirect: () -> Unit
) {
    val tc = if (dark) Color.White else Color(0xFF111827)
    val c = match.contact
    Row(
        Modifier.fillMaxWidth()
            .liquidFloat(settings.liquidGlass)
            .liquidGlass(RoundedCornerShape(18.dp), dark, 0.4f)
            .clickable { onSelect() }
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        ContactAvatar(c.name, c.number, c.photoUri, 40.dp, dark)
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Text(
                buildAnnotatedString {
                    val name = c.name
                    val start = match.nameMatchStart
                    val len = match.nameMatchLength
                    if (start >= 0 && len > 0 && start + len <= name.length) {
                        append(name.substring(0, start))
                        withStyle(SpanStyle(color = theme.callGreen, fontWeight = FontWeight.Bold)) {
                            append(name.substring(start, start + len))
                        }
                        append(name.substring(start + len))
                    } else append(name)
                },
                color = tc, fontWeight = FontWeight.Medium, fontSize = 15.sp, maxLines = 1
            )
            Text(
                when (match.matchedBy) {
                    T9MatchBy.NUMBER_START, T9MatchBy.NUMBER_CONTAINS -> c.number
                    else -> "${c.number}  •  T9 naam match"
                },
                color = tc.copy(alpha = 0.6f), fontSize = 12.sp, maxLines = 1
            )
        }
        if (c.favourite) Text("★", color = Color(0xFFF59E0B), fontSize = 14.sp)
        Spacer(Modifier.width(6.dp))
        IconButton(onClick = onCallDirect) {
            Icon(Icons.Filled.Call, "Seedha call karo", tint = theme.callGreen)
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun DialKey(
    digit: String, letters: String, theme: StyleTheme,
    settings: AppSettings, dark: Boolean,
    onClick: () -> Unit, onLongClick: () -> Unit = onClick
) {
    val textColor = if (dark) Color.White else Color(0xFF111827)
    Box(
        Modifier.size(width = 76.dp, height = 76.dp)
            .liquidFloat(settings.liquidGlass)
            .pressStretch(settings.bouncyEffect, settings.stretchEffect)
            .liquidGlass(theme.keyShape, dark, theme.glassAlpha)
            .combinedClickable(onClick = onClick, onLongClick = onLongClick),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(digit, fontSize = 28.sp, fontWeight = FontWeight.Medium, color = textColor)
            if (letters.isNotEmpty())
                Text(letters, fontSize = 9.sp, letterSpacing = 2.sp,
                    color = textColor.copy(alpha = 0.55f))
        }
    }
}
