package com.example.data.entities

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
  tableName = "inventory",
  indices = [
    Index(value = ["componentName"], unique = true),
    Index(value = ["category"]),
    Index(value = ["availableQuantity"]),
  ],
)
data class InventoryEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0,
  val componentName: String,
  val category: String,
  val totalQuantity: Int,
  val availableQuantity: Int,
  val unit: String = "pcs",
  val lowStockThreshold: Int = 2,
  val description: String = "",
  val referenceImagePath: String? = null,
  val createdAt: Long = System.currentTimeMillis(),
  val updatedAt: Long = System.currentTimeMillis(),
) {
  val issuedQuantity: Int
    get() = (totalQuantity - availableQuantity).coerceAtLeast(0)

  val isLowStock: Boolean
    get() = availableQuantity <= lowStockThreshold
}
