package com.example.presentation

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.entities.InventoryEntity
import com.example.data.entities.StudentEntity
import com.example.data.preferences.AppSettings
import com.example.data.preferences.GlassQualityTier
import com.example.data.preferences.LabStockPreferences
import com.example.data.preferences.ThemeMode
import com.example.data.repository.LabStockRepository
import com.example.data.repository.OperationResult
import com.example.domain.models.ActivityLogItem
import com.example.domain.models.DashboardSummary
import com.example.domain.models.ExportFilter
import com.example.domain.models.IssueReceipt
import com.example.domain.models.IssuedHolding
import com.example.domain.models.PhotoMatchCandidate
import com.example.domain.models.QrLookupResult
import com.example.domain.models.UndoableStockAdjustment
import com.example.domain.models.UniversalSearchResults
import com.example.ui.theme.AppLanguage
import com.example.utils.DateTimeUtils
import com.example.utils.ExportStorageHelper
import com.example.utils.OoxmlXlsxWriter
import com.example.utils.PdfReportGenerator
import com.example.utils.ReportSnapshot
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

sealed interface UiFeedback {
  data class Success(val message: String, val triggerHaptic: Boolean = true) : UiFeedback

  data class Error(val message: String) : UiFeedback
}

class LabStockViewModel(
  private val repository: LabStockRepository,
  private val preferences: LabStockPreferences,
) : ViewModel() {

  val settings: StateFlow<AppSettings> =
    preferences.settingsFlow.stateIn(
      scope = viewModelScope,
      started = SharingStarted.WhileSubscribed(5000),
      initialValue = AppSettings(),
    )

  val dashboardSummary: StateFlow<DashboardSummary> =
    repository.dashboardSummary.stateIn(
      scope = viewModelScope,
      started = SharingStarted.WhileSubscribed(5000),
      initialValue = DashboardSummary(),
    )

  val allComponents: StateFlow<List<InventoryEntity>> =
    repository.allComponents.stateIn(
      scope = viewModelScope,
      started = SharingStarted.WhileSubscribed(5000),
      initialValue = emptyList(),
    )

  val lowStockComponents: StateFlow<List<InventoryEntity>> =
    repository.lowStockComponents.stateIn(
      scope = viewModelScope,
      started = SharingStarted.WhileSubscribed(5000),
      initialValue = emptyList(),
    )

  val allStudents: StateFlow<List<StudentEntity>> =
    repository.allStudents.stateIn(
      scope = viewModelScope,
      started = SharingStarted.WhileSubscribed(5000),
      initialValue = emptyList(),
    )

  val activeHoldings: StateFlow<List<IssuedHolding>> =
    repository.activeHoldings.stateIn(
      scope = viewModelScope,
      started = SharingStarted.WhileSubscribed(5000),
      initialValue = emptyList(),
    )

  val allLogs: StateFlow<List<ActivityLogItem>> =
    repository.allLogs.stateIn(
      scope = viewModelScope,
      started = SharingStarted.WhileSubscribed(5000),
      initialValue = emptyList(),
    )

  private val _searchQuery = MutableStateFlow("")
  val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

  val searchResults: StateFlow<UniversalSearchResults> =
    repository
      .observeUniversalSearch(_searchQuery)
      .stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = UniversalSearchResults(),
      )

  private val _undoableAdjustment = MutableStateFlow<UndoableStockAdjustment?>(null)
  val undoableAdjustment: StateFlow<UndoableStockAdjustment?> = _undoableAdjustment.asStateFlow()

  private val _feedback = MutableSharedFlow<UiFeedback>(extraBufferCapacity = 8)
  val feedback: SharedFlow<UiFeedback> = _feedback.asSharedFlow()

  fun updateSearchQuery(query: String) {
    _searchQuery.value = query
  }

  fun submitSearch(query: String) {
    viewModelScope.launch { preferences.addSearchHistory(query) }
  }

  fun clearSearchHistory() {
    viewModelScope.launch { preferences.clearSearchHistory() }
  }

  fun observeStudent(studentId: Long): Flow<StudentEntity?> = repository.observeStudent(studentId)

  fun observeStudentIssueHistory(studentId: Long): Flow<List<IssuedHolding>> =
    repository.observeStudentIssueHistory(studentId)

  fun observeComponent(componentId: Long): Flow<InventoryEntity?> =
    repository.observeComponent(componentId)

  fun observeComponentHolders(componentId: Long): Flow<List<IssuedHolding>> =
    repository.observeComponentHolders(componentId)

  fun observeComponentLogs(componentId: Long): Flow<List<ActivityLogItem>> =
    repository.observeComponentLogs(componentId)

  fun observeHoldingByIssueLogId(issueLogId: Long): Flow<IssuedHolding?> =
    repository.observeHoldingByIssueLogId(issueLogId)

  fun ensureIssueCode(issueLogId: Long) {
    viewModelScope.launch(Dispatchers.IO) { repository.ensureIssueCode(issueLogId) }
  }

  fun addComponent(
    name: String,
    category: String,
    totalQuantity: Int,
    unit: String,
    lowStockThreshold: Int,
    description: String,
    referenceImagePath: String? = null,
    onDone: (Boolean, String) -> Unit = { _, _ -> },
  ) {
    viewModelScope.launch {
      when (
        val res =
          repository.addComponent(
            name,
            category,
            totalQuantity,
            unit,
            lowStockThreshold,
            description,
            referenceImagePath,
          )
      ) {
        is OperationResult.Success -> {
          _feedback.tryEmit(UiFeedback.Success(res.message))
          onDone(true, res.message)
        }
        is OperationResult.Error -> {
          _feedback.tryEmit(UiFeedback.Error(res.message))
          onDone(false, res.message)
        }
      }
    }
  }

  fun updateComponent(
    id: Long,
    name: String,
    category: String,
    unit: String,
    lowStockThreshold: Int,
    description: String,
    referenceImagePath: String? = null,
    onDone: (Boolean, String) -> Unit = { _, _ -> },
  ) {
    viewModelScope.launch {
      when (
        val res =
          repository.updateComponent(
            id,
            name,
            category,
            unit,
            lowStockThreshold,
            description,
            referenceImagePath,
          )
      ) {
        is OperationResult.Success -> {
          _feedback.tryEmit(UiFeedback.Success(res.message))
          onDone(true, res.message)
        }
        is OperationResult.Error -> {
          _feedback.tryEmit(UiFeedback.Error(res.message))
          onDone(false, res.message)
        }
      }
    }
  }

  fun clearComponentReferencePhoto(componentId: Long) {
    viewModelScope.launch { repository.clearComponentReferencePhoto(componentId) }
  }

  fun adjustStock(componentId: Long, delta: Int, notes: String = "") {
    viewModelScope.launch {
      when (val res = repository.adjustStock(componentId, delta, notes)) {
        is OperationResult.Success -> {
          _undoableAdjustment.value = res.data
          _feedback.tryEmit(UiFeedback.Success(res.message))
        }
        is OperationResult.Error -> {
          _feedback.tryEmit(UiFeedback.Error(res.message))
        }
      }
    }
  }

  fun undoLastStockAdjustment() {
    val pending = _undoableAdjustment.value ?: return
    viewModelScope.launch {
      when (val res = repository.undoStockAdjustment(pending)) {
        is OperationResult.Success -> {
          _undoableAdjustment.value = null
          _feedback.tryEmit(UiFeedback.Success(res.message))
        }
        is OperationResult.Error -> {
          _feedback.tryEmit(UiFeedback.Error(res.message))
        }
      }
    }
  }

  fun dismissUndoAdjustment() {
    _undoableAdjustment.value = null
  }

  fun updateLowStockThreshold(componentId: Long, threshold: Int) {
    viewModelScope.launch {
      when (val res = repository.updateLowStockThreshold(componentId, threshold)) {
        is OperationResult.Success -> _feedback.tryEmit(UiFeedback.Success(res.message, false))
        is OperationResult.Error -> _feedback.tryEmit(UiFeedback.Error(res.message))
      }
    }
  }

  fun deleteComponent(component: InventoryEntity, onDeleted: () -> Unit = {}) {
    viewModelScope.launch {
      when (val res = repository.deleteComponent(component)) {
        is OperationResult.Success -> {
          _feedback.tryEmit(UiFeedback.Success(res.message, false))
          onDeleted()
        }
        is OperationResult.Error -> _feedback.tryEmit(UiFeedback.Error(res.message))
      }
    }
  }

  fun addStudent(
    name: String,
    rollNumber: String,
    trade: String,
    branch: String,
    batch: String,
    onDone: (Boolean, Long?, String) -> Unit = { _, _, _ -> },
  ) {
    viewModelScope.launch {
      when (val res = repository.addStudent(name, rollNumber, trade, branch, batch)) {
        is OperationResult.Success -> {
          _feedback.tryEmit(UiFeedback.Success(res.message))
          onDone(true, res.data, res.message)
        }
        is OperationResult.Error -> {
          _feedback.tryEmit(UiFeedback.Error(res.message))
          onDone(false, null, res.message)
        }
      }
    }
  }

  fun updateStudent(
    id: Long,
    name: String,
    rollNumber: String,
    trade: String,
    branch: String,
    batch: String,
    onDone: (Boolean, String) -> Unit = { _, _ -> },
  ) {
    viewModelScope.launch {
      when (val res = repository.updateStudent(id, name, rollNumber, trade, branch, batch)) {
        is OperationResult.Success -> {
          _feedback.tryEmit(UiFeedback.Success(res.message))
          onDone(true, res.message)
        }
        is OperationResult.Error -> {
          _feedback.tryEmit(UiFeedback.Error(res.message))
          onDone(false, res.message)
        }
      }
    }
  }

  fun deleteStudent(student: StudentEntity, onDeleted: () -> Unit = {}) {
    viewModelScope.launch {
      when (val res = repository.deleteStudent(student)) {
        is OperationResult.Success -> {
          _feedback.tryEmit(UiFeedback.Success(res.message, false))
          onDeleted()
        }
        is OperationResult.Error -> _feedback.tryEmit(UiFeedback.Error(res.message))
      }
    }
  }

  fun issueComponent(
    studentId: Long,
    componentId: Long,
    quantity: Int,
    notes: String,
    onDone: (Boolean, IssueReceipt?, String) -> Unit,
  ) {
    viewModelScope.launch {
      when (val res = repository.issueComponent(studentId, componentId, quantity, notes)) {
        is OperationResult.Success -> {
          _feedback.tryEmit(UiFeedback.Success(res.message))
          onDone(true, res.data, res.message)
        }
        is OperationResult.Error -> {
          _feedback.tryEmit(UiFeedback.Error(res.message))
          onDone(false, null, res.message)
        }
      }
    }
  }

  fun returnComponent(
    issueLogId: Long,
    returnQuantity: Int,
    notes: String,
    returnPhotoPath: String? = null,
    onDone: (Boolean, String) -> Unit,
  ) {
    viewModelScope.launch {
      when (
        val res =
          repository.returnComponent(issueLogId, returnQuantity, notes, returnPhotoPath)
      ) {
        is OperationResult.Success -> {
          _feedback.tryEmit(UiFeedback.Success(res.message))
          onDone(true, res.message)
        }
        is OperationResult.Error -> {
          _feedback.tryEmit(UiFeedback.Error(res.message))
          onDone(false, res.message)
        }
      }
    }
  }

  suspend fun findIssueByQrCode(rawQr: String): QrLookupResult =
    withContext(Dispatchers.IO) { repository.findIssueByQrCode(rawQr) }

  suspend fun findPhotoReturnCandidates(photoPath: String): List<PhotoMatchCandidate> =
    withContext(Dispatchers.IO) { repository.findPhotoReturnCandidates(photoPath) }

  fun deleteReturnPhoto(logId: Long) {
    viewModelScope.launch {
      repository.deleteReturnPhoto(logId)
      _feedback.tryEmit(UiFeedback.Success("Return photo deleted.", false))
    }
  }

  fun updateAppName(name: String) {
    viewModelScope.launch { preferences.updateAppName(name) }
  }

  fun updateLanguage(language: AppLanguage) {
    viewModelScope.launch { preferences.updateLanguage(language) }
  }

  fun updateDefaultLowStockThreshold(threshold: Int) {
    viewModelScope.launch { preferences.updateDefaultLowStockThreshold(threshold) }
  }

  fun saveGeneralSettings(name: String, threshold: Int, confirmationMessage: String) {
    viewModelScope.launch {
      val cleanName = name.trim().ifBlank { "LABSTOCK" }
      val cleanThreshold = threshold.coerceAtLeast(0)
      preferences.updateAppName(cleanName)
      preferences.updateDefaultLowStockThreshold(cleanThreshold)
      _feedback.tryEmit(UiFeedback.Success(confirmationMessage))
    }
  }

  fun updateHighContrastMode(enabled: Boolean) {
    viewModelScope.launch { preferences.updateHighContrastMode(enabled) }
  }

  fun updateReduceMotion(enabled: Boolean) {
    viewModelScope.launch { preferences.updateReduceMotion(enabled) }
  }

  fun updateThemeMode(themeMode: ThemeMode) {
    viewModelScope.launch { preferences.updateThemeMode(themeMode) }
  }

  fun updateSpotlightIntensity(intensity: Float) {
    viewModelScope.launch { preferences.updateSpotlightIntensity(intensity) }
  }

  fun updateGlassQualityTier(tier: GlassQualityTier) {
    viewModelScope.launch { preferences.updateGlassQualityTier(tier) }
  }

  fun updateTeacherLockEnabled(enabled: Boolean, statusMessage: String? = null) {
    viewModelScope.launch {
      preferences.updateTeacherLockEnabled(enabled)
      if (!statusMessage.isNullOrBlank()) {
        _feedback.tryEmit(UiFeedback.Success(statusMessage))
      }
    }
  }

  fun emitSecurityError(message: String) {
    _feedback.tryEmit(UiFeedback.Error(message))
  }

  fun emitSuccessFeedback(message: String) {
    _feedback.tryEmit(UiFeedback.Success(message))
  }

  fun emitErrorFeedback(message: String) {
    _feedback.tryEmit(UiFeedback.Error(message))
  }

  suspend fun buildLiveReportSnapshot(filter: ExportFilter): ReportSnapshot {
    val currentSettings = settings.value
    return repository.buildLiveReportSnapshot(
      appName = currentSettings.appName,
      filter = filter,
      language = currentSettings.language,
    )
  }

  fun exportXlsxToUri(context: Context, uri: Uri, filter: ExportFilter) {
    viewModelScope.launch {
      val result =
        withContext(Dispatchers.IO) {
          runCatching {
            val snapshot = buildLiveReportSnapshot(filter)
            val buffer = java.io.ByteArrayOutputStream()
            OoxmlXlsxWriter.writeWorkbook(snapshot, buffer)
            val bytes = buffer.toByteArray()
            check(bytes.isNotEmpty()) { "Generated Excel report is empty." }
            context.contentResolver.openOutputStream(uri)?.use { out ->
              out.write(bytes)
              out.flush()
            } ?: error("Unable to open destination file.")
          }
        }
      result.fold(
        onSuccess = {
          _feedback.tryEmit(UiFeedback.Success("Excel (.xlsx) report saved!"))
        },
        onFailure = {
          _feedback.tryEmit(UiFeedback.Error("Excel export failed: ${it.localizedMessage ?: "I/O error"}"))
        },
      )
    }
  }

  fun exportPdfToUri(context: Context, uri: Uri, filter: ExportFilter) {
    viewModelScope.launch {
      val result =
        withContext(Dispatchers.IO) {
          runCatching {
            val snapshot = buildLiveReportSnapshot(filter)
            val buffer = java.io.ByteArrayOutputStream()
            PdfReportGenerator.writePdfReport(snapshot, buffer)
            val bytes = buffer.toByteArray()
            check(bytes.isNotEmpty()) { "Generated PDF report is empty." }
            context.contentResolver.openOutputStream(uri)?.use { out ->
              out.write(bytes)
              out.flush()
            } ?: error("Unable to open destination file.")
          }
        }
      result.fold(
        onSuccess = { _feedback.tryEmit(UiFeedback.Success("PDF report saved!")) },
        onFailure = {
          _feedback.tryEmit(UiFeedback.Error("PDF export failed: ${it.localizedMessage ?: "I/O error"}"))
        },
      )
    }
  }

  suspend fun saveReportToDownloads(
    context: Context,
    filter: ExportFilter,
    isPdf: Boolean,
  ): Result<ExportStorageHelper.SavedExportResult> =
    withContext(Dispatchers.IO) {
      val snapshot = buildLiveReportSnapshot(filter)
      val ext = if (isPdf) "pdf" else "xlsx"
      val mimeType = if (isPdf) ExportStorageHelper.MIME_PDF else ExportStorageHelper.MIME_XLSX
      val safePrefix =
        snapshot.appName.lowercase().replace(Regex("[^a-z0-9]+"), "_").trim('_').ifBlank { "labstock" }
      val fileName = "${safePrefix}_report_${DateTimeUtils.formatFileStamp(snapshot.generatedAt)}.$ext"
      ExportStorageHelper.saveToDownloads(context, fileName, mimeType) { out ->
        if (isPdf) PdfReportGenerator.writePdfReport(snapshot, out)
        else OoxmlXlsxWriter.writeWorkbook(snapshot, out)
      }
    }

  suspend fun createTempExportFile(
    context: Context,
    filter: ExportFilter,
    isPdf: Boolean,
  ): Result<File> =
    withContext(Dispatchers.IO) {
      runCatching {
        val snapshot = buildLiveReportSnapshot(filter)
        val exportsDir = File(context.cacheDir, "exports").apply { mkdirs() }
        exportsDir.listFiles()?.sortedByDescending { it.lastModified() }?.drop(16)?.forEach {
          runCatching { it.delete() }
        }
        val ext = if (isPdf) "pdf" else "xlsx"
        val safePrefix =
          snapshot.appName.lowercase().replace(Regex("[^a-z0-9]+"), "_").trim('_').ifBlank { "labstock" }
        val file =
          File(
            exportsDir,
            "${safePrefix}_report_${DateTimeUtils.formatFileStamp(snapshot.generatedAt)}.$ext",
          )
        val buffer = java.io.ByteArrayOutputStream()
        if (isPdf) PdfReportGenerator.writePdfReport(snapshot, buffer)
        else OoxmlXlsxWriter.writeWorkbook(snapshot, buffer)
        val bytes = buffer.toByteArray()
        check(bytes.isNotEmpty()) { "Generated report file is empty." }
        file.outputStream().use { out ->
          out.write(bytes)
          out.flush()
        }
        check(file.exists() && file.length() > 0L) { "Generated report file is empty." }
        file
      }
    }

  fun exportRoomDatabaseToUri(context: Context, uri: Uri) {
    viewModelScope.launch {
      val res =
        withContext(Dispatchers.IO) {
          context.contentResolver.openOutputStream(uri)?.use { out ->
            repository.exportRoomDatabaseToStream(context, out)
          } ?: OperationResult.Error("Unable to open destination file.")
        }
      when (res) {
        is OperationResult.Success -> _feedback.tryEmit(UiFeedback.Success(res.message))
        is OperationResult.Error -> _feedback.tryEmit(UiFeedback.Error(res.message))
      }
    }
  }

  fun exportBackupToUri(context: Context, uri: Uri) {
    val appName = settings.value.appName
    viewModelScope.launch {
      val result =
        withContext(Dispatchers.IO) {
          runCatching {
            val payload = repository.exportBackupJson(appName)
            context.contentResolver.openOutputStream(uri)?.use { out ->
              out.write(payload.toByteArray(Charsets.UTF_8))
            } ?: error("Unable to write backup file.")
          }
        }
      result.fold(
        onSuccess = { _feedback.tryEmit(UiFeedback.Success("Backup file exported!")) },
        onFailure = {
          _feedback.tryEmit(UiFeedback.Error("Backup export failed: ${it.localizedMessage}"))
        },
      )
    }
  }

  fun restoreBackupFromUri(context: Context, uri: Uri) {
    viewModelScope.launch {
      val result =
        withContext(Dispatchers.IO) {
          val tempFile =
            File.createTempFile("labstock_restore_", ".tmp", context.cacheDir)
          try {
            val copied =
              context.contentResolver.openInputStream(uri)?.use { input ->
                tempFile.outputStream().use { output -> input.copyTo(output) }
              }
            if (copied == null) {
              OperationResult.Error("Unable to read backup file.")
            } else {
              repository.restoreBackupFile(tempFile, context)
            }
          } catch (e: Exception) {
            OperationResult.Error("Could not open backup: ${e.localizedMessage}")
          } finally {
            runCatching { tempFile.delete() }
          }
        }
      when (result) {
        is OperationResult.Success -> _feedback.tryEmit(UiFeedback.Success(result.data))
        is OperationResult.Error -> _feedback.tryEmit(UiFeedback.Error(result.message))
      }
    }
  }

  class Factory(
    private val repository: LabStockRepository,
    private val preferences: LabStockPreferences,
  ) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
      return LabStockViewModel(repository, preferences) as T
    }
  }
}
