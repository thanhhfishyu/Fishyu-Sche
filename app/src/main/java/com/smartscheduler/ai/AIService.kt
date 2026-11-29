package com.smartscheduler.ai

import com.smartscheduler.data.local.entity.ScheduleBlockEntity
import com.smartscheduler.data.local.entity.TaskEntity
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class AIService(private val provider: AIProvider) {

    suspend fun suggestSchedule(
        tasks: List<TaskEntity>,
        existingBlocks: List<ScheduleBlockEntity>
    ): Result<String> {
        if (!provider.isConfigured()) {
            return Result.failure(IllegalStateException("API key chưa được cấu hình. Vui lòng vào Cài đặt để nhập key."))
        }

        val viLocale = Locale("vi", "VN")
        val deadlineFormat = SimpleDateFormat("dd/MM/yyyy HH:mm", viLocale)
        val timeFormat = SimpleDateFormat("HH:mm", viLocale)

        val taskSummary = if (tasks.isEmpty()) {
            "(Chưa có công việc nào đang chờ)"
        } else {
            tasks.joinToString("\n") { t ->
                val deadline = t.deadline?.let { deadlineFormat.format(Date(it)) } ?: "Không có"
                val priorityLabel = when (t.priority) {
                    1 -> "Cao"
                    2 -> "Vừa"
                    else -> "Thấp"
                }
                "- ${t.title} | Loại: ${t.category} | Ưu tiên: $priorityLabel | Deadline: $deadline | Ước tính: ${t.estimatedMinutes} phút"
            }
        }

        val dayNames = listOf("CN", "T2", "T3", "T4", "T5", "T6", "T7")
        val blockSummary = if (existingBlocks.isEmpty()) {
            "(Lịch đang trống)"
        } else {
            existingBlocks.joinToString("\n") { b ->
                val day = dayNames.getOrElse(b.dayOfWeek) { "?" }
                "- [$day] ${b.title}: ${timeFormat.format(Date(b.startTime))} - ${timeFormat.format(Date(b.endTime))} (${b.type})"
            }
        }

        val prompt = """
Bạn là trợ lý lập lịch thông minh dành cho sinh viên đại học Việt Nam (cân bằng giữa học tập, làm thêm và nghỉ ngơi).
Hãy phân tích danh sách công việc và thời gian biểu cố định hiện tại, sau đó đề xuất lịch trình tối ưu.

CÔNG VIỆC CẦN LÀM:
$taskSummary

LỊCH TRÌNH HIỆN TẠI:
$blockSummary

Yêu cầu:
1. Ưu tiên tuyệt đối các công việc có deadline gần và mức ưu tiên cao.
2. Tránh hoàn toàn việc xếp trùng giờ với lịch học/làm cố định.
3. Xen kẽ các khoảng nghỉ ngắn (ví dụ 50 phút học/làm - 10 phút nghỉ).
4. Đề xuất khung giờ phù hợp với sinh hoạt sinh viên (sáng học sâu, chiều làm việc nhóm/thực hành, tối ôn bài/làm việc nhẹ).
5. Trả lời bằng tiếng Việt, ngắn gọn, rõ ràng theo từng khung giờ cụ thể.
""".trimIndent()

        return provider.generateResponse(prompt)
    }

    suspend fun analyzeProductivity(
        completedCount: Int,
        pendingCount: Int,
        categories: Map<String, Int>,
        upcomingDeadlinesCount: Int = 0
    ): Result<String> {
        if (!provider.isConfigured()) {
            return Result.failure(IllegalStateException("API key chưa được cấu hình. Vui lòng vào Cài đặt để nhập key."))
        }

        val catSummary = if (categories.isEmpty()) {
            "Chưa có dữ liệu phân loại"
        } else {
            categories.entries.joinToString(", ") { "${it.key}: ${it.value}" }
        }

        val prompt = """
Hãy đóng vai cố vấn quản lý thời gian cho sinh viên đại học và đánh giá năng suất dựa trên dữ liệu sau:
- Số công việc đã hoàn thành: $completedCount
- Số công việc đang chờ: $pendingCount
- Deadline sắp tới (trong 24h): $upcomingDeadlinesCount
- Phân bố theo nhóm: $catSummary

Hãy:
1. Nhận xét ngắn gọn về tình trạng cân bằng học tập - làm việc - cá nhân.
2. Cảnh báo nếu có nguy cơ quá tải hoặc trễ deadline.
3. Đưa ra 3 gợi ý hành động cụ thể ngay hôm nay.
Trình bày bằng Markdown tiếng Việt, NGẮN (tối đa 120 chữ):
- Một bảng 2 cột | Chỉ số | Nhận xét | cho phần 1 và 2.
- Phần 3 là danh sách 3 dòng, mỗi dòng một hành động, không giải thích dài.
""".trimIndent()

        return provider.generateResponse(prompt)
    }

    suspend fun generateSmartReminders(
        currentHour: Int,
        existingReminders: List<String>
    ): Result<String> {
        if (!provider.isConfigured()) {
            return Result.failure(IllegalStateException("API key chưa được cấu hình. Vui lòng vào Cài đặt để nhập key."))
        }

        val existing = if (existingReminders.isEmpty()) "Chưa có" else existingReminders.joinToString(", ")
        val prompt = """
Hiện tại là $currentHour giờ. Người dùng là sinh viên đại học tại Việt Nam.
Các nhắc nhở hiện có: $existing.

Hãy gợi ý 4 nhắc nhở nhanh hữu ích, thiết thực cho khung giờ hiện tại (ví dụ: uống nước, mang ô nếu ra ngoài, cho thú cưng ăn, nghỉ mắt 5 phút, chuẩn bị tài liệu cho buổi học tới, ngủ sớm...).
Trả lời bằng tiếng Việt, dạng danh sách Markdown, mỗi gợi ý 1 dòng ngắn (dưới 12 chữ) có emoji ở đầu.
""".trimIndent()

        return provider.generateResponse(prompt)
    }

    suspend fun testConnection(): Result<String> {
        return provider.generateResponse("Trả lời đúng 1 câu ngắn bằng tiếng Việt: Kết nối AI thành công!")
    }

    companion object {
        fun createProvider(preferredProvider: String, googleKey: String, groqKey: String): AIProvider {
            // Mặc định Groq (nhanh, ổn định); chỉ dùng Gemini khi bạn chọn Gemini hoặc không có key Groq.
            return when (preferredProvider) {
                "google" -> if (googleKey.isNotBlank()) GoogleAIProvider(googleKey) else GroqProvider(groqKey)
                else -> if (groqKey.isNotBlank()) GroqProvider(groqKey) else GoogleAIProvider(googleKey)
            }
        }
    }
}
