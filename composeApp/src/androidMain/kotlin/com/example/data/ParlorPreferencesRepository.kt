package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.audio.ParlorMusicTrack
import com.example.model.Difficulty
import com.example.model.PlayMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.parlorDataStore: DataStore<Preferences> by preferencesDataStore(name = "parlor_settings")

class ParlorPreferencesRepository(private val context: Context) : ParlorSettingsStore {
    private object Keys {
        val DARK_PARLOR = booleanPreferencesKey("dark_parlor_mode")
        val TABLE_FINISH = stringPreferencesKey("table_finish_id")
        val DIFFICULTY = stringPreferencesKey("difficulty")
        val PLAY_MODE = stringPreferencesKey("play_mode")
        val HAPTICS = booleanPreferencesKey("haptics_enabled")
        val SFX_ENABLED = booleanPreferencesKey("sfx_enabled")
        val MUSIC_ENABLED = booleanPreferencesKey("music_enabled")
        val MUSIC_TRACK = stringPreferencesKey("music_track")
        val MUSIC_VOLUME = floatPreferencesKey("music_volume")
        val SHOW_COORDINATES = booleanPreferencesKey("show_coordinates")
        val SHOW_COMMENTARY = booleanPreferencesKey("show_banter")
        val COMPLETED_LESSONS = stringSetPreferencesKey("completed_chess_lessons")
        val LAST_LESSON_ID = stringPreferencesKey("last_chess_lesson_id")
    }

    override val settingsFlow: Flow<ParlorSettings> = context.parlorDataStore.data.map { prefs ->
        ParlorSettings(
            darkParlorMode = prefs[Keys.DARK_PARLOR] ?: true,
            tableFinishId = prefs[Keys.TABLE_FINISH] ?: "emerald",
            difficulty = runCatching {
                Difficulty.valueOf(prefs[Keys.DIFFICULTY] ?: Difficulty.NOVICE.name)
            }.getOrDefault(Difficulty.NOVICE),
            playMode = runCatching {
                PlayMode.valueOf(prefs[Keys.PLAY_MODE] ?: PlayMode.VS_INSTRUCTOR.name)
            }.getOrDefault(PlayMode.VS_INSTRUCTOR),
            hapticsEnabled = prefs[Keys.HAPTICS] ?: true,
            sfxEnabled = prefs[Keys.SFX_ENABLED] ?: true,
            musicEnabled = prefs[Keys.MUSIC_ENABLED] ?: true,
            musicTrack = ParlorMusicTrack.fromId(prefs[Keys.MUSIC_TRACK] ?: ParlorMusicTrack.SHUFFLE.id),
            musicVolume = prefs[Keys.MUSIC_VOLUME] ?: 0.45f,
            showCoordinates = prefs[Keys.SHOW_COORDINATES] ?: true,
            showCommentary = prefs[Keys.SHOW_COMMENTARY] ?: true,
            completedLessonIds = prefs[Keys.COMPLETED_LESSONS] ?: emptySet(),
            lastLessonId = prefs[Keys.LAST_LESSON_ID]?.takeIf { it.isNotBlank() }
        )
    }

    override suspend fun setDarkParlorMode(enabled: Boolean) {
        context.parlorDataStore.edit { it[Keys.DARK_PARLOR] = enabled }
    }

    override suspend fun setTableFinish(finishId: String) {
        context.parlorDataStore.edit { it[Keys.TABLE_FINISH] = finishId }
    }

    override suspend fun setDifficulty(difficulty: Difficulty) {
        context.parlorDataStore.edit { it[Keys.DIFFICULTY] = difficulty.name }
    }

    override suspend fun setPlayMode(mode: PlayMode) {
        context.parlorDataStore.edit { it[Keys.PLAY_MODE] = mode.name }
    }

    override suspend fun setHapticsEnabled(enabled: Boolean) {
        context.parlorDataStore.edit { it[Keys.HAPTICS] = enabled }
    }

    override suspend fun setSfxEnabled(enabled: Boolean) {
        context.parlorDataStore.edit { it[Keys.SFX_ENABLED] = enabled }
    }

    override suspend fun setMusicEnabled(enabled: Boolean) {
        context.parlorDataStore.edit { it[Keys.MUSIC_ENABLED] = enabled }
    }

    override suspend fun setMusicTrack(track: ParlorMusicTrack) {
        context.parlorDataStore.edit { it[Keys.MUSIC_TRACK] = track.id }
    }

    override suspend fun setMusicVolume(volume: Float) {
        context.parlorDataStore.edit { it[Keys.MUSIC_VOLUME] = volume.coerceIn(0f, 1f) }
    }

    override suspend fun setShowCoordinates(enabled: Boolean) {
        context.parlorDataStore.edit { it[Keys.SHOW_COORDINATES] = enabled }
    }

    override suspend fun setShowCommentary(enabled: Boolean) {
        context.parlorDataStore.edit { it[Keys.SHOW_COMMENTARY] = enabled }
    }

    override suspend fun markLessonCompleted(lessonId: String) {
        context.parlorDataStore.edit { prefs ->
            val current = prefs[Keys.COMPLETED_LESSONS] ?: emptySet()
            prefs[Keys.COMPLETED_LESSONS] = current + lessonId
        }
    }

    override suspend fun setLastLessonId(lessonId: String?) {
        context.parlorDataStore.edit { prefs ->
            if (lessonId == null) prefs.remove(Keys.LAST_LESSON_ID)
            else prefs[Keys.LAST_LESSON_ID] = lessonId
        }
    }

    override suspend fun resetLessonProgress() {
        context.parlorDataStore.edit { prefs ->
            prefs.remove(Keys.COMPLETED_LESSONS)
            prefs.remove(Keys.LAST_LESSON_ID)
        }
    }
}
