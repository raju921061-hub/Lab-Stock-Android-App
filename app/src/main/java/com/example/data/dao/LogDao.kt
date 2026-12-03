package com.example.data.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.example.data.entities.LogEntity
import kotlinx.coroutines.flow.Flow

data class JoinedLogRow(
  val id: Long,
  val eventType: String,
  val studentId: Long?,
  val studentName: String?,
  val rollNumber: String?,
  val componentId: Long,
  val componentName: String,
  val category: String,
  val unit: String,
  val quantity: Int,
  val timestamp: Long,
  val zoneId: String,
  val offsetSeconds: Int,
  val relatedIssueLogId: Long?,
  val issueCode: String?,
  val returnPhotoPath: String?,
  val notes: String,
)

data class JoinedHoldingRow(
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
  val zoneId: String,
  val offsetSeconds: Int,
  val notes: String,
)

@Dao
interface LogDao {
  @Query("SELECT * FROM logs ORDER BY timestamp DESC, id DESC")
  suspend fun getAllLogsOnce(): List<LogEntity>

  @Query("SELECT * FROM logs WHERE id = :id LIMIT 1")
  suspend fun getLogById(id: Long): LogEntity?

  @Query("SELECT COALESCE(SUM(quantity), 0) FROM logs WHERE relatedIssueLogId = :issueLogId AND eventType = 'RETURN'")
  suspend fun getReturnedQuantityForIssue(issueLogId: Long): Int

  @Query(
    """
    SELECT 
      l.id AS id,
      l.eventType AS eventType,
      l.studentId AS studentId,
      s.studentName AS studentName,
      s.rollNumber AS rollNumber,
      l.componentId AS componentId,
      i.componentName AS componentName,
      i.category AS category,
      i.unit AS unit,
      l.quantity AS quantity,
      l.timestamp AS timestamp,
      l.zoneId AS zoneId,
      l.offsetSeconds AS offsetSeconds,
      l.relatedIssueLogId AS relatedIssueLogId,
      l.issueCode AS issueCode,
      l.returnPhotoPath AS returnPhotoPath,
      l.notes AS notes
    FROM logs l
    INNER JOIN inventory i ON l.componentId = i.id
    LEFT JOIN students s ON l.studentId = s.id
    ORDER BY l.timestamp DESC, l.id DESC
    """
  )
  fun observeAllJoinedLogs(): Flow<List<JoinedLogRow>>

  @Query(
    """
    SELECT 
      l.id AS id,
      l.eventType AS eventType,
      l.studentId AS studentId,
      s.studentName AS studentName,
      s.rollNumber AS rollNumber,
      l.componentId AS componentId,
      i.componentName AS componentName,
      i.category AS category,
      i.unit AS unit,
      l.quantity AS quantity,
      l.timestamp AS timestamp,
      l.zoneId AS zoneId,
      l.offsetSeconds AS offsetSeconds,
      l.relatedIssueLogId AS relatedIssueLogId,
      l.issueCode AS issueCode,
      l.returnPhotoPath AS returnPhotoPath,
      l.notes AS notes
    FROM logs l
    INNER JOIN inventory i ON l.componentId = i.id
    LEFT JOIN students s ON l.studentId = s.id
    ORDER BY l.timestamp DESC, l.id DESC
    """
  )
  suspend fun getAllJoinedLogsOnce(): List<JoinedLogRow>

  @Query(
    """
    SELECT 
      l.id AS id,
      l.eventType AS eventType,
      l.studentId AS studentId,
      s.studentName AS studentName,
      s.rollNumber AS rollNumber,
      l.componentId AS componentId,
      i.componentName AS componentName,
      i.category AS category,
      i.unit AS unit,
      l.quantity AS quantity,
      l.timestamp AS timestamp,
      l.zoneId AS zoneId,
      l.offsetSeconds AS offsetSeconds,
      l.relatedIssueLogId AS relatedIssueLogId,
      l.issueCode AS issueCode,
      l.returnPhotoPath AS returnPhotoPath,
      l.notes AS notes
    FROM logs l
    INNER JOIN inventory i ON l.componentId = i.id
    LEFT JOIN students s ON l.studentId = s.id
    WHERE l.componentId = :componentId
    ORDER BY l.timestamp DESC, l.id DESC
    """
  )
  fun observeJoinedLogsByComponent(componentId: Long): Flow<List<JoinedLogRow>>

  @Query(
    """
    SELECT 
      l.id AS issueLogId,
      l.issueCode AS issueCode,
      s.id AS studentId,
      s.studentName AS studentName,
      s.rollNumber AS rollNumber,
      s.trade AS trade,
      s.branch AS branch,
      i.id AS componentId,
      i.componentName AS componentName,
      i.category AS category,
      i.unit AS unit,
      l.quantity AS issuedQuantity,
      COALESCE((SELECT SUM(r.quantity) FROM logs r WHERE r.relatedIssueLogId = l.id AND r.eventType = 'RETURN'), 0) AS returnedQuantity,
      (l.quantity - COALESCE((SELECT SUM(r.quantity) FROM logs r WHERE r.relatedIssueLogId = l.id AND r.eventType = 'RETURN'), 0)) AS outstandingQuantity,
      l.timestamp AS issuedAt,
      l.zoneId AS zoneId,
      l.offsetSeconds AS offsetSeconds,
      l.notes AS notes
    FROM logs l
    INNER JOIN students s ON l.studentId = s.id
    INNER JOIN inventory i ON l.componentId = i.id
    WHERE l.eventType = 'ISSUE'
      AND (l.quantity - COALESCE((SELECT SUM(r.quantity) FROM logs r WHERE r.relatedIssueLogId = l.id AND r.eventType = 'RETURN'), 0)) > 0
    ORDER BY l.timestamp DESC, l.id DESC
    """
  )
  fun observeActiveHoldings(): Flow<List<JoinedHoldingRow>>

  @Query(
    """
    SELECT 
      l.id AS issueLogId,
      l.issueCode AS issueCode,
      s.id AS studentId,
      s.studentName AS studentName,
      s.rollNumber AS rollNumber,
      s.trade AS trade,
      s.branch AS branch,
      i.id AS componentId,
      i.componentName AS componentName,
      i.category AS category,
      i.unit AS unit,
      l.quantity AS issuedQuantity,
      COALESCE((SELECT SUM(r.quantity) FROM logs r WHERE r.relatedIssueLogId = l.id AND r.eventType = 'RETURN'), 0) AS returnedQuantity,
      (l.quantity - COALESCE((SELECT SUM(r.quantity) FROM logs r WHERE r.relatedIssueLogId = l.id AND r.eventType = 'RETURN'), 0)) AS outstandingQuantity,
      l.timestamp AS issuedAt,
      l.zoneId AS zoneId,
      l.offsetSeconds AS offsetSeconds,
      l.notes AS notes
    FROM logs l
    INNER JOIN students s ON l.studentId = s.id
    INNER JOIN inventory i ON l.componentId = i.id
    WHERE l.eventType = 'ISSUE'
      AND (l.quantity - COALESCE((SELECT SUM(r.quantity) FROM logs r WHERE r.relatedIssueLogId = l.id AND r.eventType = 'RETURN'), 0)) > 0
    ORDER BY l.timestamp DESC, l.id DESC
    """
  )
  suspend fun getActiveHoldingsOnce(): List<JoinedHoldingRow>

  @Query(
    """
    SELECT 
      l.id AS issueLogId,
      l.issueCode AS issueCode,
      s.id AS studentId,
      s.studentName AS studentName,
      s.rollNumber AS rollNumber,
      s.trade AS trade,
      s.branch AS branch,
      i.id AS componentId,
      i.componentName AS componentName,
      i.category AS category,
      i.unit AS unit,
      l.quantity AS issuedQuantity,
      COALESCE((SELECT SUM(r.quantity) FROM logs r WHERE r.relatedIssueLogId = l.id AND r.eventType = 'RETURN'), 0) AS returnedQuantity,
      (l.quantity - COALESCE((SELECT SUM(r.quantity) FROM logs r WHERE r.relatedIssueLogId = l.id AND r.eventType = 'RETURN'), 0)) AS outstandingQuantity,
      l.timestamp AS issuedAt,
      l.zoneId AS zoneId,
      l.offsetSeconds AS offsetSeconds,
      l.notes AS notes
    FROM logs l
    INNER JOIN students s ON l.studentId = s.id
    INNER JOIN inventory i ON l.componentId = i.id
    WHERE l.eventType = 'ISSUE' AND l.issueCode = :issueCode
    LIMIT 1
    """
  )
  suspend fun findHoldingByIssueCode(issueCode: String): JoinedHoldingRow?

  @Query(
    """
    SELECT 
      l.id AS issueLogId,
      l.issueCode AS issueCode,
      s.id AS studentId,
      s.studentName AS studentName,
      s.rollNumber AS rollNumber,
      s.trade AS trade,
      s.branch AS branch,
      i.id AS componentId,
      i.componentName AS componentName,
      i.category AS category,
      i.unit AS unit,
      l.quantity AS issuedQuantity,
      COALESCE((SELECT SUM(r.quantity) FROM logs r WHERE r.relatedIssueLogId = l.id AND r.eventType = 'RETURN'), 0) AS returnedQuantity,
      (l.quantity - COALESCE((SELECT SUM(r.quantity) FROM logs r WHERE r.relatedIssueLogId = l.id AND r.eventType = 'RETURN'), 0)) AS outstandingQuantity,
      l.timestamp AS issuedAt,
      l.zoneId AS zoneId,
      l.offsetSeconds AS offsetSeconds,
      l.notes AS notes
    FROM logs l
    INNER JOIN students s ON l.studentId = s.id
    INNER JOIN inventory i ON l.componentId = i.id
    WHERE l.eventType = 'ISSUE' AND l.id = :issueLogId
    LIMIT 1
    """
  )
  fun observeHoldingByIssueLogId(issueLogId: Long): Flow<JoinedHoldingRow?>

  @Query(
    """
    SELECT 
      l.id AS issueLogId,
      l.issueCode AS issueCode,
      s.id AS studentId,
      s.studentName AS studentName,
      s.rollNumber AS rollNumber,
      s.trade AS trade,
      s.branch AS branch,
      i.id AS componentId,
      i.componentName AS componentName,
      i.category AS category,
      i.unit AS unit,
      l.quantity AS issuedQuantity,
      COALESCE((SELECT SUM(r.quantity) FROM logs r WHERE r.relatedIssueLogId = l.id AND r.eventType = 'RETURN'), 0) AS returnedQuantity,
      (l.quantity - COALESCE((SELECT SUM(r.quantity) FROM logs r WHERE r.relatedIssueLogId = l.id AND r.eventType = 'RETURN'), 0)) AS outstandingQuantity,
      l.timestamp AS issuedAt,
      l.zoneId AS zoneId,
      l.offsetSeconds AS offsetSeconds,
      l.notes AS notes
    FROM logs l
    INNER JOIN students s ON l.studentId = s.id
    INNER JOIN inventory i ON l.componentId = i.id
    WHERE l.eventType = 'ISSUE' AND l.id = :issueLogId
    LIMIT 1
    """
  )
  suspend fun getHoldingByIssueLogId(issueLogId: Long): JoinedHoldingRow?

  @Query("UPDATE logs SET issueCode = :issueCode WHERE id = :logId")
  suspend fun updateIssueCode(logId: Long, issueCode: String)

  @Query(
    """
    SELECT 
      l.id AS issueLogId,
      l.issueCode AS issueCode,
      s.id AS studentId,
      s.studentName AS studentName,
      s.rollNumber AS rollNumber,
      s.trade AS trade,
      s.branch AS branch,
      i.id AS componentId,
      i.componentName AS componentName,
      i.category AS category,
      i.unit AS unit,
      l.quantity AS issuedQuantity,
      COALESCE((SELECT SUM(r.quantity) FROM logs r WHERE r.relatedIssueLogId = l.id AND r.eventType = 'RETURN'), 0) AS returnedQuantity,
      (l.quantity - COALESCE((SELECT SUM(r.quantity) FROM logs r WHERE r.relatedIssueLogId = l.id AND r.eventType = 'RETURN'), 0)) AS outstandingQuantity,
      l.timestamp AS issuedAt,
      l.zoneId AS zoneId,
      l.offsetSeconds AS offsetSeconds,
      l.notes AS notes
    FROM logs l
    INNER JOIN students s ON l.studentId = s.id
    INNER JOIN inventory i ON l.componentId = i.id
    WHERE l.eventType = 'ISSUE' AND l.studentId = :studentId
    ORDER BY outstandingQuantity DESC, l.timestamp DESC
    """
  )
  fun observeStudentIssueRecords(studentId: Long): Flow<List<JoinedHoldingRow>>

  @Query(
    """
    SELECT 
      l.id AS issueLogId,
      l.issueCode AS issueCode,
      s.id AS studentId,
      s.studentName AS studentName,
      s.rollNumber AS rollNumber,
      s.trade AS trade,
      s.branch AS branch,
      i.id AS componentId,
      i.componentName AS componentName,
      i.category AS category,
      i.unit AS unit,
      l.quantity AS issuedQuantity,
      COALESCE((SELECT SUM(r.quantity) FROM logs r WHERE r.relatedIssueLogId = l.id AND r.eventType = 'RETURN'), 0) AS returnedQuantity,
      (l.quantity - COALESCE((SELECT SUM(r.quantity) FROM logs r WHERE r.relatedIssueLogId = l.id AND r.eventType = 'RETURN'), 0)) AS outstandingQuantity,
      l.timestamp AS issuedAt,
      l.zoneId AS zoneId,
      l.offsetSeconds AS offsetSeconds,
      l.notes AS notes
    FROM logs l
    INNER JOIN students s ON l.studentId = s.id
    INNER JOIN inventory i ON l.componentId = i.id
    WHERE l.eventType = 'ISSUE'
      AND l.componentId = :componentId
      AND (l.quantity - COALESCE((SELECT SUM(r.quantity) FROM logs r WHERE r.relatedIssueLogId = l.id AND r.eventType = 'RETURN'), 0)) > 0
    ORDER BY l.timestamp DESC
    """
  )
  fun observeActiveHoldingsForComponent(componentId: Long): Flow<List<JoinedHoldingRow>>

  @Query(
    """
    SELECT COALESCE(SUM(l.quantity - COALESCE((SELECT SUM(r.quantity) FROM logs r WHERE r.relatedIssueLogId = l.id AND r.eventType = 'RETURN'), 0)), 0)
    FROM logs l
    WHERE l.eventType = 'ISSUE' AND l.studentId = :studentId
    """
  )
  suspend fun getOutstandingCountForStudent(studentId: Long): Int

  @Query("UPDATE logs SET returnPhotoPath = NULL WHERE id = :logId")
  suspend fun clearReturnPhoto(logId: Long)

  @Insert(onConflict = OnConflictStrategy.ABORT)
  suspend fun insertLog(log: LogEntity): Long

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertAll(logs: List<LogEntity>)

  @Query("DELETE FROM logs WHERE id = :logId")
  suspend fun deleteLogById(logId: Long)

  @Query("DELETE FROM logs")
  suspend fun deleteAll()
}
