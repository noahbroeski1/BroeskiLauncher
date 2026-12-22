package com.broeski.launcher.data.model

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "pinned_shortcuts")
data class PinnedShortcutEntity(
    @PrimaryKey
    val shortcutKey: String,
    val packageName: String,
    val shortcutId: String,
    val label: String,
    val activityComponent: String? = null,
    val userSerialNumber: Long = 0L,
    @ColumnInfo(typeAffinity = ColumnInfo.BLOB)
    val iconPng: ByteArray? = null,
    val createdAt: Long = System.currentTimeMillis(),
) {
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is PinnedShortcutEntity) return false
        return shortcutKey == other.shortcutKey &&
            packageName == other.packageName &&
            shortcutId == other.shortcutId &&
            label == other.label &&
            activityComponent == other.activityComponent &&
            userSerialNumber == other.userSerialNumber &&
            (iconPng?.contentEquals(other.iconPng) ?: (other.iconPng == null)) &&
            createdAt == other.createdAt
    }

    override fun hashCode(): Int {
        var result = shortcutKey.hashCode()
        result = 31 * result + packageName.hashCode()
        result = 31 * result + shortcutId.hashCode()
        result = 31 * result + label.hashCode()
        result = 31 * result + (activityComponent?.hashCode() ?: 0)
        result = 31 * result + userSerialNumber.hashCode()
        result = 31 * result + (iconPng?.contentHashCode() ?: 0)
        result = 31 * result + createdAt.hashCode()
        return result
    }

    companion object {
        fun buildKey(
            packageName: String,
            shortcutId: String,
            userSerialNumber: Long,
        ): String = "$packageName/$shortcutId/$userSerialNumber"
    }
}
