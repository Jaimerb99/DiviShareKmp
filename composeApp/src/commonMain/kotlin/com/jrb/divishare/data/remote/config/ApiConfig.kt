package com.jrb.divishare.data.remote.config

class ApiConfig(val baseUrl: String) {

    companion object {
        internal const val LOCAL_API_URL = "http://localhost:8080/"
        internal const val BASE_URL = "http://51.170.53.229:8080/"
        fun default(): ApiConfig = ApiConfig(defaultApiBaseUrl())
    }
}

internal expect fun defaultApiBaseUrl(): String
