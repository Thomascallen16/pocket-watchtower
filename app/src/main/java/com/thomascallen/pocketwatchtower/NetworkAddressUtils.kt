package com.thomascallen.pocketwatchtower

import java.net.Inet4Address
import java.net.Inet6Address
import java.net.InetAddress

internal fun isValidLookupName(value: String): Boolean {
    if (value.isBlank() || value.length > 253 || value.contains("://") || value.contains("/") || value.any { it.isWhitespace() }) return false
    return value.split('.').all { label ->
        label.isNotEmpty() && label.length <= 63 &&
            label.first().isLetterOrDigit() && label.last().isLetterOrDigit() &&
            label.all { it.isLetterOrDigit() || it == '-' }
    }
}

internal fun isLocalGateway(value: String): Boolean {
    val address = runCatching { InetAddress.getByName(value) }.getOrNull() ?: return false
    return when (address) {
        is Inet4Address -> {
            val bytes = address.address.map { it.toInt() and 0xff }
            when {
                bytes[0] == 10 -> true
                bytes[0] == 172 && bytes[1] in 16..31 -> true
                bytes[0] == 192 && bytes[1] == 168 -> true
                bytes[0] == 169 && bytes[1] == 254 -> true
                else -> false
            }
        }
        is Inet6Address -> {
            val bytes = address.address
            val first = bytes[0].toInt() and 0xff
            val second = bytes[1].toInt() and 0xff
            (first and 0xfe) == 0xfc || (first == 0xfe && (second and 0xc0) == 0x80)
        }
        else -> false
    }
}

internal fun gatewayUrlHost(value: String): String? {
    val address = runCatching { InetAddress.getByName(value) }.getOrNull() ?: return null
    if (!isLocalGateway(value)) return null
    return if (address is Inet6Address) "[${address.hostAddress.replace("%", "%25")}]" else address.hostAddress
}
