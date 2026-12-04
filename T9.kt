package com.kanhaiya.liquidglassdialer

import java.text.Normalizer

/**
 * T9 Smart Dial — classic T9 predictive calling.
 *
 * Keypad par har digit ke neeche akshar hote hain:
 *   2=ABC  3=DEF  4=GHI  5=JKL  6=MNO  7=PQRS  8=TUV  9=WXYZ
 *
 * User ko naam type nahi karna padta — naam ke aksharon wale
 * digits dabate hi matching contacts upar aa jaate hain.
 * Example: "Rahul" ke liye 7(R) 2(A) 4(H) 8(U) 5(L) -> 72485
 *          sirf "72" dabane par bhi Rahul dikhne lagega.
 * Saath me number se bhi match hota hai (number ka koi bhi hissa).
 */

val T9_LETTERS: Map<Char, String> = mapOf(
    '2' to "ABC", '3' to "DEF", '4' to "GHI", '5' to "JKL",
    '6' to "MNO", '7' to "PQRS", '8' to "TUV", '9' to "WXYZ",
    '0' to "+", '1' to ""
)

/** Ek akshar ko uski T9 digit me badlo (a/A -> 2, s/S -> 7). Akshar na ho to null. */
fun t9DigitFor(c: Char): Char? = when (c.uppercaseChar()) {
    in "ABC" -> '2'
    in "DEF" -> '3'
    in "GHI" -> '4'
    in "JKL" -> '5'
    in "MNO" -> '6'
    in "PQRS" -> '7'
    in "TUV" -> '8'
    in "WXYZ" -> '9'
    else -> null
}

/** Naam ko saaf karo: accents hatao (é -> e), sirf A-Z rakho. */
fun t9NormalizeName(name: String): String {
    val decomposed = Normalizer.normalize(name, Normalizer.Form.NFD)
    return decomposed.replace(Regex("\\p{Mn}+"), "").uppercase()
        .filter { it in 'A'..'Z' || it == ' ' }
}

/** Poore naam ki T9 digit-string. "Rahul Sharma" -> "72485742762" */
fun nameToT9(name: String): String =
    t9NormalizeName(name).mapNotNull { if (it == ' ') null else t9DigitFor(it) }
        .joinToString("")

/** Naam ke har shabd (word) ki alag T9 string — word ki shuruaat se match ke liye. */
fun nameWordsToT9(name: String): List<String> =
    t9NormalizeName(name).split(' ').filter { it.isNotBlank() }.map { word ->
        word.mapNotNull { t9DigitFor(it) }.joinToString("")
    }

enum class T9MatchBy { NAME_WORD_START, NAME_CONTAINS, NUMBER_START, NUMBER_CONTAINS }

data class T9Match(
    val contact: Contact,
    val score: Int,
    val matchedBy: T9MatchBy,
    /** Naam me match kahan se shuru hua (highlight ke liye), -1 = number match */
    val nameMatchStart: Int = -1,
    val nameMatchLength: Int = 0
)

/**
 * T9 search — query sirf digits honi chahiye (jaise "724").
 * Ranking (upar = behtar):
 *  1. Kisi shabd ki shuruaat query se ho (Rahul me "72" = Ra)  — sabse upar
 *  2. Number query se shuru ho
 *  3. Poora naam (bina space) query ko shuruaat me rakhe
 *  4. Naam ke beech me query aaye
 *  5. Number ke beech me query aaye
 * Favourite contacts ko har group me halka sa boost milta hai.
 */
fun t9Search(contacts: List<Contact>, rawQuery: String, limit: Int = 5): List<T9Match> {
    val query = rawQuery.filter { it.isDigit() }
    if (query.isEmpty()) return emptyList()
    // 1, 0, *, # par akshar nahi hote — tab sirf number matching kaam karegi
    val hasLetters = query.any { it in '2'..'9' }

    val out = ArrayList<T9Match>()
    for (c in contacts) {
        val favBoost = if (c.favourite) 5 else 0
        var best: T9Match? = null
        fun consider(m: T9Match) { if (best == null || m.score > best!!.score) best = m }

        if (hasLetters) {
            // Har shabd ki shuruaat se match?
            val words = t9NormalizeName(c.name).split(' ').filter { it.isNotBlank() }
            var charPos = 0
            for (word in words) {
                val wt9 = word.mapNotNull { t9DigitFor(it) }.joinToString("")
                if (wt9.startsWith(query)) {
                    consider(T9Match(c, 100 + favBoost, T9MatchBy.NAME_WORD_START, charPos, query.length))
                    break
                }
                charPos += word.length + 1 // +1 space ke liye
            }
            if (best == null) {
                val full = nameToT9(c.name)
                if (full.startsWith(query)) {
                    consider(T9Match(c, 80 + favBoost, T9MatchBy.NAME_CONTAINS, 0, query.length))
                } else {
                    val idx = full.indexOf(query)
                    if (idx >= 0) consider(T9Match(c, 60 + favBoost, T9MatchBy.NAME_CONTAINS, idx, query.length))
                }
            }
        }
        // Number matching — hamesha check karo
        val numDigits = c.number.filter { it.isDigit() }
        val norm = normalizePhone(c.number)
        when {
            numDigits.startsWith(query) || norm.startsWith(query) ->
                consider(T9Match(c, 90 + favBoost, T9MatchBy.NUMBER_START))
            numDigits.contains(query) || norm.contains(query) ->
                consider(T9Match(c, 40 + favBoost, T9MatchBy.NUMBER_CONTAINS))
        }
        best?.let { out.add(it) }
    }
    return out.sortedWith(
        compareByDescending<T9Match> { it.score }.thenBy { it.contact.name.lowercase() }
    ).take(limit)
}

/** Query ke liye sabse achha (top) T9 contact — Call dabane par naam dikhane ke liye. */
fun t9TopMatch(contacts: List<Contact>, query: String): Contact? =
    t9Search(contacts, query, limit = 1).firstOrNull()?.contact
