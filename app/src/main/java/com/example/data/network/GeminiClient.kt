package com.example.data.network

import com.example.BuildConfig
import com.squareup.moshi.JsonClass
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import retrofit2.http.Body
import retrofit2.http.POST
import retrofit2.http.Query
import java.util.concurrent.TimeUnit

// --- Gemini Request / Response Models ---

@JsonClass(generateAdapter = true)
data class GeminiPart(val text: String)

@JsonClass(generateAdapter = true)
data class GeminiContent(val parts: List<GeminiPart>, val role: String? = null)

@JsonClass(generateAdapter = true)
data class GeminiRequest(
    val contents: List<GeminiContent>,
    val systemInstruction: GeminiContent? = null
)

@JsonClass(generateAdapter = true)
data class GeminiCandidate(val content: GeminiContent)

@JsonClass(generateAdapter = true)
data class GeminiResponse(val candidates: List<GeminiCandidate>?)

// --- Retrofit API Service ---

interface GeminiApiService {
    @POST("v1beta/models/gemini-3.5-flash:generateContent")
    suspend fun generateContent(
        @Query("key") apiKey: String,
        @Body request: GeminiRequest
    ): GeminiResponse
}

// --- Gemini Client Implementation ---

object GeminiClient {
    private const val BASE_URL = "https://generativelanguage.googleapis.com/"

    private val moshi = Moshi.Builder()
        .add(KotlinJsonAdapterFactory())
        .build()

    private val loggingInterceptor = HttpLoggingInterceptor().apply {
        level = HttpLoggingInterceptor.Level.BODY
    }

    private val okHttpClient = OkHttpClient.Builder()
        .connectTimeout(60, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .writeTimeout(60, TimeUnit.SECONDS)
        .addInterceptor(loggingInterceptor)
        .build()

    private val retrofit = Retrofit.Builder()
        .baseUrl(BASE_URL)
        .client(okHttpClient)
        .addConverterFactory(MoshiConverterFactory.create(moshi))
        .build()

    private val apiService: GeminiApiService by lazy {
        retrofit.create(GeminiApiService::class.java)
    }

    suspend fun getCoachResponse(
        statsSummary: String,
        historySummary: String,
        userQuestion: String? = null
    ): String {
        val apiKey = BuildConfig.GEMINI_API_KEY
        if (apiKey.isEmpty() || apiKey == "MY_GEMINI_API_KEY") {
            return "AI Chess Coach is currently offline (API key not configured in Secrets). To enable the AI Coach, please add your GEMINI_API_KEY to the Secrets Panel in AI Studio."
        }

        val prompt = if (userQuestion != null) {
            "The user asks the following chess visualization question: \"$userQuestion\".\n\nContext about their training stats:\n$statsSummary\n\nRecent History:\n$historySummary"
        } else {
            "Please analyze my chess training stats and recent session history, then provide a detailed coach assessment. " +
            "Identify my potential blindspots (e.g., knight visualization, coordinate naming, diagonal tracking) based on accuracy and speed. " +
            "Suggest highly tailored, actionable visual exercises or mental hacks I can practice. Keep your response encouraging, structured with Material-3 styled subheaders, and highly educational."
        }

        val systemInstruction = "You are Grandmaster Levon, a legendary chess coach specializing in blindfold chess and cognitive board visualization. Your feedback is crisp, helpful, and packed with mental training exercises (e.g., imagining bishop paths, tracking coordinates, color of squares). Address the user directly."

        val request = GeminiRequest(
            contents = listOf(GeminiContent(parts = listOf(GeminiPart(text = prompt)))),
            systemInstruction = GeminiContent(parts = listOf(GeminiPart(text = systemInstruction)))
        )

        return try {
            val response = apiService.generateContent(apiKey, request)
            response.candidates?.firstOrNull()?.content?.parts?.firstOrNull()?.text
                ?: "No feedback received from Coach Levon. Please try again!"
        } catch (e: Exception) {
            "Failed to communicate with Coach Levon: ${e.localizedMessage}. Please ensure your internet connection is active and your API key is correct."
        }
    }
}
