package com.weighttracker.data

import kotlinx.coroutines.flow.Flow

class WeightRepository(private val dao: WeightDao) {
    val allEntries: Flow<List<WeightEntry>> = dao.getAllEntries()
    val allEntriesAscending: Flow<List<WeightEntry>> = dao.getAllEntriesAscending()

    fun getRecentEntries(limit: Int): Flow<List<WeightEntry>> = dao.getRecentEntries(limit)

    suspend fun getLatestEntry(): WeightEntry? = dao.getLatestEntry()

    suspend fun getEntryById(id: Long): WeightEntry? = dao.getEntryById(id)

    suspend fun insert(entry: WeightEntry): Long = dao.insert(entry)

    suspend fun update(entry: WeightEntry) = dao.update(entry)

    suspend fun delete(entry: WeightEntry) = dao.delete(entry)

    suspend fun deleteById(id: Long) = dao.deleteById(id)
}
