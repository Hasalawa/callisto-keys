package com.callisto.keys.feature.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.callisto.keys.core.ai.model.PersonalDictionaryEntry
import com.callisto.keys.core.ai.repository.PersonalDictionaryRepository
import com.callisto.keys.core.common.AppResult
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class PersonalDictionaryUiState(
    val entries: List<PersonalDictionaryEntry> = emptyList(),
    val filteredEntries: List<PersonalDictionaryEntry> = emptyList(),
    val newWordInput: String = "",
    val selectedLanguage: String = "en",
    val searchQuery: String = "",
    val statusMessage: String? = null,
    val errorMessage: String? = null,
)

@HiltViewModel
class PersonalDictionaryViewModel @Inject constructor(
    private val repository: PersonalDictionaryRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(PersonalDictionaryUiState())
    val uiState: StateFlow<PersonalDictionaryUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            repository.warmSnapshot()
            repository.observeEntries()
                .catch { error ->
                    _uiState.update {
                        it.copy(errorMessage = error.message ?: "Unable to load personal dictionary.")
                    }
                }
                .collect { entries ->
                    _uiState.update { state ->
                        state.copy(
                            entries = entries,
                            filteredEntries = filterEntries(entries, state.searchQuery),
                        )
                    }
                }
        }
    }

    fun onNewWordChanged(value: String) {
        _uiState.update { it.copy(newWordInput = value, errorMessage = null) }
    }

    fun onLanguageSelected(language: String) {
        val clean = if (language.equals("si", ignoreCase = true)) "si" else "en"
        _uiState.update { it.copy(selectedLanguage = clean, errorMessage = null) }
    }

    fun onSearchQueryChanged(query: String) {
        _uiState.update { state ->
            state.copy(
                searchQuery = query,
                filteredEntries = filterEntries(state.entries, query),
            )
        }
    }

    fun onAddWord() {
        val word = _uiState.value.newWordInput.trim()
        val language = _uiState.value.selectedLanguage
        if (word.isEmpty()) {
            _uiState.update { it.copy(errorMessage = "Enter a word or name before saving.") }
            return
        }
        viewModelScope.launch {
            when (val result = repository.addWord(word = word, language = language)) {
                is AppResult.Success -> _uiState.update {
                    it.copy(
                        newWordInput = "",
                        statusMessage = "Saved \"${result.value.word}\" locally",
                        errorMessage = null,
                    )
                }
                is AppResult.Failure -> _uiState.update {
                    it.copy(errorMessage = result.message, statusMessage = null)
                }
            }
        }
    }

    fun onRemoveWord(id: Long) {
        viewModelScope.launch {
            when (val result = repository.removeWord(id)) {
                is AppResult.Success -> _uiState.update {
                    it.copy(statusMessage = "Removed from personal dictionary", errorMessage = null)
                }
                is AppResult.Failure -> _uiState.update {
                    it.copy(errorMessage = result.message, statusMessage = null)
                }
            }
        }
    }

    fun clearMessages() {
        _uiState.update { it.copy(statusMessage = null, errorMessage = null) }
    }

    private fun filterEntries(
        entries: List<PersonalDictionaryEntry>,
        query: String,
    ): List<PersonalDictionaryEntry> {
        val clean = query.trim().lowercase()
        if (clean.isEmpty()) return entries
        return entries.filter { entry ->
            entry.normalizedWord.contains(clean) || entry.word.lowercase().contains(clean)
        }
    }
}
