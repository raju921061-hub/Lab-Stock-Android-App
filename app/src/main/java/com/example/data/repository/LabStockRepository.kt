package com.example.data.repository

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import androidx.room.withTransaction
import com.example.data.dao.JoinedHoldingRow
import com.example.data.dao.JoinedLogRow
import com.example.data.database.LabStockDatabase
import com.example.data.entities.InventoryEntity
import com.example.data.entities.LogEntity
import com.example.data.entities.StudentEntity
import com.example.domain.StockMath
import com.example.domain.models.ActivityLogItem
import com.example.domain.models.BackupInventoryDto
import com.example.domain.models.BackupLogDto
import com.example.domain.models.BackupPayload
import com.example.domain.models.BackupStudentDto
import com.example.domain.models.ComponentSearchHit
import com.example.domain.models.DashboardSummary
import com.example.domain.models.ExportFilter
import com.example.domain.models.IssueReceipt
import com.example.domain.models.IssuedHolding
import com.example.domain.models.LogEventType
import com.example.domain.models.PhotoMatchCandidate
import com.example.domain.models.QrLookupResult
import com.example.domain.models.StudentSearchHit
import com.example.domain.models.UndoableStockAdjustment
import com.example.domain.models.UniversalSearchResults
import com.example.security.SecurityUtils
import com.example.ui.theme.AppLanguage
import com.example.utils.LocalPhotoMatcher
import com.example.utils.QrCodeUtils
import com.example.utils.ReportSnapshot
import java.io.File
import java.io.OutputStream
import java.time.Clock
import java.time.ZonedDateTime
import java.util.UUID
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json

sealed class OperationResult<out T> {
  data class Success<T>(val data: T, val message: String) : OperationResult<T>()

  data class Error(val message: String) : OperationResult<Nothing>()
}

class LabStockRepository(
  private val database: LabStockDatabase,
  private val clockProvider: () -> Clock = { Clock.systemDefaultZone() },
) {
  private val studentDao = database.studentDao()
  private val inventoryDao = database.inventoryDao()
  private val logDao = database.logDao()

  private val json = Json {
    prettyPrint = true
    ignoreUnknownKeys = true
    encodeDefaults = true
  }

  val allStudents: Flow<List<StudentEntity>> = studentDao.observeAllStudents()

  val allComponents: Flow<List<InventoryEntity>> = inventoryDao.observeAllComponents()

  val lowStockComponents: Flow<List<InventoryEntity>> = inventoryDao.observeLowStockComponents()

  val activeHoldings: Flow<List<IssuedHolding>> =
    logDao.observeActiveHoldings().map { rows -> rows.map { it.toModel() } }

  val allLogs: Flow<List<ActivityLogItem>> =
    logDao.observeAllJoinedLogs().map { rows -> rows.map { it.toModel() } }

  val dashboardSummary: Flow<DashboardSummary> =
    combine(allComponents, activeHoldings, allStudents) { components, holdings, students ->
      StockMath.computeDashboardSummary(
        components = components,
        activeHoldings = holdings,
        studentCount = students.size,
      )
    }

  fun observeStudent(studentId: Long): Flow<StudentEntity?> =
    studentDao.observeStudentById(studentId)

  fun observeStudentIssueHistory(studentId: Long): Flow<List<IssuedHolding>> =
    logDao.observeStudentIssueRecords(studentId).map { rows -> rows.map { it.toModel() } }

  fun observeComponent(componentId: Long): Flow<InventoryEntity?> =
    inventoryDao.observeComponentById(componentId)

  fun observeComponentHolders(componentId: Long): Flow<List<IssuedHolding>> =
    logDao.observeActiveHoldingsForComponent(componentId).map { rows -> rows.map { it.toModel() } }

  fun observeComponentLogs(componentId: Long): Flow<List<ActivityLogItem>> =
    logDao.observeJoinedLogsByComponent(componentId).map { rows -> rows.map { it.toModel() } }

  fun observeHoldingByIssueLogId(issueLogId: Long): Flow<IssuedHolding?> =
    logDao.observeHoldingByIssueLogId(issueLogId).map { it?.toModel() }

  suspend fun ensureIssueCode(issueLogId: Long): IssuedHolding? {
    val existing = logDao.getHoldingByIssueLogId(issueLogId) ?: return null
    if (!existing.issueCode.isNullOrBlank()) {
      return existing.toModel()
    }
    val generated =
      "LABSTOCK:${UUID.randomUUID().toString().replace("-", "").take(10).uppercase()}"
    logDao.updateIssueCode(issueLogId, generated)
    return existing.copy(issueCode = generated).toModel()
  }

  fun observeUniversalSearch(queryFlow: Flow<String>): Flow<UniversalSearchResults> {
    return combine(queryFlow, allStudents, allComponents, activeHoldings) {
      rawQuery,
      students,
      components,
      holdings ->
      val query = rawQuery.trim()
      if (query.isEmpty()) {
        UniversalSearchResults()
      } else {
        val holdingsByStudent = holdings.groupBy { it.studentId }
        val holdingsByComponent = holdings.groupBy { it.componentId }

        val matchedStudents =
          students
            .filter { s ->
              s.studentName.contains(query, ignoreCase = true) ||
                s.rollNumber.contains(query, ignoreCase = true) ||
                s.trade.contains(query, ignoreCase = true) ||
                s.branch.contains(query, ignoreCase = true)
            }
            .map { s ->
              StudentSearchHit(
                studentId = s.id,
                studentName = s.studentName,
                rollNumber = s.rollNumber,
                trade = s.trade,
                branch = s.branch,
                batch = s.batch,
                activeHoldings = holdingsByStudent[s.id].orEmpty(),
              )
            }

        val matchedComponents =
          components
            .filter { c ->
              c.componentName.contains(query, ignoreCase = true) ||
                c.category.contains(query, ignoreCase = true) ||
                c.description.contains(query, ignoreCase = true)
            }
            .map { c ->
              ComponentSearchHit(
                componentId = c.id,
                componentName = c.componentName,
                category = c.category,
                totalQuantity = c.totalQuantity,
                availableQuantity = c.availableQuantity,
                issuedQuantity = c.issuedQuantity,
                unit = c.unit,
                lowStockThreshold = c.lowStockThreshold,
                currentHolders = holdingsByComponent[c.id].orEmpty(),
              )
            }

        UniversalSearchResults(
          query = query,
          students = matchedStudents,
          components = matchedComponents,
        )
      }
    }
  }

  suspend fun addStudent(
    studentName: String,
    rollNumber: String,
    trade: String,
    branch: String,
    batch: String = "",
  ): OperationResult<Long> {
    val cleanName = studentName.trim()
    val cleanRoll = rollNumber.trim()
    val cleanTrade = trade.trim().ifBlank { "Electronics Mechanic" }
    val cleanBranch = branch.trim().ifBlank { cleanTrade }
    val cleanBatch = batch.trim()

    if (cleanName.isBlank()) return OperationResult.Error("Student name is required.")
    if (cleanRoll.isBlank()) return OperationResult.Error("Roll number is required.")

    val existing = studentDao.findByRollNumber(cleanRoll)
    if (existing != null) {
      return OperationResult.Error(
        "Roll No. $cleanRoll is already assigned to ${existing.studentName}."
      )
    }

    val id =
      studentDao.insertStudent(
        StudentEntity(
          studentName = cleanName,
          rollNumber = cleanRoll,
          trade = cleanTrade,
          branch = cleanBranch,
          batch = cleanBatch,
          createdAt = System.currentTimeMillis(),
        )
      )
    return OperationResult.Success(id, "$cleanName added.")
  }

  suspend fun updateStudent(
    id: Long,
    studentName: String,
    rollNumber: String,
    trade: String,
    branch: String,
    batch: String,
  ): OperationResult<Unit> {
    val cleanName = studentName.trim()
    val cleanRoll = rollNumber.trim()
    if (cleanName.isBlank()) return OperationResult.Error("Student name is required.")
    if (cleanRoll.isBlank()) return OperationResult.Error("Roll number is required.")

    val current =
      studentDao.getStudentById(id)
        ?: return OperationResult.Error("Student record no longer exists.")

    val conflict = studentDao.findByRollNumber(cleanRoll)
    if (conflict != null && conflict.id != id) {
      return OperationResult.Error(
        "Roll No. $cleanRoll is already registered to ${conflict.studentName}."
      )
    }

    studentDao.updateStudent(
      current.copy(
        studentName = cleanName,
        rollNumber = cleanRoll,
        trade = trade.trim().ifBlank { current.trade },
        branch = branch.trim().ifBlank { current.branch },
        batch = batch.trim(),
      )
    )
    return OperationResult.Success(Unit, "Student details updated.")
  }

  suspend fun deleteStudent(student: StudentEntity): OperationResult<Unit> {
    val outstanding = logDao.getOutstandingCountForStudent(student.id)
    if (outstanding > 0) {
      return OperationResult.Error(
        "${student.studentName} still holds $outstanding unreturned unit(s). Return them first."
      )
    }
    studentDao.deleteStudent(student)
    return OperationResult.Success(Unit, "${student.studentName} removed.")
  }

  suspend fun addComponent(
    componentName: String,
    category: String,
    totalQuantity: Int,
    unit: String,
    lowStockThreshold: Int,
    description: String = "",
    referenceImagePath: String? = null,
  ): OperationResult<Long> {
    val cleanName = componentName.trim()
    val cleanCategory = category.trim().ifBlank { "General" }
    val cleanUnit = unit.trim().ifBlank { "pcs" }

    if (cleanName.isBlank()) return OperationResult.Error("Component name is required.")
    if (totalQuantity < 0) return OperationResult.Error("Stock quantity cannot be negative.")
    if (lowStockThreshold < 0) return OperationResult.Error("Low-stock threshold cannot be negative.")

    val existing = inventoryDao.findByName(cleanName)
    if (existing != null) {
      return OperationResult.Error("Component \"$cleanName\" already exists.")
    }

    val nowZoned = ZonedDateTime.now(clockProvider())
    val now = nowZoned.toInstant().toEpochMilli()
    val zoneId = nowZoned.zone.id
    val offsetSeconds = nowZoned.offset.totalSeconds
    val id =
      database.withTransaction {
        val insertedId =
          inventoryDao.insertComponent(
            InventoryEntity(
              componentName = cleanName,
              category = cleanCategory,
              totalQuantity = totalQuantity,
              availableQuantity = totalQuantity,
              unit = cleanUnit,
              lowStockThreshold = lowStockThreshold,
              description = description.trim(),
              referenceImagePath = referenceImagePath,
              createdAt = now,
              updatedAt = now,
            )
          )
        if (totalQuantity > 0) {
          logDao.insertLog(
            LogEntity(
              eventType = LogEventType.STOCK_ADDED.dbValue,
              studentId = null,
              componentId = insertedId,
              quantity = totalQuantity,
              timestamp = now,
              zoneId = zoneId,
              offsetSeconds = offsetSeconds,
              notes = "Initial stock added",
            )
          )
        }
        insertedId
      }
    return OperationResult.Success(id, "$cleanName ($totalQuantity $cleanUnit) saved.")
  }

  suspend fun updateComponent(
    id: Long,
    componentName: String,
    category: String,
    unit: String,
    lowStockThreshold: Int,
    description: String,
    referenceImagePath: String? = null,
  ): OperationResult<Unit> {
    val cleanName = componentName.trim()
    if (cleanName.isBlank()) return OperationResult.Error("Component name is required.")
    if (lowStockThreshold < 0) return OperationResult.Error("Low-stock threshold cannot be negative.")

    val current =
      inventoryDao.getComponentById(id)
        ?: return OperationResult.Error("Component not found.")

    val conflict = inventoryDao.findByName(cleanName)
    if (conflict != null && conflict.id != id) {
      return OperationResult.Error("Another component named \"$cleanName\" already exists.")
    }

    inventoryDao.updateComponent(
      current.copy(
        componentName = cleanName,
        category = category.trim().ifBlank { current.category },
        unit = unit.trim().ifBlank { current.unit },
        lowStockThreshold = lowStockThreshold,
        description = description.trim(),
        referenceImagePath = referenceImagePath ?: current.referenceImagePath,
        updatedAt = System.currentTimeMillis(),
      )
    )
    return OperationResult.Success(Unit, "$cleanName updated.")
  }

  suspend fun clearComponentReferencePhoto(componentId: Long) {
    val current = inventoryDao.getComponentById(componentId) ?: return
    current.referenceImagePath?.let { path -> runCatching { File(path).delete() } }
    inventoryDao.updateComponent(
      current.copy(referenceImagePath = null, updatedAt = System.currentTimeMillis())
    )
  }

  suspend fun updateLowStockThreshold(componentId: Long, threshold: Int): OperationResult<Unit> {
    if (threshold < 0) return OperationResult.Error("Threshold cannot be negative.")
    val current =
      inventoryDao.getComponentById(componentId)
        ?: return OperationResult.Error("Component not found.")
    inventoryDao.updateComponent(
      current.copy(lowStockThreshold = threshold, updatedAt = System.currentTimeMillis())
    )
    return OperationResult.Success(Unit, "Low-stock alert updated to $threshold ${current.unit}.")
  }

  suspend fun adjustStock(
    componentId: Long,
    deltaTotal: Int,
    notes: String = "",
  ): OperationResult<UndoableStockAdjustment> {
    if (deltaTotal == 0) return OperationResult.Error("Adjustment amount cannot be zero.")

    return database.withTransaction {
      val current =
        inventoryDao.getComponentById(componentId)
          ?: return@withTransaction OperationResult.Error("Component not found.")

      val calc =
        StockMath.applyStockAdjustment(
          totalQuantity = current.totalQuantity,
          availableQuantity = current.availableQuantity,
          deltaTotal = deltaTotal,
        )
      if (calc is StockMath.StockCalcResult.Invalid) {
        return@withTransaction OperationResult.Error(calc.errorMessage)
      }
      val next = (calc as StockMath.StockCalcResult.Valid).value

      val nowZoned = ZonedDateTime.now(clockProvider())
      val now = nowZoned.toInstant().toEpochMilli()
      val zoneId = nowZoned.zone.id
      val offsetSeconds = nowZoned.offset.totalSeconds
      inventoryDao.updateComponent(
        current.copy(
          totalQuantity = next.totalQuantity,
          availableQuantity = next.availableQuantity,
          updatedAt = now,
        )
      )

      val eventType =
        if (deltaTotal > 0) LogEventType.STOCK_ADDED else LogEventType.STOCK_ADJUSTED
      val logId =
        logDao.insertLog(
          LogEntity(
            eventType = eventType.dbValue,
            studentId = null,
            componentId = componentId,
            quantity = kotlin.math.abs(deltaTotal),
            timestamp = now,
            zoneId = zoneId,
            offsetSeconds = offsetSeconds,
            notes =
              notes.trim().ifBlank {
                if (deltaTotal > 0) "Added $deltaTotal ${current.unit}"
                else "Reduced by ${kotlin.math.abs(deltaTotal)} ${current.unit}"
              },
          )
        )
      val verb = if (deltaTotal > 0) "Added $deltaTotal" else "Reduced ${kotlin.math.abs(deltaTotal)}"
      OperationResult.Success(
        UndoableStockAdjustment(
          logId = logId,
          componentId = componentId,
          componentName = current.componentName,
          deltaQuantity = deltaTotal,
        ),
        "$verb ${current.unit} for ${current.componentName}.",
      )
    }
  }

  suspend fun undoStockAdjustment(adjustment: UndoableStockAdjustment): OperationResult<Unit> {
    return database.withTransaction {
      val current =
        inventoryDao.getComponentById(adjustment.componentId)
          ?: return@withTransaction OperationResult.Error("Component no longer exists.")
      val reverseDelta = -adjustment.deltaQuantity
      val calc =
        StockMath.applyStockAdjustment(
          totalQuantity = current.totalQuantity,
          availableQuantity = current.availableQuantity,
          deltaTotal = reverseDelta,
          belowIssuedErrorMessage = "Cannot undo adjustment because units have already been issued.",
        )
      if (calc is StockMath.StockCalcResult.Invalid) {
        return@withTransaction OperationResult.Error(calc.errorMessage)
      }
      val next = (calc as StockMath.StockCalcResult.Valid).value
      inventoryDao.updateComponent(
        current.copy(
          totalQuantity = next.totalQuantity,
          availableQuantity = next.availableQuantity,
          updatedAt = System.currentTimeMillis(),
        )
      )
      logDao.deleteLogById(adjustment.logId)
      OperationResult.Success(Unit, "Stock adjustment reverted for ${current.componentName}.")
    }
  }

  suspend fun deleteComponent(component: InventoryEntity): OperationResult<Unit> {
    if (component.issuedQuantity > 0) {
      return OperationResult.Error(
        "${component.componentName} has ${component.issuedQuantity} unit(s) currently issued. Record returns first."
      )
    }
    component.referenceImagePath?.let { path -> runCatching { File(path).delete() } }
    inventoryDao.deleteComponent(component)
    return OperationResult.Success(Unit, "${component.componentName} deleted.")
  }

  suspend fun issueComponent(
    studentId: Long,
    componentId: Long,
    quantity: Int,
    notes: String = "",
  ): OperationResult<IssueReceipt> {
    if (quantity <= 0) return OperationResult.Error("Quantity must be at least 1.")

    return database.withTransaction {
      val student =
        studentDao.getStudentById(studentId)
          ?: return@withTransaction OperationResult.Error("Selected student not found.")
      val component =
        inventoryDao.getComponentById(componentId)
          ?: return@withTransaction OperationResult.Error("Selected component not found.")

      val issueCalc =
        StockMath.applyIssue(
          componentName = component.componentName,
          unit = component.unit,
          totalQuantity = component.totalQuantity,
          availableQuantity = component.availableQuantity,
          issueQuantity = quantity,
        )
      if (issueCalc is StockMath.StockCalcResult.Invalid) {
        return@withTransaction OperationResult.Error(issueCalc.errorMessage)
      }
      val nextStock = (issueCalc as StockMath.StockCalcResult.Valid).value

      val nowZoned = ZonedDateTime.now(clockProvider())
      val now = nowZoned.toInstant().toEpochMilli()
      val zoneId = nowZoned.zone.id
      val offsetSeconds = nowZoned.offset.totalSeconds
      val issueCode =
        "LABSTOCK:${UUID.randomUUID().toString().replace("-", "").take(10).uppercase()}"
      inventoryDao.updateComponent(
        component.copy(
          availableQuantity = nextStock.availableQuantity,
          updatedAt = now,
        )
      )

      val logId =
        logDao.insertLog(
          LogEntity(
            eventType = LogEventType.ISSUE.dbValue,
            studentId = student.id,
            componentId = component.id,
            quantity = quantity,
            timestamp = now,
            zoneId = zoneId,
            offsetSeconds = offsetSeconds,
            relatedIssueLogId = null,
            issueCode = issueCode,
            notes = notes.trim(),
          )
        )
      OperationResult.Success(
        IssueReceipt(
          issueLogId = logId,
          issueCode = issueCode,
          studentName = student.studentName,
          rollNumber = student.rollNumber,
          componentName = component.componentName,
          quantity = quantity,
          unit = component.unit,
          issuedAt = now,
          zoneId = zoneId,
          offsetSeconds = offsetSeconds,
        ),
        "Component successfully issued!",
      )
    }
  }

  suspend fun returnComponent(
    issueLogId: Long,
    returnQuantity: Int,
    notes: String = "",
    returnPhotoPath: String? = null,
  ): OperationResult<Long> {
    if (returnQuantity <= 0) return OperationResult.Error("Return quantity must be at least 1.")

    return database.withTransaction {
      val issueLog =
        logDao.getLogById(issueLogId)
          ?: return@withTransaction OperationResult.Error("Original issue record not found.")

      if (issueLog.eventType != LogEventType.ISSUE.dbValue) {
        return@withTransaction OperationResult.Error("Selected log is not an issue record.")
      }

      val component =
        inventoryDao.getComponentById(issueLog.componentId)
          ?: return@withTransaction OperationResult.Error("Component record not found.")

      val alreadyReturned = logDao.getReturnedQuantityForIssue(issueLogId)
      val returnCalc =
        StockMath.applyReturn(
          totalQuantity = component.totalQuantity,
          availableQuantity = component.availableQuantity,
          originalIssuedQuantity = issueLog.quantity,
          alreadyReturnedQuantity = alreadyReturned,
          returnQuantity = returnQuantity,
        )
      if (returnCalc is StockMath.StockCalcResult.Invalid) {
        return@withTransaction OperationResult.Error(returnCalc.errorMessage)
      }
      val returnNext = (returnCalc as StockMath.StockCalcResult.Valid).value

      val nowZoned = ZonedDateTime.now(clockProvider())
      val now = nowZoned.toInstant().toEpochMilli()
      val zoneId = nowZoned.zone.id
      val offsetSeconds = nowZoned.offset.totalSeconds
      inventoryDao.updateComponent(
        component.copy(availableQuantity = returnNext.newAvailableQuantity, updatedAt = now)
      )

      val returnLogId =
        logDao.insertLog(
          LogEntity(
            eventType = LogEventType.RETURN.dbValue,
            studentId = issueLog.studentId,
            componentId = issueLog.componentId,
            quantity = returnQuantity,
            timestamp = now,
            zoneId = zoneId,
            offsetSeconds = offsetSeconds,
            relatedIssueLogId = issueLogId,
            returnPhotoPath = returnPhotoPath,
            notes = notes.trim(),
          )
        )
      val message =
        if (returnNext.remainingOutstanding == 0) {
          "Returned ($returnQuantity ${component.unit}) — Fully Returned!"
        } else {
          "Returned $returnQuantity ${component.unit}. ${returnNext.remainingOutstanding} remaining."
        }
      OperationResult.Success(returnLogId, message)
    }
  }

  suspend fun findIssueByQrCode(rawQr: String): QrLookupResult {
    val cleanCode =
      QrCodeUtils.sanitizeAndValidateIssueQr(rawQr)
        ?: return QrLookupResult.InvalidOrUnknown(QrCodeUtils.sanitizeForDisplay(rawQr))
    val row =
      logDao.findHoldingByIssueCode(cleanCode) ?: return QrLookupResult.InvalidOrUnknown(cleanCode)
    val holding = row.toModel()
    return if (holding.outstandingQuantity > 0) {
      QrLookupResult.FoundActive(holding)
    } else {
      QrLookupResult.AlreadyReturned(holding)
    }
  }

  suspend fun findPhotoReturnCandidates(photoPath: String): List<PhotoMatchCandidate> {
    val components = inventoryDao.getAllComponentsOnce()
    val holdings = activeHoldings.first().groupBy { it.componentId }
    val capturedSig = LocalPhotoMatcher.computeSignature(photoPath)

    if (capturedSig == null) {
      return components
        .filter { !holdings[it.id].isNullOrEmpty() }
        .map { PhotoMatchCandidate(it, 0f, holdings[it.id].orEmpty()) }
    }

    val scoredWithRefs =
      components
        .mapNotNull { comp ->
          val refPath = comp.referenceImagePath ?: return@mapNotNull null
          val refSig = LocalPhotoMatcher.computeSignature(refPath) ?: return@mapNotNull null
          val score = LocalPhotoMatcher.cosineSimilarity(capturedSig, refSig)
          if (score >= 0.55f) {
            PhotoMatchCandidate(
              component = comp,
              similarityScore = score,
              activeHoldings = holdings[comp.id].orEmpty(),
            )
          } else null
        }
        .sortedByDescending { it.similarityScore }

    if (scoredWithRefs.isNotEmpty()) return scoredWithRefs

    // Fallback: show components with active outstanding issues so instructor can manually pick
    return components
      .filter { !holdings[it.id].isNullOrEmpty() }
      .map { comp ->
        PhotoMatchCandidate(
          component = comp,
          similarityScore = 0f,
          activeHoldings = holdings[comp.id].orEmpty(),
        )
      }
  }

  suspend fun deleteReturnPhoto(logId: Long) {
    val log = logDao.getLogById(logId) ?: return
    log.returnPhotoPath?.let { path -> runCatching { File(path).delete() } }
    logDao.clearReturnPhoto(logId)
  }

  suspend fun buildLiveReportSnapshot(
    appName: String,
    filter: ExportFilter,
    language: AppLanguage = AppLanguage.ENGLISH,
  ): ReportSnapshot =
    withContext(Dispatchers.IO) {
      val components = inventoryDao.getAllComponentsOnce()
      val students = studentDao.getAllStudentsOnce()
      val logs = logDao.getAllJoinedLogsOnce().map { it.toModel() }
      val holdings = logDao.getActiveHoldingsOnce().map { it.toModel() }
      val summary = StockMath.computeDashboardSummary(components, holdings, students.size)
      ReportSnapshot(
        appName = appName.ifBlank { "LABSTOCK" },
        generatedAt = ZonedDateTime.now(clockProvider()).toInstant().toEpochMilli(),
        filter = filter,
        summary = summary,
        components = components,
        students = students,
        logs = logs,
        activeHoldings = holdings,
        language = language,
      )
    }

  suspend fun exportBackupJson(appName: String): String {
    val students =
      studentDao.getAllStudentsOnce().map {
        BackupStudentDto(
          id = it.id,
          studentName = it.studentName,
          rollNumber = it.rollNumber,
          trade = it.trade,
          branch = it.branch,
          batch = it.batch,
          createdAt = it.createdAt,
        )
      }
    val inventory =
      inventoryDao.getAllComponentsOnce().map {
        BackupInventoryDto(
          id = it.id,
          componentName = it.componentName,
          category = it.category,
          totalQuantity = it.totalQuantity,
          availableQuantity = it.availableQuantity,
          unit = it.unit,
          lowStockThreshold = it.lowStockThreshold,
          description = it.description,
          referenceImagePath = it.referenceImagePath,
          createdAt = it.createdAt,
          updatedAt = it.updatedAt,
        )
      }
    val logs =
      logDao.getAllLogsOnce().map {
        BackupLogDto(
          id = it.id,
          eventType = it.eventType,
          studentId = it.studentId,
          componentId = it.componentId,
          quantity = it.quantity,
          timestamp = it.timestamp,
          zoneId = it.zoneId,
          offsetSeconds = it.offsetSeconds,
          relatedIssueLogId = it.relatedIssueLogId,
          issueCode = it.issueCode,
          returnPhotoPath = it.returnPhotoPath,
          notes = it.notes,
        )
      }
    val payload =
      BackupPayload(
        schemaVersion = 3,
        appName = appName,
        exportedAt = ZonedDateTime.now(clockProvider()).toInstant().toEpochMilli(),
        students = students,
        inventory = inventory,
        logs = logs,
      )
    return json.encodeToString(payload)
  }

  suspend fun exportRoomDatabaseToStream(
    context: Context,
    outputStream: OutputStream,
  ): OperationResult<String> {
    return try {
      val dbName = database.openHelper.databaseName ?: LabStockDatabase.DATABASE_NAME
      val writableDb = database.openHelper.writableDatabase
      writableDb.query("PRAGMA wal_checkpoint(TRUNCATE)").use { cursor -> cursor.moveToFirst() }
      val dbPath = writableDb.path?.let { File(it) } ?: context.getDatabasePath(dbName)
      if (!dbPath.exists() || dbPath.path == ":memory:") {
        return OperationResult.Error("Room database file is unavailable for export.")
      }
      dbPath.inputStream().use { input -> input.copyTo(outputStream) }
      outputStream.flush()
      OperationResult.Success(
        dbPath.name,
        "Room database exported successfully!",
      )
    } catch (e: Exception) {
      OperationResult.Error("Room database export failed: ${e.localizedMessage ?: "I/O error"}")
    }
  }

  suspend fun restoreBackupFile(
    backupFile: File,
    context: Context? = null,
  ): OperationResult<String> {
    if (!backupFile.exists() || backupFile.length() == 0L) {
      return OperationResult.Error("Selected backup file is empty.")
    }
    if (backupFile.length() > MAX_BACKUP_FILE_BYTES) {
      return OperationResult.Error("Selected backup file exceeds the 50 MB safety limit.")
    }

    val header = ByteArray(16)
    val bytesRead =
      backupFile.inputStream().use { input -> input.read(header) }
    val isPlainSqlite =
      bytesRead == 16 &&
        String(header, 0, 15, Charsets.US_ASCII) == "SQLite format 3"

    if (isPlainSqlite) {
      return restoreRoomDatabaseFile(backupFile, context)
    }

    val looksLikeJson =
      runCatching {
          backupFile.bufferedReader(Charsets.UTF_8).use { reader ->
            var ch = reader.read()
            while (ch != -1 && ch.toChar().isWhitespace()) {
              ch = reader.read()
            }
            ch == '{'.code
          }
        }
        .getOrDefault(false)

    if (looksLikeJson) {
      val rawText =
        runCatching { backupFile.readText(Charsets.UTF_8) }
          .getOrElse {
            return OperationResult.Error("Unrecognized backup file format.")
          }
      return restoreBackupJson(rawText, context)
    }

    if (context != null && SecurityUtils.isSqlCipherNativeAvailable()) {
      return restoreEncryptedRoomDatabaseFile(backupFile, context)
    }

    return OperationResult.Error(
      "Invalid backup file: expected a Room SQLite (.db) database or JSON backup."
    )
  }

  private suspend fun restoreEncryptedRoomDatabaseFile(
    encryptedFile: File,
    context: Context,
  ): OperationResult<String> {
    val payload =
      try {
        val passphrase = SecurityUtils.getOrCreateDatabasePassphrase(context)
        val passString = String(passphrase, Charsets.UTF_8)
        net.zetetic.database.sqlcipher.SQLiteDatabase.openDatabase(
            encryptedFile.absolutePath,
            passString,
            null,
            net.zetetic.database.sqlcipher.SQLiteDatabase.OPEN_READONLY,
            null,
          )
          .use { sqlite ->
            sqlite.rawQuery("PRAGMA integrity_check", null).use { cursor ->
              val integrity = if (cursor.moveToFirst()) cursor.getString(0) else ""
              if (!integrity.equals("ok", ignoreCase = true)) {
                return OperationResult.Error("Encrypted SQLite integrity check failed.")
              }
            }
            readPayloadFromSqlCipher(sqlite)
              ?: return OperationResult.Error("Incompatible or missing LabStock tables in database.")
          }
      } catch (e: Exception) {
        return OperationResult.Error(
          "Invalid or encrypted Room database file: ${e.localizedMessage ?: "Cannot decrypt with this device key"}"
        )
      }

    return applyValidatedBackupPayload(payload, context)
  }

  private fun readPayloadFromSqlCipher(
    sqlite: net.zetetic.database.sqlcipher.SQLiteDatabase
  ): BackupPayload? {
    val tables = mutableSetOf<String>()
    sqlite.rawQuery("SELECT name FROM sqlite_master WHERE type = 'table'", null).use { cursor ->
      while (cursor.moveToNext()) tables.add(cursor.getString(0))
    }
    if (!tables.containsAll(listOf("students", "inventory", "logs"))) return null

    val students = mutableListOf<BackupStudentDto>()
    sqlite.rawQuery("SELECT * FROM students", null).use { c ->
      val idIdx = c.getColumnIndex("id")
      val nameIdx = c.getColumnIndex("studentName")
      val rollIdx = c.getColumnIndex("rollNumber")
      if (idIdx < 0 || nameIdx < 0 || rollIdx < 0) return null
      val tradeIdx = c.getColumnIndex("trade")
      val branchIdx = c.getColumnIndex("branch")
      val batchIdx = c.getColumnIndex("batch")
      val createdIdx = c.getColumnIndex("createdAt")
      while (c.moveToNext()) {
        students.add(
          BackupStudentDto(
            id = c.getLong(idIdx),
            studentName = c.getString(nameIdx).orEmpty(),
            rollNumber = c.getString(rollIdx).orEmpty(),
            trade = if (tradeIdx >= 0) c.getString(tradeIdx).orEmpty() else "",
            branch = if (branchIdx >= 0) c.getString(branchIdx).orEmpty() else "",
            batch = if (batchIdx >= 0) c.getString(batchIdx).orEmpty() else "",
            createdAt = if (createdIdx >= 0) c.getLong(createdIdx) else System.currentTimeMillis(),
          )
        )
      }
    }

    val inventory = mutableListOf<BackupInventoryDto>()
    sqlite.rawQuery("SELECT * FROM inventory", null).use { c ->
      val idIdx = c.getColumnIndex("id")
      val nameIdx = c.getColumnIndex("componentName")
      val totalIdx = c.getColumnIndex("totalQuantity")
      val availIdx = c.getColumnIndex("availableQuantity")
      if (idIdx < 0 || nameIdx < 0 || totalIdx < 0 || availIdx < 0) return null
      val catIdx = c.getColumnIndex("category")
      val unitIdx = c.getColumnIndex("unit")
      val threshIdx = c.getColumnIndex("lowStockThreshold")
      val descIdx = c.getColumnIndex("description")
      val refIdx = c.getColumnIndex("referenceImagePath")
      val createdIdx = c.getColumnIndex("createdAt")
      val updatedIdx = c.getColumnIndex("updatedAt")
      while (c.moveToNext()) {
        inventory.add(
          BackupInventoryDto(
            id = c.getLong(idIdx),
            componentName = c.getString(nameIdx).orEmpty(),
            category = if (catIdx >= 0) c.getString(catIdx).orEmpty() else "General",
            totalQuantity = c.getInt(totalIdx),
            availableQuantity = c.getInt(availIdx),
            unit = if (unitIdx >= 0) c.getString(unitIdx).orEmpty() else "pcs",
            lowStockThreshold = if (threshIdx >= 0) c.getInt(threshIdx) else 2,
            description = if (descIdx >= 0) c.getString(descIdx).orEmpty() else "",
            referenceImagePath =
              if (refIdx >= 0 && !c.isNull(refIdx)) c.getString(refIdx) else null,
            createdAt = if (createdIdx >= 0) c.getLong(createdIdx) else System.currentTimeMillis(),
            updatedAt = if (updatedIdx >= 0) c.getLong(updatedIdx) else System.currentTimeMillis(),
          )
        )
      }
    }

    val logs = mutableListOf<BackupLogDto>()
    sqlite.rawQuery("SELECT * FROM logs", null).use { c ->
      val idIdx = c.getColumnIndex("id")
      val typeIdx = c.getColumnIndex("eventType")
      val compIdx = c.getColumnIndex("componentId")
      val qtyIdx = c.getColumnIndex("quantity")
      val tsIdx = c.getColumnIndex("timestamp")
      if (idIdx < 0 || typeIdx < 0 || compIdx < 0 || qtyIdx < 0 || tsIdx < 0) return null
      val studIdx = c.getColumnIndex("studentId")
      val zoneIdx = c.getColumnIndex("zoneId")
      val offsetIdx = c.getColumnIndex("offsetSeconds")
      val relIdx = c.getColumnIndex("relatedIssueLogId")
      val codeIdx = c.getColumnIndex("issueCode")
      val photoIdx = c.getColumnIndex("returnPhotoPath")
      val notesIdx = c.getColumnIndex("notes")
      while (c.moveToNext()) {
        logs.add(
          BackupLogDto(
            id = c.getLong(idIdx),
            eventType = c.getString(typeIdx).orEmpty(),
            studentId = if (studIdx >= 0 && !c.isNull(studIdx)) c.getLong(studIdx) else null,
            componentId = c.getLong(compIdx),
            quantity = c.getInt(qtyIdx),
            timestamp = c.getLong(tsIdx),
            zoneId = if (zoneIdx >= 0) c.getString(zoneIdx).orEmpty() else "",
            offsetSeconds = if (offsetIdx >= 0) c.getInt(offsetIdx) else 0,
            relatedIssueLogId = if (relIdx >= 0 && !c.isNull(relIdx)) c.getLong(relIdx) else null,
            issueCode = if (codeIdx >= 0 && !c.isNull(codeIdx)) c.getString(codeIdx) else null,
            returnPhotoPath =
              if (photoIdx >= 0 && !c.isNull(photoIdx)) c.getString(photoIdx) else null,
            notes = if (notesIdx >= 0) c.getString(notesIdx).orEmpty() else "",
          )
        )
      }
    }

    return BackupPayload(
      schemaVersion = 3,
      appName = "LABSTOCK",
      exportedAt = System.currentTimeMillis(),
      students = students,
      inventory = inventory,
      logs = logs,
    )
  }

  private suspend fun restoreRoomDatabaseFile(
    sqliteFile: File,
    context: Context? = null,
  ): OperationResult<String> {
    val payload =
      try {
        SQLiteDatabase.openDatabase(
            sqliteFile.absolutePath,
            null,
            SQLiteDatabase.OPEN_READONLY,
          )
          .use { sqlite ->
            sqlite.rawQuery("PRAGMA integrity_check", null).use { cursor ->
              val integrity = if (cursor.moveToFirst()) cursor.getString(0) else ""
              if (!integrity.equals("ok", ignoreCase = true)) {
                return OperationResult.Error("SQLite integrity check failed: $integrity")
              }
            }

            val tables = mutableSetOf<String>()
            sqlite.rawQuery(
                "SELECT name FROM sqlite_master WHERE type = 'table'",
                null,
              )
              .use { cursor ->
                while (cursor.moveToNext()) {
                  tables.add(cursor.getString(0))
                }
              }

            val requiredTables = listOf("students", "inventory", "logs")
            val missingTables = requiredTables.filterNot { it in tables }
            if (missingTables.isNotEmpty()) {
              return OperationResult.Error(
                "Invalid LabStock database: missing table(s) ${missingTables.joinToString(", ")}."
              )
            }

            fun tableColumns(tableName: String): Set<String> {
              val cols = mutableSetOf<String>()
              sqlite.rawQuery("PRAGMA table_info($tableName)", null).use { c ->
                val nameIdx = c.getColumnIndex("name")
                while (c.moveToNext()) {
                  if (nameIdx >= 0) cols.add(c.getString(nameIdx))
                }
              }
              return cols
            }

            val studentCols = tableColumns("students")
            val inventoryCols = tableColumns("inventory")
            val logCols = tableColumns("logs")
            if (
              !studentCols.containsAll(listOf("id", "studentName", "rollNumber")) ||
                !inventoryCols.containsAll(
                  listOf("id", "componentName", "totalQuantity", "availableQuantity")
                ) ||
                !logCols.containsAll(
                  listOf("id", "eventType", "componentId", "quantity", "timestamp")
                )
            ) {
              return OperationResult.Error(
                "Incompatible database schema: required columns are missing."
              )
            }

            val students = mutableListOf<BackupStudentDto>()
            sqlite.rawQuery("SELECT * FROM students", null).use { c ->
              val idIdx = c.getColumnIndexOrThrow("id")
              val nameIdx = c.getColumnIndexOrThrow("studentName")
              val rollIdx = c.getColumnIndexOrThrow("rollNumber")
              val tradeIdx = c.getColumnIndex("trade")
              val branchIdx = c.getColumnIndex("branch")
              val batchIdx = c.getColumnIndex("batch")
              val createdIdx = c.getColumnIndex("createdAt")
              while (c.moveToNext()) {
                students.add(
                  BackupStudentDto(
                    id = c.getLong(idIdx),
                    studentName = c.getString(nameIdx).orEmpty(),
                    rollNumber = c.getString(rollIdx).orEmpty(),
                    trade = if (tradeIdx >= 0) c.getString(tradeIdx).orEmpty() else "",
                    branch = if (branchIdx >= 0) c.getString(branchIdx).orEmpty() else "",
                    batch = if (batchIdx >= 0) c.getString(batchIdx).orEmpty() else "",
                    createdAt =
                      if (createdIdx >= 0) c.getLong(createdIdx) else System.currentTimeMillis(),
                  )
                )
              }
            }

            val inventory = mutableListOf<BackupInventoryDto>()
            sqlite.rawQuery("SELECT * FROM inventory", null).use { c ->
              val idIdx = c.getColumnIndexOrThrow("id")
              val nameIdx = c.getColumnIndexOrThrow("componentName")
              val catIdx = c.getColumnIndex("category")
              val totalIdx = c.getColumnIndexOrThrow("totalQuantity")
              val availIdx = c.getColumnIndexOrThrow("availableQuantity")
              val unitIdx = c.getColumnIndex("unit")
              val threshIdx = c.getColumnIndex("lowStockThreshold")
              val descIdx = c.getColumnIndex("description")
              val refIdx = c.getColumnIndex("referenceImagePath")
              val createdIdx = c.getColumnIndex("createdAt")
              val updatedIdx = c.getColumnIndex("updatedAt")
              while (c.moveToNext()) {
                inventory.add(
                  BackupInventoryDto(
                    id = c.getLong(idIdx),
                    componentName = c.getString(nameIdx).orEmpty(),
                    category = if (catIdx >= 0) c.getString(catIdx).orEmpty() else "General",
                    totalQuantity = c.getInt(totalIdx),
                    availableQuantity = c.getInt(availIdx),
                    unit = if (unitIdx >= 0) c.getString(unitIdx).orEmpty() else "pcs",
                    lowStockThreshold = if (threshIdx >= 0) c.getInt(threshIdx) else 2,
                    description = if (descIdx >= 0) c.getString(descIdx).orEmpty() else "",
                    referenceImagePath =
                      if (refIdx >= 0 && !c.isNull(refIdx)) c.getString(refIdx) else null,
                    createdAt =
                      if (createdIdx >= 0) c.getLong(createdIdx) else System.currentTimeMillis(),
                    updatedAt =
                      if (updatedIdx >= 0) c.getLong(updatedIdx) else System.currentTimeMillis(),
                  )
                )
              }
            }

            val logs = mutableListOf<BackupLogDto>()
            sqlite.rawQuery("SELECT * FROM logs", null).use { c ->
              val idIdx = c.getColumnIndexOrThrow("id")
              val typeIdx = c.getColumnIndexOrThrow("eventType")
              val studIdx = c.getColumnIndex("studentId")
              val compIdx = c.getColumnIndexOrThrow("componentId")
              val qtyIdx = c.getColumnIndexOrThrow("quantity")
              val tsIdx = c.getColumnIndexOrThrow("timestamp")
              val zoneIdx = c.getColumnIndex("zoneId")
              val offsetIdx = c.getColumnIndex("offsetSeconds")
              val relIdx = c.getColumnIndex("relatedIssueLogId")
              val codeIdx = c.getColumnIndex("issueCode")
              val photoIdx = c.getColumnIndex("returnPhotoPath")
              val notesIdx = c.getColumnIndex("notes")
              while (c.moveToNext()) {
                logs.add(
                  BackupLogDto(
                    id = c.getLong(idIdx),
                    eventType = c.getString(typeIdx).orEmpty(),
                    studentId =
                      if (studIdx >= 0 && !c.isNull(studIdx)) c.getLong(studIdx) else null,
                    componentId = c.getLong(compIdx),
                    quantity = c.getInt(qtyIdx),
                    timestamp = c.getLong(tsIdx),
                    zoneId = if (zoneIdx >= 0) c.getString(zoneIdx).orEmpty() else "",
                    offsetSeconds = if (offsetIdx >= 0) c.getInt(offsetIdx) else 0,
                    relatedIssueLogId =
                      if (relIdx >= 0 && !c.isNull(relIdx)) c.getLong(relIdx) else null,
                    issueCode =
                      if (codeIdx >= 0 && !c.isNull(codeIdx)) c.getString(codeIdx) else null,
                    returnPhotoPath =
                      if (photoIdx >= 0 && !c.isNull(photoIdx)) c.getString(photoIdx) else null,
                    notes = if (notesIdx >= 0) c.getString(notesIdx).orEmpty() else "",
                  )
                )
              }
            }

            BackupPayload(
              schemaVersion = 3,
              appName = "LABSTOCK",
              exportedAt = System.currentTimeMillis(),
              students = students,
              inventory = inventory,
              logs = logs,
            )
          }
      } catch (e: Exception) {
        return OperationResult.Error(
          "Invalid Room SQLite file: ${e.localizedMessage ?: "Cannot open database"}"
        )
      }

    return applyValidatedBackupPayload(payload, context)
  }

  suspend fun restoreBackupJson(
    rawJson: String,
    context: Context? = null,
  ): OperationResult<String> {
    if (rawJson.length > MAX_BACKUP_JSON_CHARS) {
      return OperationResult.Error("Backup JSON exceeds maximum allowed size.")
    }
    val payload =
      try {
        json.decodeFromString<BackupPayload>(rawJson)
      } catch (e: Exception) {
        return OperationResult.Error("Invalid backup file format: ${e.localizedMessage ?: "Parse error"}")
      }
    return applyValidatedBackupPayload(payload, context)
  }

  private suspend fun applyValidatedBackupPayload(
    payload: BackupPayload,
    context: Context? = null,
  ): OperationResult<String> {
    val validationError = validateBackupPayload(payload)
    if (validationError != null) {
      return OperationResult.Error(validationError)
    }

    fun cleanText(value: String, maxLen: Int = MAX_FIELD_LEN): String =
      value.trim().filter { !it.isISOControl() || it == '\n' }.take(maxLen)

    database.withTransaction {
      logDao.deleteAll()
      studentDao.deleteAll()
      inventoryDao.deleteAll()

      studentDao.insertAll(
        payload.students.map {
          StudentEntity(
            id = it.id,
            studentName = cleanText(it.studentName, 120),
            rollNumber = cleanText(it.rollNumber, 64),
            trade = cleanText(it.trade, 120),
            branch = cleanText(it.branch, 120),
            batch = cleanText(it.batch, 64),
            createdAt = it.createdAt,
          )
        }
      )
      inventoryDao.insertAll(
        payload.inventory.map {
          InventoryEntity(
            id = it.id,
            componentName = cleanText(it.componentName, 160),
            category = cleanText(it.category, 80).ifBlank { "General" },
            totalQuantity = it.totalQuantity,
            availableQuantity = it.availableQuantity,
            unit = cleanText(it.unit, 32).ifBlank { "pcs" },
            lowStockThreshold = it.lowStockThreshold.coerceAtLeast(0),
            description = cleanText(it.description, MAX_FIELD_LEN),
            referenceImagePath =
              SecurityUtils.sanitizeInternalMediaPath(context, it.referenceImagePath),
            createdAt = it.createdAt,
            updatedAt = it.updatedAt,
          )
        }
      )
      logDao.insertAll(
        payload.logs.map {
          LogEntity(
            id = it.id,
            eventType = it.eventType,
            studentId = it.studentId,
            componentId = it.componentId,
            quantity = it.quantity,
            timestamp = it.timestamp,
            zoneId = cleanText(it.zoneId, 64),
            offsetSeconds = it.offsetSeconds.coerceIn(-64_800, 64_800),
            relatedIssueLogId = it.relatedIssueLogId,
            issueCode =
              it.issueCode?.takeIf { c -> c.isNotBlank() }?.let { c ->
                QrCodeUtils.sanitizeAndValidateIssueQr(c)
              },
            returnPhotoPath =
              SecurityUtils.sanitizeInternalMediaPath(context, it.returnPhotoPath),
            notes = cleanText(it.notes, MAX_FIELD_LEN),
          )
        }
      )
    }

    return OperationResult.Success(
      "Restored ${payload.inventory.size} components, ${payload.students.size} students, and ${payload.logs.size} logs.",
      "Backup restored successfully!",
    )
  }

  companion object {
    const val MAX_BACKUP_FILE_BYTES = 50L * 1024L * 1024L
    const val MAX_BACKUP_JSON_CHARS = 10_000_000
    const val MAX_FIELD_LEN = 500
    private const val MAX_RECORDS_PER_TABLE = 50_000
    private const val MAX_LOGS = 200_000

    private fun containsUnsafeControlChars(text: String): Boolean =
      text.any { it == '\u0000' || (it.isISOControl() && it != '\n' && it != '\r' && it != '\t') }

    fun validateBackupPayload(payload: BackupPayload): String? {
      if (payload.schemaVersion !in 1..3) {
        return "Unsupported backup schema version (${payload.schemaVersion})."
      }
      if (
        payload.students.size > MAX_RECORDS_PER_TABLE ||
          payload.inventory.size > MAX_RECORDS_PER_TABLE ||
          payload.logs.size > MAX_LOGS
      ) {
        return "Backup exceeds maximum safe record limits."
      }

      if (payload.students.any { it.id <= 0L || it.createdAt < 0L }) {
        return "Backup contains invalid student IDs or timestamps."
      }
      val studentIds = payload.students.map { it.id }.toSet()
      if (studentIds.size != payload.students.size) {
        return "Backup contains duplicate student IDs."
      }
      if (
        payload.students.any {
          it.studentName.isBlank() ||
            it.rollNumber.isBlank() ||
            it.studentName.length > MAX_FIELD_LEN ||
            it.rollNumber.length > 100 ||
            containsUnsafeControlChars(it.studentName) ||
            containsUnsafeControlChars(it.rollNumber)
        }
      ) {
        return "Backup contains invalid student records with empty or malformed fields."
      }
      val distinctRolls = payload.students.map { it.rollNumber.trim().lowercase() }.toSet()
      if (distinctRolls.size != payload.students.size) {
        return "Backup contains duplicate student roll numbers."
      }

      if (payload.inventory.any { it.id <= 0L || it.createdAt < 0L || it.updatedAt < 0L }) {
        return "Backup contains invalid inventory IDs or timestamps."
      }
      val componentIds = payload.inventory.map { it.id }.toSet()
      if (componentIds.size != payload.inventory.size) {
        return "Backup contains duplicate component IDs."
      }
      if (
        payload.inventory.any {
          it.componentName.isBlank() ||
            it.componentName.length > MAX_FIELD_LEN ||
            containsUnsafeControlChars(it.componentName) ||
            it.totalQuantity < 0 ||
            it.availableQuantity < 0 ||
            it.lowStockThreshold < 0 ||
            it.availableQuantity > it.totalQuantity
        }
      ) {
        return "Backup contains invalid inventory quantities or fields."
      }

      val validEvents = LogEventType.entries.map { it.dbValue }.toSet()
      if (payload.logs.any { it.id <= 0L || it.timestamp <= 0L }) {
        return "Backup contains invalid log IDs or timestamps."
      }
      val logIds = payload.logs.map { it.id }.toSet()
      if (logIds.size != payload.logs.size) {
        return "Backup contains duplicate log IDs."
      }
      if (
        payload.logs.any {
          it.quantity <= 0 ||
            it.eventType !in validEvents ||
            it.componentId !in componentIds ||
            (it.studentId != null && it.studentId !in studentIds) ||
            containsUnsafeControlChars(it.notes) ||
            (!it.issueCode.isNullOrBlank() && QrCodeUtils.sanitizeAndValidateIssueQr(it.issueCode) == null)
        }
      ) {
        return "Backup contains broken transaction log references or invalid fields."
      }

      val issueLogsById =
        payload.logs.filter { it.eventType == LogEventType.ISSUE.dbValue }.associateBy { it.id }
      val returnedByIssueId = mutableMapOf<Long, Int>()
      for (log in payload.logs) {
        if (log.eventType == LogEventType.RETURN.dbValue && log.relatedIssueLogId != null) {
          val issue = issueLogsById[log.relatedIssueLogId]
            ?: return "Backup contains return log referencing a missing issue record."
          if (issue.componentId != log.componentId) {
            return "Backup return log component does not match original issue record."
          }
          val sum = (returnedByIssueId[log.relatedIssueLogId] ?: 0) + log.quantity
          if (sum > issue.quantity) {
            return "Backup contains return quantities exceeding original issued quantity."
          }
          returnedByIssueId[log.relatedIssueLogId] = sum
        }
      }

      return null
    }
  }

  private fun JoinedHoldingRow.toModel(): IssuedHolding =
    IssuedHolding(
      issueLogId = issueLogId,
      issueCode = issueCode,
      studentId = studentId,
      studentName = studentName,
      rollNumber = rollNumber,
      trade = trade,
      branch = branch,
      componentId = componentId,
      componentName = componentName,
      category = category,
      unit = unit,
      issuedQuantity = issuedQuantity,
      returnedQuantity = returnedQuantity,
      outstandingQuantity = outstandingQuantity.coerceAtLeast(0),
      issuedAt = issuedAt,
      zoneId = zoneId,
      offsetSeconds = offsetSeconds,
      notes = notes,
    )

  private fun JoinedLogRow.toModel(): ActivityLogItem =
    ActivityLogItem(
      id = id,
      eventType = LogEventType.fromDb(eventType),
      studentId = studentId,
      studentName = studentName,
      rollNumber = rollNumber,
      componentId = componentId,
      componentName = componentName,
      category = category,
      unit = unit,
      quantity = quantity,
      timestamp = timestamp,
      zoneId = zoneId,
      offsetSeconds = offsetSeconds,
      relatedIssueLogId = relatedIssueLogId,
      issueCode = issueCode,
      returnPhotoPath = returnPhotoPath,
      notes = notes,
    )
}
