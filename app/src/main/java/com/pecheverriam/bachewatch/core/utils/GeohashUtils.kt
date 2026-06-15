package com.pecheverriam.bachewatch.core.utils

object GeohashUtils {
    private const val BASE32 = "0123456789bcdefghjkmnpqrstuvwxyz"
    private val BITS = intArrayOf(16, 8, 4, 2, 1)

    /**
     * Encodes latitude and longitude into a Base32 Geohash string of the specified precision.
     */
    fun encode(latitude: Double, longitude: Double, precision: Int = 8): String {
        val geohash = StringBuilder()
        var isEven = true
        var bit = 0
        var ch = 0

        val latRange = doubleArrayOf(-90.0, 90.0)
        val lonRange = doubleArrayOf(-180.0, 180.0)

        while (geohash.length < precision) {
            val mid: Double
            if (isEven) {
                mid = (lonRange[0] + lonRange[1]) / 2.0
                if (longitude > mid) {
                    ch = ch or BITS[bit]
                    lonRange[0] = mid
                } else {
                    lonRange[1] = mid
                }
            } else {
                mid = (latRange[0] + latRange[1]) / 2.0
                if (latitude > mid) {
                    ch = ch or BITS[bit]
                    latRange[0] = mid
                } else {
                    latRange[1] = mid
                }
            }

            isEven = !isEven
            if (bit < 4) {
                bit++
            } else {
                geohash.append(BASE32[ch])
                bit = 0
                ch = 0
            }
        }
        return geohash.toString()
    }
}
