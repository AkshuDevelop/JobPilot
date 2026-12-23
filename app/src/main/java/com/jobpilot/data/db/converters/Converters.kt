package com.jobpilot.data.db.converters

import androidx.room.TypeConverter
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import java.lang.reflect.Type
import java.time.Instant
import java.util.*

class Converters {
    private val gson = Gson()
    
    @TypeConverter
    fun fromInstant(value: Long?): Instant? {
        return value?.let { Instant.ofEpochMilli(it) }
    }
    
    @TypeConverter
    fun toInstant(instant: Instant?): Long? {
        return instant?.toEpochMilli()
    }
    
    @TypeConverter
    fun fromStringList(value: String?): List<String>? {
        return value?.let {
            val type: Type = TypeToken.getParameterized(List::class.java, String::class.java).type
            gson.fromJson(it, type)
        }
    }
    
    @TypeConverter
    fun toStringList(list: List<String>?): String? {
        return list?.let { gson.toJson(it) }
    }
    
    @TypeConverter
    fun fromMap(value: String?): Map<String, String>? {
        return value?.let {
            val type: Type = TypeToken.getParameterized(Map::class.java, String::class.java, String::class.java).type
            gson.fromJson(it, type)
        }
    }
    
    @TypeConverter
    fun toMap(map: Map<String, String>?): String? {
        return map?.let { gson.toJson(it) }
    }
}