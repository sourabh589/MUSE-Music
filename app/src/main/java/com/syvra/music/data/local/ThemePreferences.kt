package com.syvra.music.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "syvra_prefs")

enum class UiSurfaceStyle(val id: String, val title: String, val subtitle: String) {
    LIQUID_GLASS("liquid", "Liquid Glass", "Glossy translucent glass with specular highlights"),
    MATTE_GLASS("matte", "Matte Glass", "Smooth satin-frosted surfaces with soft hairline borders");

    companion object {
        fun fromId(id: String?): UiSurfaceStyle = entries.firstOrNull { it.id == id } ?: LIQUID_GLASS
    }
}

enum class PlayerAppearanceStyle(
    val id: String,
    val title: String,
    val subtitle: String
) {
    AURORA_GLASS("aurora", "Aurora Glass", "Deep navy translucent glass with cyan glow"),
    FROSTED_SILVER("silver", "Frosted Silver", "Smoky grey frosted cards with cool white highlights"),
    MIDNIGHT_GLOW("midnight", "Midnight Glow", "Near-black immersive layout with cyan & violet rim");

    companion object {
        fun fromId(id: String?): PlayerAppearanceStyle =
            entries.firstOrNull { it.id == id } ?: AURORA_GLASS
    }
}

enum class SyvraAppTheme(
    val id: String,
    val title: String,
    val subtitle: String,
    val bgHex: Long,
    val cardHex: Long,
    val accentHex: Long,
    val secondaryHex: Long
) {
    MIDNIGHT_VIOLET("midnight_violet", "Midnight Violet", "Near-black with lavender & electric purple", 0xFF08070D, 0xFF14121E, 0xFFA855F7, 0xFFEC4899),
    AURORA_CYAN("aurora_cyan", "Aurora Cyan", "Deep navy with futuristic electric cyan", 0xFF070D19, 0xFF101B2E, 0xFF38BDF8, 0xFF06B6D4),
    ROSE_QUARTZ("rose_quartz", "Rose Quartz", "Dark charcoal with soft pink & rose", 0xFF100A0E, 0xFF1D1319, 0xFFF43F5E, 0xFFFB7185),
    EMERALD_PULSE("emerald_pulse", "Emerald Pulse", "Midnight green-black with emerald highlights", 0xFF06100C, 0xFF0E1D17, 0xFF10B981, 0xFF34D399),
    FROSTED_SILVER("frosted_silver", "Frosted Silver", "Smoky gray with cool white & silver", 0xFF13161C, 0xFF1E232C, 0xFFE2E8F0, 0xFF94A3B8),
    SUNSET_EMBER("sunset_ember", "Sunset Ember", "Dark espresso with warm orange & amber", 0xFF110B07, 0xFF1E140D, 0xFFF97316, 0xFFFBBF24);

    companion object {
        fun fromId(id: String?): SyvraAppTheme = entries.firstOrNull { it.id == id } ?: MIDNIGHT_VIOLET
    }
}

enum class AppLanguage(val code: String, val label: String) {
    ENGLISH("en", "English"),
    HINDI("hi", "हिन्दी (Hindi)"),
    ODIA("or", "ଓଡ଼ିଆ (Odia)"),
    BENGALI("bn", "বাংলা (Bengali)");

    companion object {
        fun fromCode(code: String?): AppLanguage = entries.firstOrNull { it.code == code } ?: ENGLISH
    }
}

class ThemePreferences(private val context: Context) {

    private object Keys {
        val UI_SURFACE_STYLE = stringPreferencesKey("ui_surface_style")
        val PLAYER_STYLE = stringPreferencesKey("player_appearance_style")
        val APP_THEME = stringPreferencesKey("syvra_app_theme")
        val CUSTOM_ACCENT = longPreferencesKey("syvra_custom_accent_argb")
        val LIGHT_MODE = booleanPreferencesKey("syvra_light_mode")
        val DYNAMIC_TINT = booleanPreferencesKey("dynamic_album_tint")
        val APP_LANGUAGE = stringPreferencesKey("app_language")
        val SHOW_LYRICS = booleanPreferencesKey("show_lyrics")
        val SHOW_ALBUM_ART = booleanPreferencesKey("show_album_art")
        val NOTIF_ENABLED = booleanPreferencesKey("notifications_enabled")
        val NOTIF_CONTROLS = booleanPreferencesKey("notification_controls")
        val NOTIF_ARTWORK = booleanPreferencesKey("notification_artwork")
        val PERSONALIZED_RECS = booleanPreferencesKey("personalized_recommendations")
        val GAPLESS_PLAYBACK = booleanPreferencesKey("gapless_playback")
        val RESUME_LAST_SONG = booleanPreferencesKey("resume_last_song")
        val AUDIO_FOCUS = booleanPreferencesKey("audio_focus_enabled")
        val LAST_SONG_ID = longPreferencesKey("last_played_song_id")
        val LAST_POSITION_MS = longPreferencesKey("last_played_position_ms")
        val SLEEP_END_TIME_MS = longPreferencesKey("sleep_timer_end_ms")
        val TOTAL_LISTEN_MS = longPreferencesKey("total_listening_ms")
        val DRIVE_ACCOUNT_EMAIL = stringPreferencesKey("drive_account_email")
        val LAST_BACKUP_DATE = stringPreferencesKey("drive_last_backup_date")
        val DEVICE_NAME = stringPreferencesKey("room_device_name")
        val USER_NAME = stringPreferencesKey("user_display_name")
        val AUTO_FETCH_LYRICS = booleanPreferencesKey("auto_fetch_online_lyrics")
        val RELAY_SERVER_URL = stringPreferencesKey("online_room_relay_url")
    }

    val uiSurfaceStyle: Flow<UiSurfaceStyle> = context.dataStore.data.map { UiSurfaceStyle.fromId(it[Keys.UI_SURFACE_STYLE]) }
    val playerStyle: Flow<PlayerAppearanceStyle> = context.dataStore.data.map { PlayerAppearanceStyle.fromId(it[Keys.PLAYER_STYLE]) }
    val appTheme: Flow<SyvraAppTheme> = context.dataStore.data.map { SyvraAppTheme.fromId(it[Keys.APP_THEME]) }
    val customAccentArgb: Flow<Long?> = context.dataStore.data.map { (it[Keys.CUSTOM_ACCENT] ?: 0L).takeIf { v -> v != 0L } }
    val isLightMode: Flow<Boolean> = context.dataStore.data.map { it[Keys.LIGHT_MODE] ?: false }
    val dynamicAlbumTint: Flow<Boolean> = context.dataStore.data.map { it[Keys.DYNAMIC_TINT] ?: false }
    val appLanguage: Flow<AppLanguage> = context.dataStore.data.map { AppLanguage.fromCode(it[Keys.APP_LANGUAGE]) }
    val showLyrics: Flow<Boolean> = context.dataStore.data.map { it[Keys.SHOW_LYRICS] ?: true }
    val showAlbumArt: Flow<Boolean> = context.dataStore.data.map { it[Keys.SHOW_ALBUM_ART] ?: true }
    val notificationsEnabled: Flow<Boolean> = context.dataStore.data.map { it[Keys.NOTIF_ENABLED] ?: true }
    val notificationControls: Flow<Boolean> = context.dataStore.data.map { it[Keys.NOTIF_CONTROLS] ?: true }
    val notificationArtwork: Flow<Boolean> = context.dataStore.data.map { it[Keys.NOTIF_ARTWORK] ?: true }
    val personalizedRecommendations: Flow<Boolean> = context.dataStore.data.map { it[Keys.PERSONALIZED_RECS] ?: true }
    val gaplessPlayback: Flow<Boolean> = context.dataStore.data.map { it[Keys.GAPLESS_PLAYBACK] ?: true }
    val resumeLastSong: Flow<Boolean> = context.dataStore.data.map { it[Keys.RESUME_LAST_SONG] ?: true }
    val audioFocusEnabled: Flow<Boolean> = context.dataStore.data.map { it[Keys.AUDIO_FOCUS] ?: true }
    val lastSongId: Flow<Long> = context.dataStore.data.map { it[Keys.LAST_SONG_ID] ?: -1L }
    val lastPositionMs: Flow<Long> = context.dataStore.data.map { it[Keys.LAST_POSITION_MS] ?: 0L }
    val sleepEndTimeMs: Flow<Long> = context.dataStore.data.map { it[Keys.SLEEP_END_TIME_MS] ?: 0L }
    val totalListeningMs: Flow<Long> = context.dataStore.data.map { it[Keys.TOTAL_LISTEN_MS] ?: 0L }
    val driveAccountEmail: Flow<String?> = context.dataStore.data.map { it[Keys.DRIVE_ACCOUNT_EMAIL]?.takeIf(String::isNotBlank) }
    val lastBackupDate: Flow<String?> = context.dataStore.data.map { it[Keys.LAST_BACKUP_DATE]?.takeIf(String::isNotBlank) }
    val deviceDisplayName: Flow<String> = context.dataStore.data.map { it[Keys.DEVICE_NAME] ?: android.os.Build.MODEL.ifBlank { "SYVRA Listener" } }
    val userDisplayName: Flow<String> = context.dataStore.data.map { it[Keys.USER_NAME] ?: "Listener" }
    val autoFetchLyrics: Flow<Boolean> = context.dataStore.data.map { it[Keys.AUTO_FETCH_LYRICS] ?: true }
    val relayServerUrl: Flow<String> = context.dataStore.data.map { it[Keys.RELAY_SERVER_URL] ?: "" }

    suspend fun setUiSurfaceStyle(style: UiSurfaceStyle) { context.dataStore.edit { it[Keys.UI_SURFACE_STYLE] = style.id } }
    suspend fun setPlayerStyle(style: PlayerAppearanceStyle) { context.dataStore.edit { it[Keys.PLAYER_STYLE] = style.id } }
    suspend fun setAppTheme(theme: SyvraAppTheme) { context.dataStore.edit { it[Keys.APP_THEME] = theme.id; it[Keys.CUSTOM_ACCENT] = 0L } }
    suspend fun setCustomAccent(argb: Long?) { context.dataStore.edit { it[Keys.CUSTOM_ACCENT] = argb ?: 0L } }
    suspend fun setLightMode(enabled: Boolean) { context.dataStore.edit { it[Keys.LIGHT_MODE] = enabled } }
    suspend fun setDynamicAlbumTint(enabled: Boolean) { context.dataStore.edit { it[Keys.DYNAMIC_TINT] = enabled } }
    suspend fun setAppLanguage(lang: AppLanguage) { context.dataStore.edit { it[Keys.APP_LANGUAGE] = lang.code } }
    suspend fun setShowLyrics(enabled: Boolean) { context.dataStore.edit { it[Keys.SHOW_LYRICS] = enabled } }
    suspend fun setShowAlbumArt(enabled: Boolean) { context.dataStore.edit { it[Keys.SHOW_ALBUM_ART] = enabled } }
    suspend fun setNotificationsEnabled(enabled: Boolean) { context.dataStore.edit { it[Keys.NOTIF_ENABLED] = enabled } }
    suspend fun setNotificationControls(enabled: Boolean) { context.dataStore.edit { it[Keys.NOTIF_CONTROLS] = enabled } }
    suspend fun setNotificationArtwork(enabled: Boolean) { context.dataStore.edit { it[Keys.NOTIF_ARTWORK] = enabled } }
    suspend fun setPersonalizedRecommendations(enabled: Boolean) { context.dataStore.edit { it[Keys.PERSONALIZED_RECS] = enabled } }
    suspend fun setGaplessPlayback(enabled: Boolean) { context.dataStore.edit { it[Keys.GAPLESS_PLAYBACK] = enabled } }
    suspend fun setResumeLastSong(enabled: Boolean) { context.dataStore.edit { it[Keys.RESUME_LAST_SONG] = enabled } }
    suspend fun setAudioFocusEnabled(enabled: Boolean) { context.dataStore.edit { it[Keys.AUDIO_FOCUS] = enabled } }
    suspend fun saveLastPlayback(songId: Long, positionMs: Long) {
        context.dataStore.edit { it[Keys.LAST_SONG_ID] = songId; it[Keys.LAST_POSITION_MS] = positionMs }
    }
    suspend fun setSleepEndTimeMs(endMs: Long) { context.dataStore.edit { it[Keys.SLEEP_END_TIME_MS] = endMs } }
    suspend fun addListeningMs(deltaMs: Long) {
        if (deltaMs > 0L) context.dataStore.edit { it[Keys.TOTAL_LISTEN_MS] = (it[Keys.TOTAL_LISTEN_MS] ?: 0L) + deltaMs }
    }
    suspend fun setDriveBackupMeta(email: String?, backupDate: String?) {
        context.dataStore.edit {
            it[Keys.DRIVE_ACCOUNT_EMAIL] = email ?: ""
            if (backupDate != null) it[Keys.LAST_BACKUP_DATE] = backupDate
        }
    }
    suspend fun setDeviceDisplayName(name: String) {
        val clean = name.trim().take(24)
        if (clean.isNotEmpty()) context.dataStore.edit { it[Keys.DEVICE_NAME] = clean }
    }
    suspend fun setAutoFetchLyrics(enabled: Boolean) { context.dataStore.edit { it[Keys.AUTO_FETCH_LYRICS] = enabled } }
    suspend fun setRelayServerUrl(url: String) { context.dataStore.edit { it[Keys.RELAY_SERVER_URL] = url.trim() } }
    suspend fun setUserDisplayName(name: String) {
        val clean = name.trim().take(24)
        if (clean.isNotEmpty()) context.dataStore.edit { it[Keys.USER_NAME] = clean }
    }
}
