package com.example.engine

import com.squareup.moshi.JsonClass
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import retrofit2.http.Body
import retrofit2.http.POST
import retrofit2.http.Query
import java.util.concurrent.TimeUnit

// Moshi data mapping for Gemini REST endpoints
@JsonClass(generateAdapter = true)
data class GeminiPart(val text: String)

@JsonClass(generateAdapter = true)
data class GeminiContent(val parts: List<GeminiPart>)

@JsonClass(generateAdapter = true)
data class GeminiRequest(val contents: List<GeminiContent>)

@JsonClass(generateAdapter = true)
data class GeminiCandidate(val content: GeminiContent)

@JsonClass(generateAdapter = true)
data class GeminiResponse(val candidates: List<GeminiCandidate>)

interface GeminiApi {
    @POST("v1beta/models/gemini-3.5-flash:generateContent")
    suspend fun generateContent(
        @Query("key") apiKey: String,
        @Body request: GeminiRequest
    ): GeminiResponse
}

// Moshi data mapping for OpenAI REST endpoints
@JsonClass(generateAdapter = true)
data class OpenAiMessage(val role: String, val content: String)

@JsonClass(generateAdapter = true)
data class OpenAiRequest(
    val model: String,
    val messages: List<OpenAiMessage>,
    val temperature: Double = 0.0
)

@JsonClass(generateAdapter = true)
data class OpenAiChoice(val message: OpenAiMessage)

@JsonClass(generateAdapter = true)
data class OpenAiResponse(val choices: List<OpenAiChoice>)

interface OpenAiApi {
    @POST("v1/chat/completions")
    suspend fun generateChatCompletion(
        @retrofit2.http.Header("Authorization") authorization: String,
        @Body request: OpenAiRequest
    ): OpenAiResponse
}

class RetrofitClientWrapper {
    private val moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()

    private val okHttpClient = OkHttpClient.Builder()
        .connectTimeout(30, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .writeTimeout(30, TimeUnit.SECONDS)
        .build()

    private val geminiRetrofit = Retrofit.Builder()
        .baseUrl("https://generativelanguage.googleapis.com/")
        .client(okHttpClient)
        .addConverterFactory(MoshiConverterFactory.create(moshi))
        .build()

    private val openAiRetrofit = Retrofit.Builder()
        .baseUrl("https://api.openai.com/")
        .client(okHttpClient)
        .addConverterFactory(MoshiConverterFactory.create(moshi))
        .build()

    private val geminiApi: GeminiApi = geminiRetrofit.create(GeminiApi::class.java)
    private val openAiApi: OpenAiApi = openAiRetrofit.create(OpenAiApi::class.java)

    suspend fun queryGemini(apiKey: String, prompt: String): String {
        val request = GeminiRequest(
            contents = listOf(
                GeminiContent(parts = listOf(GeminiPart(text = prompt)))
            )
        )
        return try {
            val response = geminiApi.generateContent(apiKey, request)
            response.candidates.firstOrNull()?.content?.parts?.firstOrNull()?.text ?: "HOLD"
        } catch (e: Exception) {
            e.printStackTrace()
            "ERROR"
        }
    }

    suspend fun queryOpenAi(apiKey: String, prompt: String, model: String = "gpt-4o-mini"): String {
        val request = OpenAiRequest(
            model = model,
            messages = listOf(
                OpenAiMessage(role = "user", content = prompt)
            )
        )
        return try {
            val authHeader = "Bearer $apiKey"
            val response = openAiApi.generateChatCompletion(authHeader, request)
            response.choices.firstOrNull()?.message?.content ?: "HOLD"
        } catch (e: Exception) {
            e.printStackTrace()
            "ERROR"
        }
    }
}
