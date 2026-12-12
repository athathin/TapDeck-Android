package com.athathin.tapdeck.data

import android.content.Context
import android.graphics.BitmapFactory
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import java.io.File

/**
 * The buttons' pictures, kept on the phone by their key (a new key = a new picture), so the deck shows at once and also
 * while the PC is off. [images] is Compose state: a tile repaints the moment its picture arrives.
 */
class IconCache(context: Context) {
    private val folder = File(context.filesDir, "icons").apply { mkdirs() }
    val images = mutableStateMapOf<String, ImageBitmap>()

    fun has(key: String): Boolean = images.containsKey(key) || load(key) != null

    /** The picture from memory or the phone's storage, or null when it isn't here yet. */
    fun load(key: String): ImageBitmap? {
        images[key]?.let { return it }
        val file = File(folder, "$key.png")
        if (!file.exists()) return null
        val bitmap = runCatching { BitmapFactory.decodeFile(file.path)?.asImageBitmap() }.getOrNull() ?: return null
        images[key] = bitmap
        return bitmap
    }

    fun save(key: String, png: ByteArray): Boolean {
        val bitmap = BitmapFactory.decodeByteArray(png, 0, png.size)?.asImageBitmap() ?: return false
        runCatching { File(folder, "$key.png").writeBytes(png) }
        images[key] = bitmap
        return true
    }

    /** Removes the pictures no deck uses any more. */
    fun keepOnly(keys: Set<String>) {
        folder.listFiles()?.forEach { if (it.nameWithoutExtension !in keys) it.delete() }
        images.keys.filter { it !in keys }.forEach { images.remove(it) }
    }
}
