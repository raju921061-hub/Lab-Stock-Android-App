package com.example.data.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.example.data.entities.InventoryEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface InventoryDao {
  @Query("SELECT * FROM inventory ORDER BY componentName COLLATE NOCASE ASC")
  fun observeAllComponents(): Flow<List<InventoryEntity>>

  @Query("SELECT * FROM inventory ORDER BY componentName COLLATE NOCASE ASC")
  suspend fun getAllComponentsOnce(): List<InventoryEntity>

  @Query("SELECT * FROM inventory WHERE availableQuantity <= lowStockThreshold ORDER BY availableQuantity ASC, componentName COLLATE NOCASE ASC")
  fun observeLowStockComponents(): Flow<List<InventoryEntity>>

  @Query("SELECT * FROM inventory WHERE id = :id LIMIT 1")
  fun observeComponentById(id: Long): Flow<InventoryEntity?>

  @Query("SELECT * FROM inventory WHERE id = :id LIMIT 1")
  suspend fun getComponentById(id: Long): InventoryEntity?

  @Query("SELECT * FROM inventory WHERE LOWER(TRIM(componentName)) = LOWER(TRIM(:name)) LIMIT 1")
  suspend fun findByName(name: String): InventoryEntity?

  @Query(
    "SELECT * FROM inventory WHERE componentName LIKE '%' || :query || '%' OR category LIKE '%' || :query || '%' OR description LIKE '%' || :query || '%' ORDER BY componentName COLLATE NOCASE ASC"
  )
  fun searchComponents(query: String): Flow<List<InventoryEntity>>

  @Insert(onConflict = OnConflictStrategy.ABORT)
  suspend fun insertComponent(component: InventoryEntity): Long

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertAll(components: List<InventoryEntity>)

  @Update
  suspend fun updateComponent(component: InventoryEntity)

  @Delete
  suspend fun deleteComponent(component: InventoryEntity)

  @Query("DELETE FROM inventory")
  suspend fun deleteAll()
}
