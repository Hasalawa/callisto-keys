package com.callisto.keys.feature.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.callisto.keys.core.clipboard.history.ClipboardClock
import com.callisto.keys.core.clipboard.manager.CallistoClipboardManager
import com.callisto.keys.core.clipboard.model.SnippetCategory
import com.callisto.keys.core.clipboard.model.TextSnippet
import com.callisto.keys.core.clipboard.repository.TextSnippetRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class SnippetManagerUiState(
    val snippets: List<TextSnippet> = emptyList(),
    val searchQuery: String = "",
    val selectedFilterCategory: SnippetCategory? = null,
    val editingSnippetId: Long? = null,
    val titleInput: String = "",
    val contentInput: String = "",
    val categoryInput: SnippetCategory = SnippetCategory.GENERAL,
    val favoriteInput: Boolean = false,
    val statusMessage: String? = null,
    val errorMessage: String? = null,
)

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class SnippetManagerViewModel @Inject constructor(
    private val snippetRepository: TextSnippetRepository,
    private val clipboardManager: CallistoClipboardManager,
    private val clock: ClipboardClock,
) : ViewModel() {

    private val searchQueryFlow = MutableStateFlow("")
    private val categoryFilterFlow = MutableStateFlow<SnippetCategory?>(null)

    private val _uiState = MutableStateFlow(SnippetManagerUiState())
    val uiState: StateFlow<SnippetManagerUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            combine(searchQueryFlow, categoryFilterFlow) { q, cat -> q to cat }
                .flatMapLatest { (q, cat) ->
                    if (q.isBlank()) {
                        snippetRepository.observeAll(cat)
                    } else {
                        snippetRepository.search(q, cat)
                    }
                }
                .collect { list ->
                    _uiState.update { it.copy(snippets = list) }
                }
        }
    }

    fun onSearchQueryChanged(query: String) {
        searchQueryFlow.value = query
        _uiState.update { it.copy(searchQuery = query) }
    }

    fun onFilterCategorySelected(category: SnippetCategory?) {
        categoryFilterFlow.value = category
        _uiState.update { it.copy(selectedFilterCategory = category) }
    }

    fun onTitleChanged(title: String) {
        _uiState.update { it.copy(titleInput = title, errorMessage = null) }
    }

    fun onContentChanged(content: String) {
        _uiState.update { it.copy(contentInput = content, errorMessage = null) }
    }

    fun onCategoryInputSelected(category: SnippetCategory) {
        _uiState.update { it.copy(categoryInput = category) }
    }

    fun onFavoriteInputToggled(favorite: Boolean) {
        _uiState.update { it.copy(favoriteInput = favorite) }
    }

    fun onStartEdit(snippet: TextSnippet) {
        _uiState.update {
            it.copy(
                editingSnippetId = snippet.id,
                titleInput = snippet.title,
                contentInput = snippet.content,
                categoryInput = snippet.category,
                favoriteInput = snippet.isFavorite,
                errorMessage = null,
                statusMessage = null,
            )
        }
    }

    fun onCancelEdit() {
        _uiState.update {
            it.copy(
                editingSnippetId = null,
                titleInput = "",
                contentInput = "",
                categoryInput = SnippetCategory.GENERAL,
                favoriteInput = false,
                errorMessage = null,
            )
        }
    }

    fun onSaveSnippet() {
        val current = _uiState.value
        val title = current.titleInput.trim()
        val content = current.contentInput.replace("\r\n", "\n").trimEnd()
        if (title.isEmpty()) {
            _uiState.update { it.copy(errorMessage = "Please enter a snippet title.") }
            return
        }
        if (content.isBlank()) {
            _uiState.update { it.copy(errorMessage = "Please enter snippet text.") }
            return
        }
        val now = clock.currentTimeMillis()
        val existing = current.editingSnippetId?.let { id ->
            current.snippets.firstOrNull { it.id == id }
        }
        val snippet = TextSnippet(
            id = current.editingSnippetId ?: 0L,
            title = title,
            content = content,
            category = current.categoryInput,
            createdAt = existing?.createdAt ?: now,
            updatedAt = now,
            usageCount = existing?.usageCount ?: 0,
            isFavorite = current.favoriteInput,
        )
        viewModelScope.launch {
            snippetRepository.upsert(snippet)
            _uiState.update {
                it.copy(
                    editingSnippetId = null,
                    titleInput = "",
                    contentInput = "",
                    categoryInput = SnippetCategory.GENERAL,
                    favoriteInput = false,
                    errorMessage = null,
                    statusMessage = if (existing != null) "Snippet updated" else "Snippet saved",
                )
            }
        }
    }

    fun onToggleFavorite(snippet: TextSnippet) {
        viewModelScope.launch {
            snippetRepository.upsert(
                snippet.copy(
                    isFavorite = !snippet.isFavorite,
                    updatedAt = clock.currentTimeMillis(),
                ),
            )
        }
    }

    fun onCopySnippet(snippet: TextSnippet) {
        val copied = clipboardManager.copyToSystemClipboard(snippet.title, snippet.content)
        _uiState.update {
            it.copy(
                statusMessage = if (copied) "Copied \"${snippet.title}\" to clipboard" else "Unable to copy",
                errorMessage = null,
            )
        }
    }

    fun onDeleteSnippet(id: Long) {
        viewModelScope.launch {
            snippetRepository.deleteById(id)
            _uiState.update {
                it.copy(
                    editingSnippetId = if (it.editingSnippetId == id) null else it.editingSnippetId,
                    statusMessage = "Snippet deleted",
                    errorMessage = null,
                )
            }
        }
    }

    fun clearMessages() {
        _uiState.update { it.copy(errorMessage = null, statusMessage = null) }
    }
}
