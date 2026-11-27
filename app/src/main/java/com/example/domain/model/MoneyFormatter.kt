package com.example.domain.model

import java.math.BigDecimal
import java.math.RoundingMode
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object MoneyFormatter {

    private val latinSymbols = DecimalFormatSymbols(Locale.US).apply {
        groupingSeparator = ','
        decimalSeparator = '.'
    }

    /**
     * Normalizes Arabic-Indic digits and decimal marks, validates strictly positive (> 0),
     * and scales to the currency's allowed decimal places without rounding loss.
     */
    fun parsePositiveAmount(rawInput: String, maxDecimalPlaces: Int): BigDecimal? {
        val normalized = normalizeNumberInput(rawInput)
        if (normalized.isEmpty()) return null
        val parsed = normalized.toBigDecimalOrNull() ?: return null
        if (parsed.compareTo(BigDecimal.ZERO) <= 0) return null

        val stripped = parsed.stripTrailingZeros()
        val effectiveScale = maxOf(0, stripped.scale())
        if (effectiveScale > maxDecimalPlaces) {
            return null
        }
        return parsed.setScale(maxDecimalPlaces, RoundingMode.UNNECESSARY)
    }

    fun normalizeNumberInput(input: String): String {
        val sb = StringBuilder()
        for (ch in input.trim()) {
            when (ch) {
                in '0'..'9' -> sb.append(ch)
                in '\u0660'..'\u0669' -> sb.append(('0'.code + (ch.code - '\u0660'.code)).toChar())
                in '\u06F0'..'\u06F9' -> sb.append(('0'.code + (ch.code - '\u06F0'.code)).toChar())
                '.', '٫' -> sb.append('.')
                ',', '٬', ' ', '_' -> Unit // ignore thousands separators or spaces
                else -> sb.append(ch)
            }
        }
        return sb.toString()
    }

    fun formatAmount(amount: BigDecimal, decimalPlaces: Int): String {
        val hasFraction = amount.stripTrailingZeros().scale() > 0
        val pattern = if (!hasFraction || decimalPlaces == 0) {
            "#,##0"
        } else {
            val decimals = "0".repeat(decimalPlaces.coerceIn(1, 6))
            "#,##0.$decimals"
        }
        val df = DecimalFormat(pattern, latinSymbols)
        df.roundingMode = RoundingMode.HALF_UP
        return df.format(amount)
    }

    fun formatAmount(amountExact: String, decimalPlaces: Int): String {
        val bd = amountExact.toBigDecimalOrNull() ?: BigDecimal.ZERO
        return formatAmount(bd, decimalPlaces)
    }

    /**
     * Wraps formatted numeric + currency code inside Unicode LTR isolate characters
     * so mixed Arabic RTL sentences never invert currency codes or commas.
     */
    fun formatIsolatedAmountWithCode(
        amount: BigDecimal,
        decimalPlaces: Int,
        code: String
    ): String {
        val num = formatAmount(amount, decimalPlaces)
        return "\u2066$num $code\u2069"
    }

    fun formatIsolatedAmountWithCode(
        amountExact: String,
        decimalPlaces: Int,
        code: String
    ): String {
        val bd = amountExact.toBigDecimalOrNull() ?: BigDecimal.ZERO
        return formatIsolatedAmountWithCode(bd, decimalPlaces, code)
    }

    fun formatEditableAmount(amountExact: String): String {
        val bd = amountExact.toBigDecimalOrNull() ?: return amountExact
        val stripped = bd.stripTrailingZeros()
        return if (stripped.scale() <= 0) {
            stripped.toPlainString()
        } else {
            bd.toPlainString()
        }
    }

    fun formatDate(epochMillis: Long): String {
        val sdf = SimpleDateFormat("yyyy/MM/dd", Locale.US)
        return "\u2066${sdf.format(Date(epochMillis))}\u2069"
    }

    fun formatDateTime(epochMillis: Long): String {
        val sdf = SimpleDateFormat("yyyy/MM/dd • HH:mm", Locale.US)
        return "\u2066${sdf.format(Date(epochMillis))}\u2069"
    }

    fun formatFileSize(bytes: Long): String {
        return when {
            bytes < 1024L -> "\u2066$bytes B\u2069"
            bytes < 1024L * 1024L -> "\u2066${String.format(Locale.US, "%.1f KB", bytes / 1024.0)}\u2069"
            else -> "\u2066${String.format(Locale.US, "%.2f MB", bytes / (1024.0 * 1024.0))}\u2069"
        }
    }
}
