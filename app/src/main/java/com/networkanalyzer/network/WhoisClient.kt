package com.networkanalyzer.network

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.BufferedReader
import java.io.InputStreamReader
import java.io.PrintWriter
import java.net.Socket
import javax.inject.Inject

data class WhoisInfo(
    val registrar: String,
    val created: String,
    val expires: String,
    val updated: String,
    val registrantOrg: String,
    val registrantCountry: String,
    val nameServers: List<String>,
    val rawText: String
)

class WhoisClient @Inject constructor() {

    private fun whoisServerForDomain(domain: String): String {
        val tld = domain.substringAfterLast('.').lowercase()
        return when (tld) {
            "com", "net" -> "whois.verisign-grs.com"
            "org"        -> "whois.pir.org"
            "io"         -> "whois.nic.io"
            "vn"         -> "whois.vnnic.vn"
            "uk"         -> "whois.nic.uk"
            "de"         -> "whois.denic.de"
            "fr"         -> "whois.nic.fr"
            "jp"         -> "whois.jprs.jp"
            "au"         -> "whois.auda.org.au"
            "ca"         -> "whois.cira.ca"
            "ru"         -> "whois.tcinet.ru"
            "cn"         -> "whois.cnnic.cn"
            "br"         -> "whois.registro.br"
            "in"         -> "whois.registry.in"
            "nl"         -> "whois.domain-registry.nl"
            "eu"         -> "whois.eu"
            "app"        -> "whois.nic.google"
            "dev"        -> "whois.nic.google"
            "info"       -> "whois.afilias.net"
            "biz"        -> "whois.biz"
            "co"         -> "whois.nic.co"
            else         -> "whois.iana.org"
        }
    }

    suspend fun lookup(domain: String): WhoisInfo = withContext(Dispatchers.IO) {
        val server = whoisServerForDomain(domain)
        val raw = queryWhoisServer(server, domain)

        // If IANA redirects us to another whois server, follow it
        val redirectServer = parseField(raw, "whois:")
        val finalRaw = if (redirectServer.isNotEmpty() && redirectServer != server) {
            try {
                queryWhoisServer(redirectServer, domain)
            } catch (_: Exception) {
                raw
            }
        } else {
            raw
        }

        parseWhoisInfo(finalRaw)
    }

    private fun queryWhoisServer(server: String, domain: String): String {
        val sb = StringBuilder()
        Socket(server, 43).use { socket ->
            socket.soTimeout = 10_000
            PrintWriter(socket.getOutputStream(), true).use { writer ->
                writer.println("$domain\r\n")
            }
            BufferedReader(InputStreamReader(socket.getInputStream())).use { reader ->
                var line: String?
                while (reader.readLine().also { line = it } != null) {
                    sb.appendLine(line)
                }
            }
        }
        return sb.toString()
    }

    private fun parseWhoisInfo(raw: String): WhoisInfo {
        val registrar       = parseField(raw, "Registrar:", "registrar:")
        val created         = parseField(raw, "Creation Date:", "Created:", "created:")
        val expires         = parseField(raw, "Registry Expiry Date:", "Expiry Date:", "expires:")
        val updated         = parseField(raw, "Updated Date:", "Last Modified:", "updated:")
        val registrantOrg   = parseField(raw, "Registrant Organization:", "org:")
        val registrantCountry = parseField(raw, "Registrant Country:", "country:")

        val nameServers = raw.lines()
            .filter { line ->
                line.trimStart().startsWith("Name Server:", ignoreCase = true) ||
                line.trimStart().startsWith("nserver:", ignoreCase = true)
            }
            .mapNotNull { line ->
                line.substringAfter(':').trim().lowercase().takeIf { it.isNotEmpty() }
            }
            .distinct()

        return WhoisInfo(
            registrar         = registrar,
            created           = created,
            expires           = expires,
            updated           = updated,
            registrantOrg     = registrantOrg,
            registrantCountry = registrantCountry,
            nameServers       = nameServers,
            rawText           = raw
        )
    }

    /** Returns first non-empty value matching any of the given field labels (case-insensitive). */
    private fun parseField(text: String, vararg labels: String): String {
        for (label in labels) {
            for (line in text.lines()) {
                val trimmed = line.trimStart()
                if (trimmed.startsWith(label, ignoreCase = true)) {
                    val value = trimmed.substringAfter(':').trim()
                    if (value.isNotEmpty()) return value
                }
            }
        }
        return ""
    }
}
