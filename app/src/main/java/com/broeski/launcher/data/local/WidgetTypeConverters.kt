package com.broeski.launcher.data.local

import androidx.room.TypeConverter
import com.broeski.launcher.data.model.HomeGridItemType
import com.broeski.launcher.data.model.WidgetDisplayTarget

class WidgetTypeConverters {
    @TypeConverter
    fun fromWidgetDisplayTarget(target: WidgetDisplayTarget): String = target.name

    @TypeConverter
    fun toWidgetDisplayTarget(value: String): WidgetDisplayTarget =
        runCatching { WidgetDisplayTarget.valueOf(value) }.getOrDefault(WidgetDisplayTarget.BOTH)

    @TypeConverter
    fun fromHomeGridItemType(type: HomeGridItemType): String = type.name

    @TypeConverter
    fun toHomeGridItemType(value: String): HomeGridItemType =
        runCatching { HomeGridItemType.valueOf(value) }.getOrDefault(HomeGridItemType.APP)
}
