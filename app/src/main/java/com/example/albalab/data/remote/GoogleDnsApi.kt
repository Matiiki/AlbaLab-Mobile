package com.example.albalab.data.remote

import com.example.albalab.data.remote.dto.GoogleDnsResponse
import retrofit2.Response
import retrofit2.http.GET
import retrofit2.http.Query

interface GoogleDnsApi {
    @GET("resolve")
    suspend fun resolverMx(
        @Query("name") name: String,
        @Query("type") type: String = "MX"
    ): Response<GoogleDnsResponse>
}
