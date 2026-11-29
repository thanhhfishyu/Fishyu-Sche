package com.smartscheduler.ai

import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.Body
import retrofit2.http.POST
import retrofit2.http.Query
import java.util.concurrent.TimeUnit

data class GeminiRequest(
    val contents: List<GeminiContent>,
    val generationConfig: GeminiGenConfig? = null
)

data class GeminiGenConfig(
    val responseMimeType: String? = null,
    val temperature: Double? = null
)

data class GeminiInline(
    val mime_type: String,
    val data: String
)

data class GeminiContent(
    val parts: List<GeminiPart>
)

data class GeminiPart(
    val text: String? = null,
    val inline_data: GeminiInline? = null
)

data class GeminiResponse(
    val candidates: List<GeminiCandidate>? = null,
    val error: GeminiError? = null
)

data class GeminiCandidate(
    val content: GeminiContent? = null
)

data class GeminiError(
    val message: String? = null
)

interface GoogleAIApi {
    @POST("v1beta/models/{model}:generateContent")
    suspend fun generateContent(
        @retrofit2.http.Path("model", encoded = true) model: String,
        @Query("key") apiKey: String,
        @Body request: GeminiRequest
    ): GeminiResponse
}

class GoogleAIProvider(private val apiKey: String) : AIProvider {

    private val api: GoogleAIApi by lazy {
        val logging = HttpLoggingInterceptor().apply {
            level = HttpLoggingInterceptor.Level.BASIC
        }
        val client = OkHttpClient.Builder()
            .addInterceptor(logging)
            .connectTimeout(30, TimeUnit.SECONDS)
            .readTimeout(150, TimeUnit.SECONDS)
            .callTimeout(180, TimeUnit.SECONDS)
            .build()

        Retrofit.Builder()
            .baseUrl("https://generativelanguage.googleapis.com/")
            .client(client)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(GoogleAIApi::class.java)
    }

    override fun isConfigured(): Boolean = apiKey.isNotBlank()

    override suspend fun generateResponse(prompt: String): Result<String> {
        if (!isConfigured()) {
            return Result.failure(IllegalStateException("Google AI API key chưa được cấu hình"))
        }
        return try {
            val request = GeminiRequest(
                contents = listOf(GeminiContent(parts = listOf(GeminiPart(text = prompt))))
            )
            val response = callWithRetry(request)
            val text = response.candidates
                ?.firstOrNull()
                ?.content
                ?.parts
                ?.firstOrNull()
                ?.text
            if (!text.isNullOrBlank()) {
                Result.success(text.trim())
            } else {
                val errMsg = response.error?.message ?: "Không nhận được phản hồi từ Google AI"
                Result.failure(Exception(errMsg))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    /** Gửi prompt kèm ảnh (base64), có thể yêu cầu Gemini trả JSON thuần. */
    suspend fun generateWithImage(
        prompt: String,
        imageBase64: String?,
        mimeType: String = "image/jpeg",
        json: Boolean = false
    ): Result<String> {
        if (!isConfigured()) {
            return Result.failure(IllegalStateException("Cần Google AI key để dùng tính năng này"))
        }
        return try {
            val parts = buildList {
                if (imageBase64 != null) add(GeminiPart(inline_data = GeminiInline(mimeType, imageBase64)))
                add(GeminiPart(text = prompt))
            }
            val request = GeminiRequest(
                contents = listOf(GeminiContent(parts = parts)),
                generationConfig = if (json) GeminiGenConfig(responseMimeType = "application/json", temperature = 0.2) else null
            )
            val response = callWithRetry(request)
            val text = response.candidates?.firstOrNull()?.content?.parts
                ?.mapNotNull { it.text }?.joinToString("")
            if (!text.isNullOrBlank()) Result.success(text.trim())
            else Result.failure(Exception(response.error?.message ?: "Không nhận được phản hồi từ Google AI"))
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    /**
     * Bản free của Gemini hay báo 503 (quá tải) / 429 (quá nhanh). Đợi rồi thử lại,
     * vẫn lỗi thì chuyển sang model nhẹ hơn.
     */
    private suspend fun callWithRetry(request: GeminiRequest): GeminiResponse {
        var last: Exception? = null
        for (model in listOf("gemini-flash-latest", "gemini-flash-lite-latest")) {
            for (wait in listOf(0L, 2_000L, 5_000L)) {
                if (wait > 0) kotlinx.coroutines.delay(wait)
                try {
                    return api.generateContent(model, apiKey.trim(), request)
                } catch (e: retrofit2.HttpException) {
                    last = e
                    if (e.code() == 404) break               // model không có: sang model khác
                    if (e.code() !in listOf(429, 500, 503)) throw e  // lỗi key/yêu cầu: thử lại vô ích
                }
            }
        }
        throw last ?: IllegalStateException("Gemini không trả lời")
    }
}
