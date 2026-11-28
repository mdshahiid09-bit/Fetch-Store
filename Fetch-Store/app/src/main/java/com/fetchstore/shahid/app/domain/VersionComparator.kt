package com.fetchstore.shahid.app.domain

object VersionComparator {

    fun normalize(version: String): String {
        return version.trim()
            .removePrefix("v")
            .removePrefix("V")
            .substringBefore("+")
            .trim()
    }

    /**
     * Returns > 0 if [remote] is newer than [local], 0 if equal, < 0 if older.
     */
    fun compare(remote: String, local: String): Int {
        val cleanRemote = normalize(remote)
        val cleanLocal = normalize(local)
        if (cleanRemote.equals(cleanLocal, ignoreCase = true)) return 0

        val remoteCore = cleanRemote.substringBefore("-")
        val localCore = cleanLocal.substringBefore("-")

        val remoteParts = remoteCore.split(".").map { it.filter(Char::isDigit).toLongOrNull() ?: 0L }
        val localParts = localCore.split(".").map { it.filter(Char::isDigit).toLongOrNull() ?: 0L }
        val maxLen = maxOf(remoteParts.size, localParts.size)

        for (i in 0 until maxLen) {
            val r = remoteParts.getOrElse(i) { 0L }
            val l = localParts.getOrElse(i) { 0L }
            if (r != l) return r.compareTo(l)
        }

        val remotePre = cleanRemote.contains("-")
        val localPre = cleanLocal.contains("-")
        return when {
            !remotePre && localPre -> 1
            remotePre && !localPre -> -1
            else -> cleanRemote.compareTo(cleanLocal, ignoreCase = true)
        }
    }

    fun isNewer(remote: String, local: String): Boolean = compare(remote, local) > 0
}
