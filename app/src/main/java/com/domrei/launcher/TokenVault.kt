package com.domrei.launcher

import android.content.Context
import android.content.SharedPreferences
import android.util.Log
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey

/**
 * Keystore-backed store for Microsoft access and refresh tokens.
 *
 * The account list itself stays in ordinary SharedPreferences (name, UUID, skin), but the tokens
 * that can act as the player must not sit in a plain XML file: a backup, a rooted device or any
 * process that can read the app's data directory would otherwise get a working session. The AES
 * master key never leaves Android Keystore.
 */
internal class TokenVault(context: Context) {
    private val prefs: SharedPreferences? = runCatching {
        val masterKey = MasterKey.Builder(context.applicationContext)
            .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
            .build()
        EncryptedSharedPreferences.create(
            context.applicationContext,
            FILE_NAME,
            masterKey,
            EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
            EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM,
        )
    }.onFailure { Log.w(TAG, "token vault unavailable; Microsoft tokens cannot be stored", it) }
        .getOrNull()

    fun accessToken(accountId: String): String? =
        prefs?.getString(accountId, null)?.takeIf { it.isNotBlank() }

    fun refreshToken(accountId: String): String? =
        prefs?.getString("$accountId$REFRESH_SUFFIX", null)?.takeIf { it.isNotBlank() }

    fun save(accountId: String, accessToken: String?, refreshToken: String?) {
        val store = prefs ?: return
        runCatching {
            store.edit().apply {
                if (accessToken.isNullOrBlank()) remove(accountId)
                else putString(accountId, accessToken)
                val key = "$accountId$REFRESH_SUFFIX"
                if (refreshToken.isNullOrBlank()) remove(key)
                else putString(key, refreshToken)
            }.apply()
        }.onFailure { Log.w(TAG, "could not save Microsoft tokens", it) }
    }

    fun remove(accountId: String) = save(accountId, null, null)

    /** Drop tokens of accounts that were removed from the list. */
    fun removeExcept(keepAccountIds: Set<String>) {
        val store = prefs ?: return
        runCatching {
            store.edit().apply {
                store.all.keys.forEach { key ->
                    if (key.removeSuffix(REFRESH_SUFFIX) !in keepAccountIds) remove(key)
                }
            }.apply()
        }.onFailure { Log.w(TAG, "could not prune old Microsoft tokens", it) }
    }

    /** True when the encrypted store is usable. */
    val available: Boolean get() = prefs != null

    private companion object {
        const val TAG = "TokenVault"
        const val FILE_NAME = "domrei_tokens"
        const val REFRESH_SUFFIX = ":refresh"
    }
}
