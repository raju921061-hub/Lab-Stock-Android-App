package com.example.data.entities

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
  tableName = "logs",
  foreignKeys = [
    ForeignKey(
      entity = StudentEntity::class,
      parentColumns = ["id"],
      childColumns = ["studentId"],
      onDelete = ForeignKey.CASCADE,
    ),
    ForeignKey(
      entity = InventoryEntity::class,
      parentColumns = ["id"],
      childColumns = ["componentId"],
      onDelete = ForeignKey.CASCADE,
    ),
  ],
  indices = [
    Index(value = ["studentId"]),
    Index(value = ["componentId"]),
    Index(value = ["relatedIssueLogId"]),
    Index(value = ["timestamp"]),
    Index(value = ["eventType"]),
    Index(value = ["issueCode"], unique = true),
    Index(value = ["relatedIssueLogId", "eventType"]),
    Index(value = ["eventType", "studentId"]),
    Index(value = ["eventType", "componentId"]),
  ],
)
data class LogEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0,
  val eventType: String,
  val studentId: Long?,
  val componentId: Long,
  val quantity: Int,
  val timestamp: Long = System.currentTimeMillis(),
  val zoneId: String = "",
  val offsetSeconds: Int = 0,
  val relatedIssueLogId: Long? = null,
  val issueCode: String? = null,
  val returnPhotoPath: String? = null,
  val notes: String = "",
)
