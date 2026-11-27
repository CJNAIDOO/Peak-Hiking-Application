package com.example.peak_poe_pt2.network

import com.example.peak_poe_pt2.BuildConfig
import com.example.peak_poe_pt2.PeakApplication
import okhttp3.Interceptor
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.util.concurrent.TimeUnit

object RetrofitClient {

    // Part 3: the PEAK API hosted on Render (HTTPS), set in app/build.gradle.kts.
    // A local API can be used for testing by setting API_BASE_URL in local.properties.
    private val BASE_URL = BuildConfig.API_BASE_URL

    private val loggingInterceptor = HttpLoggingInterceptor().apply {
        level = HttpLoggingInterceptor.Level.BODY
    }

    //Code attribution
    //This method was taken from
    //Medium
    //https://medium.com/@amalalbert238/write-an-authinterceptor-the-right-way-a4cb0a7ce19a
    //Amal Albert
    //https://medium.com/@amalalbert238
    private val authInterceptor = Interceptor { chain ->
        /*
            Reads the stored JWT and attaches it as an Authorization header on
            EVERY outgoing request automatically. This means individual API calls
            never need to manually pass a token around,
            they just work, as long as the user is logged in.
        */
        val tokenManager = TokenManager(PeakApplication.appContext)
        val token = tokenManager.getToken()

        val request = if (token != null) {
            chain.request().newBuilder()
                .addHeader("Authorization", "Bearer $token")
                .build()
        } else {
            //No token yet  just pass the request through unmodified.
            chain.request()
        }

        chain.proceed(request)
    }

    // The free Render instance sleeps when idle and takes up to about a minute to wake up,
    // so the first request after a quiet spell needs longer than OkHttp's 10-second default.
    private val okHttpClient = OkHttpClient.Builder()
        .connectTimeout(30, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .addInterceptor(authInterceptor)
        .addInterceptor(loggingInterceptor)
        .build()

    val authApi: AuthApiService by lazy {
        Retrofit.Builder()
            .baseUrl(BASE_URL)
            .client(okHttpClient)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(AuthApiService::class.java)
    }

    val trailsApi: TrailsApiService by lazy {
        Retrofit.Builder()
            .baseUrl(BASE_URL)
            .client(okHttpClient)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(TrailsApiService::class.java)
    }

    // Part 3: hikes uploaded by the offline sync worker
    val hikesApi: HikesApiService by lazy {
        Retrofit.Builder()
            .baseUrl(BASE_URL)
            .client(okHttpClient)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(HikesApiService::class.java)
    }
}