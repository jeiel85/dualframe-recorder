package com.dualframe.recorder.data

import com.dualframe.recorder.domain.RecordingSession
import kotlinx.coroutines.flow.Flow

class SessionRepository(private val sessionDao: SessionDao) {
    val allSessions: Flow<List<RecordingSession>> = sessionDao.getAllSessions()

    suspend fun getSessionById(id: Long): RecordingSession? {
        return sessionDao.getSessionById(id)
    }

    suspend fun insert(session: RecordingSession): Long {
        return sessionDao.insertSession(session)
    }

    suspend fun update(session: RecordingSession) {
        sessionDao.updateSession(session)
    }

    suspend fun delete(session: RecordingSession) {
        sessionDao.deleteSession(session)
    }
}

