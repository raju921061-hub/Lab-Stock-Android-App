package com.example.data.entities

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
  tableName = "students",
  indices = [
    Index(value = ["rollNumber"], unique = true),
    Index(value = ["studentName"]),
    Index(value = ["trade"]),
    Index(value = ["branch"]),
  ],
)
data class StudentEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0,
  val studentName: String,
  val rollNumber: String,
  val trade: String,
  val branch: String,
  val batch: String = "",
  val createdAt: Long = System.currentTimeMillis(),
)
