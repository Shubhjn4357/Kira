package com.emptysol.kira.data.nfc

import android.content.Context
import org.json.JSONObject

data class NfcCardRef(
    val id: String,
    val name: String,
    val category: String,
    val standard: String,
    val freq: String,
    val memory: String,
    val security: String,
    val atqa: String,
    val sak: String,
    val aid: String,
    val notes: String
) {
    val technicalSpecs: List<Pair<String, String>>
        get() = listOf(
            "Standard" to standard,
            "Frequency" to freq,
            "Memory" to memory,
            "Security" to security,
            "ATQA" to atqa,
            "SAK" to sak,
            "AID" to aid
        ).filter { it.second.isNotBlank() }
}

object CardCatalog {
    private const val ASSET_PATH = "nfc/cards.json"

    @Volatile
    private var cache: List<NfcCardRef>? = null

    fun loadAll(context: Context): List<NfcCardRef> {
        cache?.let { return it }
        val loaded = runCatching {
            val raw = context.assets.open(ASSET_PATH).bufferedReader().use { it.readText() }
            val root = JSONObject(raw)
            val arr = root.getJSONArray("cards")
            buildList(arr.length()) {
                for (i in 0 until arr.length()) {
                    val obj = arr.getJSONObject(i)
                    add(
                        NfcCardRef(
                            id = obj.optString("id"),
                            name = obj.optString("name"),
                            category = obj.optString("category", "other"),
                            standard = obj.optString("standard"),
                            freq = obj.optString("freq"),
                            memory = obj.optString("memory"),
                            security = obj.optString("security"),
                            atqa = obj.optString("atqa"),
                            sak = obj.optString("sak"),
                            aid = obj.optString("aid"),
                            notes = obj.optString("notes")
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
        cache = loaded
        return loaded
    }

    fun categories(context: Context): List<String> =
        loadAll(context).map { it.category }.distinct().sorted()

    fun search(context: Context, query: String, category: String? = null): List<NfcCardRef> {
        val q = query.trim().lowercase()
        return loadAll(context).filter { card ->
            val matchesCat = category == null || category.equals("All", ignoreCase = true) ||
                card.category.equals(category, ignoreCase = true)
            if (!matchesCat) return@filter false
            if (q.isEmpty()) return@filter true
            listOf(
                card.name,
                card.category,
                card.standard,
                card.security,
                card.notes,
                card.atqa,
                card.sak,
                card.aid,
                card.memory,
                card.freq
            ).any { it.lowercase().contains(q) }
        }
    }
}
