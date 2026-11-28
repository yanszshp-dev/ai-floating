package com.example.domain.calculator

import java.math.BigDecimal
import java.math.RoundingMode
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.ln
import kotlin.math.log10
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.math.tan

/**
 * Safe recursive-descent math expression parser.
 * Evaluates strictly arithmetic and scientific expressions without code execution.
 */
object MathExpressionParser {

    sealed interface EvalResult {
        data class Success(val value: Double, val formatted: String) : EvalResult
        data class Error(val message: String) : EvalResult
    }

    fun evaluate(rawExpression: String): EvalResult {
        val cleaned = rawExpression
            .replace("×", "*")
            .replace("÷", "/")
            .replace("−", "-")
            .replace("π", "pi")
            .replace(",", ".")
            .trim()

        if (cleaned.isBlank()) {
            return EvalResult.Error("Masukkan ekspresi matematika.")
        }

        return try {
            val parser = Parser(cleaned)
            val result = parser.parseExpression()
            if (parser.hasRemaining()) {
                return EvalResult.Error("Karakter tidak dikenal pada posisi ${parser.pos + 1}.")
            }
            if (result.isNaN() || result.isInfinite()) {
                return EvalResult.Error("Hasil tidak terdefinisi secara matematis.")
            }
            EvalResult.Success(result, formatNumber(result))
        } catch (e: IllegalArgumentException) {
            EvalResult.Error(e.message ?: "Ekspresi tidak valid.")
        } catch (_: Exception) {
            EvalResult.Error("Format ekspresi tidak valid.")
        }
    }

    fun formatNumber(value: Double): String {
        if (abs(value) < 1e-12) return "0"
        val bd = BigDecimal.valueOf(value)
            .setScale(10, RoundingMode.HALF_UP)
            .stripTrailingZeros()
        return bd.toPlainString()
    }

    private class Parser(private val input: String) {
        var pos: Int = 0
        private var currentChar: Int = if (input.isNotEmpty()) input[0].code else -1

        private fun nextChar() {
            pos++
            currentChar = if (pos < input.length) input[pos].code else -1
        }

        private fun skipWhitespace() {
            while (currentChar == ' '.code || currentChar == '\t'.code || currentChar == '\n'.code) {
                nextChar()
            }
        }

        private fun eat(charToEat: Int): Boolean {
            skipWhitespace()
            if (currentChar == charToEat) {
                nextChar()
                return true
            }
            return false
        }

        fun hasRemaining(): Boolean {
            skipWhitespace()
            return currentChar != -1
        }

        fun parseExpression(): Double {
            var x = parseTerm()
            while (true) {
                when {
                    eat('+'.code) -> x += parseTerm()
                    eat('-'.code) -> x -= parseTerm()
                    else -> return x
                }
            }
        }

        private fun parseTerm(): Double {
            var x = parseFactor()
            while (true) {
                when {
                    eat('*'.code) -> x *= parseFactor()
                    eat('/'.code) -> {
                        val divisor = parseFactor()
                        if (abs(divisor) < 1e-15) {
                            throw IllegalArgumentException("Pembagian dengan nol tidak diizinkan.")
                        }
                        x /= divisor
                    }
                    eat('%'.code) -> {
                        val mod = parseFactor()
                        if (abs(mod) < 1e-15) {
                            throw IllegalArgumentException("Modulo dengan nol tidak diizinkan.")
                        }
                        x %= mod
                    }
                    else -> return x
                }
            }
        }

        private fun parseFactor(): Double {
            if (eat('+'.code)) return parseFactor()
            if (eat('-'.code)) return -parseFactor()

            var x: Double
            skipWhitespace()
            val startPos = pos

            if (eat('('.code)) {
                x = parseExpression()
                if (!eat(')'.code)) {
                    throw IllegalArgumentException("Tanda kurung tidak seimbang.")
                }
            } else if ((currentChar in '0'.code..'9'.code) || currentChar == '.'.code) {
                var dotCount = 0
                while ((currentChar in '0'.code..'9'.code) || currentChar == '.'.code) {
                    if (currentChar == '.'.code) dotCount++
                    if (dotCount > 1) throw IllegalArgumentException("Format angka desimal tidak valid.")
                    nextChar()
                }
                val token = input.substring(startPos, pos)
                x = token.toDoubleOrNull() ?: throw IllegalArgumentException("Angka tidak valid: $token")
            } else if (currentChar in 'a'.code..'z'.code || currentChar in 'A'.code..'Z'.code) {
                while (currentChar in 'a'.code..'z'.code || currentChar in 'A'.code..'Z'.code) {
                    nextChar()
                }
                val ident = input.substring(startPos, pos).lowercase()
                x = when (ident) {
                    "pi" -> PI
                    "e" -> kotlin.math.E
                    else -> {
                        val arg = if (eat('('.code)) {
                            val inner = parseExpression()
                            if (!eat(')'.code)) {
                                throw IllegalArgumentException("Kurung fungsi '$ident' belum ditutup.")
                            }
                            inner
                        } else {
                            parseFactor()
                        }
                        when (ident) {
                            "sqrt" -> {
                                if (arg < 0) throw IllegalArgumentException("Akar kuadrat bilangan negatif tidak valid.")
                                sqrt(arg)
                            }
                            "sin" -> sin(Math.toRadians(arg))
                            "cos" -> cos(Math.toRadians(arg))
                            "tan" -> tan(Math.toRadians(arg))
                            "log" -> {
                                if (arg <= 0) throw IllegalArgumentException("Logaritma membutuhkan nilai > 0.")
                                log10(arg)
                            }
                            "ln" -> {
                                if (arg <= 0) throw IllegalArgumentException("Ln membutuhkan nilai > 0.")
                                ln(arg)
                            }
                            "abs" -> abs(arg)
                            else -> throw IllegalArgumentException("Fungsi tidak dikenal: $ident")
                        }
                    }
                }
            } else {
                throw IllegalArgumentException("Sintaks tidak valid di posisi ${pos + 1}.")
            }

            if (eat('^'.code)) {
                x = x.pow(parseFactor())
            }
            return x
        }
    }
}
