package com.alexandersv010.asvtools.feature.printers

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.alexandersv010.asvtools.R

/** Mensaje claro para cada fallo de conexión o de clave. */
@Composable
fun printerFailureText(failure: PrinterFailure): String = stringResource(
    id = when (failure) {
        PrinterFailure.INSECURE_HTTP -> R.string.printer_error_insecure_http
        PrinterFailure.TIMEOUT -> R.string.printer_error_timeout
        PrinterFailure.UNREACHABLE -> R.string.printer_error_unreachable
        PrinterFailure.TLS -> R.string.printer_error_tls
        PrinterFailure.UNAUTHORIZED -> R.string.printer_error_unauthorized
        PrinterFailure.INVALID_RESPONSE -> R.string.printer_error_invalid_response
        PrinterFailure.KEY_MISSING -> R.string.printer_error_key_missing
        PrinterFailure.KEY_UNREADABLE -> R.string.printer_error_key_unreadable
        PrinterFailure.COMMAND_FAILED -> R.string.printer_monitor_command_failed
    },
)
