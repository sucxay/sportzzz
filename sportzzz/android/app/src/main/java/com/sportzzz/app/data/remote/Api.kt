package com.sportzzz.app.data.remote

import com.sportzzz.app.data.model.Feed
import kotlinx.serialization.json.Json
import okhttp3.OkHttpClient
import okhttp3.MediaType.Companion.toMediaType
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory
import retrofit2.http.GET
import java.util.concurrent.TimeUnit

interface Api {
    @GET("api/v1/events/all?limit=500")
    suspend fun events():Feed
}
object Network {
    val codec=Json { ignoreUnknownKeys=true }
    private val client by lazy { OkHttpClient.Builder().callTimeout(25,TimeUnit.SECONDS).build() }
    fun api(url:String):Api = Retrofit.Builder().baseUrl(url.trimEnd('/')+"/").client(client)
        .addConverterFactory(codec.asConverterFactory("application/json".toMediaType()))
        .build().create(Api::class.java)
}
