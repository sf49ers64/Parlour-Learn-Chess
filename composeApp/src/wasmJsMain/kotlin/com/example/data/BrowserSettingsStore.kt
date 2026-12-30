package com.example.data

import com.example.audio.ParlorMusicTrack
import com.example.model.Difficulty
import com.example.model.PlayMode
import kotlinx.browser.window
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

class BrowserSettingsStore : ParlorSettingsStore {
    private object Keys {
        const val DARK_PARLOR = "parlour_chess_dark_parlor_mode"
        const val TABLE_FINISH = "parlour_chess_table_finish_id"
        const val DIFFICULTY = "parlour_chess_difficulty"
        const val PLAY_MODE = "parlour_chess_play_mode"
        const val HAPTICS = "parlour_chess_haptics_enabled"
        const val SFX_ENABLED = "parlour_chess_sfx_enabled"
        const val MUSIC_ENABLED = "parlour_chess_music_enabled"
        const val MUSIC_TRACK = "parlour_chess_music_track"
        const val MUSIC_VOLUME = "parlour_chess_music_volume"
        const val SHOW_COORDINATES = "parlour_chess_show_coordinates"
        const val SHOW_COMMENTARY = "parlour_chess_show_commentary"
        const val COMPLETED_LESSONS = "parlour_chess_completed_lessons"
        const val LAST_LESSON_ID = "parlour_chess_last_lesson_id"
    }

    private val _settings = MutableStateFlow(loadInitial())
    override val settingsFlow: Flow<ParlorSettings> = _settings.asStateFlow()

    private fun readString(key: String): String? =
        runCatching { window.localStorage.getItem(key) }.getOrNull()

    private fun writeString(key: String, value: String) {
        runCatching { window.localStorage.setItem(key, value) }
    }

    private fun removeKey(key: String) {
        runCatching { window.localStorage.removeItem(key) }
    }

    private fun loadInitial(): ParlorSettings {
        val completedRaw = readString(Keys.COMPLETED_LESSONS).orEmpty()
        val completed = completedRaw
            .split(',')
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .toSet()
        return ParlorSettings(
            darkParlorMode = readString(Keys.DARK_PARLOR)?.toBooleanStrictOrNull() ?: true,
            tableFinishId = readString(Keys.TABLE_FINISH) ?: "emerald",
            difficulty = runCatching {
                Difficulty.valueOf(readString(Keys.DIFFICULTY) ?: Difficulty.NOVICE.name)
            }.getOrDefault(Difficulty.NOVICE),
            playMode = runCatching {
                PlayMode.valueOf(readString(Keys.PLAY_MODE) ?: PlayMode.VS_INSTRUCTOR.name)
            }.getOrDefault(PlayMode.VS_INSTRUCTOR),
            hapticsEnabled = readString(Keys.HAPTICS)?.toBooleanStrictOrNull() ?: true,
            sfxEnabled = readString(Keys.SFX_ENABLED)?.toBooleanStrictOrNull() ?: true,
            musicEnabled = readString(Keys.MUSIC_ENABLED)?.toBooleanStrictOrNull() ?: true,
            musicTrack = ParlorMusicTrack.fromId(readString(Keys.MUSIC_TRACK) ?: ParlorMusicTrack.SHUFFLE.id),
            musicVolume = readString(Keys.MUSIC_VOLUME)?.toFloatOrNull()?.coerceIn(0f, 1f) ?: 0.45f,
            showCoordinates = readString(Keys.SHOW_COORDINATES)?.toBooleanStrictOrNull() ?: true,
            showCommentary = readString(Keys.SHOW_COMMENTARY)?.toBooleanStrictOrNull() ?: true,
            completedLessonIds = completed,
            lastLessonId = readString(Keys.LAST_LESSON_ID)?.takeIf { it.isNotBlank() }
        )
    }

    override suspend fun setDarkParlorMode(enabled: Boolean) {
        writeString(Keys.DARK_PARLOR, enabled.toString())
        _settings.update { it.copy(darkParlorMode = enabled) }
    }

    override suspend fun setTableFinish(finishId: String) {
        writeString(Keys.TABLE_FINISH, finishId)
        _settings.update { it.copy(tableFinishId = finishId) }
    }

    override suspend fun setDifficulty(difficulty: Difficulty) {
        writeString(Keys.DIFFICULTY, difficulty.name)
        _settings.update { it.copy(difficulty = difficulty) }
    }

    override suspend fun setPlayMode(mode: PlayMode) {
        writeString(Keys.PLAY_MODE, mode.name)
        _settings.update { it.copy(playMode = mode) }
    }

    override suspend fun setHapticsEnabled(enabled: Boolean) {
        writeString(Keys.HAPTICS, enabled.toString())
        _settings.update { it.copy(hapticsEnabled = enabled) }
    }

    override suspend fun setSfxEnabled(enabled: Boolean) {
        writeString(Keys.SFX_ENABLED, enabled.toString())
        _settings.update { it.copy(sfxEnabled = enabled) }
    }

    override suspend fun setMusicEnabled(enabled: Boolean) {
        writeString(Keys.MUSIC_ENABLED, enabled.toString())
        _settings.update { it.copy(musicEnabled = enabled) }
    }

    override suspend fun setMusicTrack(track: ParlorMusicTrack) {
        writeString(Keys.MUSIC_TRACK, track.id)
        _settings.update { it.copy(musicTrack = track) }
    }

    override suspend fun setMusicVolume(volume: Float) {
        val clamped = volume.coerceIn(0f, 1f)
        writeString(Keys.MUSIC_VOLUME, clamped.toString())
        _settings.update { it.copy(musicVolume = clamped) }
    }

    override suspend fun setShowCoordinates(enabled: Boolean) {
        writeString(Keys.SHOW_COORDINATES, enabled.toString())
        _settings.update { it.copy(showCoordinates = enabled) }
    }

    override suspend fun setShowCommentary(enabled: Boolean) {
        writeString(Keys.SHOW_COMMENTARY, enabled.toString())
        _settings.update { it.copy(showCommentary = enabled) }
    }

    override suspend fun markLessonCompleted(lessonId: String) {
        val updated = _settings.value.completedLessonIds + lessonId
        writeString(Keys.COMPLETED_LESSONS, updated.joinToString(","))
        _settings.update { it.copy(completedLessonIds = updated) }
    }

    override suspend fun setLastLessonId(lessonId: String?) {
        if (lessonId == null) removeKey(Keys.LAST_LESSON_ID)
        else writeString(Keys.LAST_LESSON_ID, lessonId)
        _settings.update { it.copy(lastLessonId = lessonId) }
    }

    override suspend fun resetLessonProgress() {
        removeKey(Keys.COMPLETED_LESSONS)
        removeKey(Keys.LAST_LESSON_ID)
        _settings.update { it.copy(completedLessonIds = emptySet(), lastLessonId = null) }
    }
}
