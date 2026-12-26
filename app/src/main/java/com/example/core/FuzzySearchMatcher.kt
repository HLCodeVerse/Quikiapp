package com.example.core

import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

/**
 * Phonetic + typo-tolerant + Hinglish search matcher for Quiki Android.
 * Understands severe misspellings like "chken", "kinen", "ciken", "kiken", "bryni",
 * "pnr", "nodls", "dudh", "bijli", "elctrsn", "plmbr" locally with zero latency.
 */
object FuzzySearchMatcher {

    private val synonyms: Map<String, List<String>> = mapOf(
        "biryani" to listOf("biriyani", "briyani", "beryani", "biriani", "bryni", "biryni", "birani", "dum", "pulao", "pulav"),
        "chicken" to listOf(
            "chiken", "chken", "chkn", "chikn", "ciken", "ckn", "chikan", "chckn", "chikin",
            "cheken", "chkin", "chk", "kinen", "kiken", "chikken", "chichen", "shiken",
            "murgh", "murg", "murga", "murgi", "nonveg", "kukuda"
        ),
        "mutton" to listOf("muton", "matton", "mtn", "muttn", "moton", "matan", "gosht", "lamb", "khashi", "khasi"),
        "dosa" to listOf("dossa", "dosha", "dsa", "dhosa", "doso", "dosai", "tiffin"),
        "idli" to listOf("idly", "edli", "idl", "idlee", "breakfast", "tiffin"),
        "vada" to listOf("wada", "bada", "meduvada", "bda", "vda", "bara", "tiffin"),
        "pakhala" to listOf("pakhla", "pakhal", "pokhala", "pkhl", "odia"),
        "chhena" to listOf("chena", "chenna", "chhenapoda", "chenapoda", "sweet", "mithai", "dessert"),
        "rasagola" to listOf("rasgulla", "rosogolla", "rasgolla", "rasgula", "sweet", "mithai", "dessert"),
        "roll" to listOf("rol", "rool", "wrap", "paratha", "pratha", "parata", "kathi", "frankie"),
        "paratha" to listOf("parata", "pratha", "parotha", "parotta", "prta", "roti"),
        "roti" to listOf("chappati", "chapati", "chpati", "phulka", "fulka", "naan", "nan"),
        "egg" to listOf("eg", "anda", "ande", "dim", "omelette", "omlet", "omlette", "omlete"),
        "paneer" to listOf("panir", "paner", "pnr", "panner", "panier", "panee", "pner", "cottage", "veg"),
        "noodles" to listOf("nodles", "noodle", "nodl", "noodl", "nudle", "nudles", "chowmein", "chowmin", "chawmin", "chomin", "hakka", "chinese", "maggi", "megi"),
        "burger" to listOf("brgr", "burgr", "bargar", "burgar", "buger", "bergur", "zinger"),
        "pizza" to listOf("piza", "pzza", "pizaa", "pija", "pitsa", "pizz", "cheese"),
        "kebab" to listOf("kabab", "kebob", "kbab", "tikka", "tika", "tandoor", "tandoori", "tanduri"),
        "sweet" to listOf("mithai", "mithi", "dessert", "desert", "mishti", "poda", "rasagola", "rasgulla"),
        "fish" to listOf("fsh", "fis", "mach", "machha", "macha", "machli", "rohu", "hilsa", "ilish"),
        "prawn" to listOf("prawns", "prwn", "shrimp", "chingudi", "chingri"),
        "sauce" to listOf("chutney", "chatni", "dip", "ketchup", "kechap", "sos", "saus", "sause", "raita", "mayo", "gravy", "grevi"),
        "tea" to listOf("chai", "chay", "cha", "masalachai", "ginger", "kulhad", "adrak"),
        "coffee" to listOf("cofe", "cofee", "coffe", "kofi", "cappuccino", "latte", "espresso"),
        "soup" to listOf("sup", "soop", "suup", "broth", "hot", "winter", "manchow"),
        "momos" to listOf("momo", "mmo", "dumpling", "dimsum", "steamed", "moms"),
        "milk" to listOf("mlk", "dudh", "doodh", "dud", "dairy", "curd", "dahi", "butter", "bater", "makhan", "ghee", "ghi"),
        "bread" to listOf("bred", "brde", "brd", "bun", "pav", "toast", "tost", "bakery"),
        "rice" to listOf("chawal", "chavl", "bhat", "bhata", "basmati", "bsmti", "pulao", "rais"),
        "dal" to listOf("daal", "dahl", "dali", "tadka", "tdka", "lentil", "sambar", "sambhar"),
        "oil" to listOf("mustard", "sarso", "refined", "sunflower", "cookingoil", "tel", "tela"),
        "cake" to listOf("kek", "cak", "pastry", "pastri", "birthday", "bakery"),
        "thali" to listOf("tali", "thli", "meal", "combo", "plate", "khana", "lunch", "dinner"),
        "water" to listOf("pani", "paani", "mineral", "bottle", "bisleri"),
        "cold" to listOf("drink", "colddrink", "pepsi", "coke", "sprite", "fanta", "thumsup", "soda", "juice", "jus"),
        "sugar" to listOf("chini", "cheeni", "sgr", "shugar"),
        "salt" to listOf("namak", "nmk", "luna"),
        "onion" to listOf("pyaz", "pyaj", "piaja", "kanda", "onin"),
        "potato" to listOf("aloo", "alu", "potatoes", "ptto", "batata"),
        "tomato" to listOf("tamatar", "tmtr", "bilati", "tomto"),
        "ac" to listOf("aircon", "cooling", "split", "acrepair", "acservice"),
        "electrician" to listOf("electric", "elctric", "elctrsn", "electrsn", "electrisn", "bijli", "wiring", "wire", "switch", "fan", "light", "bulb"),
        "plumber" to listOf("plumbing", "plmbr", "plumbr", "pipe", "tap", "leak", "nal", "nala", "bathroom"),
        "cleaning" to listOf("clean", "cln", "safai", "sfai", "wash", "deep"),
        "geyser" to listOf("giser", "gizer", "geyjr", "gysr", "heater", "waterheater", "hotwater", "boiler"),
        "carpenter" to listOf("crpntr", "carpntr", "wood", "door", "furniture", "bed"),
        "salon" to listOf("salun", "haircut", "hair", "barber", "parlour", "parlor", "facial", "spa", "trim")
    )

    private val stopWords = setOf("the", "and", "with", "for", "near", "me", "in", "of", "a", "an", "to", "pls", "plz", "want", "give", "order", "mujhe", "chahiye")

    fun normalize(text: String): String =
        text.lowercase()
            .replace(Regex("[^a-z0-9\\s]+"), " ")
            .replace(Regex("\\s+"), " ")
            .trim()

    private fun tokenize(text: String): List<String> =
        normalize(text).split(' ').filter { it.length >= 2 && it !in stopWords }

    fun phoneticKey(raw: String): String {
        var s = normalize(raw).replace(" ", "")
        if (s.isEmpty()) return ""
        s = s
            .replace("ph", "f")
            .replace("bh", "b")
            .replace("gh", "g")
            .replace("kh", "k")
            .replace("th", "t")
            .replace("dh", "d")
            .replace("sh", "s")
            .replace("ch", "k")
            .replace("ck", "k")
            .replace("qu", "k")
            .replace(Regex("[cq]"), "k")
            .replace(Regex("[vw]"), "b")
            .replace('z', 's')
            .replace('j', 's')
            .replace('y', 'i')
            .replace(Regex("(.)\\1+"), "$1")
        if (s.length <= 2) return s
        val head = s.first()
        val rest = s.substring(1).replace(Regex("[aeiouh]"), "")
        val collapsed = (head + rest).replace(Regex("(.)\\1+"), "$1")
        return if (collapsed.length >= 2) collapsed else s.take(3)
    }

    fun damerauLevenshtein(a: String, b: String): Int {
        val m = a.length
        val n = b.length
        if (m == 0) return n
        if (n == 0) return m
        if (abs(m - n) > 4 && max(m, n) > 6) return max(m, n)
        val d = Array(m + 1) { IntArray(n + 1) }
        for (i in 0..m) d[i][0] = i
        for (j in 0..n) d[0][j] = j
        for (i in 1..m) {
            for (j in 1..n) {
                val cost = if (a[i - 1] == b[j - 1]) 0 else 1
                var v = min(min(d[i - 1][j] + 1, d[i][j - 1] + 1), d[i - 1][j - 1] + cost)
                if (i > 1 && j > 1 && a[i - 1] == b[j - 2] && a[i - 2] == b[j - 1]) {
                    v = min(v, d[i - 2][j - 2] + 1)
                }
                d[i][j] = v
            }
        }
        return d[m][n]
    }

    private fun bigramDice(a: String, b: String): Double {
        if (a.isEmpty() || b.isEmpty()) return 0.0
        val pa = " $a "
        val pb = " $b "
        val ga = HashSet<String>(pa.length)
        val gb = HashSet<String>(pb.length)
        for (i in 0..pa.length - 2) ga.add(pa.substring(i, i + 2))
        for (i in 0..pb.length - 2) gb.add(pb.substring(i, i + 2))
        var overlap = 0
        for (g in ga) if (g in gb) overlap++
        val total = ga.size + gb.size
        return if (total == 0) 0.0 else (2.0 * overlap) / total
    }

    private fun expandToken(token: String): Set<String> {
        val out = LinkedHashSet<String>()
        out.add(token)
        val pk = phoneticKey(token)
        for ((canonical, list) in synonyms) {
            val canonPk = phoneticKey(canonical)
            val direct = canonical == token || token in list
            val typo = token.length >= 3 && (
                damerauLevenshtein(token, canonical) <= (if (canonical.length <= 4) 1 else 2) ||
                    list.any { it.length >= 3 && damerauLevenshtein(token, it) <= 1 }
                )
            val phonetic = pk.length >= 3 && canonPk.length >= 3 && pk == canonPk
            if (direct || typo || phonetic) {
                out.add(canonical)
                out.addAll(list)
            }
        }
        return out
    }

    /**
     * Scores how well [query] matches [primaryText] (and optional [secondaryText]).
     * Returns 0.0 when unrelated.
     */
    fun score(query: String, primaryText: String, secondaryText: String = ""): Double {
        val normQ = normalize(query)
        if (normQ.isEmpty()) return 0.0
        val normPrimary = normalize(primaryText)
        val normSecondary = normalize(secondaryText)
        val combined = "$normPrimary $normSecondary".trim()
        if (combined.isEmpty()) return 0.0

        if (normPrimary == normQ) return 1.5
        if (normPrimary.startsWith(normQ)) return 1.25
        if (normPrimary.contains(normQ)) return 1.05
        val qCompact = normQ.replace(" ", "")
        val pCompact = normPrimary.replace(" ", "")
        if (qCompact.length >= 4 && pCompact.contains(qCompact)) return 0.98

        val qTokens = tokenize(normQ)
        val docTokens = tokenize(combined)
        if (qTokens.isEmpty() || docTokens.isEmpty()) return 0.0

        var sum = 0.0
        for (qt in qTokens) {
            val expanded = expandToken(qt)
            val qPk = phoneticKey(qt)
            var best = 0.0

            for (dt in docTokens) {
                if (qt == dt) {
                    best = 1.0
                    break
                }
                if (dt.startsWith(qt) && qt.length >= 2) {
                    best = max(best, 0.88)
                    continue
                }
                if (qPk.length >= 3) {
                    val dPk = phoneticKey(dt)
                    if (dPk == qPk) {
                        best = max(best, 0.84)
                        continue
                    }
                    if (dPk.length >= 3 && max(qPk.length, dPk.length) >= 4 && damerauLevenshtein(qPk, dPk) <= 1) {
                        best = max(best, 0.66)
                    }
                }
                for (syn in expanded) {
                    if (syn == dt) {
                        best = max(best, 0.84)
                        break
                    }
                    val maxLen = max(syn.length, dt.length)
                    if (maxLen < 3) continue
                    val maxDist = if (maxLen <= 4) 1 else if (maxLen <= 7) 2 else 3
                    val dist = damerauLevenshtein(syn, dt)
                    if (dist <= maxDist) {
                        best = max(best, 0.45 + (1.0 - dist.toDouble() / maxLen) * 0.4)
                    }
                }
                if (best < 0.55 && qt.length >= 4 && dt.length >= 4) {
                    val dice = bigramDice(qt, dt)
                    if (dice >= 0.48) best = max(best, 0.42 + dice * 0.35)
                }
            }
            sum += best
        }

        val finalScore = max(sum / qTokens.size, if (normSecondary.contains(normQ)) 0.72 else 0.0)
        return if (finalScore >= 0.40) finalScore else 0.0
    }

    /**
     * Suggests the best intended English word when a user types heavy typos ("chken", "kinen" -> "Chicken").
     */
    fun didYouMean(query: String, vocabulary: Collection<String>): String? {
        val normQ = normalize(query)
        if (normQ.length < 3) return null
        val qPk = phoneticKey(normQ)
        val expanded = expandToken(normQ)

        for (term in vocabulary) {
            val normT = normalize(term)
            if (normT.isNotEmpty() && normT != normQ && normT in expanded) return term
        }
        // Check canonical keys directly ("chken" -> "Chicken", "pnr" -> "Paneer")
        for ((canonical, _) in synonyms) {
            if (canonical in expanded && canonical != normQ) {
                val display = canonical.replaceFirstChar { it.uppercaseChar() }
                return display
            }
        }
        var bestTerm: String? = null
        var bestSim = 0.0
        for (term in vocabulary) {
            val normT = normalize(term)
            if (normT.isEmpty() || normT == normQ) continue
            val maxLen = max(normQ.length, normT.length)
            var sim = max(
                1.0 - damerauLevenshtein(normQ, normT).toDouble() / maxLen,
                bigramDice(normQ, normT) * 0.92
            )
            val tPk = phoneticKey(normT)
            if (qPk.length >= 3 && tPk == qPk) sim = max(sim, 0.88)
            if (sim > bestSim && sim >= 0.50) {
                bestSim = sim
                bestTerm = term
            }
        }
        return bestTerm
    }
}
