package com.example.transport.relay

import java.util.concurrent.CountDownLatch
import kotlinx.coroutines.runBlocking

/**
 * اجرای مستقل سرور رله بدون دانش «جمع‌بازی» روی هر کامپیوتر یا VPS با صفر وابستگی اضافه.
 *
 * مثال‌ها:
 * - آرگومان‌ها: `--host 0.0.0.0 --port 7443 --max-rooms 256`
 * - متغیرهای محیطی: `RELAY_HOST`, `PORT` / `RELAY_PORT`, `RELAY_MAX_ROOMS`
 */
fun main(args: Array<String>) {
    var host = System.getenv("RELAY_HOST")?.takeIf { it.isNotBlank() } ?: "0.0.0.0"
    var port = (System.getenv("PORT") ?: System.getenv("RELAY_PORT"))?.toIntOrNull() ?: 7443
    var maxRooms = System.getenv("RELAY_MAX_ROOMS")?.toIntOrNull() ?: 256

    var i = 0
    while (i < args.size) {
        when (args[i]) {
            "--host" -> if (i + 1 < args.size) {
                host = args[++i].trim()
            }
            "--port" -> if (i + 1 < args.size) {
                port = args[++i].toIntOrNull() ?: port
            }
            "--max-rooms" -> if (i + 1 < args.size) {
                maxRooms = args[++i].toIntOrNull() ?: maxRooms
            }
        }
        i++
    }

    val server = JamBaziRelayServer(
        bindHost = host,
        port = port.coerceIn(0, 65_535),
        maxRooms = maxRooms.coerceIn(1, 10_000)
    )
    val shutdownLatch = CountDownLatch(1)

    Runtime.getRuntime().addShutdownHook(
        Thread {
            runBlocking { server.stop() }
            shutdownLatch.countDown()
        }
    )

    val boundPort = runBlocking { server.start() }
    println("JamBazi zero-knowledge relay server (JBRL v${RelayProtocolCodec.PROTOCOL_VERSION}) listening on $host:$boundPort (maxRooms=$maxRooms)")
    shutdownLatch.await()
}
