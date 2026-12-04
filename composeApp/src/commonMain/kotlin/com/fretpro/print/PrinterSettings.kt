package com.fretpro.print

import com.fretpro.training.getTrainingPreference
import com.fretpro.training.putTrainingPreference

/** The thermal printer address the user picks in Settings, kept between app starts. */
object PrinterSettings {
    private const val AddressKey = "fret-pro.printer.address"

    /** The saved address, or [neckPrinterAddress] when the user did not save one. */
    fun loadAddress(): String =
        getTrainingPreference(AddressKey)?.takeIf { it.isNotBlank() } ?: neckPrinterAddress

    fun saveAddress(address: String) {
        putTrainingPreference(AddressKey, address.trim())
    }
}
