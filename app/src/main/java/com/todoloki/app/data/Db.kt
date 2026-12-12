package com.todoloki.app.data

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface TaskDao {
    @Query("SELECT * FROM tasks") fun all(): Flow<List<Task>>
    @Query("SELECT * FROM tasks") suspend fun allOnce(): List<Task>
    @Query("SELECT * FROM tasks WHERE id = :id") fun byId(id: Long): Flow<Task?>
    @Query("SELECT * FROM tasks WHERE id = :id") suspend fun get(id: Long): Task?
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun insert(task: Task): Long
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun insertAll(tasks: List<Task>)
    @Update suspend fun update(task: Task)
    @Delete suspend fun delete(task: Task)
    @Query("DELETE FROM tasks") suspend fun clear()
}

@Dao
interface LabelDao {
    @Query("SELECT * FROM labels ORDER BY name") fun all(): Flow<List<Label>>
    @Query("SELECT * FROM labels ORDER BY name") suspend fun allOnce(): List<Label>
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun insert(label: Label): Long
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun insertAll(labels: List<Label>)
    @Update suspend fun update(label: Label)
    @Delete suspend fun delete(label: Label)
    @Query("DELETE FROM labels") suspend fun clear()
}

@Database(entities = [Task::class, Label::class], version = 1, exportSchema = true)
abstract class AppDb : RoomDatabase() {
    abstract fun tasks(): TaskDao
    abstract fun labels(): LabelDao

    companion object {
        @Volatile private var instance: AppDb? = null
        fun get(context: Context): AppDb = instance ?: synchronized(this) {
            instance ?: Room.databaseBuilder(context.applicationContext, AppDb::class.java, "todo.db")
                .build().also { instance = it }
        }
    }
}
