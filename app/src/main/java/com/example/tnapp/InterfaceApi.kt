package com.example.tnapp

import okhttp3.MultipartBody
import retrofit2.http.*
import retrofit2.Call

data class Prediction(
    val index: Int,
    val label: String,
    val score: Double
)

data class PredictResponse(
    val results: List<Prediction>,
    val latency_ms: Int,
    val norm: String
)

interface InferenceApi {
    @Multipart
    @POST("/predict")
    fun predict(
        @Part file: MultipartBody.Part,
        @Query("topk") topk: Int = 5,
        @Query("norm") norm: String = "mobilenet"
    ): Call<PredictResponse>
}