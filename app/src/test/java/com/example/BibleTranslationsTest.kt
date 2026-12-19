package com.example

import com.example.data.BibleAssetFormat
import com.example.data.BibleTranslationsRepository
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class BibleTranslationsTest {

    private fun resolveAssetsDataDir(): File {
        val candidates = listOf(
            File("app/src/main/assets/data"),
            File("src/main/assets/data"),
            File("../app/src/main/assets/data")
        )
        return candidates.firstOrNull { it.isDirectory && File(it, "bible_catalog.json").exists() }
            ?: error("No se encontró assets/data desde ${File(".").absolutePath}")
    }

    @Test
    fun defaultVersionsOrderPlacesTnm2019AndTnm1987First() {
        val ids = BibleTranslationsRepository.DEFAULT_VERSIONS.map { it.id }
        assertEquals(
            listOf("TNM2019", "TNM1987", "RVR1960", "NVI", "RVA2015", "DHHS94", "TLA"),
            ids
        )
        assertEquals("TNM 2019", BibleTranslationsRepository.DEFAULT_VERSIONS[0].abbreviation)
        assertEquals("TNM 1987", BibleTranslationsRepository.DEFAULT_VERSIONS[1].abbreviation)
    }

    @Test
    fun tnm2019ParsesChaptersVersesAndCleansPrefixesWithoutBreakingQuantities() {
        val dataDir = resolveAssetsDataDir()
        val tnm2019File = File(dataDir, "TNM 2019.json")
        assertTrue(tnm2019File.exists())

        val gen = tnm2019File.inputStream().use {
            BibleTranslationsRepository.streamExtractBookFromStream(it, BibleAssetFormat.TNM_2019, "GEN")
        }
        assertEquals("En el principio, Dios creó los cielos y la tierra.", gen["1"]?.get("1")?.text)
        assertTrue(gen["2"]?.get("1")?.text?.startsWith("Así quedaron terminados") == true)
        // Quantity prefix like "200 hembras" in Gn 32:14 must be preserved
        assertTrue(gen["32"]?.get("14")?.text?.startsWith("200 hembras") == true)

        val cant = tnm2019File.inputStream().use {
            BibleTranslationsRepository.streamExtractBookFromStream(it, BibleAssetFormat.TNM_2019, "SNG")
        }
        assertFalse(cant["1"]?.get("1")?.text.isNullOrBlank())

        val jhn = tnm2019File.inputStream().use {
            BibleTranslationsRepository.streamExtractBookFromStream(it, BibleAssetFormat.TNM_2019, "JHN")
        }
        val jn8v12 = jhn["8"]?.get("12")?.text
        assertNotNull(jn8v12)
        assertTrue(jn8v12!!.startsWith("Entonces Jesús les habló de nuevo"))

        val rev = tnm2019File.inputStream().use {
            BibleTranslationsRepository.streamExtractBookFromStream(it, BibleAssetFormat.TNM_2019, "REV")
        }
        assertFalse(rev["1"]?.get("1")?.text.isNullOrBlank())
    }

    @Test
    fun tnm1987SplitsFlattenedChaptersHandlesDisplacedChaptersAndDoesNotOverwriteJohn1() {
        val dataDir = resolveAssetsDataDir()
        val tnm1987File = File(dataDir, "TNM 1987.json")
        assertTrue(tnm1987File.exists())

        val gen = tnm1987File.inputStream().use {
            BibleTranslationsRepository.streamExtractBookFromStream(it, BibleAssetFormat.TNM_1987, "GEN")
        }
        assertEquals("En el principio Dios creó los cielos y la tierra.", gen["1"]?.get("1")?.text)
        assertTrue(gen["1"]?.get("2")?.text?.startsWith("Ahora bien, resultaba") == true)
        assertTrue(gen["2"]?.get("1")?.text?.startsWith("Así quedaron terminados") == true)
        assertFalse(gen["50"]?.get("26")?.text.isNullOrBlank())

        // Displaced chapter (Judges 16 is stored in a second JSON chapter entry)
        val jdg = tnm1987File.inputStream().use {
            BibleTranslationsRepository.streamExtractBookFromStream(it, BibleAssetFormat.TNM_1987, "JDG")
        }
        assertTrue(jdg["16"]?.get("1")?.text?.startsWith("Una vez Sansón fue a Gaza") == true)
        assertFalse(jdg["7"]?.get("1")?.text.isNullOrBlank())

        // Displaced chapter (Isaiah 61)
        val isa = tnm1987File.inputStream().use {
            BibleTranslationsRepository.streamExtractBookFromStream(it, BibleAssetFormat.TNM_1987, "ISA")
        }
        assertTrue(isa["61"]?.get("1")?.text?.startsWith("El espíritu del Señor Soberano Jehová") == true)

        // John 1:1 must NOT be overwritten by the trailing Revelation 1:1 inside Juan
        val jhn = tnm1987File.inputStream().use {
            BibleTranslationsRepository.streamExtractBookFromStream(it, BibleAssetFormat.TNM_1987, "JHN")
        }
        assertTrue(jhn["1"]?.get("1")?.text?.startsWith("En [el] principio la Palabra era") == true)

        // Revelación 1:1–20 embedded at the end of Juan in TNM 1987.json must be recovered for REV
        val rev = tnm1987File.inputStream().use {
            BibleTranslationsRepository.streamExtractBookFromStream(it, BibleAssetFormat.TNM_1987, "REV")
        }
        assertTrue(rev["1"]?.get("1")?.text?.startsWith("Una revelación por Jesucristo") == true)
        assertTrue(rev["1"]?.get("8")?.text?.contains("Alfa y la Omega") == true)
        assertFalse(rev["1"]?.get("20")?.text.isNullOrBlank())

        // Explicit "Revelación" book entry also resolves to REV
        val syntheticRevJson = """
            {
              "books": [
                {
                  "name": "Revelación",
                  "abbreviation": "Rev",
                  "chapters": [
                    {
                      "chapter": 1,
                      "verses": [
                        {"verse": 1, "text": "1 Una revelación por Jesucristo"},
                        {"verse": 2, "text": "2 que dio testimonio"}
                      ]
                    }
                  ]
                }
              ]
            }
        """.trimIndent()
        val explicitRev = syntheticRevJson.byteInputStream().use {
            BibleTranslationsRepository.streamExtractBookFromStream(it, BibleAssetFormat.TNM_1987, "REV")
        }
        assertEquals("Una revelación por Jesucristo", explicitRev["1"]?.get("1")?.text)
        assertEquals("que dio testimonio", explicitRev["1"]?.get("2")?.text)
    }
}
