package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "calls")
data class CallEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val contactId: String,
    val contactName: String,
    val callType: String, // "incoming", "outgoing", "missed"
    val isVideo: Boolean,
    val timestamp: Long,
    val duration: String
)
