package yokai.core

import co.touchlab.kermit.LogWriter
import co.touchlab.kermit.Severity

/** Compatibility only: Oboro does not collect or transmit crash reports. */
@Deprecated("Remote crash reporting is disabled; use local diagnostics")
class CrashlyticsLogWriter : LogWriter() {
    override fun isLoggable(tag: String, severity: Severity): Boolean = false

    override fun log(severity: Severity, message: String, tag: String, throwable: Throwable?) = Unit
}
