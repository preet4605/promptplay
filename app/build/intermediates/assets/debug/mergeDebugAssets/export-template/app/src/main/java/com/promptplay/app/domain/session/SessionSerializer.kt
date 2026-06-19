package com.promptplay.app.domain.session

import android.content.Context
import com.promptplay.app.domain.model.GameDesignSession
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File

class SessionSerializer(private val context: Context) {
    
    private val json = Json { 
        ignoreUnknownKeys = true
        isLenient = true
        prettyPrint = true
    }

    private val sessionFile: File
        get() = File(context.filesDir, "current_session.json")

    suspend fun saveSession(session: GameDesignSession): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            val jsonString = json.encodeToString(session)
            sessionFile.writeText(jsonString)
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun loadSession(): Result<GameDesignSession?> = withContext(Dispatchers.IO) {
        try {
            if (!sessionFile.exists()) {
                return@withContext Result.success(null)
            }
            val jsonString = sessionFile.readText()
            val session = json.decodeFromString<GameDesignSession>(jsonString)
            Result.success(session)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
    
    suspend fun clearSession(): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            if (sessionFile.exists()) {
                sessionFile.delete()
            }
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
