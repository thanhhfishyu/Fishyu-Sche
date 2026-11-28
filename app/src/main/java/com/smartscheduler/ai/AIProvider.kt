package com.smartscheduler.ai

interface AIProvider {
    suspend fun generateResponse(prompt: String): Result<String>
    fun isConfigured(): Boolean
}
