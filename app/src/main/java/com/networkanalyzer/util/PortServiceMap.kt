package com.networkanalyzer.util

object PortServiceMap {

    val services: Map<Int, String> = mapOf(
        // Well-known ports
        20 to "FTP Data",
        21 to "FTP",
        22 to "SSH",
        23 to "Telnet",
        25 to "SMTP",
        53 to "DNS",
        67 to "DHCP Server",
        68 to "DHCP Client",
        69 to "TFTP",
        80 to "HTTP",
        88 to "Kerberos",
        110 to "POP3",
        119 to "NNTP",
        123 to "NTP",
        135 to "MSRPC",
        137 to "NetBIOS Name",
        138 to "NetBIOS Datagram",
        139 to "NetBIOS Session",
        143 to "IMAP",
        161 to "SNMP",
        162 to "SNMP Trap",
        179 to "BGP",
        194 to "IRC",
        389 to "LDAP",
        443 to "HTTPS",
        445 to "SMB",
        465 to "SMTPS",
        500 to "IKE/IPsec",
        514 to "Syslog",
        515 to "LPD/LPR",
        520 to "RIP",
        587 to "SMTP Submission",
        631 to "IPP",
        636 to "LDAPS",
        989 to "FTPS Data",
        990 to "FTPS",
        993 to "IMAPS",
        995 to "POP3S",
        // Registered ports
        1080 to "SOCKS Proxy",
        1194 to "OpenVPN",
        1433 to "MSSQL",
        1521 to "Oracle DB",
        1723 to "PPTP",
        1883 to "MQTT",
        2049 to "NFS",
        2181 to "ZooKeeper",
        2375 to "Docker HTTP",
        2376 to "Docker HTTPS",
        3000 to "Dev Server",
        3306 to "MySQL",
        3389 to "RDP",
        4369 to "Erlang EPMD",
        5000 to "Flask/UPnP",
        5432 to "PostgreSQL",
        5601 to "Kibana",
        5672 to "AMQP (RabbitMQ)",
        5900 to "VNC",
        5984 to "CouchDB",
        6379 to "Redis",
        6443 to "Kubernetes API",
        7001 to "WebLogic",
        7474 to "Neo4j",
        8080 to "HTTP Alternate",
        8081 to "HTTP Alternate 2",
        8443 to "HTTPS Alternate",
        8888 to "Jupyter Notebook",
        9000 to "SonarQube/PHP-FPM",
        9092 to "Kafka",
        9200 to "Elasticsearch HTTP",
        9300 to "Elasticsearch Transport",
        9418 to "Git",
        10250 to "Kubelet API",
        11211 to "Memcached",
        15672 to "RabbitMQ Management",
        27017 to "MongoDB",
        27018 to "MongoDB Shard",
        27019 to "MongoDB Config",
        50000 to "SAP",
        50070 to "Hadoop NameNode"
    )

    /**
     * Sorted list of commonly scanned ports (top ~80).
     */
    val commonPorts: List<Int> = listOf(
        20, 21, 22, 23, 25, 53, 67, 68, 69, 80, 88, 110, 119, 123,
        135, 137, 138, 139, 143, 161, 162, 179, 389, 443, 445, 465,
        500, 514, 515, 587, 631, 636, 989, 990, 993, 995,
        1080, 1194, 1433, 1521, 1723, 1883, 2049, 2181, 2375, 2376,
        3000, 3306, 3389, 4369, 5000, 5432, 5601, 5672, 5900, 5984,
        6379, 6443, 7001, 7474, 8080, 8081, 8443, 8888,
        9000, 9092, 9200, 9300, 9418, 10250, 11211, 15672,
        27017, 27018, 27019, 50000, 50070
    ).sorted()

    /**
     * Returns the service name for a port, or "Unknown" if not found.
     */
    fun getServiceName(port: Int): String = services[port] ?: "Unknown"
}
