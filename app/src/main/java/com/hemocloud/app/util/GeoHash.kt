package com.hemocloud.app.util

object GeoHash {
    private const val BASE32_CHARS = "0123456789bcdefghjkmnpqrstuvwxyz"

    fun encode(lat: Double, lon: Double, precision: Int = 7): String {
        val latRange = doubleArrayOf(-90.0, 90.0)
        val lonRange = doubleArrayOf(-180.0, 180.0)

        val hash = StringBuilder()
        var isEvenBit = true
        var bitIndex = 0
        var charIndex = 0

        while (hash.length < precision) {
            if (isEvenBit) {
                val mid = (lonRange[0] + lonRange[1]) / 2.0
                if (lon >= mid) {
                    charIndex = (charIndex shl 1) or 1
                    lonRange[0] = mid
                } else {
                    charIndex = charIndex shl 1
                    lonRange[1] = mid
                }
            } else {
                val mid = (latRange[0] + latRange[1]) / 2.0
                if (lat >= mid) {
                    charIndex = (charIndex shl 1) or 1
                    latRange[0] = mid
                } else {
                    charIndex = charIndex shl 1
                    latRange[1] = mid
                }
            }
            isEvenBit = !isEvenBit

            bitIndex++
            if (bitIndex == 5) {
                hash.append(BASE32_CHARS[charIndex])
                bitIndex = 0
                charIndex = 0
            }
        }
        return hash.toString()
    }
}
