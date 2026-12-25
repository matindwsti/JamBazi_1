package com.example.transport.relay

/**
 * پیکربندی نقطه پایانی سرور رله آنلاین `JBRL`.
 */
data class RelayEndpointConfig(
    val host: String,
    val port: Int,
    val useTls: Boolean = true,
    val connectTimeoutMs: Int = 8_000,
    val heartbeatIntervalMs: Long = 15_000L,
    val readTimeoutMs: Int = 45_000
) {
    init {
        require(host.isNotBlank()) { "Relay host must not be blank" }
        require(port in 1..65_535) { "Relay port must be in 1..65535, got $port" }
        require(connectTimeoutMs > 0) { "connectTimeoutMs must be > 0" }
        require(heartbeatIntervalMs >= 1_000L) { "heartbeatIntervalMs must be >= 1000" }
        require(readTimeoutMs >= 500) { "readTimeoutMs must be >= 500" }
    }

    fun toUriString(): String {
        val scheme = if (useTls) "tls" else "tcp"
        return "$scheme://$host:$port"
    }

    companion object {
        const val DEFAULT_TLS_PORT: Int = 8443

        /**
         * پارس آدرس سرور رله از قالب‌های:
         * - `tls://relay.example.com:8443`
         * - `tcp://127.0.0.1:9000`
         * - `relay.example.com:8443` (پیش‌فرض `useTls = true`)
         * - `relay.example.com` (پیش‌فرض پورت `8443` و `useTls = true`)
         */
        fun parse(rawInput: String): Result<RelayEndpointConfig> = runCatching {
            val trimmed = rawInput.trim()
            require(trimmed.isNotEmpty() && trimmed.length <= 256) { "آدرس سرور رله نامعتبر است." }
            val (useTls, hostPort) = when {
                trimmed.startsWith("tls://", ignoreCase = true) -> true to trimmed.substring(6)
                trimmed.startsWith("tcp://", ignoreCase = true) -> false to trimmed.substring(6)
                trimmed.contains("://") -> throw IllegalArgumentException("پروتکل پشتیبانی‌نشده؛ از tls:// یا tcp:// استفاده کنید.")
                else -> true to trimmed
            }
            val cleaned = hostPort.trimEnd('/')
            val colonIdx = cleaned.lastIndexOf(':')
            val (host, port) = if (colonIdx > 0) {
                val h = cleaned.substring(0, colonIdx).trim()
                val p = cleaned.substring(colonIdx + 1).trim().toIntOrNull()
                    ?: throw IllegalArgumentException("پورت سرور رله عددی و معتبر نیست.")
                h to p
            } else {
                cleaned.trim() to DEFAULT_TLS_PORT
            }
            RelayEndpointConfig(host = host, port = port, useTls = useTls)
        }
    }
}
