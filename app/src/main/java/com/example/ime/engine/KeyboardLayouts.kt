package com.example.ime.engine

data class KeySpec(
    val primary: String,
    val hint: String = "",
    val commitText: String = primary,
    val shiftPrimary: String = primary.uppercase(),
    val shiftCommitText: String = commitText.uppercase(),
    val weight: Float = 1f,
    val specialAction: KeyAction? = null
)

enum class KeyAction {
    SHIFT,
    BACKSPACE,
    SYMBOLS,
    SYMBOLS_ALT,
    SPACE,
    ENTER,
    MODE_SWITCH,
    ABC_SWITCH
}

object KeyboardLayouts {

    val banglaNumberRow = listOf("১", "২", "৩", "৪", "৫", "৬", "৭", "৮", "৯", "০")
    val englishNumberRow = listOf("1", "2", "3", "4", "5", "6", "7", "8", "9", "0")

    val englishQwertyRows: List<List<KeySpec>> = listOf(
        listOf("q", "w", "e", "r", "t", "y", "u", "i", "o", "p").map { KeySpec(it) },
        listOf("a", "s", "d", "f", "g", "h", "j", "k", "l").map { KeySpec(it) },
        buildList {
            add(KeySpec("⇧", weight = 1.45f, specialAction = KeyAction.SHIFT))
            addAll(listOf("z", "x", "c", "v", "b", "n", "m").map { KeySpec(it) })
            add(KeySpec("⌫", weight = 1.45f, specialAction = KeyAction.BACKSPACE))
        },
        listOf(
            KeySpec("?123", weight = 1.4f, specialAction = KeyAction.SYMBOLS),
            KeySpec(",", weight = 0.9f),
            KeySpec("EN", weight = 3.8f, commitText = " ", specialAction = KeyAction.SPACE),
            KeySpec(".", weight = 0.9f),
            KeySpec("↵", weight = 1.5f, specialAction = KeyAction.ENTER)
        )
    )

    val phoneticBanglaRows: List<List<KeySpec>> = listOf(
        listOf(
            KeySpec("q", hint = "ক", shiftPrimary = "Q"),
            KeySpec("w", hint = "্ব", shiftPrimary = "W"),
            KeySpec("e", hint = "এ/ে", shiftPrimary = "E"),
            KeySpec("r", hint = "র", shiftPrimary = "R", shiftCommitText = "R"),
            KeySpec("t", hint = "ত", shiftPrimary = "T", shiftCommitText = "T"),
            KeySpec("y", hint = "্য", shiftPrimary = "Y", shiftCommitText = "Y"),
            KeySpec("u", hint = "উ/ু", shiftPrimary = "U", shiftCommitText = "U"),
            KeySpec("i", hint = "ই/ি", shiftPrimary = "I", shiftCommitText = "I"),
            KeySpec("o", hint = "অ/ো", shiftPrimary = "O", shiftCommitText = "O"),
            KeySpec("p", hint = "প", shiftPrimary = "P")
        ),
        listOf(
            KeySpec("a", hint = "আ/া", shiftPrimary = "A"),
            KeySpec("s", hint = "স/শ", shiftPrimary = "S", shiftCommitText = "S"),
            KeySpec("d", hint = "দ", shiftPrimary = "D", shiftCommitText = "D"),
            KeySpec("f", hint = "ফ", shiftPrimary = "F"),
            KeySpec("g", hint = "গ", shiftPrimary = "G"),
            KeySpec("h", hint = "হ", shiftPrimary = "H"),
            KeySpec("j", hint = "জ", shiftPrimary = "J", shiftCommitText = "J"),
            KeySpec("k", hint = "ক", shiftPrimary = "K"),
            KeySpec("l", hint = "ল", shiftPrimary = "L")
        ),
        buildList {
            add(KeySpec("⇧", weight = 1.45f, specialAction = KeyAction.SHIFT))
            addAll(
                listOf(
                    KeySpec("z", hint = "য", shiftPrimary = "Z", shiftCommitText = "Z"),
                    KeySpec("x", hint = "ক্স", shiftPrimary = "X"),
                    KeySpec("c", hint = "চ", shiftPrimary = "C", shiftCommitText = "C"),
                    KeySpec("v", hint = "ভ", shiftPrimary = "V"),
                    KeySpec("b", hint = "ব", shiftPrimary = "B"),
                    KeySpec("n", hint = "ন", shiftPrimary = "N", shiftCommitText = "N"),
                    KeySpec("m", hint = "ম", shiftPrimary = "M")
                )
            )
            add(KeySpec("⌫", weight = 1.45f, specialAction = KeyAction.BACKSPACE))
        },
        listOf(
            KeySpec("?১২৩", weight = 1.4f, specialAction = KeyAction.SYMBOLS),
            KeySpec(",", weight = 0.9f),
            KeySpec("অভ্র • বাংলা", weight = 3.8f, commitText = " ", specialAction = KeyAction.SPACE),
            KeySpec("।", commitText = ".", shiftPrimary = ".", weight = 0.9f),
            KeySpec("↵", weight = 1.5f, specialAction = KeyAction.ENTER)
        )
    )

    // Jatiya / National inspired fixed Bangla keyboard layout (Normal + Shift)
    val nationalBanglaRows: List<List<KeySpec>> = listOf(
        listOf(
            KeySpec("ঙ", shiftPrimary = "ং"),
            KeySpec("য", shiftPrimary = "য়"),
            KeySpec("ড", shiftPrimary = "ঢ"),
            KeySpec("প", shiftPrimary = "ফ"),
            KeySpec("ট", shiftPrimary = "ঠ"),
            KeySpec("চ", shiftPrimary = "ছ"),
            KeySpec("জ", shiftPrimary = "ঝ"),
            KeySpec("হ", shiftPrimary = "ঞ"),
            KeySpec("গ", shiftPrimary = "ঘ"),
            KeySpec("ড়", shiftPrimary = "ঢ়")
        ),
        listOf(
            KeySpec("ৃ", hint = "ঋ", shiftPrimary = "ঋ", shiftCommitText = "ঋ"),
            KeySpec("ু", hint = "উ", shiftPrimary = "উ", shiftCommitText = "উ"),
            KeySpec("ি", hint = "ই", shiftPrimary = "ই", shiftCommitText = "ই"),
            KeySpec("া", hint = "আ", shiftPrimary = "আ", shiftCommitText = "আ"),
            KeySpec("্", hint = "অ", shiftPrimary = "অ", shiftCommitText = "অ"),
            KeySpec("ব", shiftPrimary = "ভ"),
            KeySpec("ক", shiftPrimary = "খ"),
            KeySpec("ত", shiftPrimary = "থ"),
            KeySpec("দ", shiftPrimary = "ধ"),
            KeySpec("ন", shiftPrimary = "ণ")
        ),
        buildList {
            add(KeySpec("⇧", weight = 1.3f, specialAction = KeyAction.SHIFT))
            addAll(
                listOf(
                    KeySpec("ূ", hint = "ঊ", shiftPrimary = "ঊ", shiftCommitText = "ঊ"),
                    KeySpec("ী", hint = "ঈ", shiftPrimary = "ঈ", shiftCommitText = "ঈ"),
                    KeySpec("ে", hint = "এ", shiftPrimary = "এ", shiftCommitText = "এ"),
                    KeySpec("ো", hint = "ও", shiftPrimary = "ও", shiftCommitText = "ও"),
                    KeySpec("ৈ", hint = "ঐ", shiftPrimary = "ঐ", shiftCommitText = "ঐ"),
                    KeySpec("ৌ", hint = "ঔ", shiftPrimary = "ঔ", shiftCommitText = "ঔ"),
                    KeySpec("র", shiftPrimary = "শ"),
                    KeySpec("স", shiftPrimary = "ষ"),
                    KeySpec("ম", shiftPrimary = "ল")
                )
            )
            add(KeySpec("⌫", weight = 1.3f, specialAction = KeyAction.BACKSPACE))
        },
        listOf(
            KeySpec("?১২৩", weight = 1.4f, specialAction = KeyAction.SYMBOLS),
            KeySpec("ঁ", shiftPrimary = "ঃ"),
            KeySpec("জাতীয় • বাংলা", weight = 3.8f, commitText = " ", specialAction = KeyAction.SPACE),
            KeySpec("।", shiftPrimary = ","),
            KeySpec("↵", weight = 1.5f, specialAction = KeyAction.ENTER)
        )
    )

    val symbolsPrimaryRows: List<List<KeySpec>> = listOf(
        listOf("1", "2", "3", "4", "5", "6", "7", "8", "9", "0").map { KeySpec(it) },
        listOf("@", "#", "৳", "_", "&", "-", "+", "(", ")", "/").map { KeySpec(it) },
        buildList {
            add(KeySpec("=\\<", weight = 1.45f, specialAction = KeyAction.SYMBOLS_ALT))
            addAll(listOf("*", "\"", "'", ":", ";", "!", "?").map { KeySpec(it) })
            add(KeySpec("⌫", weight = 1.45f, specialAction = KeyAction.BACKSPACE))
        },
        listOf(
            KeySpec("ABC", weight = 1.4f, specialAction = KeyAction.ABC_SWITCH),
            KeySpec(",", weight = 0.9f),
            KeySpec("Space", weight = 3.8f, commitText = " ", specialAction = KeyAction.SPACE),
            KeySpec("।", weight = 0.9f),
            KeySpec("↵", weight = 1.5f, specialAction = KeyAction.ENTER)
        )
    )

    val symbolsAltRows: List<List<KeySpec>> = listOf(
        listOf("~", "`", "|", "•", "√", "π", "÷", "×", "¶", "∆").map { KeySpec(it) },
        listOf("£", "¢", "€", "¥", "^", "°", "=", "{", "}", "\\").map { KeySpec(it) },
        buildList {
            add(KeySpec("?123", weight = 1.45f, specialAction = KeyAction.SYMBOLS))
            addAll(listOf("%", "©", "®", "™", "✓", "[", "]").map { KeySpec(it) })
            add(KeySpec("⌫", weight = 1.45f, specialAction = KeyAction.BACKSPACE))
        },
        listOf(
            KeySpec("ABC", weight = 1.4f, specialAction = KeyAction.ABC_SWITCH),
            KeySpec("<", weight = 0.9f),
            KeySpec("Space", weight = 3.8f, commitText = " ", specialAction = KeyAction.SPACE),
            KeySpec(">", weight = 0.9f),
            KeySpec("↵", weight = 1.5f, specialAction = KeyAction.ENTER)
        )
    )

    val emojiCategories: List<Pair<String, List<String>>> = listOf(
        "হাসি" to listOf(
            "😀", "😃", "😄", "😁", "😆", "😅", "🤣", "😂", "🙂", "😊",
            "😇", "🥰", "😍", "🤩", "😘", "😋", "😜", "🤪", "🥳", "😎",
            "🤔", "🤗", "🤭", "😌", "😴", "😭", "😢", "😤", "😡", "🤯"
        ),
        "হাত" to listOf(
            "👍", "👎", "👏", "🙌", "🤝", "🙏", "✌️", "🤞", "🤟", "🤘",
            "👌", "🤌", "💪", "🫶", "👋", "🤚", "✋", "👏", "🤲", "✍️"
        ),
        "ভালোবাসা" to listOf(
            "❤️", "🧡", "💛", "💚", "💙", "💜", "🖤", "🤍", "💖", "💗",
            "💓", "💞", "💕", "💘", "💝", "🌹", "🌺", "🌸", "💐", "✨"
        ),
        "উৎসব" to listOf(
            "🎉", "🎊", "🔥", "⭐", "🌟", "💯", "🏆", "🎯", "🚀", "💡",
            "🇧🇩", "☕", "🍵", "🍛", "🎂", "🎵", "📸", "🌐", "📱", "💻"
        )
    )
}
