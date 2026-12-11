package org.team9410.phoneds.protocol

import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.io.File

// :protocol must stay plain Kotlin so it runs without a phone. Fails if any source file imports Android.
class NoAndroidImportsTest {
    @Test
    fun noAndroidImports() {
        val srcDir = File(System.getProperty("protocol.srcDir") ?: "src")
        val kotlinFiles = srcDir.walk().filter { it.extension == "kt" }.toList()
        assertTrue(kotlinFiles.isNotEmpty(), "No .kt files found under $srcDir")

        val badImport = Regex("""^\s*import\s+(android|androidx)\.""")
        val offenders = kotlinFiles.flatMap { file ->
            file.readLines().mapIndexedNotNull { i, line ->
                if (badImport.containsMatchIn(line)) "${file.name}:${i + 1}: ${line.trim()}" else null
            }
        }
        assertTrue(offenders.isEmpty(), "Android imports in :protocol:\n" + offenders.joinToString("\n"))
    }
}
