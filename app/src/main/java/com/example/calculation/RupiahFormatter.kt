package com.example.calculation

import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import kotlin.math.abs

object RupiahFormatter {

    private val symbols = DecimalFormatSymbols().apply {
        groupingSeparator = '.'
        decimalSeparator = ','
    }

    private val integerFormatter = DecimalFormat("#,##0", symbols)

    fun format(amountRupiah: Long, includeSign: Boolean = false): String {
        val absValue = abs(amountRupiah)
        val formattedNumber = integerFormatter.format(absValue)
        return when {
            amountRupiah < 0 -> "-Rp $formattedNumber"
            includeSign && amountRupiah > 0 -> "+Rp $formattedNumber"
            else -> "Rp $formattedNumber"
        }
    }

    fun formatCompact(amountRupiah: Long): String {
        val absVal = abs(amountRupiah)
        val prefix = if (amountRupiah < 0) "-" else ""
        return when {
            absVal >= 1_000_000_000L -> {
                val valBillion = absVal / 1_000_000_000.0
                "${prefix}Rp ${trimTrailingZero(valBillion)} M"
            }
            absVal >= 1_000_000L -> {
                val valMillion = absVal / 1_000_000.0
                "${prefix}Rp ${trimTrailingZero(valMillion)} jt"
            }
            absVal >= 1_000L -> {
                val valThousand = absVal / 1_000.0
                "${prefix}Rp ${trimTrailingZero(valThousand)} rb"
            }
            else -> "${prefix}Rp $absVal"
        }
    }

    private fun trimTrailingZero(value: Double): String {
        val rounded = (value * 10).toLong() / 10.0
        return if (rounded % 1.0 == 0.0) {
            rounded.toLong().toString()
        } else {
            rounded.toString().replace('.', ',')
        }
    }
}
