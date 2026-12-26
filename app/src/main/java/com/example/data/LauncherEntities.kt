package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "pinned_shortcuts")
data class PinnedShortcutEntity(
    @PrimaryKey val packageName: String,
    val customLabel: String? = null,
    /** "GRID" or "DOCK" */
    val slotType: String = "GRID",
    val position: Int = 0,
    val lastLaunchedAt: Long = 0L,
)

@Entity(tableName = "placed_widgets")
data class PlacedWidgetEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    /** CLOCK, BATTERY, SYSTEM, NOTE, ANDROID_WIDGET */
    val widgetType: String,
    val appWidgetId: Int? = null,
    val heightDp: Int = 112,
    val position: Int = 0,
    val visible: Boolean = true,
)
