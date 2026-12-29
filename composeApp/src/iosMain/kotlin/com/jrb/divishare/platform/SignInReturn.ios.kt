package com.jrb.divishare.platform

// Apple wants its own way in next to the one of Google (rule 4.8 of the App Store). Until there is one, here only the email and the password
actual fun createSignInReturn(): SignInReturn? = null

actual fun takeSignInReturn(): Pair<String, String>? = null
