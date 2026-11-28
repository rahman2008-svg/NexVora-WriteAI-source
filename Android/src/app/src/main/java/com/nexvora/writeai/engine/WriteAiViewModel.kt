package com.nexvora.writeai.engine

import android.app.Application
import android.os.StatFs
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.google.ai.edge.gallery.common.getModelStorageDir
import com.google.ai.edge.gallery.data.Model
import com.google.ai.edge.gallery.data.ModelDownloadStatusType
import com.google.ai.edge.gallery.ui.modelmanager.DownloadClickAction
import com.google.ai.edge.gallery.ui.modelmanager.ModelManagerViewModel
import com.nexvora.writeai.data.FavoriteWriting
import com.nexvora.writeai.data.WriteAiDatabase
import com.nexvora.writeai.data.WriteTool
import com.nexvora.writeai.data.WritingHistory
import com.nexvora.writeai.data.WritingPreferences
import com.nexvora.writeai.data.buildSystemPrompt
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class GenState(
  val toolId: String = "",
  val optionId: String = "",
  val input: String = "",
  val language: String = "English",
  val tone: String = "Professional",
  val output: String = "",
  val generating: Boolean = false,
  val loadingModel: Boolean = false,
  val error: String? = null,
  val needsModel: Boolean = false,
  val historyId: Long? = null,
  val isFavorite: Boolean = false,
)

const val PREF_ONBOARDED = "onboarded"
const val PREF_DEFAULT_MODEL = "default_model"
const val PREF_WRITE_LANG = "write_language"
const val PREF_THEME = "theme"
const val PREF_AUTOSAVE = "autosave"

@OptIn(ExperimentalCoroutinesApi::class)
class WriteAiViewModel(app: Application) : AndroidViewModel(app) {
  private val db = WriteAiDatabase.get(app)
  private var engine: WriteEngine? = null
  private var mm: ModelManagerViewModel? = null
  private var genJob: Job? = null
  private var genModel: Model? = null

  /** Must be called once with the activity-scoped model manager. */
  fun attach(model: ModelManagerViewModel) {
    if (mm === model) return
    mm = model
    engine = WriteEngine(getApplication(), model)
    // Restore the user's default model selection.
    viewModelScope.launch {
      val name = db.prefs().observeAll().map { l -> l.firstOrNull { it.key == PREF_DEFAULT_MODEL }?.value }
      name.collect { n -> if (n != null) model.getModelByName(n)?.let { model.selectModel(it) } }
    }
  }

  // ---- Preferences ----
  val prefs: StateFlow<Map<String, String>?> =
    db.prefs().observeAll().map { l -> l.associate { it.key to it.value } }
      .stateIn(viewModelScope, SharingStarted.Eagerly, null)

  fun setPref(key: String, value: String) {
    viewModelScope.launch { db.prefs().put(WritingPreferences(key, value)) }
  }

  // ---- History / favorites ----
  val historyQuery = MutableStateFlow("")
  val favoriteQuery = MutableStateFlow("")
  val history: StateFlow<List<WritingHistory>> =
    historyQuery.flatMapLatest { q -> if (q.isBlank()) db.history().observeAll() else db.history().search(q.trim()) }
      .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())
  val favorites: StateFlow<List<FavoriteWriting>> =
    favoriteQuery.flatMapLatest { q -> if (q.isBlank()) db.favorites().observeAll() else db.favorites().search(q.trim()) }
      .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())
  val historyCount = db.history().count().stateIn(viewModelScope, SharingStarted.Eagerly, 0)
  val wordCount = db.history().wordCount().stateIn(viewModelScope, SharingStarted.Eagerly, 0)
  val favoriteCount = db.favorites().count().stateIn(viewModelScope, SharingStarted.Eagerly, 0)

  suspend fun loadHistory(id: Long): WritingHistory? = db.history().observeAll().first().firstOrNull { it.id == id }
  suspend fun loadFavorite(id: Long): FavoriteWriting? = db.favorites().observeAll().first().firstOrNull { it.id == id }

  fun deleteHistory(id: Long) = viewModelScope.launch { db.history().delete(id) }
  fun clearHistory() = viewModelScope.launch { db.history().clear() }
  fun updateHistory(id: Long, text: String) = viewModelScope.launch { db.history().updateOutput(id, text) }
  fun deleteFavorite(id: Long) = viewModelScope.launch { db.favorites().delete(id) }
  fun updateFavorite(id: Long, text: String) = viewModelScope.launch { db.favorites().updateOutput(id, text) }

  fun favoriteFromHistory(h: WritingHistory) {
    viewModelScope.launch {
      if (db.favorites().countByContent(h.toolId, h.output) == 0) {
        db.favorites().insert(FavoriteWriting(toolId = h.toolId, toolTitle = h.toolTitle, optionLabel = h.optionLabel,
          input = h.input, output = h.output, language = h.language, tone = h.tone))
      }
    }
  }

  // ---- Generation ----
  private val _gen = MutableStateFlow(GenState())
  val gen: StateFlow<GenState> = _gen.asStateFlow()

  fun openTool(tool: WriteTool, preset: GenState? = null) {
    genJob?.cancel()
    val lang = prefs.value?.get(PREF_WRITE_LANG) ?: "English"
    _gen.value = preset ?: GenState(toolId = tool.id, optionId = tool.options.first().id, language = lang)
  }

  fun update(block: (GenState) -> GenState) = _gen.update(block)

  fun selectedModel(): Model? {
    val m = mm ?: return null
    val sel = m.uiState.value.selectedModel
    val ok = { x: Model -> m.uiState.value.modelDownloadStatus[x.name]?.status == ModelDownloadStatusType.SUCCEEDED }
    if (sel.name.isNotEmpty() && engine?.catalog()?.any { it.name == sel.name } == true && ok(sel)) return sel
    return engine?.catalog()?.firstOrNull(ok)
  }

  fun generate(tool: WriteTool) {
    val s = _gen.value
    if (s.input.isBlank()) {
      _gen.update { it.copy(error = "Please enter some text first.") }
      return
    }
    val eng = engine ?: return
    val model = selectedModel()
    if (model == null) {
      _gen.update { it.copy(error = "No AI model is installed yet. Download one to start writing.", needsModel = true) }
      return
    }
    val option = tool.options.firstOrNull { it.id == s.optionId } ?: tool.options.first()
    val system = buildSystemPrompt(tool, option, s.language, s.tone)
    genJob?.cancel()
    genModel = model
    _gen.update { it.copy(output = "", error = null, needsModel = false, generating = true, loadingModel = model.instance == null, historyId = null, isFavorite = false) }
    genJob = viewModelScope.launch {
      val loadErr = eng.ensureLoaded(model)
      if (loadErr != null) {
        _gen.update { it.copy(generating = false, loadingModel = false, error = loadErr) }
        return@launch
      }
      _gen.update { it.copy(loadingModel = false) }
      val err = eng.generate(model, system, s.input, viewModelScope) { partial ->
        _gen.update { it.copy(output = partial) }
      }
      val finalState = _gen.value
      _gen.update { it.copy(generating = false, error = err) }
      if (err == null && finalState.output.isNotBlank() && prefs.value?.get(PREF_AUTOSAVE) != "false") {
        saveCurrent(tool)
      }
    }
  }

  fun stopGeneration() {
    genJob?.cancel()
    genModel?.let { m -> engine?.stop(m, viewModelScope) }
    _gen.update { it.copy(generating = false, loadingModel = false) }
  }

  fun clearGen() {
    genJob?.cancel()
    _gen.update { it.copy(input = "", output = "", error = null, historyId = null, isFavorite = false, generating = false) }
  }

  fun saveCurrent(tool: WriteTool) {
    val s = _gen.value
    if (s.output.isBlank()) return
    viewModelScope.launch {
      val id = s.historyId
      if (id != null) {
        db.history().updateOutput(id, s.output)
      } else {
        val label = tool.options.firstOrNull { it.id == s.optionId }?.label ?: tool.title
        val newId = db.history().insert(WritingHistory(toolId = tool.id, toolTitle = tool.title, optionLabel = label,
          input = s.input, output = s.output, language = s.language, tone = s.tone))
        _gen.update { it.copy(historyId = newId) }
      }
    }
  }

  fun toggleFavorite(tool: WriteTool) {
    val s = _gen.value
    if (s.output.isBlank()) return
    viewModelScope.launch {
      if (db.favorites().countByContent(tool.id, s.output) > 0) {
        db.favorites().deleteByContent(tool.id, s.output)
        _gen.update { it.copy(isFavorite = false) }
      } else {
        val label = tool.options.firstOrNull { it.id == s.optionId }?.label ?: tool.title
        db.favorites().insert(FavoriteWriting(toolId = tool.id, toolTitle = tool.title, optionLabel = label,
          input = s.input, output = s.output, language = s.language, tone = s.tone))
        _gen.update { it.copy(isFavorite = true) }
      }
    }
  }

  // ---- Model center ----
  fun catalog(): List<Model> = engine?.catalog() ?: emptyList()

  /** Returns a user-facing message if the download could not start. */
  fun download(model: Model): String? {
    val m = mm ?: return "Engine not ready."
    val task = engine?.task ?: return "Engine not ready."
    m.noConnectionMessage()?.let { msg ->
      if (m.uiState.value.modelDownloadStatus[model.name]?.status != ModelDownloadStatusType.PARTIALLY_DOWNLOADED) return msg
    }
    return when (val a = m.downloadClickAction(model)) {
      is DownloadClickAction.Download -> { m.downloadModel(task, model); null }
      is DownloadClickAction.ResolveAuth -> "This model needs additional access permission from its publisher and can't be downloaded without it."
    }
  }

  fun cancelDownload(model: Model) { mm?.cancelDownloadModel(model) }

  fun delete(model: Model) {
    val m = mm ?: return
    val t = engine?.task
    if (t != null && model.instance != null) m.cleanupModel(getApplication(), t, model) { m.deleteModel(model) } else m.deleteModel(model)
    if (prefs.value?.get(PREF_DEFAULT_MODEL) == model.name) setPref(PREF_DEFAULT_MODEL, "")
  }

  fun setDefaultModel(model: Model) {
    val m = mm
    val t = engine?.task
    if (m != null && t != null) {
      for (other in catalog()) if (other.name != model.name && other.instance != null) m.cleanupModel(getApplication(), t, other)
    }
    m?.selectModel(model)
    setPref(PREF_DEFAULT_MODEL, model.name)
  }

  /** Loads a model into memory now (for the "Load" action / model switching). */
  fun loadModel(model: Model, onResult: (String?) -> Unit) {
    val eng = engine ?: return onResult("Engine not ready.")
    viewModelScope.launch { onResult(eng.ensureLoaded(model)) }
  }

  fun freeStorageBytes(): Long = try { StatFs(getModelStorageDir(getApplication()).absolutePath).availableBytes } catch (e: Exception) { 0L }
}
