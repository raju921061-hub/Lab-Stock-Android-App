package com.example.data.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.example.data.entities.StudentEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface StudentDao {
  @Query("SELECT * FROM students ORDER BY studentName COLLATE NOCASE ASC")
  fun observeAllStudents(): Flow<List<StudentEntity>>

  @Query("SELECT * FROM students ORDER BY studentName COLLATE NOCASE ASC")
  suspend fun getAllStudentsOnce(): List<StudentEntity>

  @Query("SELECT * FROM students WHERE id = :id LIMIT 1")
  fun observeStudentById(id: Long): Flow<StudentEntity?>

  @Query("SELECT * FROM students WHERE id = :id LIMIT 1")
  suspend fun getStudentById(id: Long): StudentEntity?

  @Query("SELECT * FROM students WHERE LOWER(TRIM(rollNumber)) = LOWER(TRIM(:rollNumber)) LIMIT 1")
  suspend fun findByRollNumber(rollNumber: String): StudentEntity?

  @Query(
    "SELECT * FROM students WHERE studentName LIKE '%' || :query || '%' OR rollNumber LIKE '%' || :query || '%' OR trade LIKE '%' || :query || '%' ORDER BY studentName COLLATE NOCASE ASC"
  )
  fun searchStudents(query: String): Flow<List<StudentEntity>>

  @Insert(onConflict = OnConflictStrategy.ABORT)
  suspend fun insertStudent(student: StudentEntity): Long

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertAll(students: List<StudentEntity>)

  @Update
  suspend fun updateStudent(student: StudentEntity)

  @Delete
  suspend fun deleteStudent(student: StudentEntity)

  @Query("DELETE FROM students")
  suspend fun deleteAll()
}
