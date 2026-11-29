package com.smartscheduler.ai

import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.Body
import retrofit2.http.Header
import retrofit2.http.POST
import java.util.concurrent.TimeUnit

data class GroqMessage(
    val role: String,
    val content: String
)

data class GroqRequest(
    val model: String = "llama-3.3-70b-versatile",
    val messages: List<GroqMessage>,
    val temperature: Double = 0.7,
    val max_tokens: Int = 1024
)

data class GroqResponse(
    val choices: List<GroqChoice>? = null,
    val error: GroqError? = null
)

data class GroqChoice(
    val message: GroqMessage? = null
)

data class GroqError(
    val message: String? = null
)

data class GroqModel(val id: String = "", val active: Boolean? = true)
data class GroqModelList(val data: List<GroqModel>? = null)

data class GroqImageUrl(val url: String)
data class GroqPart(val type: String, val text: String? = null, val image_url: GroqImageUrl? = null)
data class GroqVisionMessage(val role: String, val content: List<GroqPart>)
data class GroqVisionRequest(
    val model: String,
    val messages: List<GroqVisionMessage>,
    val temperature: Double = 0.2,
    val max_tokens: Int = 4096
)

interface GroqApi {
    @POST("openai/v1/chat/completions")
    suspend fun createVisionCompletion(
        @Header("Authorization") authorization: String,
        @Body request: GroqVisionRequest
    ): GroqResponse

    @retrofit2.http.GET("openai/v1/models")
    suspend fun listModels(@Header("Authorization") authorization: String): GroqModelList

    @POST("openai/v1/chat/completions")
    suspend fun createChatCompletion(
        @Header("Authorization") authorization: String,
        @Body request: GroqRequest
    ): GroqResponse
}

class GroqProvider(private val apiKey: String) : AIProvider {
    companion object {
        private const val DEFAULT_MODEL = "llama-3.3-70b-versatile"
        @Volatile private var model: String? = null
    }

    private val api: GroqApi by lazy {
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
            .baseUrl("https://api.groq.com/")
            .client(client)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(GroqApi::class.java)
    }

    override fun isConfigured(): Boolean = apiKey.isNotBlank()

    override suspend fun generateResponse(prompt: String): Result<String> {
        if (!isConfigured()) {
            return Result.failure(IllegalStateException("Groq API key chưa được cấu hình"))
        }
        return try {
            val auth = "Bearer ${apiKey.trim()}"
            val messages = listOf(GroqMessage(role = "user", content = prompt))
            val response = try {
                api.createChatCompletion(auth, GroqRequest(model = model ?: DEFAULT_MODEL, messages = messages))
            } catch (e: retrofit2.HttpException) {
                // Groq hay gỡ model cũ (404 / 400). Lấy danh sách model còn chạy rồi thử lại một lần.
                if (e.code() != 404 && e.code() != 400) throw e
                val ids = api.listModels(auth).data.orEmpty().filter { it.active != false }.map { it.id }
                val picked = ids.firstOrNull { "llama" in it && "versatile" in it }
                    ?: ids.firstOrNull { "llama" in it && "guard" !in it }
                    ?: ids.firstOrNull { "whisper" !in it && "guard" !in it && "tts" !in it }
                    ?: throw e
                model = picked
                api.createChatCompletion(auth, GroqRequest(model = picked, messages = messages))
            }
            val text = response.choices?.firstOrNull()?.message?.content
            if (!text.isNullOrBlank()) {
                Result.success(text.trim())
            } else {
                val errMsg = response.error?.message ?: "Không nhận được phản hồi từ Groq"
                Result.failure(Exception(errMsg))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    /** Gửi ảnh (base64 JPEG) cho model đọc được ảnh của Groq (Llama 4 Scout / Maverick). */
    suspend fun generateWithImage(prompt: String, imageBase64: String): Result<String> {
        if (!isConfigured()) return Result.failure(IllegalStateException("Groq API key chưa được cấu hình"))
        return try {
            val auth = "Bearer ${apiKey.trim()}"
            val ids = api.listModels(auth).data.orEmpty().filter { it.active != false }.map { it.id }
            val model = ids.firstOrNull { "scout" in it } ?: ids.firstOrNull { "maverick" in it }
                ?: ids.firstOrNull { "vision" in it }
                ?: return Result.failure(IllegalStateException("Groq hiện không có model đọc được ảnh"))
            val msg = GroqVisionMessage(
                "user",
                listOf(
                    GroqPart("text", text = prompt),
                    GroqPart("image_url", image_url = GroqImageUrl("data:image/jpeg;base64,$imageBase64"))
                )
            )
            val res = api.createVisionCompletion(auth, GroqVisionRequest(model, listOf(msg)))
            val text = res.choices?.firstOrNull()?.message?.content
            if (!text.isNullOrBlank()) Result.success(text.trim())
            else Result.failure(Exception(res.error?.message ?: "Groq không trả lời"))
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
