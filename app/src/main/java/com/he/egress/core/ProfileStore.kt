package com.he.egress.core

import android.content.Context
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken

class ProfileStore(context: Context) {

    private val prefs = run {
        val key = MasterKey.Builder(context)
            .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
            .build()
        EncryptedSharedPreferences.create(
            context,
            "egress.secure",
            key,
            EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
            EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
        )
    }

    private val gson = Gson()
    private val listType = object : TypeToken<List<IdentityProfile>>() {}.type

    var activeId: String?
        get() = prefs.getString("active", null)
        set(v) = prefs.edit().putString("active", v).apply()

    var isKilled: Boolean
        get() = prefs.getBoolean("isKilled", false)
        set(v) = prefs.edit().putBoolean("isKilled", v).apply()

    fun loadAll(): List<IdentityProfile> {
        val raw = prefs.getString("profiles", null) ?: return emptyList()
        return runCatching { gson.fromJson<List<IdentityProfile>>(raw, listType) }
            .getOrDefault(emptyList())
    }

    fun saveAll(list: List<IdentityProfile>) {
        prefs.edit().putString("profiles", gson.toJson(list)).apply()
    }
}
