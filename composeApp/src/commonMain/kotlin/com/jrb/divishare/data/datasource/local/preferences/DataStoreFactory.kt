package com.jrb.divishare.data.datasource.local.preferences

/**
 * Name of the file (or, in the browser, of the localStorage entry) that holds the preferences and the session.
 * Each platform has its own createDataStore (DataStoreFactory.<platform>.kt) because where the data lives differs:
 * a file on Android, iOS and desktop, localStorage in the browser.
 */
internal const val DATA_STORE_FILE_NAME = "divishare_prefs.preferences_pb"
