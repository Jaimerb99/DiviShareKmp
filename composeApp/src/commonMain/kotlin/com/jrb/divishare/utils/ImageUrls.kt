package com.jrb.divishare.utils

private const val UPLOAD_SEGMENT = "/upload/"

/**
 * Asks Cloudinary for a small square version of a picture, so lists do not download the full image.
 * Any other URL is returned unchanged.
 */
fun thumbnailUrl(url: String, sizePx: Int): String {
    val index = url.indexOf(UPLOAD_SEGMENT)
    if (index < 0 || !url.contains("cloudinary.com")) return url
    val transformation = "w_$sizePx,h_$sizePx,c_fill,g_face,f_auto,q_auto"
    return url.substring(0, index + UPLOAD_SEGMENT.length) + transformation + "/" + url.substring(index + UPLOAD_SEGMENT.length)
}
