package com.smartscheduler
import com.smartscheduler.ai.TimetableParser
import com.smartscheduler.ai.TimetableParser.Line
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
class TimetableParserTest {
    private fun L(t: String, x: Int, y: Int, w: Int = 150) = Line(t, x, y, x + w, y + 18)
    @Test fun grid() {
        val c = listOf(45, 210, 375, 540, 705, 870)
        val lines = mutableListOf(L("THỜI KHÓA BIỂU DẠNG TUẦN", 40, 340, 300), L("Tuần 17 [từ ngày 30/11/2026 đến ngày 06/12/2026]", 40, 460, 900))
        listOf("Thứ 2 (30/11)","Thứ 3 (01/12)","Thứ 4 (02/12)","Thứ 5 (03/12)","Thứ 6 (04/12)","Thứ 7 (05/12)").forEachIndexed { i, s -> lines += L(s, c[i]+30, 572, 110) }
        fun cell(col: Int, y: Int, vararg t: String) = t.forEachIndexed { i, s -> lines += L(s, c[col]+5, y + i*20) }
        cell(0, 610, "Tiếng Anh (Course", "1_CLC) (BAS1162_CLC)", "Nhóm: 10", "Phòng: 902-A2-902-A2", "(CS Hà Đông)", "GV: Nguyễn Thị", "Phương Nhung", "07:00 → 10:50")
        cell(0, 1350, "Đại số (BAS1201_CLC)", "Nhóm: 06", "Phòng: 305-A3-305-", "A3(CS Hà Đông)", "GV: Ngô Thị Kim Quy", "14:00 → 15:50")
        cell(2, 955, "Giải tích 1", "(BAS1203_CLC)", "Nhóm: 07", "Phòng: 801-A2-801-", "A2(CS Hà Đông)", "GV: Nguyễn Thị Thu", "10:00 → 11:50")
        cell(4, 610, "Nhập môn tin học và an", "toàn thông tin", "(SEC1101_CLC)", "Nhóm: 01", "Phòng: 801-A2-801-", "GV: Vũ Minh Mạnh", "07:00 → 08:50")
        cell(4, 790, "Nhập môn tin học và an", "toàn thông tin", "(SEC1101_CLC)", "Nhóm: 01", "Phòng: 801-A2-801-", "GV: Vũ Minh Mạnh", "09:00 → 09:50")
        cell(5, 1195, "Tiếng Anh (Course", "1_CLC) (BAS1162_CLC)", "Nhóm: 10", "Phòng: 1001-A2-1001-", "GV: Vũ Thị Sâm", "13:00 → 16:50")
        val r = TimetableParser.parse(lines.shuffled())
        r.forEach { println(it) }
        assertEquals(6, r.size)
        assertTrue(r.any { it.day == 1 && it.start == "07:00" && it.end == "10:50" && it.room == "902-A2" && it.title == "Tiếng Anh (Course 1_CLC)" })
        assertTrue(r.any { it.day == 5 && it.start == "09:00" && it.title == "Nhập môn tin học và an toàn thông tin" })
        assertTrue(r.any { it.day == 6 && it.start == "13:00" && it.room == "1001-A2" })
    }
    @Test fun list() {
        val t = listOf("Thời khoá biểu","Tháng 11/2026","T2","T3","Thứ hai, 30/11/2026","Tiếng Anh (Course 1_CLC)","07:00 - 10:50","902-A2","Đại số","14:00 - 15:50","Không có phòng","Thứ ba, 01/12/2026","Tiếng Anh (Course 1_CLC)","07:00 - 10:50","1001-A2","Thứ tư, 02/12/2026","Giải tích 1","10:00 - 11:50","801-A2")
        val r = TimetableParser.parse(t.mapIndexed { i, s -> L(s, 50, 100 + i * 40, 600) })
        r.forEach { println(it) }
        assertEquals(4, r.size)
        assertTrue(r.any { it.day == 1 && it.title == "Đại số" && it.room == "" && it.start == "14:00" })
        assertTrue(r.any { it.day == 3 && it.title == "Giải tích 1" && it.room == "801-A2" })
    }
}
