package cz.jonas.bakaplus.data.cache

import java.io.File
import java.io.FileOutputStream
import java.io.IOException

/**
 * Atomic disk cache modeled after KernelSU's FileRegistryCache.
 * Writes go to a temp file, flush + fsync, then atomically replace the target so
 * a crash or process kill never leaves corrupted/truncated JSON behind.
 */
class FileRegistryCache(private val dir: File) {

    private fun fileFor(key: String): File =
        File(dir, key.replace(UNSAFE, "_") + ".cache")

    fun read(key: String): String? {
        val file = fileFor(key)
        return if (file.isFile) file.readText(Charsets.UTF_8) else null
    }

    fun write(key: String, value: String) {
        if (!dir.isDirectory && !dir.mkdirs()) {
            throw IOException("Cannot create cache directory $dir")
        }
        val target = fileFor(key)
        val tmp = File.createTempFile(target.name + ".", ".tmp", dir)
        try {
            FileOutputStream(tmp).use { out ->
                out.write(value.toByteArray(Charsets.UTF_8))
                out.flush()
                out.fd.sync()
            }
            if (!tmp.renameTo(target)) {
                throw IOException("Failed to commit cache entry $key")
            }
        } catch (t: Throwable) {
            tmp.delete()
            throw t
        }
    }

    fun delete(key: String) {
        val file = fileFor(key)
        if (file.exists()) file.delete()
    }

    fun clearAll() {
        dir.listFiles()?.forEach { it.delete() }
    }

    private companion object {
        val UNSAFE = Regex("[^A-Za-z0-9._-]")
    }
}
