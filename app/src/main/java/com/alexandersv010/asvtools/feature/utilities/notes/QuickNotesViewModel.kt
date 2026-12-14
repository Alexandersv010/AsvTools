package com.alexandersv010.asvtools.feature.utilities.notes

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.alexandersv010.asvtools.data.repository.QuickNoteRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** Estado de la lista de notas rápidas. */
data class QuickNotesUiState(
    val loading: Boolean = true,
    val notes: List<QuickNote> = emptyList(),
    val visible: List<QuickNote> = emptyList(),
    val query: String = "",
    val tag: String? = null,
    val tags: List<String> = emptyList(),
)

/**
 * ViewModel de las notas rápidas.
 *
 * Solo tiene notas locales: no hay cuentas ni sincronización. El buscador y la
 * etiqueta filtran en memoria, así escribir no toca la base de datos.
 */
@HiltViewModel
class QuickNotesViewModel @Inject constructor(
    private val repository: QuickNoteRepository,
) : ViewModel() {

    private val query = MutableStateFlow("")
    private val tag = MutableStateFlow<String?>(null)

    val uiState: StateFlow<QuickNotesUiState> = combine(
        repository.observeAll().catch { emit(emptyList()) },
        query,
        tag,
    ) { notes, search, selectedTag ->
        val sorted = notes.sortedWith(
            Comparator { first, second -> QuickNoteMath.compare(first, second) },
        )
        QuickNotesUiState(
            loading = false,
            notes = sorted,
            visible = QuickNoteMath.visible(sorted, search, selectedTag),
            query = search,
            tag = selectedTag,
            tags = QuickNoteMath.allTags(sorted),
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = QuickNotesUiState(),
    )

    fun setQuery(value: String) {
        query.value = value
    }

    fun setTag(value: String?) {
        tag.value = value
    }

    fun save(noteId: Long?, title: String, body: String, tags: String, pinned: Boolean) {
        viewModelScope.launch {
            runCatching {
                if (noteId == null) {
                    repository.add(title = title, body = body, tags = tags, pinned = pinned)
                } else {
                    repository.update(
                        noteId = noteId,
                        title = title,
                        body = body,
                        tags = tags,
                        pinned = pinned,
                    )
                }
            }
        }
    }

    fun togglePinned(note: QuickNote) {
        viewModelScope.launch { runCatching { repository.togglePinned(note.id) } }
    }

    fun delete(note: QuickNote) {
        viewModelScope.launch { runCatching { repository.delete(note.id) } }
    }
}
