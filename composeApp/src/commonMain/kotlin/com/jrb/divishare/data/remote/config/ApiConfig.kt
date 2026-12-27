package com.jrb.divishare.data.remote.config

class ApiConfig(val baseUrl: String) {

    companion object {
        internal const val LOCAL_API_URL = "http://localhost:8080/"
        internal const val BASE_URL = "https://divishare.duckdns.org/" //"http://51.170.53.229:8080/"

        // Public pages served by the backend (LegalRoutes.kt)
        const val PRIVACY_URL = BASE_URL + "legal/privacidad"
        const val TERMS_URL = BASE_URL + "legal/terminos"

        fun default(): ApiConfig = ApiConfig(BASE_URL)
    }
}


