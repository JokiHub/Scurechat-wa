package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "contacts")
data class ContactEntity(
    @PrimaryKey val id: String,
    val name: String,
    val phone: String,
    val about: String,
    val avatarColor: String, // Hex string
    val isOnline: Boolean,
    val lastSeen: String,
    val publicKeyFingerprint: String
)
