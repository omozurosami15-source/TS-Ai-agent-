package com.tsagent.app

/** A small, safe calculator: + - * / %, parentheses, decimals and a leading minus. No code is run. */
object CalcEngine {
    private class Parser(private val s: String) {
        var pos = 0
        fun peek(): Char = if (pos < s.length) s[pos] else '\u0000'

        fun expr(): Double {
            var v = term()
            while (peek() == '+' || peek() == '-') { val op = s[pos++]; val r = term(); v = if (op == '+') v + r else v - r }
            return v
        }

        fun term(): Double {
            var v = factor()
            while (peek() == '*' || peek() == '/' || peek() == '%') {
                val op = s[pos++]
                val r = factor()
                v = when (op) {
                    '*' -> v * r
                    '/' -> { if (r == 0.0) throw ArithmeticException("divide by zero"); v / r }
                    else -> v % r
                }
            }
            return v
        }

        fun factor(): Double {
            if (peek() == '-') { pos++; return -factor() }
            if (peek() == '+') { pos++; return factor() }
            if (peek() == '(') {
                pos++
                val v = expr()
                if (peek() != ')') throw IllegalArgumentException("missing )")
                pos++
                return v
            }
            val start = pos
            while (pos < s.length && (s[pos].isDigit() || s[pos] == '.')) pos++
            if (start == pos) throw IllegalArgumentException("bad input")
            return s.substring(start, pos).toDouble()
        }
    }

    fun eval(src: String): Double {
        val s = src.replace("×", "*").replace("÷", "/").replace(" ", "")
        if (s.isEmpty()) throw IllegalArgumentException("empty")
        val p = Parser(s)
        val v = p.expr()
        if (p.pos != s.length) throw IllegalArgumentException("bad input")
        return v
    }

    fun format(v: Double): String {
        if (v.isNaN() || v.isInfinite()) return "Error"
        val r = Math.round(v * 1e10) / 1e10
        return if (r == Math.floor(r) && Math.abs(r) < 1e15) r.toLong().toString() else r.toString()
    }
}
