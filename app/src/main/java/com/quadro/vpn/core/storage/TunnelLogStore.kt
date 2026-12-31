    package com.quadro.vpn.core.storage

    import com.quadro.vpn.core.model.LogLevel
    import com.quadro.vpn.core.model.TunnelLogEntry
    import kotlinx.coroutines.flow.MutableStateFlow
    import kotlinx.coroutines.flow.StateFlow
    import kotlinx.coroutines.flow.asStateFlow
    import java.text.SimpleDateFormat
    import java.util.Date
    import java.util.Locale
    import java.util.concurrent.atomic.AtomicLong

    object TunnelLogStore {
        private val idGen = AtomicLong(1)
        private val sdf = SimpleDateFormat("yyyy-MM-dd HH:mm:ss.SSS", Locale.US)
        private val _logs = MutableStateFlow<List<TunnelLogEntry>>(
            listOf(
                TunnelLogEntry(
                    id = idGen.getAndIncrement(),
                    timestamp = sdf.format(Date()),
                    level = LogLevel.INFO.name,
                    tag = "QUADRO",
                    message = "QuadroCore 1.0.0 initialized. Ready for config import."
                )
            )
        )
        val logs: StateFlow<List<TunnelLogEntry>> = _logs.asStateFlow()

        fun log(level: LogLevel, tag: String, message: String) {
            if (level == LogLevel.NONE) return
            val entry = TunnelLogEntry(
                id = idGen.getAndIncrement(),
                timestamp = sdf.format(Date()),
                level = level.name,
                tag = tag,
                message = message
            )
            _logs.value = (_logs.value + entry).takeLast(1000)
        }

        fun clear() {
            _logs.value = emptyList()
        }

        fun exportAsText(): String = _logs.value.joinToString("\n") {
            "${it.timestamp} [${it.level}/${it.tag}] ${it.message}"
        }
    }
    