package com.example.ime.engine

/**
 * Avro/Ridmik-inspired Bangla Phonetic Transliteration Engine.
 * Converts Latin phonetic sequences (e.g. "ami banglay gan gai") into Unicode Bengali
 * with conjunct (juktakkhor) formation, kar vowel signs, and word candidate suggestions.
 */
object BanglaPhoneticEngine {

    private sealed class Token(val latin: String) {
        class Vowel(latin: String, val independent: String, val kar: String) : Token(latin)
        class Consonant(latin: String, val bangla: String) : Token(latin)
        class Modifier(latin: String, val bangla: String) : Token(latin)
        class PunctuationOrDigit(latin: String, val bangla: String) : Token(latin)
    }

    private val vowelRules: List<Token.Vowel> = listOf(
        Token.Vowel("rri", "ঋ", "ৃ"),
        Token.Vowel("oo", "ও", "ো"),
        Token.Vowel("oi", "ঐ", "ৈ"),
        Token.Vowel("ou", "ঔ", "ৌ"),
        Token.Vowel("OI", "ঐ", "ৈ"),
        Token.Vowel("OU", "ঔ", "ৌ"),
        Token.Vowel("a", "আ", "া"),
        Token.Vowel("A", "আ", "া"),
        Token.Vowel("i", "ই", "ি"),
        Token.Vowel("I", "ঈ", "ী"),
        Token.Vowel("u", "উ", "ু"),
        Token.Vowel("U", "ঊ", "ূ"),
        Token.Vowel("e", "এ", "ে"),
        Token.Vowel("E", "এ", "ে"),
        Token.Vowel("O", "ও", "ো"),
        Token.Vowel("o", "অ", "")
    )

    private val consonantRules: List<Token.Consonant> = listOf(
        // Multi-character consonants first (greedy matching)
        Token.Consonant("chh", "ছ"),
        Token.Consonant("kSh", "ক্ষ"),
        Token.Consonant("kh", "খ"),
        Token.Consonant("gh", "ঘ"),
        Token.Consonant("Ng", "ঙ"),
        Token.Consonant("NG", "ঞ"),
        Token.Consonant("ch", "চ"),
        Token.Consonant("jh", "ঝ"),
        Token.Consonant("Th", "ঠ"),
        Token.Consonant("Dh", "ঢ"),
        Token.Consonant("th", "থ"),
        Token.Consonant("dh", "ধ"),
        Token.Consonant("ph", "ফ"),
        Token.Consonant("bh", "ভ"),
        Token.Consonant("sh", "শ"),
        Token.Consonant("Sh", "ষ"),
        Token.Consonant("Rh", "ঢ়"),
        Token.Consonant("k", "ক"),
        Token.Consonant("K", "ক"),
        Token.Consonant("g", "গ"),
        Token.Consonant("G", "গ"),
        Token.Consonant("c", "চ"),
        Token.Consonant("C", "ছ"),
        Token.Consonant("j", "জ"),
        Token.Consonant("J", "ঝ"),
        Token.Consonant("T", "ট"),
        Token.Consonant("D", "ড"),
        Token.Consonant("N", "ণ"),
        Token.Consonant("t", "ত"),
        Token.Consonant("d", "দ"),
        Token.Consonant("n", "ন"),
        Token.Consonant("p", "প"),
        Token.Consonant("P", "প"),
        Token.Consonant("f", "ফ"),
        Token.Consonant("F", "ফ"),
        Token.Consonant("b", "ব"),
        Token.Consonant("B", "ব"),
        Token.Consonant("v", "ভ"),
        Token.Consonant("V", "ভ"),
        Token.Consonant("m", "ম"),
        Token.Consonant("M", "ম"),
        Token.Consonant("z", "য"),
        Token.Consonant("r", "র"),
        Token.Consonant("l", "ল"),
        Token.Consonant("L", "ল"),
        Token.Consonant("S", "ষ"),
        Token.Consonant("s", "স"),
        Token.Consonant("h", "হ"),
        Token.Consonant("H", "হ"),
        Token.Consonant("R", "ড়"),
        Token.Consonant("Y", "য়")
    )

    private val modifierRules: List<Token.Modifier> = listOf(
        Token.Modifier("ng", "ং"),
        Token.Modifier(":", "ঃ"),
        Token.Modifier("^", "ঁ")
    )

    private val specialRules: List<Token.PunctuationOrDigit> = listOf(
        Token.PunctuationOrDigit("..", "."),
        Token.PunctuationOrDigit(".", "।"),
        Token.PunctuationOrDigit("$", "৳"),
        Token.PunctuationOrDigit("0", "০"),
        Token.PunctuationOrDigit("1", "১"),
        Token.PunctuationOrDigit("2", "২"),
        Token.PunctuationOrDigit("3", "৩"),
        Token.PunctuationOrDigit("4", "৪"),
        Token.PunctuationOrDigit("5", "৫"),
        Token.PunctuationOrDigit("6", "৬"),
        Token.PunctuationOrDigit("7", "৭"),
        Token.PunctuationOrDigit("8", "৮"),
        Token.PunctuationOrDigit("9", "৯")
    )

    private val allRules: List<Token> =
        (vowelRules + modifierRules + consonantRules + specialRules)
            .sortedByDescending { it.latin.length }

    private enum class PrevKind {
        NONE, VOWEL, CONSONANT, MODIFIER, OTHER
    }

    fun transliterate(input: String): String {
        if (input.isEmpty()) return ""
        val sb = StringBuilder()
        var idx = 0
        var prevKind = PrevKind.NONE

        while (idx < input.length) {
            val ch = input[idx]

            // Handle context-sensitive 'y', 'Z', and 'w'
            if (ch == 'Z' || (ch == 'y' && prevKind == PrevKind.CONSONANT)) {
                // য-ফলা (ya-phala) after consonant
                if (prevKind == PrevKind.CONSONANT) {
                    sb.append('\u09CD').append('য')
                    prevKind = PrevKind.CONSONANT
                } else {
                    sb.append('য়')
                    prevKind = PrevKind.CONSONANT
                }
                idx++
                continue
            }

            if (ch == 'y' && prevKind != PrevKind.CONSONANT) {
                // At start of word or after vowel: 'y' -> 'য়' (or 'ইয়')
                sb.append(if (prevKind == PrevKind.NONE) "ইয়" else "য়")
                prevKind = PrevKind.CONSONANT
                idx++
                continue
            }

            if (ch == 'w' || ch == 'W') {
                if (prevKind == PrevKind.CONSONANT) {
                    // ব-ফলা (ba-phala)
                    sb.append('\u09CD').append('ব')
                    prevKind = PrevKind.CONSONANT
                } else {
                    sb.append('ও')
                    prevKind = PrevKind.VOWEL
                }
                idx++
                continue
            }

            // Explicit hasant with double-comma ',,' or backtick '`'
            if (ch == '`') {
                sb.append('\u09CD')
                prevKind = PrevKind.OTHER
                idx++
                continue
            }

            val matched = findLongestMatch(input, idx)
            if (matched == null) {
                sb.append(ch)
                prevKind = PrevKind.OTHER
                idx++
                continue
            }

            when (matched) {
                is Token.Vowel -> {
                    if (prevKind == PrevKind.CONSONANT) {
                        sb.append(matched.kar)
                    } else {
                        sb.append(matched.independent)
                    }
                    prevKind = PrevKind.VOWEL
                }
                is Token.Consonant -> {
                    if (prevKind == PrevKind.CONSONANT) {
                        sb.append('\u09CD')
                    }
                    sb.append(matched.bangla)
                    prevKind = PrevKind.CONSONANT
                }
                is Token.Modifier -> {
                    sb.append(matched.bangla)
                    prevKind = PrevKind.MODIFIER
                }
                is Token.PunctuationOrDigit -> {
                    sb.append(matched.bangla)
                    prevKind = PrevKind.OTHER
                }
            }
            idx += matched.latin.length
        }

        return sb.toString()
    }

    private fun findLongestMatch(input: String, startIndex: Int): Token? {
        for (rule in allRules) {
            if (input.startsWith(rule.latin, startIndex)) {
                return rule
            }
        }
        return null
    }

    fun getCandidates(latinInput: String): List<String> {
        if (latinInput.isBlank()) return DefaultQuickBanglaWords.take(6)

        val primary = transliterate(latinInput)
        val candidates = linkedSetOf<String>()
        candidates.add(primary)

        // Helpful phonetic disambiguations (e.g. স/শ/ষ, ত/ট, দ/ড, ই/ঈ, উ/ঊ, ন/ণ)
        val variants = buildVariantLatinForms(latinInput)
        for (variant in variants) {
            val converted = transliterate(variant)
            if (converted.isNotBlank()) {
                candidates.add(converted)
            }
        }

        // Prefix matches from common Bangla dictionary
        if (primary.isNotBlank()) {
            val dictMatches = CommonBanglaWords.filter {
                it.startsWith(primary) && it != primary
            }.take(3)
            candidates.addAll(dictMatches)
        }

        // Always keep raw English text as last option so user can tap to keep English
        if (latinInput.any { it.isLetter() }) {
            candidates.add(latinInput)
        }

        return candidates.take(6)
    }

    private fun buildVariantLatinForms(input: String): List<String> {
        val forms = mutableListOf<String>()
        if (input.contains("s") && !input.contains("sh")) {
            forms.add(input.replaceFirst("s", "sh"))
        }
        if (input.contains("sh")) {
            forms.add(input.replaceFirst("sh", "s"))
            forms.add(input.replaceFirst("sh", "Sh"))
        }
        if (input.contains("i")) {
            forms.add(input.replaceFirst("i", "I"))
        }
        if (input.contains("u")) {
            forms.add(input.replaceFirst("u", "U"))
        }
        if (input.contains("t")) {
            forms.add(input.replaceFirst("t", "T"))
        }
        if (input.contains("d")) {
            forms.add(input.replaceFirst("d", "D"))
        }
        if (input.contains("n")) {
            forms.add(input.replaceFirst("n", "N"))
        }
        if (input.contains("j")) {
            forms.add(input.replaceFirst("j", "z"))
        }
        return forms
    }

    val DefaultQuickBanglaWords = listOf(
        "আমি", "কেমন", "ভালো", "ধন্যবাদ", "বাংলা", "হ্যাঁ", "না", "আচ্ছা"
    )

    private val CommonBanglaWords = listOf(
        "আমি", "আমরা", "আমার", "আমাদের", "তুমি", "তোমার", "তোমাদের", "আপনি", "আপনার", "সে", "তারা", "তাদের",
        "বাংলা", "বাংলাদেশ", "বাংলায়", "বাঙালি", "কেমন", "আছো", "আছেন", "ভালো", "ভালোবাসি", "ভালোবাসা",
        "ধন্যবাদ", "স্বাগতম", "শুভ", "সকাল", "দুপুর", "বিকাল", "সন্ধ্যা", "রাত্রি", "বন্ধু", "বন্ধুরা",
        "সবাই", "সবাইকে", "কি", "কী", "কেন", "কোথায়", "কখন", "কীভাবে", "কে", "কার", "কত",
        "আজ", "কাল", "পরশু", "এখন", "তখন", "সময়", "দিন", "রাত", "সপ্তাহ", "মাস", "বছর",
        "কাজ", "খবর", "পড়াশোনা", "বই", "খাতা", "কলম", "স্কুল", "কলেজ", "বিশ্ববিদ্যালয়", "অফিস",
        "ঢাকা", "চট্টগ্রাম", "সিলেট", "রাজশাহী", "খুলনা", "বরিশাল", "রংপুর", "ময়মনসিংহ", "কুমিল্লা",
        "গান", "গাই", "কবিতা", "গল্প", "সিনেমা", "খেলা", "ক্রিকেট", "ফুটবল", "মোবাইল", "ইন্টারনেট",
        "ব্রাউজার", "সার্চ", "লিংক", "মেসেজ", "ছবি", "ভিডিও", "খাবার", "পানি", "চা", "ভাত",
        "সুন্দর", "অসাধারণ", "দারুণ", "সত্যি", "মিথ্যা", "সহজ", "কঠিন", "নতুন", "পুরাতন", "বড়", "ছোট",
        "হ্যাঁ", "না", "হয়তো", "অবশ্যই", "ঠিক", "আছে", "আচ্ছা", "চলো", "যাই", "আসি", "দেখা", "হবে",
        "প্রযুক্তি", "ভবিষ্যৎ", "স্বপ্ন", "আশা", "আনন্দ", "শান্তি", "পরিবার", "মা", "বাবা", "ভাই", "বোন",
        "আসসালামু", "আলাইকুম", "ওয়ালাইকুম", "সালাম", "নমস্কার", "আলহামদুলিল্লাহ", "ইনশাআল্লাহ"
    )
}
