package com.example.proyectoalerta.data

import android.content.Context
import android.content.SharedPreferences
import android.util.Log
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKeys

class SecurePreferencesManager(context: Context) {

    private val sharedPreferences: SharedPreferences by lazy {
        try {
            val masterKeyAlias = MasterKeys.getOrCreate(MasterKeys.AES256_GCM_SPEC)
            val keyScheme = EncryptedSharedPreferences.PrefKeyEncryptionScheme.values().first()
            val valueScheme = EncryptedSharedPreferences.PrefValueEncryptionScheme.values().first()

            EncryptedSharedPreferences.create(
                PREFS_FILENAME,
                masterKeyAlias,
                context,
                keyScheme,
                valueScheme
            )
        } catch (e: Exception) {
            Log.e("SecurePrefsManager", "Error al inicializar EncryptedSharedPreferences: ${e.message}")
            context.getSharedPreferences(PREFS_FILENAME, Context.MODE_PRIVATE)
        }
    }

    fun saveUserUid(uid: String) {
        runCatching {
            sharedPreferences.edit().putString(KEY_USER_UID, uid).apply()
        }
    }

    fun getUserUid(): String? {
        return runCatching {
            sharedPreferences.getString(KEY_USER_UID, null)
        }.getOrNull()
    }

    fun saveFcmToken(token: String) {
        runCatching {
            sharedPreferences.edit().putString(KEY_FCM_TOKEN, token).apply()
        }
    }

    fun getFcmToken(): String? {
        return runCatching {
            sharedPreferences.getString(KEY_FCM_TOKEN, null)
        }.getOrNull()
    }

    fun clear() {
        runCatching {
            sharedPreferences.edit().clear().apply()
        }
    }

    companion object {
        private const val PREFS_FILENAME = "secure_user_prefs"
        private const val KEY_USER_UID = "encrypted_user_uid"
        private const val KEY_FCM_TOKEN = "encrypted_fcm_token"
    }
}
