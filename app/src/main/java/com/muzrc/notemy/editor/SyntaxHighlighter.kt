package com.muzrc.notemy.editor

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation
import com.muzrc.notemy.model.EditorTheme

/**
 * Enjin pewarna sintaks natif berasaskan AnnotatedString.
 * - Teks asal tidak diubah suai (OffsetMapping.Identity dijamin selamat).
 * - Mod fail besar automatik mematikan pewarnaan sementara jika melebihi had KB.
 * - Menyokong sorotan hasil carian secara langsung dalam editor.
 */
object SyntaxHighlighter {

    fun isLargeFile(code: String, limitKb: Int): Boolean {
        if (limitKb <= 0) return false
        return code.length > limitKb * 1024
    }

    private val jsonRegex = Regex(
        """("(?:\\u[a-fA-F0-9]{4}|\\[^u]|[^\\"\n])*"(?:\s*:)?|\b(?:true|false|null)\b|-?\d+(?:\.\d+)?(?:[eE][+\-]?\d+)?)"""
    )

    private val cssCommentRegex = Regex("""/\*[\s\S]*?\*/""")
    private val cssSelectorRegex = Regex("""(?<=^|[\s,{;])([.#][a-zA-Z_][a-zA-Z0-9_-]*)""")
    private val cssPropertyRegex = Regex("""([a-zA-Z-]+)(?=\s*:)""")
    private val cssValueRegex = Regex("""(#[a-fA-F0-9]{3,8}\b|\b\d+(?:\.\d+)?(?:px|rem|em|%|vh|vw|ms|s|deg)?\b|"(?:\\.|[^"\n])*"|'(?:\\.|[^'\n])*')""")

    private val htmlCommentRegex = Regex("""<!--[\s\S]*?-->""")
    private val htmlTagRegex = Regex("""(</?)([a-zA-Z][a-zA-Z0-9:_-]*)""")
    private val htmlAttrRegex = Regex("""(\s)([a-zA-Z_:][a-zA-Z0-9:._-]*)(=)("(?:[^"\n]*)"|'(?:[^'\n]*)')""")
    private val htmlBracketRegex = Regex("""(/>|</|<|>)""")

    private val jsTsRegex = Regex(
        """(//[^\n]*|/\*[\s\S]*?\*/)|("(?:\\.|[^"\n])*"|'(?:\\.|[^'\n])*'|`[\s\S]*?`)|(</?\s*[A-Z][a-zA-Z0-9_.]*|</?\s*[a-z][a-zA-Z0-9-]*|/?>)|\b(import|export|from|as|default|const|let|var|function|return|if|else|for|while|do|switch|case|break|continue|try|catch|finally|throw|new|typeof|instanceof|async|await|yield|class|extends|super|this|interface|type|enum|implements|declare|readonly|private|public|protected|static|void|any|unknown|never|true|false|null|undefined)\b|\b(string|number|boolean|symbol|bigint|object|Array|Record|Partial|Promise|React|FC|Map|Set)\b|\b(\d+(?:\.\d+)?(?:[eE][+\-]?\d+)?)\b|\b([a-zA-Z_$][a-zA-Z0-9_$]*)(?=\s*\()"""
    )

    private val kotlinJavaRegex = Regex(
        """(//[^\n]*|/\*[\s\S]*?\*/)|("(?:\\.|[^"\n])*"|'(?:\\.|[^'\n])*')|(@[a-zA-Z_][a-zA-Z0-9_]*)|\b(package|import|class|interface|object|data|sealed|enum|fun|val|var|override|private|public|protected|internal|open|abstract|final|companion|init|constructor|return|if|else|when|for|while|do|break|continue|try|catch|finally|throw|in|is|as|by|suspend|inline|reified|const|lateinit|true|false|null|void|static|extends|implements|new|this|super|switch|case|default)\b|\b(String|Int|Long|Double|Float|Boolean|Byte|Char|Unit|Any|Nothing|List|MutableList|Map|Set|Color|Modifier|Composable|StateFlow|MutableStateFlow)\b|\b(\d+(?:\.\d+)?[fFlL]?)\b|\b([a-zA-Z_][a-zA-Z0-9_]*)(?=\s*\()"""
    )

    private val pythonShellRegex = Regex(
        """(#[^\n]*)|('{3}[\s\S]*?'{3}|"{3}[\s\S]*?"{3}|"(?:\\.|[^"\n])*"|'(?:\\.|[^'\n])*')|\b(def|class|import|from|as|return|if|elif|else|for|while|break|continue|pass|try|except|finally|raise|with|lambda|yield|async|await|global|nonlocal|and|or|not|in|is|True|False|None|echo|fi|then|do|done|esac|export|local|function)\b|\b(\d+(?:\.\d+)?)\b|\b([a-zA-Z_][a-zA-Z0-9_]*)(?=\s*\()"""
    )

    private val yamlRegex = Regex(
        """(#[^\n]*)|("(?:\\.|[^"\n])*"|'(?:\\.|[^'\n])*')|^(\s*[a-zA-Z0-9_.-]+)(?=\s*:)|\b(true|false|null|yes|no)\b|\b(\d+(?:\.\d+)?)\b""",
        RegexOption.MULTILINE
    )

    private val markdownHeadingRegex = Regex("""^#{1,6}\s+.*$""", RegexOption.MULTILINE)
    private val markdownCodeRegex = Regex("""`[^`\n]+`""")
    private val markdownBoldRegex = Regex("""\*\*[^*\n]+\*\*""")

    fun highlight(
        code: String,
        language: String,
        theme: EditorTheme,
        largeFileLimitKb: Int = 100,
        searchMatches: List<IntRange> = emptyList(),
        activeMatchIndex: Int = -1
    ): AnnotatedString {
        if (code.isEmpty()) return AnnotatedString("")

        val skipSyntax = language.equals("text", ignoreCase = true) ||
            isLargeFile(code, largeFileLimitKb)

        return buildAnnotatedString {
            append(code)

            if (!skipSyntax) {
                try {
                    when (language.lowercase()) {
                        "json" -> applyJson(code, theme)
                        "css", "scss", "sass", "less" -> applyCss(code, theme)
                        "html", "htm", "xml", "svg" -> applyHtml(code, theme)
                        "javascript", "typescript", "jsx", "tsx", "js", "ts" -> applyJsTs(code, theme)
                        "kotlin", "java", "rust", "cpp" -> applyKotlinJava(code, theme)
                        "python", "shell", "sql" -> applyPythonShell(code, theme)
                        "yaml" -> applyYaml(code, theme)
                        "markdown" -> applyMarkdown(code, theme)
                    }
                } catch (_: Exception) {
                    // Sandaran selamat: kekalkan teks biasa tanpa ralat atau log data sensitif
                }
            }

            // Sorotan padanan carian (selamat & terikat dalam julat panjang teks)
            if (searchMatches.isNotEmpty()) {
                val passiveHighlight = theme.accentColor.copy(alpha = 0.24f)
                val activeHighlight = Color(0xFFF59E0B).copy(alpha = 0.50f)
                val maxLen = code.length

                searchMatches.forEachIndexed { idx, range ->
                    val start = range.first
                    val endExclusive = range.last + 1
                    if (start in 0 until maxLen && endExclusive in (start + 1)..maxLen) {
                        addStyle(
                            style = SpanStyle(
                                background = if (idx == activeMatchIndex) activeHighlight else passiveHighlight
                            ),
                            start = start,
                            end = endExclusive
                        )
                    }
                }
            }
        }
    }

    private fun AnnotatedString.Builder.applyJson(code: String, theme: EditorTheme) {
        val keyStyle = SpanStyle(color = theme.property, fontWeight = FontWeight.SemiBold)
        val stringStyle = SpanStyle(color = theme.string)
        val boolStyle = SpanStyle(color = theme.keyword, fontWeight = FontWeight.SemiBold)
        val nullStyle = SpanStyle(color = theme.comment, fontStyle = FontStyle.Italic)
        val numStyle = SpanStyle(color = theme.number)

        for (match in jsonRegex.findAll(code)) {
            val raw = match.value
            val start = match.range.first
            val end = match.range.last + 1
            val style = when {
                raw.startsWith("\"") && raw.endsWith(":") -> keyStyle
                raw.startsWith("\"") -> stringStyle
                raw == "true" || raw == "false" -> boolStyle
                raw == "null" -> nullStyle
                else -> numStyle
            }
            addStyle(style, start, end)
        }
    }

    private fun AnnotatedString.Builder.applyCss(code: String, theme: EditorTheme) {
        val commentStyle = SpanStyle(color = theme.comment, fontStyle = FontStyle.Italic)
        val selectorStyle = SpanStyle(color = theme.tag, fontWeight = FontWeight.SemiBold)
        val propStyle = SpanStyle(color = theme.property)
        val valueStyle = SpanStyle(color = theme.number)

        for (m in cssSelectorRegex.findAll(code)) {
            val g = m.groups[1] ?: continue
            addStyle(selectorStyle, g.range.first, g.range.last + 1)
        }
        for (m in cssPropertyRegex.findAll(code)) {
            val g = m.groups[1] ?: continue
            addStyle(propStyle, g.range.first, g.range.last + 1)
        }
        for (m in cssValueRegex.findAll(code)) {
            addStyle(valueStyle, m.range.first, m.range.last + 1)
        }
        for (m in cssCommentRegex.findAll(code)) {
            addStyle(commentStyle, m.range.first, m.range.last + 1)
        }
    }

    private fun AnnotatedString.Builder.applyHtml(code: String, theme: EditorTheme) {
        val commentStyle = SpanStyle(color = theme.comment, fontStyle = FontStyle.Italic)
        val tagStyle = SpanStyle(color = theme.tag, fontWeight = FontWeight.SemiBold)
        val bracketStyle = SpanStyle(color = theme.tag)
        val attrStyle = SpanStyle(color = theme.attribute)
        val strStyle = SpanStyle(color = theme.string)

        for (m in htmlBracketRegex.findAll(code)) {
            addStyle(bracketStyle, m.range.first, m.range.last + 1)
        }
        for (m in htmlTagRegex.findAll(code)) {
            val tagName = m.groups[2] ?: continue
            addStyle(tagStyle, tagName.range.first, tagName.range.last + 1)
        }
        for (m in htmlAttrRegex.findAll(code)) {
            val attr = m.groups[2]
            val value = m.groups[4]
            if (attr != null) addStyle(attrStyle, attr.range.first, attr.range.last + 1)
            if (value != null) addStyle(strStyle, value.range.first, value.range.last + 1)
        }
        for (m in htmlCommentRegex.findAll(code)) {
            addStyle(commentStyle, m.range.first, m.range.last + 1)
        }
    }

    private fun AnnotatedString.Builder.applyJsTs(code: String, theme: EditorTheme) {
        val commentStyle = SpanStyle(color = theme.comment, fontStyle = FontStyle.Italic)
        val stringStyle = SpanStyle(color = theme.string)
        val tagStyle = SpanStyle(color = theme.tag)
        val componentStyle = SpanStyle(color = theme.typeToken, fontWeight = FontWeight.SemiBold)
        val keywordStyle = SpanStyle(color = theme.keyword, fontWeight = FontWeight.SemiBold)
        val typeStyle = SpanStyle(color = theme.typeToken)
        val numberStyle = SpanStyle(color = theme.number)
        val funcStyle = SpanStyle(color = theme.function)

        for (m in jsTsRegex.findAll(code)) {
            val start = m.range.first
            val end = m.range.last + 1
            when {
                m.groups[1] != null -> addStyle(commentStyle, start, end)
                m.groups[2] != null -> addStyle(stringStyle, start, end)
                m.groups[3] != null -> {
                    val v = m.value
                    val isComp = v.any { it.isUpperCase() }
                    addStyle(if (isComp) componentStyle else tagStyle, start, end)
                }
                m.groups[4] != null -> addStyle(keywordStyle, start, end)
                m.groups[5] != null -> addStyle(typeStyle, start, end)
                m.groups[6] != null -> addStyle(numberStyle, start, end)
                m.groups[7] != null -> addStyle(funcStyle, start, end)
            }
        }
    }

    private fun AnnotatedString.Builder.applyKotlinJava(code: String, theme: EditorTheme) {
        val commentStyle = SpanStyle(color = theme.comment, fontStyle = FontStyle.Italic)
        val stringStyle = SpanStyle(color = theme.string)
        val annotationStyle = SpanStyle(color = theme.attribute)
        val keywordStyle = SpanStyle(color = theme.keyword, fontWeight = FontWeight.SemiBold)
        val typeStyle = SpanStyle(color = theme.typeToken)
        val numberStyle = SpanStyle(color = theme.number)
        val funcStyle = SpanStyle(color = theme.function)

        for (m in kotlinJavaRegex.findAll(code)) {
            val start = m.range.first
            val end = m.range.last + 1
            when {
                m.groups[1] != null -> addStyle(commentStyle, start, end)
                m.groups[2] != null -> addStyle(stringStyle, start, end)
                m.groups[3] != null -> addStyle(annotationStyle, start, end)
                m.groups[4] != null -> addStyle(keywordStyle, start, end)
                m.groups[5] != null -> addStyle(typeStyle, start, end)
                m.groups[6] != null -> addStyle(numberStyle, start, end)
                m.groups[7] != null -> addStyle(funcStyle, start, end)
            }
        }
    }

    private fun AnnotatedString.Builder.applyPythonShell(code: String, theme: EditorTheme) {
        val commentStyle = SpanStyle(color = theme.comment, fontStyle = FontStyle.Italic)
        val stringStyle = SpanStyle(color = theme.string)
        val keywordStyle = SpanStyle(color = theme.keyword, fontWeight = FontWeight.SemiBold)
        val numberStyle = SpanStyle(color = theme.number)
        val funcStyle = SpanStyle(color = theme.function)

        for (m in pythonShellRegex.findAll(code)) {
            val start = m.range.first
            val end = m.range.last + 1
            when {
                m.groups[1] != null -> addStyle(commentStyle, start, end)
                m.groups[2] != null -> addStyle(stringStyle, start, end)
                m.groups[3] != null -> addStyle(keywordStyle, start, end)
                m.groups[4] != null -> addStyle(numberStyle, start, end)
                m.groups[5] != null -> addStyle(funcStyle, start, end)
            }
        }
    }

    private fun AnnotatedString.Builder.applyYaml(code: String, theme: EditorTheme) {
        val commentStyle = SpanStyle(color = theme.comment, fontStyle = FontStyle.Italic)
        val stringStyle = SpanStyle(color = theme.string)
        val keyStyle = SpanStyle(color = theme.property, fontWeight = FontWeight.SemiBold)
        val boolStyle = SpanStyle(color = theme.keyword)
        val numberStyle = SpanStyle(color = theme.number)

        for (m in yamlRegex.findAll(code)) {
            val start = m.range.first
            val end = m.range.last + 1
            when {
                m.groups[1] != null -> addStyle(commentStyle, start, end)
                m.groups[2] != null -> addStyle(stringStyle, start, end)
                m.groups[3] != null -> addStyle(keyStyle, start, end)
                m.groups[4] != null -> addStyle(boolStyle, start, end)
                m.groups[5] != null -> addStyle(numberStyle, start, end)
            }
        }
    }

    private fun AnnotatedString.Builder.applyMarkdown(code: String, theme: EditorTheme) {
        val headingStyle = SpanStyle(color = theme.accentColor, fontWeight = FontWeight.Bold)
        val codeStyle = SpanStyle(color = theme.string, background = theme.activeLineBg)
        val boldStyle = SpanStyle(color = theme.keyword, fontWeight = FontWeight.Bold)

        for (m in markdownHeadingRegex.findAll(code)) {
            addStyle(headingStyle, m.range.first, m.range.last + 1)
        }
        for (m in markdownCodeRegex.findAll(code)) {
            addStyle(codeStyle, m.range.first, m.range.last + 1)
        }
        for (m in markdownBoldRegex.findAll(code)) {
            addStyle(boldStyle, m.range.first, m.range.last + 1)
        }
    }
}

/**
 * VisualTransformation untuk Compose BasicTextField menggunakan enjin SyntaxHighlighter.
 */
class SyntaxHighlightTransformation(
    private val language: String,
    private val theme: EditorTheme,
    private val largeFileLimitKb: Int,
    private val searchMatches: List<IntRange>,
    private val activeMatchIndex: Int
) : VisualTransformation {
    override fun filter(text: AnnotatedString): TransformedText {
        val highlighted = SyntaxHighlighter.highlight(
            code = text.text,
            language = language,
            theme = theme,
            largeFileLimitKb = largeFileLimitKb,
            searchMatches = searchMatches,
            activeMatchIndex = activeMatchIndex
        )
        return TransformedText(highlighted, OffsetMapping.Identity)
    }
}
