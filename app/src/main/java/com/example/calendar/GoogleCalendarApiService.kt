package com.example.calendar

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass
import com.squareup.moshi.Moshi
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Response
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.PATCH
import retrofit2.http.POST
import retrofit2.http.Path
import retrofit2.http.Query
import java.util.concurrent.TimeUnit

@JsonClass(generateAdapter = true)
data class GoogleCalendarEventsResponse(
    val items: List<GoogleCalendarEventDto> = emptyList(),
    val nextPageToken: String? = null
)

@JsonClass(generateAdapter = true)
data class GoogleCalendarEventDto(
    val id: String? = null,
    val summary: String? = null,
    val description: String? = null,
    val location: String? = null,
    val status: String? = null,
    val htmlLink: String? = null,
    val start: GoogleCalendarDateTimeDto? = null,
    val end: GoogleCalendarDateTimeDto? = null,
    val extendedProperties: GoogleCalendarExtendedPropertiesDto? = null
)

@JsonClass(generateAdapter = true)
data class GoogleCalendarDateTimeDto(
    val dateTime: String? = null,
    val date: String? = null,
    val timeZone: String? = null
)

@JsonClass(generateAdapter = true)
data class GoogleCalendarExtendedPropertiesDto(
    @param:Json(name = "private")
    val privateProps: Map<String, String>? = null
)

@JsonClass(generateAdapter = true)
data class GoogleCalendarEventWriteRequest(
    val summary: String,
    val description: String? = null,
    val location: String? = null,
    val start: GoogleCalendarDateTimeDto,
    val end: GoogleCalendarDateTimeDto,
    val extendedProperties: GoogleCalendarExtendedPropertiesDto? = null,
    val colorId: String? = null
)

interface GoogleCalendarApiService {

    @GET("calendars/primary/events")
    suspend fun listPrimaryEvents(
        @Header("Authorization") authorization: String,
        @Query("timeMin") timeMin: String,
        @Query("timeMax") timeMax: String,
        @Query("singleEvents") singleEvents: Boolean = true,
        @Query("orderBy") orderBy: String = "startTime",
        @Query("maxResults") maxResults: Int = 250,
        @Query("pageToken") pageToken: String? = null
    ): GoogleCalendarEventsResponse

    @POST("calendars/primary/events")
    suspend fun insertEvent(
        @Header("Authorization") authorization: String,
        @Body body: GoogleCalendarEventWriteRequest
    ): GoogleCalendarEventDto

    @PATCH("calendars/primary/events/{eventId}")
    suspend fun patchEvent(
        @Header("Authorization") authorization: String,
        @Path("eventId") eventId: String,
        @Body body: GoogleCalendarEventWriteRequest
    ): GoogleCalendarEventDto

    @DELETE("calendars/primary/events/{eventId}")
    suspend fun deleteEvent(
        @Header("Authorization") authorization: String,
        @Path("eventId") eventId: String
    ): Response<Unit>
}

object GoogleCalendarApiFactory {
    private const val BASE_URL = "https://www.googleapis.com/calendar/v3/"

    fun create(): GoogleCalendarApiService {
        val logging = HttpLoggingInterceptor().apply {
            level = HttpLoggingInterceptor.Level.NONE
        }
        val client = OkHttpClient.Builder()
            .connectTimeout(20, TimeUnit.SECONDS)
            .readTimeout(25, TimeUnit.SECONDS)
            .writeTimeout(25, TimeUnit.SECONDS)
            .addInterceptor(logging)
            .build()

        val moshi = Moshi.Builder().build()

        return Retrofit.Builder()
            .baseUrl(BASE_URL)
            .client(client)
            .addConverterFactory(MoshiConverterFactory.create(moshi))
            .build()
            .create(GoogleCalendarApiService::class.java)
    }
}
