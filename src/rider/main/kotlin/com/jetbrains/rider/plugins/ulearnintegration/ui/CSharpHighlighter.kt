package com.jetbrains.rider.plugins.ulearnintegration.ui

import com.intellij.ui.JBColor
import java.awt.Color

internal object CSharpHighlighter {

    enum class Kind { PLAIN, KEYWORD, STRING, COMMENT, NUMBER, TYPE }

    class Token(val text: String, val kind: Kind)

    private val KEYWORDS = setOf(
        "abstract", "as", "async", "await", "base", "bool", "break", "byte", "case", "catch", "char",
        "checked", "class", "const", "continue", "decimal", "default", "delegate", "do", "double", "else",
        "enum", "event", "explicit", "extern", "false", "finally", "fixed", "float", "for", "foreach",
        "get", "goto", "if", "implicit", "in", "init", "int", "interface", "internal", "is", "lock", "long",
        "namespace", "new", "null", "object", "operator", "out", "override", "params", "private",
        "protected", "public", "readonly", "record", "ref", "return", "sbyte", "sealed", "set", "short",
        "sizeof", "static", "string", "struct", "switch", "this", "throw", "true", "try", "typeof", "uint",
        "ulong", "unchecked", "unsafe", "ushort", "using", "var", "virtual", "void", "volatile", "when",
        "where", "while", "yield",
    )

    // Порядок альтернатив важен: комментарии и строки раньше слов и чисел
    private val TOKEN = Regex(
        """(?<comment>//[^\n]*|/\*.*?\*/)""" +
                """|(?<string>(?:\$@|@\$)"(?:[^"]|"")*"|@"(?:[^"]|"")*"|\$"(?:[^"\\\n]|\\.)*"|"(?:[^"\\\n]|\\.)*"|'(?:[^'\\\n]|\\.)+')""" +
                """|(?<number>0[xX][0-9a-fA-F_]+|\d[\d_]*(?:\.\d+)?(?:[eE][+-]?\d+)?[fFdDmMuUlL]*)""" +
                """|(?<word>[A-Za-z_]\w*)""" +
                """|(?<other>[\s\S])""",
        RegexOption.DOT_MATCHES_ALL
    )

    fun tokenize(code: String): List<Token> {
        val result = mutableListOf<Token>()
        for (m in TOKEN.findAll(code)) {
            val text = m.value
            val kind = when {
                m.groups["comment"] != null -> Kind.COMMENT
                m.groups["string"] != null -> Kind.STRING
                m.groups["number"] != null -> Kind.NUMBER
                m.groups["word"] != null -> when {
                    text in KEYWORDS -> Kind.KEYWORD
                    // PascalCase без скобки после: скорее всего тип (вызовы методов не красим)
                    text[0].isUpperCase() && code.getOrNull(m.range.last + 1) != '(' -> Kind.TYPE
                    else -> Kind.PLAIN
                }
                else -> Kind.PLAIN
            }
            result += Token(text, kind)
        }
        return result
    }

    fun color(kind: Kind): Color? = when (kind) {
        Kind.KEYWORD -> KEYWORD_COLOR
        Kind.STRING -> STRING_COLOR
        Kind.COMMENT -> COMMENT_COLOR
        Kind.NUMBER -> NUMBER_COLOR
        Kind.TYPE -> TYPE_COLOR
        Kind.PLAIN -> null
    }

    private val KEYWORD_COLOR = JBColor(Color(0x0033B3), Color(0xCF8E6D))
    private val STRING_COLOR = JBColor(Color(0x067D17), Color(0x6AAB73))
    private val COMMENT_COLOR = JBColor(Color(0x8C8C8C), Color(0x7A7E85))
    private val NUMBER_COLOR = JBColor(Color(0x1750EB), Color(0x2AACB8))
    private val TYPE_COLOR = JBColor(Color(0x007E8A), Color(0x16BAAC))
}