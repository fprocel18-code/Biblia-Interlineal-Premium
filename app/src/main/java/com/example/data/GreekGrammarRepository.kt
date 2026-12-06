package com.example.data

import android.content.Context
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.InputStreamReader

class GreekGrammarRepository(private val context: Context) {
    private val gson = Gson()
    private var cachedRules: List<GrammarRuleEntry>? = null

    suspend fun loadRules(): List<GrammarRuleEntry> = withContext(Dispatchers.IO) {
        cachedRules?.let { return@withContext it }
        try {
            context.assets.open("data/greek_grammar_rules.json").use { stream ->
                InputStreamReader(stream, Charsets.UTF_8).use { reader ->
                    val type = object : TypeToken<List<GrammarRuleEntry>>() {}.type
                    val list = gson.fromJson<List<GrammarRuleEntry>>(reader, type) ?: emptyList()
                    cachedRules = list
                    list
                }
            }
        } catch (_: Exception) {
            emptyList()
        }
    }
}
