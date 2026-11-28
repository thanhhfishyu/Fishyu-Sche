# SmartScheduler — Thời Gian Biểu Cá Nhân Hóa Cho Sinh Viên (Android)

Ứng dụng Android (Kotlin + Jetpack Compose + Material 3) giúp sinh viên đại học cân bằng giữa **học tập**, **làm thêm**, **deadline**, **nhắc nhở sinh hoạt**, tích hợp **AI miễn phí (Google AI Studio & Groq)** và **tùy biến theme từ ảnh**.

## Tính năng chính

1. **Tổng quan (Dashboard)**
   - Thống kê nhanh: việc đang chờ, đã hoàn thành, deadline trong 24h tới.
   - Đánh giá năng suất & gợi ý sắp xếp lịch bằng AI.
   - Xem nhanh lịch trình hôm nay và các deadline cận kề.

2. **Thời gian biểu (Schedule)**
   - Quản lý lịch học / lịch làm việc cố định theo từng ngày trong tuần (T2 - CN).
   - Nút **AI Gợi ý**: tự động phân tích danh sách task + lịch cố định, đề xuất khung giờ học/làm tối ưu không chồng chéo (kèm Pomodoro).

3. **Công việc & Deadline (Tasks)**
   - Phân loại: Học tập (`study`), Làm việc (`work`), Cá nhân (`personal`).
   - Mức độ ưu tiên (Cao / Vừa / Thấp), thời gian ước tính, lọc và sắp xếp.

4. **Nhắc nhở thông minh & Nhắc nhanh (Reminders)**
   - **Nhắc nhanh 1 chạm**: 💧 Uống nước, ☂️ Mang ô trước khi ra ngoài, 🐱 Cho pet ăn, 💊 Uống thuốc, 🏃 Vận động, 📖 Chuẩn bị bài.
   - Tự tạo nhắc nhở tạm thời theo số phút, dùng `AlarmManager` + `BootReceiver` (không mất lịch khi khởi động lại máy).
   - `DeadlineCheckWorker` (WorkManager) tự động kiểm tra và báo thông báo khi gần đến deadline.

5. **Theme tùy chỉnh từ ảnh (Dynamic Image Theme)**
   - Chọn chế độ **Sáng / Tối / Từ ảnh**.
   - Đẩy bất kỳ ảnh nào từ máy lên, `ThemeManager` dùng `Android Palette API` trích xuất bảng màu chủ đạo để phối lại giao diện Material 3.

6. **Tích hợp AI miễn phí (BYOK - Bring Your Own Key)**
   - Hỗ trợ **Google AI (Gemini 2.0 Flash)** và **Groq (Llama 3.3 70B)**.
   - Có ô dán API Key trực tiếp trong màn hình **Cài đặt** + nút **Kiểm tra kết nối**.

## Hướng dẫn lấy API Key miễn phí

- **Google AI Studio**: Truy cập `https://aistudio.google.com/apikey` → đăng nhập Google → nhấn **Create API key** → copy key (`AIza...`) dán vào Cài đặt.
- **Groq Cloud**: Truy cập `https://console.groq.com/keys` → tạo tài khoản miễn phí → **Create API Key** → copy key (`gsk_...`) dán vào Cài đặt.

## Cách mở và build app

1. Mở **Android Studio** (Hedgehog / Iguana / Jellyfish hoặc mới hơn).
2. Chọn **Open** → trỏ đến thư mục `SmartScheduler`.
3. Chờ Gradle đồng bộ (Android SDK 34, JDK 17).
4. Kết nối điện thoại Android (API 26+) hoặc tạo Android Emulator rồi nhấn **Run** (▶).
