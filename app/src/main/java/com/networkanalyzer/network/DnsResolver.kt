package com.networkanalyzer.network

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.xbill.DNS.Lookup
import org.xbill.DNS.MXRecord
import org.xbill.DNS.Record
import org.xbill.DNS.SOARecord
import org.xbill.DNS.SimpleResolver
import org.xbill.DNS.TXTRecord
import org.xbill.DNS.Type
import javax.inject.Inject

data class DnsRecord(
    val type: String,
    val value: String,
    val ttl: Long
)

class DnsResolver @Inject constructor() {

    private val recordTypes = listOf(
        Type.A to "A",
        Type.AAAA to "AAAA",
        Type.MX to "MX",
        Type.NS to "NS",
        Type.CNAME to "CNAME",
        Type.TXT to "TXT",
        Type.SOA to "SOA"
    )

    suspend fun resolve(
        domain: String,
        dnsServer: String = "8.8.8.8"
    ): Map<String, List<DnsRecord>> = withContext(Dispatchers.IO) {
        val results = mutableMapOf<String, MutableList<DnsRecord>>()

        for ((typeCode, typeName) in recordTypes) {
            try {
                val lookup = Lookup(domain, typeCode)
                val resolver = SimpleResolver(dnsServer)
                resolver.setPort(53)
                lookup.setResolver(resolver)

                val records: Array<Record>? = lookup.run()
                if (records != null) {
                    val list = results.getOrPut(typeName) { mutableListOf() }
                    for (record in records) {
                        val value = formatRecord(record, typeName)
                        list.add(DnsRecord(type = typeName, value = value, ttl = record.ttl))
                    }
                }
            } catch (_: Exception) {
                // Skip record types that fail or are not found
            }
        }

        results
    }

    private fun formatRecord(record: Record, typeName: String): String {
        return when (typeName) {
            "MX" -> {
                val mx = record as MXRecord
                "${mx.priority} ${mx.target}"
            }
            "TXT" -> {
                val txt = record as TXTRecord
                txt.strings.joinToString(" ") { it.toString() }
            }
            "SOA" -> {
                val soa = record as SOARecord
                "${soa.host} ${soa.admin} serial=${soa.serial}"
            }
            else -> {
                // For A, AAAA, NS, CNAME — strip trailing dot from rdataToString
                record.rdataToString().trimEnd('.')
            }
        }
    }
}
