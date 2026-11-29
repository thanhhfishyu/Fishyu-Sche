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

data class GroqResponseFormat(val type: String)

data class GroqRequest(
    val model: String,
    val messages: List<GroqMessage>,
    val temperature: Double = 0.6,
    // gpt-oss là model suy luận: phần suy nghĩ cũng tính vào giới hạn này, để rộng để còn chỗ cho câu trả lời.
    val max_completion_tokens: Int = 4096,
    // Suy nghĩ ít cho nhanh; việc của app (tóm tắt, xếp lịch) không cần suy luận sâu.
    val reasoning_effort: String? = "low",
    val response_format: GroqResponseFormat? = null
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
        private val MODELS = listOf("openai/gpt-oss-20b", "openai/gpt-oss-120b")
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

    override suspend fun generateResponse(prompt: String): Result<String> = generate(prompt, json = false)

    /**
     * Groq chỉ còn GPT-OSS là model chữ chính thức (Llama 3.3 bị gỡ 16/08/2026).
     * Dùng bản 20B (nhanh nhất), nếu bị gỡ thì thử bản 120B.
     */
    suspend fun generate(prompt: String, json: Boolean): Result<String> {
        if (!isConfigured()) {
            return Result.failure(IllegalStateException("Groq API key chưa được cấu hình"))
        }
        val auth = "Bearer ${apiKey.trim()}"
        val messages = listOf(GroqMessage(role = "user", content = prompt))
        var last: Exception? = null
        for (m in MODELS) {
            try {
                val res = api.createChatCompletion(
                    auth,
                    GroqRequest(model = m, messages = messages,
                        response_format = if (json) GroqResponseFormat("json_object") else null)
                )
                val text = res.choices?.firstOrNull()?.message?.content
                if (!text.isNullOrBlank()) return Result.success(text.trim())
                last = Exception(res.error?.message ?: "Groq trả lời rỗng (model $m)")
            } catch (e: retrofit2.HttpException) {
                last = e
                if (e.code() != 404 && e.code() != 400) break   // model không có thì thử model kế, lỗi khác thì dừng
            } catch (e: Exception) {
                last = e
                break
            }
        }
        return Result.failure(last ?: Exception("Không nhận được phản hồi từ Groq"))
    }

}
