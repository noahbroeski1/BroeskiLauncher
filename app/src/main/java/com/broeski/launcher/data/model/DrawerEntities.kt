package com.broeski.launcher.data.model

import androidx.compose.runtime.Immutable
import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import androidx.room.Relation

@Entity(tableName = "drawer_folders")
data class DrawerFolder(
    @PrimaryKey val folderId: String,
    val name: String,
    val sortOrder: Int = 0,
    val iconOverride: String? = null,
    val isExpanded: Boolean = false,
)

@Entity(
    tableName = "drawer_folder_apps",
    primaryKeys = ["folderId", "packageName"],
    foreignKeys = [
        ForeignKey(
            entity = DrawerFolder::class,
            parentColumns = ["folderId"],
            childColumns = ["folderId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [
        Index(value = ["folderId"]),
        Index(value = ["packageName"]),
    ],
)
data class DrawerFolderAppCrossRef(
    val folderId: String,
    val packageName: String,
)

data class DrawerFolderWithApps(
    @Embedded val folder: DrawerFolder,
    @Relation(
        parentColumn = "folderId",
        entityColumn = "folderId",
    )
    val appRefs: List<DrawerFolderAppCrossRef>,
)

@Entity(tableName = "drawer_app_orders")
data class DrawerAppOrderEntity(
    @PrimaryKey val packageName: String,
    val customOrderIndex: Int,
)

@Immutable
data class DrawerFolderUi(
    val folderId: String,
    val name: String,
    val sortOrder: Int,
    val iconOverride: String?,
    val isExpanded: Boolean,
    val apps: List<AppInfo>,
)
