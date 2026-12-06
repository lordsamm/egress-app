package com.he.egress.core

import java.io.File

enum class ConnectionStatus { SUCCESS, FAILED, KILLED, INFO }

data class ConnectionEntry(
    val time: String,
    val protocol: String,
    val destination: String,
    val status: ConnectionStatus,
    val raw: String
)

object LogParser {
    private val connRegex = Regex("""time="([^"]+)".*msg="\[(TCP|UDP)\]\s+([^<]+)<->\s+([^"]+)"""")
    
    fun parse(file: File): List<ConnectionEntry> {
        if (!file.exists()) return emptyList()
        val entries = mutableListOf<ConnectionEntry>()
        
        file.readLines().reversed().forEach { line ->
            val match = connRegex.find(line)
            if (match != null) {
                val (timeRaw, proto, src, dest) = match.destructured
                val time = timeRaw.substringAfter("T").substringBefore("Z")
                val status = when {
                    line.contains("killed", true) || line.contains("Kill Switch", true) -> ConnectionStatus.KILLED
                    line.contains("error", true) || line.contains("refused", true) || line.contains("failed", true) -> ConnectionStatus.FAILED
                    else -> ConnectionStatus.SUCCESS
                }
                entries.add(ConnectionEntry(time, proto, dest, status, line))
            } 
            else if (line.contains(" K: ")) {
                val time = line.substringAfter("[").substringBefore("]").let { 
                    java.text.SimpleDateFormat("HH:mm:ss", java.util.Locale.getDefault()).format(java.util.Date(it.toLongOrNull() ?: 0L))
                }
                val msg = line.substringAfter("] ")
                if (msg.contains("tunnel UP") || msg.contains("Kill Switch")) {
                    entries.add(ConnectionEntry(time, "SYS", msg, ConnectionStatus.INFO, line))
                }
            }
        }
        return entries
    }
}
