package com.networkanalyzer.util

import android.content.Context
import com.networkanalyzer.R
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class OuiDatabase @Inject constructor(
    @ApplicationContext private val context: Context
) {

    private val vendors: Map<String, String> by lazy {
        loadDatabase()
    }

    private fun loadDatabase(): Map<String, String> {
        val map = mutableMapOf<String, String>()
        try {
            context.resources.openRawResource(R.raw.oui_database).bufferedReader().use { reader ->
                reader.forEachLine { line ->
                    val trimmed = line.trim()
                    // Skip comments and blank lines
                    if (trimmed.isEmpty() || trimmed.startsWith("#")) return@forEachLine
                    val eqIndex = trimmed.indexOf('=')
                    if (eqIndex > 0) {
                        // Normalize the key: strip colons, dashes, spaces, uppercase
                        val rawKey = trimmed.substring(0, eqIndex).trim()
                        val key = rawKey.replace(":", "").replace("-", "").replace(" ", "").uppercase()
                        val value = trimmed.substring(eqIndex + 1).trim()
                        if (key.length >= 6 && value.isNotEmpty()) {
                            map[key.take(6)] = value
                        }
                    }
                }
            }
        } catch (e: Exception) {
            // Return whatever we loaded so far
        }
        return map
    }

    /**
     * Look up the vendor name for a MAC address.
     * Accepts formats like "AA:BB:CC:DD:EE:FF", "AA-BB-CC-DD-EE-FF", or plain hex "AABBCCDDEEFF".
     * Returns null if not found.
     */
    fun lookup(mac: String): String? {
        val normalized = mac
            .replace(":", "")
            .replace("-", "")
            .replace(".", "")
            .replace(" ", "")
            .uppercase()
        if (normalized.length < 6) return null
        return vendors[normalized.take(6)]
    }
}
