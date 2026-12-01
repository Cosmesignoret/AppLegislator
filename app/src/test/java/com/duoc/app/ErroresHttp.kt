package com.duoc.app

import okhttp3.MediaType.Companion.toMediaType
import okhttp3.ResponseBody.Companion.toResponseBody
import retrofit2.HttpException
import retrofit2.Response

/** Crea el mismo error que lanza Retrofit cuando el servidor responde con un código HTTP de error. */
fun errorHttp(codigo: Int): HttpException =
    HttpException(
        Response.error<Any>(codigo, "{}".toResponseBody("application/json".toMediaType()))
    )
