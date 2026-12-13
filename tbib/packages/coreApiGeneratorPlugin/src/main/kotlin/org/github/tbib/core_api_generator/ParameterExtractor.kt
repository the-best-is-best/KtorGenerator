package org.github.tbib.core_api_generator

object ParameterExtractor {
    fun extractParameterList(content: String, startIndex: Int): String {
        var depth = 0
        var foundStart = false
        val sb = StringBuilder()
        for (i in startIndex until content.length) {
            val c = content[i]
            if (c == '(') {
                if (!foundStart) {
                    foundStart = true
                    depth = 1
                    continue
                }
                depth++
            } else if (c == ')') {
                depth--
                if (depth == 0) {
                    break
                }
            }
            if (foundStart) {
                sb.append(c)
            }
        }
        return sb.toString()
    }
}
