package com.universalm5.app.data.local

import android.content.Context
import android.content.SharedPreferences
import android.util.Log
import com.universalm5.app.core.security.KeystoreManager

/**
 * Local persistence for everything the app must remember across restarts.
 *
 * The companion device token is encrypted with Android Keystore (AES-GCM) when the
 * platform supports it; if the keystore is unavailable the value is kept in the
 * app-private preferences file rather than being lost, and the fallback is logged.
 */
class AppPreferences(context: Context) {

    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences(FILE_NAME, Context.MODE_PRIVATE)

    var companionUrl: String
        get() = prefs.getString(KEY_COMPANION_URL, DEFAULT_COMPANION_URL).orEmpty()
        set(value) = prefs.edit().putString(KEY_COMPANION_URL, value.trim()).apply()

    var deviceName: String
        get() = prefs.getString(KEY_DEVICE_NAME, "Android Phone").orEmpty()
        set(value) = prefs.edit().putString(KEY_DEVICE_NAME, value.trim()).apply()

    var darkTheme: Boolean
        get() = prefs.getBoolean(KEY_DARK_THEME, true)
        set(value) = prefs.edit().putBoolean(KEY_DARK_THEME, value).apply()

    var selectedSymbol: String
        get() = prefs.getString(KEY_SYMBOL, "").orEmpty()
        set(value) = prefs.edit().putString(KEY_SYMBOL, value).apply()

    var timeframe: String
        get() = prefs.getString(KEY_TIMEFRAME, "H1").orEmpty()
        set(value) = prefs.edit().putString(KEY_TIMEFRAME, value).apply()

    var lastBroker: String
        get() = prefs.getString(KEY_LAST_BROKER, "").orEmpty()
        set(value) = prefs.edit().putString(KEY_LAST_BROKER, value).apply()

    /** Device token, transparently encrypted at rest when Android Keystore is usable. */
    var deviceToken: String?
        get() {
            val stored = prefs.getString(KEY_DEVICE_TOKEN, null) ?: return null
            if (!prefs.getBoolean(KEY_TOKEN_ENCRYPTED, false)) return stored
            val decrypted = runCatching { KeystoreManager.decrypt(stored) }
                .onFailure { Log.w(TAG, "Keystore decryption failed: ${it.message}") }
                .getOrNull()
            return decrypted
        }
        set(value) {
            if (value.isNullOrBlank()) {
                prefs.edit().remove(KEY_DEVICE_TOKEN).putBoolean(KEY_TOKEN_ENCRYPTED, false).apply()
                return
            }
            val encrypted = runCatching { KeystoreManager.encrypt(value) }
                .onFailure { Log.w(TAG, "Keystore encryption unavailable: ${it.message}") }
                .getOrNull()
            if (encrypted != null) {
                prefs.edit().putString(KEY_DEVICE_TOKEN, encrypted).putBoolean(KEY_TOKEN_ENCRYPTED, true).apply()
            } else {
                prefs.edit().putString(KEY_DEVICE_TOKEN, value).putBoolean(KEY_TOKEN_ENCRYPTED, false).apply()
            }
        }

    val isPaired: Boolean get() = !deviceToken.isNullOrBlank()

    fun clearPairing() {
        prefs.edit().remove(KEY_DEVICE_TOKEN).putBoolean(KEY_TOKEN_ENCRYPTED, false).apply()
    }

    companion object {
        private const val TAG = "AppPreferences"
        private const val FILE_NAME = "universal_mt5_prefs"
        private const val DEFAULT_COMPANION_URL = "http://192.168.1.50:8765"

        private const val KEY_COMPANION_URL = "companion_url"
        private const val KEY_DEVICE_NAME = "device_name"
        private const val KEY_DEVICE_TOKEN = "device_token"
        private const val KEY_TOKEN_ENCRYPTED = "device_token_encrypted"
        private const val KEY_DARK_THEME = "dark_theme"
        private const val KEY_SYMBOL = "selected_symbol"
        private const val KEY_TIMEFRAME = "timeframe"
        private const val KEY_LAST_BROKER = "last_broker"
    }
}
