package com.smartscheduler.ai

import java.text.Normalizer

/**
 * Tách các buổi học từ chữ đã OCR của ảnh thời khoá biểu, không dùng AI.
 * Hỗ trợ 2 kiểu ảnh:
 *  - Bảng tuần (qldt.ptit.edu.vn): hàng tiêu đề "Thứ 2 ... Thứ 7", mỗi cột là một ngày.
 *  - Danh sách (app PTIT): tiêu đề ngày "Thứ hai, 30/11/2026" rồi tên môn, giờ, phòng.
 */
object TimetableParser {

    data class Line(val text: String, val left: Int, val top: Int, val right: Int, val bottom: Int) {
        val cx get() = (left + right) / 2
        val norm: String = fold(text)
    }

    /** dayOfWeek: 0 = CN, 1 = T2 ... 6 = T7. */
    data class Session(val day: Int, val start: String, val end: String, val title: String, val room: String)

    private val TIME = Regex("(\\d{1,2})\\s*[:.h]\\s*(\\d{2})\\D{1,8}?(\\d{1,2})\\s*[:.h]\\s*(\\d{2})")
    private val ROOM = Regex("\\d{2,4}\\s*-\\s*[a-z]\\d+", RegexOption.IGNORE_CASE)
    private val CODE = Regex("\\(\\s*[A-Z]{2,}[A-Z0-9_]*\\d[^)]*\\)?")
    private val WORD_DAYS = mapOf("hai" to 1, "ba" to 2, "tu" to 3, "nam" to 4, "sau" to 5, "bay" to 6)

    fun parse(lines: List<Line>): List<Session> {
        val sorted = lines.filter { it.text.isNotBlank() }.sortedWith(compareBy({ it.top }, { it.left }))
        val headers = sorted.mapNotNull { l -> dayOf(l.norm)?.let { l to it } }
        // Bảng tuần: ít nhất 3 tiêu đề ngày nằm cùng một hàng.
        val row = headers.groupBy { it.first.top / 40 }.values.maxByOrNull { it.size }.orEmpty()
        val result = if (row.size >= 3) parseGrid(sorted, row) else parseList(sorted)
        return result.distinctBy { Triple(it.day, it.start, it.title.lowercase()) }
    }

    // ── Bảng tuần ─────────────────────────────────────────────────────

    private fun parseGrid(lines: List<Line>, header: List<Pair<Line, Int>>): List<Session> {
        val cols = header.sortedBy { it.first.cx }
        val headerBottom = cols.maxOf { it.first.bottom }
        val colWidth = if (cols.size > 1) (cols.last().first.cx - cols.first().first.cx) / (cols.size - 1) else 300
        val out = mutableListOf<Session>()
        for ((h, day) in cols) {
            val inCol = lines.filter {
                it.top > headerBottom && kotlin.math.abs(it.cx - h.cx) < colWidth / 2 && it !== h
            }
            var block = mutableListOf<Line>()
            for (l in inCol) {
                val t = TIME.find(l.norm)
                if (t == null) { block.add(l); continue }
                out += session(day, t, block)
                block = mutableListOf()
            }
        }
        return out
    }

    /** Một ô trong bảng: các dòng đầu là tên môn, rồi "Nhóm:", "Phòng:", "GV:", cuối cùng là giờ. */
    private fun session(day: Int, t: MatchResult, block: List<Line>): Session {
        val titleLines = block.takeWhile { l -> listOf("nhom", "phong", "gv", "giang vien").none { l.norm.startsWith(it) } }
            .filterNot { it.norm.matches(Regex("[\\d\\s:.]+")) }
        val roomLine = block.firstOrNull { it.norm.startsWith("phong") }
        return Session(day, hm(t, 1), hm(t, 3), cleanTitle(titleLines.joinToString(" ") { it.text }), room(roomLine?.text))
    }

    // ── Danh sách theo ngày ───────────────────────────────────────────

    private fun parseList(lines: List<Line>): List<Session> {
        val out = mutableListOf<Session>()
        var day: Int? = null
        var pending = mutableListOf<Line>()
        var waitingRoom = -1 // vị trí buổi vừa thêm, dòng kế tiếp là phòng
        for (l in lines) {
            val d = dayOf(l.norm)
            if (d != null && TIME.find(l.norm) == null) {
                day = d; pending = mutableListOf(); waitingRoom = -1; continue
            }
            val t = TIME.find(l.norm)
            if (t != null && day != null) {
                val title = pending.lastOrNull { it.norm.any { c -> c.isLetter() } }?.text.orEmpty()
                out += Session(day, hm(t, 1), hm(t, 3), cleanTitle(title), "")
                waitingRoom = out.lastIndex
                pending = mutableListOf()
                continue
            }
            if (waitingRoom >= 0) {
                out[waitingRoom] = out[waitingRoom].copy(room = room(l.text))
                waitingRoom = -1
                continue
            }
            pending.add(l)
        }
        return out.filter { it.title.isNotBlank() }
    }

    // ── Tiện ích ──────────────────────────────────────────────────────

    /** Bỏ dấu, chữ thường, để so khớp dù OCR đọc thiếu dấu. */
    fun fold(s: String): String =
        Normalizer.normalize(s, Normalizer.Form.NFD).replace(Regex("\\p{Mn}+"), "")
            .replace('đ', 'd').replace('Đ', 'D').lowercase().trim()

    fun dayOf(n: String): Int? {
        Regex("^thu\\s*([2-7])\\b").find(n)?.let { return it.groupValues[1].toInt() - 1 }
        Regex("^thu\\s+(hai|ba|tu|nam|sau|bay)\\b").find(n)?.let { return WORD_DAYS[it.groupValues[1]] }
        if (n.startsWith("chu nhat") || n == "cn" || n.startsWith("cn ")) return 0
        return null
    }

    private fun hm(m: MatchResult, i: Int): String =
        "%02d:%s".format(m.groupValues[i].toInt().coerceIn(0, 23), m.groupValues[i + 1])

    private fun room(text: String?): String {
        if (text.isNullOrBlank()) return ""
        ROOM.find(text)?.let { return it.value.replace(" ", "").uppercase() }
        val after = text.substringAfter(":", text).substringBefore("(").trim()
        return if (fold(after).startsWith("khong co")) "" else after
    }

    private fun cleanTitle(t: String): String =
        t.replace(CODE, "").replace(Regex("\\s+"), " ").trim().trimEnd('(', '-', ':').trim()
}
