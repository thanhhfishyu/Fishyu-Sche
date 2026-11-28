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

interface GroqApi {
    @POST("openai/v1/chat/completions")
    suspend fun createChatCompletion(
        @Header("Authorization") authorization: String,
        @Body request: GroqRequest
    ): GroqResponse
}

class GroqProvider(private val apiKey: String) : AIProvider {

    private val api: GroqApi by lazy {
        val logging = HttpLoggingInterceptor().apply {
            level = HttpLoggingInterceptor.Level.BASIC
        }
        val client = OkHttpClient.Builder()
            .addInterceptor(logging)
            .connectTimeout(30, TimeUnit.SECONDS)
            .readTimeout(60, TimeUnit.SECONDS)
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
            val request = GroqRequest(
                messages = listOf(GroqMessage(role = "user", content = prompt))
            )
            val response = api.createChatCompletion("Bearer ${apiKey.trim()}", request)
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
}
