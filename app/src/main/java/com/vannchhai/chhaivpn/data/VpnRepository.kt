package com.vannchhai.chhaivpn.data

import android.content.Context
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import com.vannchhai.chhaivpn.model.AppSettings
import com.vannchhai.chhaivpn.model.ServerProfile

class VpnRepository(context: Context) {
    private val prefs = context.getSharedPreferences("chhaivpn_prefs", Context.MODE_PRIVATE)
    private val gson = Gson()

    fun getServers(): List<ServerProfile> {
        val json = prefs.getString("servers_json", null)
        if (json.isNullOrBlank()) {
            val defaults = BuiltInServers.getDefaultServers()
            saveServers(defaults)
            return defaults
        }
        return runCatching {
            val type = object : TypeToken<List<ServerProfile>>() {}.type
            gson.fromJson<List<ServerProfile>>(json, type)
        }.getOrDefault(BuiltInServers.getDefaultServers())
    }

    fun saveServers(servers: List<ServerProfile>) {
        prefs.edit().putString("servers_json", gson.toJson(servers)).apply()
    }

    fun getSelectedServerId(): String? = prefs.getString("selected_server_id", null)

    fun setSelectedServerId(id: String) {
        prefs.edit().putString("selected_server_id", id).apply()
    }

    fun getSettings(): AppSettings {
        val json = prefs.getString("app_settings", null) ?: return AppSettings()
        return runCatching {
            gson.fromJson(json, AppSettings::class.java)
        }.getOrDefault(AppSettings())
    }

    fun saveSettings(settings: AppSettings) {
        prefs.edit().putString("app_settings", gson.toJson(settings)).apply()
    }
}
