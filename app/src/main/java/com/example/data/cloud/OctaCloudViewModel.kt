package com.example.data.cloud

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.R
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

private const val TAG = "OctaCloudVM"
private const val STOP_TIMEOUT_MILLIS = 5_000L

class OctaCloudViewModel(
    private val repository: OctaCloudRepository,
    private val currentUserId: String
) : ViewModel() {

    private val _actionStatus = MutableStateFlow<String?>(null)
    val actionStatus: StateFlow<String?> = _actionStatus.asStateFlow()

    init {
        viewModelScope.launch {
            repository.syncUserProfile()
        }
    }

    val notesState: StateFlow<CloudUiState<List<CloudSavedNote>>> = repository.observeNotes(currentUserId)
        .map<List<CloudSavedNote>, CloudUiState<List<CloudSavedNote>>> { CloudUiState.Success(it) }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val root = firestoreError ?: error
            Log.w(TAG, "Error observing savedNotes", root)
            emit(CloudUiState.Error(root.localizedMessage ?: "Gagal memuat catatan cloud."))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = CloudUiState.Loading
        )

    val chatSessionsState: StateFlow<CloudUiState<List<CloudChatSession>>> = repository.observeChatSessions(currentUserId)
        .map<List<CloudChatSession>, CloudUiState<List<CloudChatSession>>> { CloudUiState.Success(it) }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val root = firestoreError ?: error
            Log.w(TAG, "Error observing chatSessions", root)
            emit(CloudUiState.Error(root.localizedMessage ?: "Gagal memuat riwayat sesi cloud."))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = CloudUiState.Loading
        )

    val gameScoresState: StateFlow<CloudUiState<List<CloudGameScore>>> = repository.observeGameScores(currentUserId)
        .map<List<CloudGameScore>, CloudUiState<List<CloudGameScore>>> { CloudUiState.Success(it) }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val root = firestoreError ?: error
            Log.w(TAG, "Error observing gameScores", root)
            emit(CloudUiState.Error(root.localizedMessage ?: "Gagal memuat skor game."))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = CloudUiState.Loading
        )

    fun clearStatus() {
        _actionStatus.value = null
    }

    fun addNote(title: String, content: String, category: String) {
        viewModelScope.launch {
            val result = repository.addNote(title, content, category)
            _actionStatus.value = result.fold(
                onSuccess = { "Catatan tersimpan ke cloud." },
                onFailure = { it.localizedMessage ?: "Gagal menyimpan catatan." }
            )
        }
    }

    fun updateNote(noteId: String, title: String, content: String, category: String) {
        viewModelScope.launch {
            val result = repository.updateNote(noteId, title, content, category)
            _actionStatus.value = result.fold(
                onSuccess = { "Catatan diperbarui." },
                onFailure = { it.localizedMessage ?: "Gagal memperbarui catatan." }
            )
        }
    }

    fun deleteNote(noteId: String) {
        viewModelScope.launch {
            val result = repository.deleteNote(noteId)
            _actionStatus.value = result.fold(
                onSuccess = { "Catatan dihapus." },
                onFailure = { it.localizedMessage ?: "Gagal menghapus catatan." }
            )
        }
    }

    fun saveChatSession(title: String, mode: String, transcript: String, messageCount: Int) {
        viewModelScope.launch {
            val result = repository.saveChatSession(title, mode, transcript, messageCount)
            _actionStatus.value = result.fold(
                onSuccess = { "Percakapan disimpan ke Cloud Firestore." },
                onFailure = { it.localizedMessage ?: "Gagal menyimpan percakapan." }
            )
        }
    }

    fun deleteChatSession(sessionId: String) {
        viewModelScope.launch {
            val result = repository.deleteChatSession(sessionId)
            _actionStatus.value = result.fold(
                onSuccess = { "Sesi dihapus dari cloud." },
                onFailure = { it.localizedMessage ?: "Gagal menghapus sesi." }
            )
        }
    }

    fun saveGameScore(score: Long, level: Long, durationSec: Long) {
        viewModelScope.launch {
            val result = repository.saveGameScore(score, level, durationSec)
            if (result.isFailure) {
                _actionStatus.value = result.exceptionOrNull()?.localizedMessage ?: "Gagal menyimpan skor game."
            }
        }
    }

    companion object {
        fun provideFactory(currentUserId: String): ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                OctaCloudViewModel(OctaCloudRepository(db), currentUserId)
            }
        }
    }
}
