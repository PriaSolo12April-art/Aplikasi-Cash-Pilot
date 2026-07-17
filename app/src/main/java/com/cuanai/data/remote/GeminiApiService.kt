package com.cuanai.data.remote

import com.google.gson.annotations.SerializedName
import retrofit2.http.Body
import retrofit2.http.POST
import retrofit2.http.Path

// ---- Google Gemini API (generativelanguage.googleapis.com) ----
// Terverifikasi jalan via curl: gemini-3.5-flash & gemini-3.1-flash-lite (2026-07-16)

data class GeminiRequest(
    @SerializedName("system_instruction") val systemInstruction: GeminiContent?,
    @SerializedName("contents") val contents: List<GeminiContent>,
    @SerializedName("generationConfig") val generationConfig: GeminiGenerationConfig? = null
)

data class GeminiContent(
    @SerializedName("role") val role: String? = null, // "user" | "model" (system_instruction tanpa role)
    @SerializedName("parts") val parts: List<GeminiPart>
)

data class GeminiPart(
    @SerializedName("text") val text: String? = null
)

data class GeminiGenerationConfig(
    @SerializedName("temperature") val temperature: Double? = 0.3
)

data class GeminiResponse(
    @SerializedName("candidates") val candidates: List<GeminiCandidate>?,
    @SerializedName("error") val error: GeminiError? = null
)

data class GeminiCandidate(
    @SerializedName("content") val content: GeminiContent?,
    @SerializedName("finishReason") val finishReason: String?
)

data class GeminiError(
    @SerializedName("code") val code: Int?,
    @SerializedName("message") val message: String?
)

interface GeminiApiService {
    @POST("v1beta/models/{model}:generateContent")
    suspend fun generateContent(
        @Path("model") model: String,
        @Body request: GeminiRequest
    ): GeminiResponse
}
