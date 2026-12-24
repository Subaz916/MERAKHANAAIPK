package com.example.data

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.CancellationException
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import retrofit2.http.GET
import retrofit2.http.Query

@JsonClass(generateAdapter = false)
data class AladhanResponse(
    @Json(name = "code") val code: Int = 0,
    @Json(name = "data") val data: AladhanData? = null
)

@JsonClass(generateAdapter = false)
data class AladhanData(
    @Json(name = "timings") val timings: AladhanTimings? = null,
    @Json(name = "date") val date: AladhanDate? = null
)

@JsonClass(generateAdapter = false)
data class AladhanTimings(
    @Json(name = "Fajr") val fajr: String = "",
    @Json(name = "Sunrise") val sunrise: String = "",
    @Json(name = "Dhuhr") val dhuhr: String = "",
    @Json(name = "Asr") val asr: String = "",
    @Json(name = "Maghrib") val maghrib: String = "",
    @Json(name = "Isha") val isha: String = ""
)

@JsonClass(generateAdapter = false)
data class AladhanDate(
    @Json(name = "readable") val readable: String = "",
    @Json(name = "hijri") val hijri: AladhanHijri? = null
)

@JsonClass(generateAdapter = false)
data class AladhanHijri(
    @Json(name = "date") val date: String = "",
    @Json(name = "month") val month: AladhanMonth? = null,
    @Json(name = "year") val year: String = ""
)

@JsonClass(generateAdapter = false)
data class AladhanMonth(
    @Json(name = "en") val en: String = ""
)

interface AladhanApi {
    @GET("v1/timingsByCity")
    suspend fun getTimingsByCity(
        @Query("city") city: String,
        @Query("country") country: String = "Pakistan",
        @Query("method") method: Int = 1
    ): AladhanResponse
}

data class RamadanSchedule(
    val city: String,
    val methodLabel: String,
    val readableDate: String,
    val hijriDate: String,
    val sehriEndsFajr: String,
    val iftarTimeMaghrib: String,
    val dhuhr: String,
    val asr: String,
    val isha: String
)

object PrayerTimesService {
    val methods = listOf(
        1 to "University of Islamic Sciences, Karachi",
        3 to "Muslim World League",
        2 to "ISNA (North America)",
        4 to "Umm al-Qura University, Makkah"
    )

    private val moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()

    private val api: AladhanApi by lazy {
        Retrofit.Builder()
            .baseUrl("https://api.aladhan.com/")
            .addConverterFactory(MoshiConverterFactory.create(moshi))
            .build()
            .create(AladhanApi::class.java)
    }

    suspend fun fetchSchedule(city: String, method: Int): Result<RamadanSchedule> {
        return try {
            val response = api.getTimingsByCity(city = city, country = "Pakistan", method = method)
            val data = response.data ?: return Result.failure(IllegalStateException("No prayer time data returned."))
            val timings = data.timings ?: return Result.failure(IllegalStateException("Missing timings from API."))
            val hijriStr = listOfNotNull(
                data.date?.hijri?.date?.takeIf { it.isNotBlank() },
                data.date?.hijri?.month?.en?.takeIf { it.isNotBlank() }
            ).joinToString(" • ")
            val methodName = methods.firstOrNull { it.first == method }?.second ?: "Karachi Method"
            Result.success(
                RamadanSchedule(
                    city = city,
                    methodLabel = methodName,
                    readableDate = data.date?.readable.orEmpty(),
                    hijriDate = hijriStr,
                    sehriEndsFajr = timings.fajr.substringBefore(" "),
                    iftarTimeMaghrib = timings.maghrib.substringBefore(" "),
                    dhuhr = timings.dhuhr.substringBefore(" "),
                    asr = timings.asr.substringBefore(" "),
                    isha = timings.isha.substringBefore(" ")
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
