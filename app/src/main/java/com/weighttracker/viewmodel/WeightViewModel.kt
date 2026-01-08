package com.weighttracker.viewmodel

import android.app.Application
import android.graphics.Bitmap
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.weighttracker.data.WeightDatabase
import com.weighttracker.data.WeightEntry
import com.weighttracker.data.WeightRepository
import com.weighttracker.util.OcrProcessor
import com.weighttracker.util.OcrResult
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class WeightViewModel(application: Application) : AndroidViewModel(application) {
    private val repository: WeightRepository
    private val ocrProcessor = OcrProcessor()

    val allEntries: StateFlow<List<WeightEntry>>
    val entriesForChart: StateFlow<List<WeightEntry>>

    private val _ocrState = MutableStateFlow<OcrState>(OcrState.Idle)
    val ocrState: StateFlow<OcrState> = _ocrState.asStateFlow()

    private val _latestEntry = MutableStateFlow<WeightEntry?>(null)
    val latestEntry: StateFlow<WeightEntry?> = _latestEntry.asStateFlow()

    init {
        val database = WeightDatabase.getDatabase(application)
        val dao = database.weightDao()
        repository = WeightRepository(dao)

        allEntries = repository.allEntries.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

        entriesForChart = repository.allEntriesAscending.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

        viewModelScope.launch {
            _latestEntry.value = repository.getLatestEntry()
        }
    }

    fun processImage(bitmap: Bitmap) {
        Log.d("WeightViewModel", "processImage called, bitmap size: ${bitmap.width}x${bitmap.height}")
        viewModelScope.launch {
            _ocrState.value = OcrState.Processing
            try {
                // OCR runs on ML Kit's thread, we just await the result
                val result = ocrProcessor.extractWeight(bitmap)
                Log.d("WeightViewModel", "OCR result: ${result.extractedWeight}, raw: ${result.rawText}")
                _ocrState.value = OcrState.Success(result)
            } catch (e: Exception) {
                Log.e("WeightViewModel", "OCR processing failed", e)
                _ocrState.value = OcrState.Error(e.message ?: "OCR processing failed")
            }
            // Note: Don't recycle bitmap here - ML Kit may still be using it internally
        }
    }

    fun saveWeight(weight: Float, note: String? = null) {
        viewModelScope.launch {
            val entry = WeightEntry(
                weight = weight,
                note = note
            )
            repository.insert(entry)
            _latestEntry.value = repository.getLatestEntry()
            _ocrState.value = OcrState.Idle
        }
    }

    fun deleteEntry(entry: WeightEntry) {
        viewModelScope.launch {
            repository.delete(entry)
            _latestEntry.value = repository.getLatestEntry()
        }
    }

    fun resetOcrState() {
        _ocrState.value = OcrState.Idle
    }

    override fun onCleared() {
        super.onCleared()
        ocrProcessor.close()
    }
}

sealed class OcrState {
    data object Idle : OcrState()
    data object Processing : OcrState()
    data class Success(val result: OcrResult) : OcrState()
    data class Error(val message: String) : OcrState()
}
