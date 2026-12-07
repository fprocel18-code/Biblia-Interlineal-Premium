package com.example

import com.example.data.MaculaWordAnnotation
import com.example.data.WordData
import com.example.utils.CcatParser
import com.example.utils.GrammaticalGlossary
import com.example.utils.GreekSyntaxAnalyzer
import com.example.utils.HebrewMorphParser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MorphAndGlossaryTest {

    @Test
    fun decodeCcatAndTagntMorphologyAccurately() {
        val ccatNoun = CcatParser.decodeCcatMorphToSpanish("N1 DSF")
        assertTrue(ccatNoun.contains("Sustantivo"))
        assertTrue(ccatNoun.contains("1.ª decl."))
        assertTrue(ccatNoun.contains("dativo"))
        assertTrue(ccatNoun.contains("singular"))
        assertTrue(ccatNoun.contains("femenino"))

        val ccatVerb = CcatParser.decodeCcatMorphToSpanish("VAI AAI3S")
        assertTrue(ccatVerb.contains("Verbo"))
        assertTrue(ccatVerb.contains("aoristo"))
        assertTrue(ccatVerb.contains("activa"))
        assertTrue(ccatVerb.contains("indicativo"))

        val ccatArt = CcatParser.decodeCcatMorphToSpanish("RA NSM")
        assertTrue(ccatArt.contains("Artículo determinado"))
        assertTrue(ccatArt.contains("nominativo"))

        val tagntVerb = CcatParser.decodeCcatMorphToSpanish("V-AAI-3S")
        assertTrue(tagntVerb.contains("Verbo"))
        assertTrue(tagntVerb.contains("aoristo"))
        assertTrue(tagntVerb.contains("activa"))
        assertTrue(tagntVerb.contains("indicativo"))

        val tagntParticiple = CcatParser.decodeCcatMorphToSpanish("V-PAP-NSM")
        assertTrue(tagntParticiple.contains("participio"))
        assertTrue(tagntParticiple.contains("nominativo"))
    }

    @Test
    fun glossaryProtectsTechnicalTokensDuringNormalization() {
        val input = "In case of noun and aorist for θεός (G2316) with V-AAI-3S in Jn 1:1"
        val protected = GrammaticalGlossary.protectTechnicalTokens(input)
        assertFalse(protected.maskedText.contains("θεός"))
        assertFalse(protected.maskedText.contains("G2316"))
        assertFalse(protected.maskedText.contains("V-AAI-3S"))
        assertFalse(protected.maskedText.contains("Jn 1:1"))

        val normalized = GrammaticalGlossary.applyGlossaryNormalization(protected.maskedText)
        val restored = GrammaticalGlossary.restoreTechnicalTokens(normalized, protected.placeholders)
        assertTrue(restored.contains("θεός"))
        assertTrue(restored.contains("G2316"))
        assertTrue(restored.contains("V-AAI-3S"))
        assertTrue(restored.contains("Jn 1:1"))
        assertTrue(restored.contains("aoristo"))
    }

    @Test
    fun john1_1SyntaxDistinguishesConfirmedMaculaAndContextualInference() {
        val en = WordData(id = "w1", position = 1, greekForm = "Ἐν", lemma = "ἐν", morphCode = "PREP", morphAnalysisEs = "Preposición", corpusSource = "NT")
        val arxe = WordData(id = "w2", position = 2, greekForm = "ἀρχῇ", lemma = "ἀρχή", morphCode = "N-DSF", morphAnalysisEs = "Sustantivo, dativo singular femenino", corpusSource = "NT")
        val enVerb1 = WordData(id = "w3", position = 3, greekForm = "ἦν", lemma = "εἰμί", morphCode = "V-IAI-3S", morphAnalysisEs = "Verbo, imperfecto, voz activa, indicativo, 3.ª persona singular", corpusSource = "NT")
        val ho1 = WordData(id = "w4", position = 4, greekForm = "ὁ", lemma = "ὁ", morphCode = "T-NSM", morphAnalysisEs = "Artículo determinado, nominativo singular masculino", corpusSource = "NT")
        val logos1 = WordData(id = "w5", position = 5, greekForm = "λόγος", lemma = "λόγος", morphCode = "N-NSM", morphAnalysisEs = "Sustantivo, nominativo singular masculino", corpusSource = "NT")
        val theos = WordData(id = "w15", position = 15, greekForm = "θεὸς", lemma = "θεός", morphCode = "N-NSM", morphAnalysisEs = "Sustantivo, nominativo singular masculino", corpusSource = "NT")
        val enVerb3 = WordData(id = "w16", position = 16, greekForm = "ἦν", lemma = "εἰμί", morphCode = "V-IAI-3S", morphAnalysisEs = "Verbo, imperfecto, voz activa, indicativo, 3.ª persona singular", corpusSource = "NT")
        val ho3 = WordData(id = "w17", position = 17, greekForm = "ὁ", lemma = "ὁ", morphCode = "T-NSM", morphAnalysisEs = "Artículo determinado, nominativo singular masculino", corpusSource = "NT")
        val logos3 = WordData(id = "w18", position = 18, greekForm = "λόγος", lemma = "λόγος", morphCode = "N-NSM", morphAnalysisEs = "Sustantivo, nominativo singular masculino", corpusSource = "NT")

        val clauseWords = listOf(en, arxe, enVerb1, ho1, logos1, theos, enVerb3, ho3, logos3)

        // 1. Without MACULA: clearly marked as contextual inference
        val heuristicDetail = GreekSyntaxAnalyzer.buildWordSyntaxDetail(theos, clauseWords, macula = null)
        assertTrue(heuristicDetail.isContextualInferenceOnly)
        assertTrue(heuristicDetail.contextualRole.contains("anartro", ignoreCase = true))

        // 2. With MACULA: confirmed annotation separated cleanly
        val maculaDetail = GreekSyntaxAnalyzer.buildWordSyntaxDetail(
            theos,
            clauseWords,
            macula = MaculaWordAnnotation(normalizedWord = "θεός", role = "p", louwNida = "12.1")
        )
        assertFalse(maculaDetail.isContextualInferenceOnly)
        assertEquals("Predicado nominal / atributo (MACULA)", maculaDetail.confirmedSourceRole)
        assertEquals("12.1", maculaDetail.louwNidaCode)

        // 3. Verse syntax report detects structural items with rule links
        val verseReport = GreekSyntaxAnalyzer.analyzeVerseSyntax(clauseWords)
        assertTrue(verseReport.items.isNotEmpty())
        assertTrue(verseReport.items.any { it.ruleId != null })
    }

    @Test
    fun decodeHebrewAndHgibMorphologyAccurately() {
        val wayyiqtol = HebrewMorphParser.decodeToSpanish("V-Qal-CsI-3ms")
        assertTrue(wayyiqtol.contains("Qal"))
        assertTrue(wayyiqtol.contains("Wayyiqtol"))
        assertTrue(wayyiqtol.contains("3.ª persona masculino singular"))

        val qalPerf = HebrewMorphParser.decodeToSpanish("V-Qal-P-3ms")
        assertTrue(qalPerf.contains("perfecto"))

        val dirObj = HebrewMorphParser.decodeToSpanish("DirObjM")
        assertTrue(dirObj.contains("objeto directo"))

        val constructWithSuffix = HebrewMorphParser.decodeToSpanish("N-msc | 3ms")
        assertTrue(constructWithSuffix.contains("Sustantivo"))
        assertTrue(constructWithSuffix.contains("estado constructo"))
        assertTrue(constructWithSuffix.contains("sufijo pronominal"))

        val prepB = HebrewMorphParser.decodeToSpanish("Prep-b")
        assertTrue(prepB.contains("בְּ"))

        val cjW = HebrewMorphParser.decodeToSpanish("Cj-w")
        assertTrue(cjW.contains("Conjunción"))

        val art = HebrewMorphParser.decodeToSpanish("Art")
        assertTrue(art.contains("Artículo determinado"))

        // HGIB NT morphology codes (Tense + Mood + Voice for verbs, Case + Gender + Number for nominals)
        val hgibAorIndAct = CcatParser.decodeCcatMorphToSpanish("V-AIA-3S", preferHgibOrder = true)
        assertTrue(hgibAorIndAct.contains("aoristo"))
        assertTrue(hgibAorIndAct.contains("indicativo"))
        assertTrue(hgibAorIndAct.contains("activa"))

        val hgibImperfIndAct = CcatParser.decodeCcatMorphToSpanish("V-IIA-3S", preferHgibOrder = true)
        assertTrue(hgibImperfIndAct.contains("imperfecto"))
        assertTrue(hgibImperfIndAct.contains("indicativo"))
        assertTrue(hgibImperfIndAct.contains("activa"))

        val hgibPart = CcatParser.decodeCcatMorphToSpanish("V-PPA-NMS", preferHgibOrder = true)
        assertTrue(hgibPart.contains("participio"))
        assertTrue(hgibPart.contains("nominativo"))
        assertTrue(hgibPart.contains("masculino"))
        assertTrue(hgibPart.contains("singular"))

        val hgibMedPass = CcatParser.decodeCcatMorphToSpanish("V-PIM/P-3S", preferHgibOrder = true)
        assertTrue(hgibMedPass.contains("presente"))
        assertTrue(hgibMedPass.contains("indicativo"))
        assertTrue(hgibMedPass.contains("media o pasiva"))

        val hgibPron = CcatParser.decodeCcatMorphToSpanish("PPro-GM3S", preferHgibOrder = true)
        assertTrue(hgibPron.contains("Pronombre personal"))
        assertTrue(hgibPron.contains("genitivo"))
        assertTrue(hgibPron.contains("masculino"))

        val hgibArt = CcatParser.decodeCcatMorphToSpanish("Art-NMS", preferHgibOrder = true)
        assertTrue(hgibArt.contains("Artículo determinado"))
        assertTrue(hgibArt.contains("nominativo"))
        assertTrue(hgibArt.contains("masculino"))
        assertTrue(hgibArt.contains("singular"))
    }
}
