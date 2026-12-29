package com.example.data

import com.example.audio.ParlorMusicTrack
import com.example.model.Difficulty
import com.example.model.PlayMode
import kotlinx.coroutines.flow.Flow

data class ParlorSettings(
    val darkParlorMode: Boolean = true,
    val tableFinishId: String = "emerald",
    val difficulty: Difficulty = Difficulty.NOVICE,
    val playMode: PlayMode = PlayMode.VS_INSTRUCTOR,
    val hapticsEnabled: Boolean = true,
    val sfxEnabled: Boolean = true,
    val musicEnabled: Boolean = true,
    val musicTrack: ParlorMusicTrack = ParlorMusicTrack.SHUFFLE,
    val musicVolume: Float = 0.45f,
    val showCoordinates: Boolean = true,
    val showCommentary: Boolean = true,
    val completedLessonIds: Set<String> = emptySet(),
    val lastLessonId: String? = null
)

interface ParlorSettingsStore {
    val settingsFlow: Flow<ParlorSettings>
    suspend fun setDarkParlorMode(enabled: Boolean)
    suspend fun setTableFinish(finishId: String)
    suspend fun setDifficulty(difficulty: Difficulty)
    suspend fun setPlayMode(mode: PlayMode)
    suspend fun setHapticsEnabled(enabled: Boolean)
    suspend fun setSfxEnabled(enabled: Boolean)
    suspend fun setMusicEnabled(enabled: Boolean)
    suspend fun setMusicTrack(track: ParlorMusicTrack)
    suspend fun setMusicVolume(volume: Float)
    suspend fun setShowCoordinates(enabled: Boolean)
    suspend fun setShowCommentary(enabled: Boolean)
    suspend fun markLessonCompleted(lessonId: String)
    suspend fun setLastLessonId(lessonId: String?)
    suspend fun resetLessonProgress()
}
