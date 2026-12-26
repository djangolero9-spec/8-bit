package com.example.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface LauncherDao {

    @Query("SELECT * FROM pinned_shortcuts ORDER BY slotType ASC, position ASC")
    fun observeShortcuts(): Flow<List<PinnedShortcutEntity>>

    @Query("SELECT * FROM pinned_shortcuts WHERE packageName = :pkg LIMIT 1")
    suspend fun getShortcut(pkg: String): PinnedShortcutEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertShortcut(entity: PinnedShortcutEntity)

    @Query("DELETE FROM pinned_shortcuts WHERE packageName = :pkg")
    suspend fun deleteShortcut(pkg: String)

    @Query("SELECT MAX(position) FROM pinned_shortcuts WHERE slotType = :slotType")
    suspend fun maxShortcutPosition(slotType: String): Int?

    @Query("SELECT * FROM placed_widgets ORDER BY position ASC, id ASC")
    fun observeWidgets(): Flow<List<PlacedWidgetEntity>>

    @Query("SELECT COUNT(*) FROM placed_widgets")
    suspend fun countWidgets(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertWidget(entity: PlacedWidgetEntity): Long

    @Update
    suspend fun updateWidget(entity: PlacedWidgetEntity)

    @Query("DELETE FROM placed_widgets WHERE id = :id")
    suspend fun deleteWidget(id: Long)

    @Query("SELECT MAX(position) FROM placed_widgets")
    suspend fun maxWidgetPosition(): Int?
}
