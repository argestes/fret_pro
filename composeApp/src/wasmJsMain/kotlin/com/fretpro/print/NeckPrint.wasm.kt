package com.fretpro.print

import androidx.compose.ui.graphics.ImageBitmap

// A browser cannot open a raw TCP socket to the printer, so the web build hides the button.
actual val canPrintNeck: Boolean = false

actual val neckPrinterAddress: String = ""

actual suspend fun printNeck(job: NeckPrintJob, address: String): Result<Unit> =
    Result.failure(UnsupportedOperationException("Printing works in the desktop app only."))

actual fun renderNeckPreview(job: NeckPrintJob): ImageBitmap? = null
