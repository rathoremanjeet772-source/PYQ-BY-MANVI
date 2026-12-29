package com.pyqbymanvi.app.data.util

/**
 * Detects PYQ metadata from either the dedicated PYQ_Tag column
 * or embedded inside the question text (e.g., [REET 2022], (RAS Pre 2021), PYQ: LDC 2018).
 */
object PyqTagDetector {
    private val KNOWN_EXAMS = listOf(
        "REET", "RAS", "RPSC", "LDC", "PATWAR", "PATWARI", "VDO", "CET",
        "BSTC", "PTET", "SSC", "UPSC", "RAILWAY", "RRB", "SI", "PSI",
        "CTET", "UPTET", "HTET", "KVS", "NVS", "DSSSB", "POLICE",
        "CONSTABLE", "LAB ASSISTANT", "JR ACCOUNTANT", "JUNIOR ACCOUNTANT",
        "1ST GRADE", "2ND GRADE", "3RD GRADE", "FIRST GRADE", "SECOND GRADE",
        "GRADE-I", "GRADE-II", "GRADE-III", "SCHOOL LECTURER", "SR TEACHER",
        "HIGH COURT", "JEN", "AEN", "ACF", "FRO", "PTI", "LIBRARIAN",
        "GRAM SEVAK", "VANRAKSHAK", "VANPAL", "FOREST GUARD", "EO/RO",
        "PYQ", "PRE", "MAINS", "B.ED", "DEL.ED", "NET", "SET", "JRF",
        "RSMSSB", "RSSB"
    )

    private val BRACKETED_PYQ_REGEX = Regex(
        """[\[(]\s*([^\]\)]{3,48})\s*[\])]"""
    )

    private val PYQ_PREFIX_REGEX = Regex(
        """(?i)(?:PYQ|Exam)\s*[:\-]\s*([^\n\r\|;]{3,40})"""
    )

    private val YEAR_REGEX = Regex("""\b(19[89]\d|20[0-3]\d)\b""")

    fun detect(pyqTagColumn: String, questionText: String): String {
        val explicit = pyqTagColumn.trim()
        if (explicit.isNotEmpty() &&
            !explicit.equals("null", true) &&
            !explicit.equals("na", true) &&
            !explicit.equals("n/a", true) &&
            explicit != "-"
        ) {
            return cleanTag(explicit)
        }

        // Check explicit "PYQ: ..." pattern inside question
        PYQ_PREFIX_REGEX.find(questionText)?.let { match ->
            val candidate = cleanTag(match.groupValues[1])
            if (candidate.isNotBlank()) return candidate
        }

        // Check bracketed/parenthesized exam mentions with a year or known exam token
        for (match in BRACKETED_PYQ_REGEX.findAll(questionText)) {
            val inner = match.groupValues[1].trim()
            val upper = inner.uppercase()
            val hasExam = KNOWN_EXAMS.any { upper.contains(it) }
            val hasYear = YEAR_REGEX.containsMatchIn(inner)
            if (hasExam && (hasYear || upper.contains("PYQ"))) {
                return cleanTag(inner)
            }
            if (hasExam && inner.length <= 28) {
                return cleanTag(inner)
            }
        }

        return ""
    }

    private fun cleanTag(raw: String): String {
        return raw.trim()
            .replace(Regex("^PYQ\\s*[:\\-]\\s*", RegexOption.IGNORE_CASE), "")
            .replace(Regex("\\s+"), " ")
            .trim('[', ']', '(', ')', ' ', ',', ';')
            .take(48)
    }
}
