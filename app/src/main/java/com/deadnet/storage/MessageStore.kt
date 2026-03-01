package com.deadnet.storage

import java.util.concurrent.ConcurrentHashMap

object MessageStore {
    // Stores messageId to prevent duplicate processing
    private val seenMessages = ConcurrentHashMap<String, Long>()

    fun isNewMessage(messageId: String): Boolean {
        if (seenMessages.containsKey(messageId)) {
            return false
        }
        seenMessages[messageId] = System.currentTimeMillis()
        return true
    }
}