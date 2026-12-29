package com.jrb.divishare.data.remote.config

import com.jrb.divishare.API_URL

class ApiConfig(val baseUrl: String) {

    companion object {
        // Public pages served by the backend (LegalRoutes.kt)
        const val PRIVACY_URL = API_URL + "legal/privacidad"
        const val TERMS_URL = API_URL + "legal/terminos"

        /** The address comes from gradle.properties (apiEnvironment). */
        fun default(): ApiConfig = ApiConfig(API_URL)
    }
}


