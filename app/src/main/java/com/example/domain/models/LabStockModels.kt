package com.example.domain.models

import com.example.data.entities.InventoryEntity
import kotlinx.serialization.Serializable

enum class IssueStatus(val label: String) {
  ISSUED("Issued"),
  PARTIALLY_RETURNED("Partially Returned"),
  RETURNED("Returned"),
}

enum class LogEventType(val dbValue: String, val label: String) {
  ISSUE("ISSUE", "Issued"),
  RETURN("RETURN", "Returned"),
  STOCK_ADDED("STOCK_ADDED", "Stock Added"),
  STOCK_ADJUSTED("STOCK_ADJUSTED", "Stock Adjusted");

  companion object {
    fun fromDb(value: String): LogEventType =
      entries.firstOrNull { it.dbValue == value } ?: STOCK_ADJUSTED
  }
}

data class IssuedHolding(
  val issueLogId: Long,
  val issueCode: String?,
  val studentId: Long,
  val studentName: String,
  val rollNumber: String,
  val trade: String,
  val branch: String,
  val componentId: Long,
  val componentName: String,
  val category: String,
  val unit: String,
  val issuedQuantity: Int,
  val returnedQuantity: Int,
  val outstandingQuantity: Int,
  val issuedAt: Long,
  val zoneId: String = "",
  val offsetSeconds: Int = 0,
  val notes: String,
) {
  val status: IssueStatus
    get() =
      when {
        outstandingQuantity <= 0 -> IssueStatus.RETURNED
        returnedQuantity > 0 -> IssueStatus.PARTIALLY_RETURNED
        else -> IssueStatus.ISSUED
      }
}

data class IssueReceipt(
  val issueLogId: Long,
  val issueCode: String,
  val studentName: String,
  val rollNumber: String,
  val componentName: String,
  val quantity: Int,
  val unit: String,
  val issuedAt: Long,
  val zoneId: String = "",
  val offsetSeconds: Int = 0,
)

sealed interface QrLookupResult {
  data class FoundActive(val holding: IssuedHolding) : QrLookupResult

  data class AlreadyReturned(val holding: IssuedHolding) : QrLookupResult

  data class InvalidOrUnknown(val scannedCode: String) : QrLookupResult
}

data class PhotoMatchCandidate(
  val component: InventoryEntity,
  val similarityScore: Float,
  val activeHoldings: List<IssuedHolding>,
)

data class ActivityLogItem(
  val id: Long,
  val eventType: LogEventType,
  val studentId: Long?,
  val studentName: String?,
  val rollNumber: String?,
  val componentId: Long,
  val componentName: String,
  val category: String,
  val unit: String,
  val quantity: Int,
  val timestamp: Long,
  val zoneId: String = "",
  val offsetSeconds: Int = 0,
  val relatedIssueLogId: Long?,
  val issueCode: String?,
  val returnPhotoPath: String?,
  val notes: String,
)

data class DashboardSummary(
  val totalStockUnits: Int = 0,
  val availableStockUnits: Int = 0,
  val totalComponentTypes: Int = 0,
  val currentlyIssuedUnits: Int = 0,
  val lowStockCount: Int = 0,
  val studentCount: Int = 0,
)

data class StudentSearchHit(
  val studentId: Long,
  val studentName: String,
  val rollNumber: String,
  val trade: String,
  val branch: String,
  val batch: String,
  val activeHoldings: List<IssuedHolding>,
)

data class ComponentSearchHit(
  val componentId: Long,
  val componentName: String,
  val category: String,
  val totalQuantity: Int,
  val availableQuantity: Int,
  val issuedQuantity: Int,
  val unit: String,
  val lowStockThreshold: Int,
  val currentHolders: List<IssuedHolding>,
)

data class UniversalSearchResults(
  val query: String = "",
  val students: List<StudentSearchHit> = emptyList(),
  val components: List<ComponentSearchHit> = emptyList(),
) {
  val isEmpty: Boolean
    get() = students.isEmpty() && components.isEmpty()
}

data class UndoableStockAdjustment(
  val logId: Long,
  val componentId: Long,
  val componentName: String,
  val deltaQuantity: Int,
)

data class ExportFilter(
  val label: String = "All Time",
  val startTimestamp: Long? = null,
  val endTimestamp: Long? = null,
)

@Serializable
data class BackupStudentDto(
  val id: Long,
  val studentName: String,
  val rollNumber: String,
  val trade: String,
  val branch: String,
  val batch: String = "",
  val createdAt: Long,
)

@Serializable
data class BackupInventoryDto(
  val id: Long,
  val componentName: String,
  val category: String,
  val totalQuantity: Int,
  val availableQuantity: Int,
  val unit: String,
  val lowStockThreshold: Int,
  val description: String = "",
  val referenceImagePath: String? = null,
  val createdAt: Long,
  val updatedAt: Long,
)

@Serializable
data class BackupLogDto(
  val id: Long,
  val eventType: String,
  val studentId: Long? = null,
  val componentId: Long,
  val quantity: Int,
  val timestamp: Long,
  val zoneId: String = "",
  val offsetSeconds: Int = 0,
  val relatedIssueLogId: Long? = null,
  val issueCode: String? = null,
  val returnPhotoPath: String? = null,
  val notes: String = "",
)

@Serializable
data class BackupPayload(
  val schemaVersion: Int = 3,
  val appName: String = "LABSTOCK",
  val exportedAt: Long,
  val students: List<BackupStudentDto>,
  val inventory: List<BackupInventoryDto>,
  val logs: List<BackupLogDto>,
)
