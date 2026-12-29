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
    val editingEntryId: Long? = null,
    val editWordInput: String = "",
    val editLanguage: String = "en",
    val importExportText: String = "",
    val showClearConfirmation: Boolean = false,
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

    fun onStartEdit(entry: PersonalDictionaryEntry) {
        _uiState.update {
            it.copy(
                editingEntryId = entry.id,
                editWordInput = entry.word,
                editLanguage = entry.language,
                errorMessage = null,
                statusMessage = null,
            )
        }
    }

    fun onEditWordChanged(value: String) {
        _uiState.update { it.copy(editWordInput = value, errorMessage = null) }
    }

    fun onEditLanguageChanged(language: String) {
        val clean = if (language.equals("si", ignoreCase = true)) "si" else "en"
        _uiState.update { it.copy(editLanguage = clean, errorMessage = null) }
    }

    fun onCancelEdit() {
        _uiState.update {
            it.copy(editingEntryId = null, editWordInput = "", editLanguage = "en", errorMessage = null)
        }
    }

    fun onSaveEdit() {
        val state = _uiState.value
        val id = state.editingEntryId ?: return
        val word = state.editWordInput.trim()
        if (word.isEmpty()) {
            _uiState.update { it.copy(errorMessage = "Updated word cannot be blank.") }
            return
        }
        viewModelScope.launch {
            when (val result = repository.updateWord(id = id, newWord = word, language = state.editLanguage)) {
                is AppResult.Success -> _uiState.update {
                    it.copy(
                        editingEntryId = null,
                        editWordInput = "",
                        statusMessage = "Updated \"${result.value.word}\"",
                        errorMessage = null,
                    )
                }
                is AppResult.Failure -> _uiState.update {
                    it.copy(errorMessage = result.message, statusMessage = null)
                }
            }
        }
    }

    fun onImportExportTextChanged(value: String) {
        _uiState.update { it.copy(importExportText = value, errorMessage = null) }
    }

    /**
     * Serializes the personal dictionary into a portable, human-readable `language\tword` TSV format.
     */
    fun exportToPortableText(): String {
        val exported = _uiState.value.entries.joinToString("\n") { "${it.language}\t${it.word}" }
        _uiState.update {
            it.copy(
                importExportText = exported,
                statusMessage = if (exported.isEmpty()) {
                    "Dictionary is empty."
                } else {
                    "Exported ${_uiState.value.entries.size} entries below."
                },
                errorMessage = null,
            )
        }
        return exported
    }

    /**
     * Imports lines in `word` or `en|si<TAB>word` format after trimming and deduplicating.
     */
    fun onImportFromText(rawText: String = _uiState.value.importExportText) {
        val lines = rawText.lineSequence()
            .map { it.trim() }
            .filter { it.isNotEmpty() && !it.startsWith("#") }
            .take(500)
            .toList()
        if (lines.isEmpty()) {
            _uiState.update { it.copy(errorMessage = "Paste one word per line (or en<TAB>word) to import.") }
            return
        }
        viewModelScope.launch {
            var importedCount = 0
            for (line in lines) {
                val tabIdx = line.indexOf('\t')
                val (lang, word) = if (tabIdx > 0) {
                    val rawLang = line.substring(0, tabIdx).trim().lowercase()
                    val resolvedLang = if (rawLang == "si") "si" else "en"
                    resolvedLang to line.substring(tabIdx + 1).trim()
                } else {
                    val hasSinhala = line.any { it.code in 0x0D80..0x0DFF }
                    (if (hasSinhala) "si" else _uiState.value.selectedLanguage) to line
                }
                if (word.length in 1..40 && word.none { it.isWhitespace() }) {
                    val res = repository.addWord(word = word, language = lang)
                    if (res is AppResult.Success) importedCount++
                }
            }
            _uiState.update {
                it.copy(
                    statusMessage = "Imported $importedCount entries locally.",
                    errorMessage = null,
                )
            }
        }
    }

    fun onRequestClearAll() {
        _uiState.update { it.copy(showClearConfirmation = true) }
    }

    fun onDismissClearAll() {
        _uiState.update { it.copy(showClearConfirmation = false) }
    }

    fun onClearAllConfirmed() {
        viewModelScope.launch {
            when (val result = repository.clearAll()) {
                is AppResult.Success -> _uiState.update {
                    it.copy(
                        showClearConfirmation = false,
                        editingEntryId = null,
                        statusMessage = "Cleared personal dictionary.",
                        errorMessage = null,
                    )
                }
                is AppResult.Failure -> _uiState.update {
                    it.copy(
                        showClearConfirmation = false,
                        errorMessage = result.message,
                        statusMessage = null,
                    )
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
