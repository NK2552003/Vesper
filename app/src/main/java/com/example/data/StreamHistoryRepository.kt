package com.example.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext

class StreamHistoryRepository(private val dao: StreamUrlDao) {

    val streamHistory: Flow<List<StreamUrlEntity>> = dao.observeStreamHistory()

    suspend fun recordStream(url: String, title: String, protocol: String) = withContext(Dispatchers.IO) {
        dao.upsert(
            StreamUrlEntity(
                url = url,
                title = title,
                protocol = protocol,
                lastPlayedAtMs = System.currentTimeMillis()
            )
        )
    }

    suspend fun removeStream(url: String) = withContext(Dispatchers.IO) {
        dao.deleteByUrl(url)
    }

    suspend fun clearHistory() = withContext(Dispatchers.IO) {
        dao.clearAll()
    }
}
