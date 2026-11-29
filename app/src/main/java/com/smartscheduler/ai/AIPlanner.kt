package com.smartscheduler.ai

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Base64
import com.google.gson.Gson
import com.google.gson.JsonParser
import com.smartscheduler.data.local.AppDatabase
import com.smartscheduler.data.local.entity.ScheduleBlockEntity
import com.smartscheduler.data.preferences.UserPreferences
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

/**
 * Hai việc AI làm với lịch:
 *  - [importTimetable]: đọc ảnh chụp thời khoá biểu rồi tạo lịch cố định.
 *  - [planTasks]: xếp các công việc chưa xong vào chỗ trống của 7 ngày tới.
 */
object AIPlanner {

    const val TYPE_IMPORTED = "class"
    const val TYPE_PLAN = "ai_plan"
    /** Buổi AI xếp mà bạn đã sửa tay: được giữ nguyên khi xếp lại. */
    const val TYPE_PLAN_LOCKED = "ai_plan_locked"
    private const val IMPORT_TAG = "[ảnh]"

    private val DAY_CODES = listOf("CN", "T2", "T3", "T4", "T5", "T6", "T7") // khớp dayOfWeek 0 = CN

    data class Slot(
        val day: String? = null,
        val start: String? = null,
        val end: String? = null,
        val title: String? = null,
        val room: String? = null,
        val note: String? = null,
        val taskId: Long? = null
    )

    data class PlanResult(val count: Int, val summary: String)

    // ── Quét ảnh thời khoá biểu ────────────────────────────────────────

    /** Quét ảnh thời khoá biểu bằng nhận dạng chữ trên máy (ML Kit), không dùng AI, không cần mạng. */
    suspend fun importTimetable(context: Context, uri: Uri): Result<Int> = withContext(Dispatchers.IO) {
        runCatching {
            val lines = ocrLines(context, uri)
            val sessions = TimetableParser.parse(lines)
            require(sessions.isNotEmpty()) {
                "Không tìm thấy buổi học nào. Hãy chụp màn hình thời khoá biểu (bảng tuần trên qldt hoặc danh sách trong app PTIT), để rõ chữ thứ và giờ học."
            }
            val dao = AppDatabase.getInstance(context).scheduleDao()
            // Quét lại thì thay lịch đã quét lần trước, giữ nguyên lịch bạn tự thêm.
            dao.deleteImported("%$IMPORT_TAG%")
            sessions.forEach { s ->
                dao.insertBlock(
                    ScheduleBlockEntity(
                        title = s.title.ifBlank { "Lớp học" },
                        description = IMPORT_TAG,
                        startTime = timeToday(s.start),
                        endTime = timeToday(s.end),
                        dayOfWeek = s.day,
                        type = TYPE_IMPORTED,
                        color = "#0077B6",
                        location = s.room,
                        isFixed = true
                    )
                )
            }
            sessions.size
        }
    }

    private suspend fun ocrLines(context: Context, uri: Uri): List<TimetableParser.Line> {
        val image = com.google.mlkit.vision.common.InputImage.fromFilePath(context, uri)
        val recognizer = com.google.mlkit.vision.text.TextRecognition.getClient(
            com.google.mlkit.vision.text.latin.TextRecognizerOptions.DEFAULT_OPTIONS
        )
        val text = kotlinx.coroutines.suspendCancellableCoroutine<com.google.mlkit.vision.text.Text> { cont ->
            recognizer.process(image)
                .addOnSuccessListener { cont.resume(it) {} }
                .addOnFailureListener { cont.resumeWith(Result.failure(it)) }
        }
        recognizer.close()
        val out = mutableListOf<TimetableParser.Line>()
        for (block in text.textBlocks) for (line in block.lines) {
            val box = line.boundingBox ?: continue
            // Hàng tiêu đề bảng tuần đôi khi bị đọc liền thành một dòng ("Thứ 2 (30/11) Thứ 3 (01/12)"): tách theo từng chữ "Thứ".
            val heads = Regex("thu\\s*[2-7]").findAll(TimetableParser.fold(line.text)).count()
            if (heads >= 2) {
                var cur = mutableListOf<com.google.mlkit.vision.text.Text.Element>()
                val groups = mutableListOf<List<com.google.mlkit.vision.text.Text.Element>>()
                for (el in line.elements) {
                    if (TimetableParser.fold(el.text) == "thu" && cur.isNotEmpty()) { groups += cur; cur = mutableListOf() }
                    cur += el
                }
                if (cur.isNotEmpty()) groups += cur
                for (g in groups) {
                    val rs = g.mapNotNull { it.boundingBox }
                    if (rs.isEmpty()) continue
                    out += TimetableParser.Line(g.joinToString(" ") { it.text },
                        rs.minOf { it.left }, rs.minOf { it.top }, rs.maxOf { it.right }, rs.maxOf { it.bottom })
                }
            } else {
                out += TimetableParser.Line(line.text, box.left, box.top, box.right, box.bottom)
            }
        }
        return out
    }

    // ── AI xếp công việc vào lịch ─────────────────────────────────────

    suspend fun planTasks(context: Context): Result<PlanResult> = withContext(Dispatchers.IO) {
        runCatching {
            val prefs = UserPreferences(context)
            val db = AppDatabase.getInstance(context)
            val tasks = db.taskDao().getActiveTasks().first().filter { !it.isCompleted }
            require(tasks.isNotEmpty()) { "Chưa có công việc nào để xếp. Thêm việc ở mục Công việc trước." }
            val fixed = db.scheduleDao().getAllBlocks().first().filter { it.type != TYPE_PLAN }
            val notes = prefs.planNotes.first().trim()

            val now = Calendar.getInstance()
            val todayIdx = now.get(Calendar.DAY_OF_WEEK) - 1
            val order = (0 until 7).map { DAY_CODES[(todayIdx + it) % 7] }
            val hm = SimpleDateFormat("HH:mm", Locale.US)
            val dmy = SimpleDateFormat("EEE dd/MM HH:mm", Locale("vi", "VN"))

            val busy = order.joinToString("\n") { code ->
                val day = DAY_CODES.indexOf(code)
                val list = fixed.filter { it.dayOfWeek == day }.sortedBy { minutes(it.startTime) }
                "$code: " + if (list.isEmpty()) "trống" else list.joinToString(", ") {
                    val tag = if (it.type == TYPE_PLAN_LOCKED) " (đã xếp sẵn cho việc id=${it.taskId})" else ""
                    "${hm.format(Date(it.startTime))}-${hm.format(Date(it.endTime))} ${it.title}$tag"
                }
            }
            val todo = tasks.joinToString("\n") { t ->
                val p = when (t.priority) { 1 -> "cao"; 2 -> "vừa"; else -> "thấp" }
                val dl = t.deadline?.let { dmy.format(Date(it)) } ?: "không có"
                "id=${t.id} | ${t.title} | ${t.estimatedMinutes} phút | ưu tiên $p | deadline $dl | ${t.description}"
            }
            val prompt = """
                Bạn xếp lịch cho một sinh viên. Bây giờ là ${dmy.format(now.time)} (${order[0]}).
                Lịch cố định 7 ngày tới, theo thứ tự từ hôm nay:
                $busy

                Việc cần xếp:
                $todo
                ${if (notes.isNotBlank()) "\nYÊU CẦU RIÊNG CỦA NGƯỜI DÙNG (quan trọng nhất, ưu tiên hơn các quy tắc dưới nếu mâu thuẫn):\n$notes\n" else ""}
                Quy tắc:
                - Chỉ xếp vào khoảng trống, không chồng lên lịch cố định, chừa 15 phút đi lại trước/sau buổi học.
                - Giờ thức 06:30-23:00; ăn trưa 11:30-12:30 và ăn tối 18:00-19:00 để trống.
                - Hôm nay chỉ xếp sau ${hm.format(now.time)}.
                - Việc có deadline gần và ưu tiên cao xếp trước, phải xong trước deadline.
                - Việc dài hơn 90 phút thì chia thành nhiều buổi, mỗi buổi 45-90 phút.
                - Buổi ghi "đã xếp sẵn cho việc id=..." là người dùng tự chốt: không xếp lại, chỉ xếp phần thời gian còn thiếu của việc đó.
                Trả JSON: {"summary":"1-2 câu tóm tắt cách xếp","items":[{"day":"T2..CN","start":"HH:mm","end":"HH:mm","taskId":số,"title":"tên ngắn","note":"lý do ngắn"}]}
                Chỉ trả JSON.
            """.trimIndent()

            val gKey = prefs.googleAiKey.first()
            val qKey = prefs.groqKey.first()
            require(gKey.isNotBlank() || qKey.isNotBlank()) { "Chưa có API key. Vào Cài đặt để nhập key." }
            // Thử nhà cung cấp bạn chọn trước, lỗi thì thử cái còn lại.
            val preferGroq = prefs.preferredAiProvider.first() != "google"
            val tries = buildList<suspend () -> Result<String>> {
                val gemini: suspend () -> Result<String> = { GoogleAIProvider(gKey).generateWithImage(prompt, null, json = true) }
                val groq: suspend () -> Result<String> = { GroqProvider(qKey).generate(prompt, json = true) }
                if (preferGroq) { if (qKey.isNotBlank()) add(groq); if (gKey.isNotBlank()) add(gemini) }
                else { if (gKey.isNotBlank()) add(gemini); if (qKey.isNotBlank()) add(groq) }
            }
            var firstError: Throwable? = null
            var raw: String? = null
            for (t in tries) {
                val r = t()
                if (r.isSuccess) { raw = r.getOrThrow(); break }
                if (firstError == null) firstError = r.exceptionOrNull()
            }
            if (raw == null) throw firstError ?: IllegalStateException("AI không trả lời")

            val obj = @Suppress("DEPRECATION") JsonParser().parse(extractJson(raw, '{', '}')).asJsonObject
            val summary = obj.get("summary")?.asString.orEmpty()
            val items = Gson().fromJson(obj.getAsJsonArray("items"), Array<Slot>::class.java).orEmpty()
                .filter { it.day in DAY_CODES && it.start != null && it.end != null }
            require(items.isNotEmpty()) { "AI chưa xếp được việc nào, thử lại nhé." }

            val dao = db.scheduleDao()
            dao.deleteByType(TYPE_PLAN)
            items.forEach { s ->
                val task = tasks.firstOrNull { it.id == s.taskId }
                dao.insertBlock(
                    ScheduleBlockEntity(
                        title = task?.title ?: s.title.orEmpty().ifBlank { "Công việc" },
                        description = s.note.orEmpty(),
                        startTime = timeToday(s.start!!),
                        endTime = timeToday(s.end!!),
                        dayOfWeek = DAY_CODES.indexOf(s.day),
                        type = TYPE_PLAN,
                        color = "#E76F51",
                        isFixed = false,
                        taskId = task?.id
                    )
                )
            }
            PlanResult(items.size, summary)
        }
    }

    // ── Tiện ích ──────────────────────────────────────────────────────

    fun describe(e: Throwable): String = when {
        e is retrofit2.HttpException && e.code() == 503 -> "máy chủ đang quá tải (503)"
        e is retrofit2.HttpException && e.code() == 429 -> "hết lượt miễn phí, thử lại sau ít phút (429)"
        e is retrofit2.HttpException && e.code() in 400..403 -> "key sai hoặc ảnh không hợp lệ (${e.code()}${errorBody(e)})"
        e is retrofit2.HttpException -> "lỗi ${e.code()}${errorBody(e)}"
        e is java.net.SocketTimeoutException -> "trả lời quá lâu"
        e is java.net.UnknownHostException -> "không có mạng"
        else -> e.message ?: e.javaClass.simpleName
    }

    private fun errorBody(e: retrofit2.HttpException): String =
        runCatching { e.response()?.errorBody()?.string()?.let { Regex("\"message\"\\s*:\\s*\"([^\"]{0,120})").find(it)?.groupValues?.get(1) } }
            .getOrNull()?.let { ": $it" } ?: ""

    private fun parseSlots(raw: String): List<Slot> =
        Gson().fromJson(extractJson(raw, '[', ']'), Array<Slot>::class.java)?.toList().orEmpty()

    /** Groq có thể bọc JSON trong ```; cắt lấy phần JSON. */
    private fun extractJson(raw: String, open: Char, close: Char): String {
        val a = raw.indexOf(open)
        val b = raw.lastIndexOf(close)
        require(a >= 0 && b > a) { "AI trả về sai định dạng, thử lại nhé." }
        return raw.substring(a, b + 1)
    }

    private fun timeToday(hhmm: String): Long {
        val (h, m) = hhmm.trim().split(":").map { it.trim().toInt() }
        return Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, h); set(Calendar.MINUTE, m)
            set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }

    fun minutes(millis: Long): Int =
        Calendar.getInstance().apply { timeInMillis = millis }.let { it.get(Calendar.HOUR_OF_DAY) * 60 + it.get(Calendar.MINUTE) }

    /** Thu ảnh về cạnh dài 1600px, JPEG, để gửi nhanh mà Gemini vẫn đọc rõ chữ. */
    private fun encodeImage(context: Context, uri: Uri): String {
        val resolver = context.contentResolver
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
        var sample = 1
        while (maxOf(bounds.outWidth, bounds.outHeight) / (sample * 2) >= 1600) sample *= 2
        val bmp = resolver.openInputStream(uri)?.use {
            BitmapFactory.decodeStream(it, null, BitmapFactory.Options().apply { inSampleSize = sample })
        } ?: error("Không mở được ảnh")
        val out = ByteArrayOutputStream()
        bmp.compress(Bitmap.CompressFormat.JPEG, 85, out)
        return Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP)
    }
}
