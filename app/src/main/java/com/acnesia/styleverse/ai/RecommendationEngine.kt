package com.acnesia.styleverse.ai

import com.acnesia.styleverse.data.ClothingEntity
import kotlin.math.roundToInt

object ClothingCategories {
    val all = listOf(
        "T-shirts", "Chemises", "Pulls", "Sweats", "Vestes", "Manteaux",
        "Pantalons", "Jeans", "Shorts", "Jupes", "Robes", "Chaussures",
        "Sacs", "Bijoux", "Accessoires"
    )
    val tops = setOf("T-shirts", "Chemises", "Pulls", "Sweats")
    val bottoms = setOf("Pantalons", "Jeans", "Shorts", "Jupes")
    val layers = setOf("Vestes", "Manteaux")
    val finishing = setOf("Sacs", "Bijoux", "Accessoires")
}

data class OutfitPlan(
    val itemIds: List<Long>,
    val score: Int,
    val explanation: String
)

sealed interface OutfitResult {
    data class Ready(val plan: OutfitPlan) : OutfitResult
    data class Missing(val categories: List<String>, val message: String) : OutfitResult
    data class Invalid(val message: String) : OutfitResult
}

/** Local, deterministic fallback. It ranks the user's real clothes and never invents catalogue items. */
object RecommendationEngine {
    fun create(
        clothes: List<ClothingEntity>,
        style: String,
        occasion: String,
        avoidIds: Set<Long> = emptySet(),
        requiredItemId: Long? = null,
        preferenceWeights: Map<Long, Float> = emptyMap()
    ): OutfitResult {
        val available = clothes.filterNot { it.isLaundry }
        if (requiredItemId != null && available.none { it.id == requiredItemId }) {
            return OutfitResult.Invalid("La pièce choisie n'est plus disponible dans le dressing.")
        }

        val onePieces = available.filter { it.category == "Robes" }
        val tops = available.filter { it.category in ClothingCategories.tops }
        val bottoms = available.filter { it.category in ClothingCategories.bottoms }
        val shoes = available.filter { it.category == "Chaussures" }
        val missing = buildList {
            if (onePieces.isEmpty() && tops.isEmpty()) add("un haut ou une robe")
            if (onePieces.isEmpty() && bottoms.isEmpty()) add("un bas")
            if (shoes.isEmpty()) add("des chaussures")
        }
        if (missing.isNotEmpty()) {
            return OutfitResult.Missing(missing, "Ajoute ${missing.joinToString(" et ")} pour composer une tenue complète.")
        }

        val candidates = ArrayList<List<ClothingEntity>>()
        val shoePool = topCandidates(shoes, style, occasion, avoidIds, requiredItemId, preferenceWeights, 16)
        for (shoe in shoePool) {
            for (dress in topCandidates(onePieces, style, occasion, avoidIds, requiredItemId, preferenceWeights, 24)) {
                candidates += listOf(dress, shoe)
            }
            for (top in topCandidates(tops, style, occasion, avoidIds, requiredItemId, preferenceWeights, 24)) {
                for (bottom in topCandidates(bottoms, style, occasion, avoidIds, requiredItemId, preferenceWeights, 24)) {
                    candidates += listOf(top, bottom, shoe)
                }
            }
        }
        if (candidates.isEmpty()) return OutfitResult.Missing(emptyList(), "Je n'ai pas trouvé d'association complète avec les pièces disponibles.")

        val best = candidates.maxByOrNull { outfit ->
            score(outfit, style, occasion, preferenceWeights) + diversityAdjustment(outfit, avoidIds, requiredItemId)
        } ?: return OutfitResult.Missing(emptyList(), "Je n'ai pas trouvé d'association complète.")

        val addOns = available.filter { it.category in ClothingCategories.layers + ClothingCategories.finishing }
            .sortedByDescending { piece -> addOnScore(piece, best, style, occasion, avoidIds, preferenceWeights) }
            .take(if (style in setOf("Chic", "Élégant", "Travail", "Soirée", "Old money")) 2 else 1)
            .filter { addOnScore(it, best, style, occasion, avoidIds, preferenceWeights) > 2 }

        val requiredItem = available.firstOrNull { it.id == requiredItemId }
        val finalItems = (best + addOns + listOfNotNull(requiredItem)).distinctBy { it.id }
        val percentage = score(finalItems, style, occasion, preferenceWeights).roundToInt().coerceIn(55, 96)
        val colors = finalItems.map { it.primaryColor.trim() }.filter { it.isNotBlank() && it != "Inconnue" }.distinct()
        val colorNote = if (colors.isEmpty()) "les pièces du dressing" else colors.joinToString(", ")
        return OutfitResult.Ready(
            OutfitPlan(
                itemIds = finalItems.map { it.id },
                score = percentage,
                explanation = "J'ai retenu $colorNote pour un look ${style.lowercase()} adapté à ${occasion.lowercase()}. Le score reflète la cohérence des couleurs, du style et du niveau de formalité."
            )
        )
    }

    /** Accepts a remote result only when every identifier belongs to the current wardrobe and its shape is wearable. */
    fun validateRemote(
        ids: List<Long>,
        clothes: List<ClothingEntity>,
        style: String,
        occasion: String,
        explanation: String,
        preferenceWeights: Map<Long, Float> = emptyMap()
    ): OutfitResult {
        if (ids.isEmpty()) return OutfitResult.Invalid("Le styliste n'a pas renvoyé de pièces.")
        if (ids.size != ids.distinct().size) return OutfitResult.Invalid("Le styliste a renvoyé une pièce en double.")
        if (ids.size > 8) return OutfitResult.Invalid("Le styliste a proposé trop de pièces pour une tenue.")
        val byId = clothes.filterNot { it.isLaundry }.associateBy { it.id }
        if (ids.any { it !in byId }) return OutfitResult.Invalid("Le styliste a proposé une pièce absente ou indisponible.")
        val chosen = ids.map { byId.getValue(it) }
        val topCount = chosen.count { it.category in ClothingCategories.tops }
        val bottomCount = chosen.count { it.category in ClothingCategories.bottoms }
        val dressCount = chosen.count { it.category == "Robes" }
        val shoeCount = chosen.count { it.category == "Chaussures" }
        val invalidExtra = chosen.any {
            it.category !in ClothingCategories.tops &&
                it.category !in ClothingCategories.bottoms &&
                it.category != "Robes" &&
                it.category != "Chaussures" &&
                it.category !in ClothingCategories.layers &&
                it.category !in ClothingCategories.finishing
        }
        if (invalidExtra || shoeCount != 1 || topCount > 1 || bottomCount > 1 || dressCount > 1) {
            return OutfitResult.Invalid("Le styliste a proposé une composition incohérente. Essaie la composition hors ligne.")
        }
        if (!((dressCount == 1 && topCount == 0 && bottomCount == 0) || (dressCount == 0 && topCount == 1 && bottomCount == 1))) {
            return OutfitResult.Invalid("Une tenue doit contenir une robe, ou un haut et un bas.")
        }
        val localScore = score(chosen, style, occasion, preferenceWeights).roundToInt().coerceIn(55, 97)
        return OutfitResult.Ready(OutfitPlan(ids, localScore, explanation.trim().ifBlank { "Association proposée par ton styliste IA." }))
    }

    private fun topCandidates(
        source: List<ClothingEntity>,
        style: String,
        occasion: String,
        avoidIds: Set<Long>,
        requiredId: Long?,
        preferenceWeights: Map<Long, Float>,
        limit: Int
    ): List<ClothingEntity> {
        val now = System.currentTimeMillis()
        val targetFormality = if (style in setOf("Chic", "Élégant", "Old money") || occasion in setOf("Travail", "Rendez-vous", "Soirée")) 4 else 2
        return source.sortedWith(
            compareByDescending<ClothingEntity> { item ->
                val daysSinceWorn = if (item.lastWornEpoch <= 0L) 365L else ((now - item.lastWornEpoch).coerceAtLeast(0L) / 86_400_000L)
                (if (item.isFavorite) 7f else 0f) +
                    (if (item.id == requiredId) 100f else 0f) +
                    (if (item.id in avoidIds) -24f else 0f) +
                    (if (item.style.equals(style, ignoreCase = true)) 8f else 0f) +
                    (preferenceWeights[item.id] ?: 0f) * 5f +
                    (if (daysSinceWorn < 7L) -10f else if (daysSinceWorn < 21L) -4f else (daysSinceWorn.coerceAtMost(120L) / 20L).toFloat()) +
                    (3 - kotlin.math.abs(item.formality.coerceIn(1, 5) - targetFormality)).toFloat()
            }.thenByDescending { it.createdAt }.thenBy { it.id }
        ).take(limit)
    }

    private fun diversityAdjustment(items: List<ClothingEntity>, avoidIds: Set<Long>, requiredId: Long?): Int =
        items.sumOf { (if (it.id in avoidIds) -10 else 0) + (if (it.id == requiredId) 35 else 0) }

    private fun addOnScore(
        item: ClothingEntity,
        base: List<ClothingEntity>,
        style: String,
        occasion: String,
        avoidIds: Set<Long>,
        preferenceWeights: Map<Long, Float>
    ): Int {
        val baseFormality = base.map { it.formality }.average().toInt()
        return (if (item.isFavorite) 2 else 0) +
            (if (item.id in avoidIds) -5 else 0) +
            (if (item.style.equals(style, ignoreCase = true)) 3 else 0) +
            (if (occasion in setOf("Travail", "Rendez-vous", "Soirée") && item.category in ClothingCategories.layers) 3 else 0) +
            (preferenceWeights[item.id]?.times(3f)?.toInt() ?: 0) +
            (3 - kotlin.math.abs(baseFormality - item.formality))
    }

    private fun score(items: List<ClothingEntity>, style: String, occasion: String, preferenceWeights: Map<Long, Float>): Double {
        if (items.isEmpty()) return 0.0
        val colors = items.map { normalizeColor(it.primaryColor) }.filter { it.isNotBlank() && it != "inconnue" }
        val colorScore = if (colors.size < 2) 12.0 else {
            val pairs = colors.indices.sumOf { i -> (i + 1 until colors.size).sumOf { j -> colorPair(colors[i], colors[j]) } }
            pairs.toDouble() / (colors.size * (colors.size - 1) / 2)
        }
        val formalities = items.map { it.formality.coerceIn(1, 5) }
        val formalityScore = 100.0 - (formalities.maxOrNull()!! - formalities.minOrNull()!!) * 16.0
        val styleMatches = items.count { it.style.equals(style, ignoreCase = true) }
        val styleScore = 45.0 + 55.0 * styleMatches / items.size
        val patternedPieces = items.count {
            normalizeColor(it.pattern) !in setOf("", "uni", "solide", "uniquement", "plain", "solid")
        }
        val patternAdjustment = -(patternedPieces - 1).coerceAtLeast(0) * 10
        val seasons = items.map { normalizeColor(it.season) }
        val seasonAdjustment = if (seasons.any { "ete" in it || "printemps" in it } && seasons.any { "hiver" in it }) -14 else 0
        val occasionAdjustment = when (occasion) {
            "Travail" -> if (items.any { it.category in setOf("T-shirts", "Shorts") }) -12 else 3
            "Soirée", "Rendez-vous" -> if (items.any { it.category in setOf("Vestes", "Robes", "Chemises") }) 6 else 0
            "Sport" -> if (items.any { it.category == "Sweats" || it.name.contains("sport", true) }) 5 else 0
            else -> 0
        }
        val favorites = items.count { it.isFavorite }
        val preferenceScore = items.sumOf { preferenceWeights[it.id]?.toDouble() ?: 0.0 }.coerceIn(-18.0, 18.0)
        return (colorScore * 0.36 + formalityScore * 0.25 + styleScore * 0.29 + favorites * 2.5 + patternAdjustment + seasonAdjustment + occasionAdjustment + preferenceScore)
    }

    private fun normalizeColor(raw: String): String = raw.trim().lowercase()
        .replace("é", "e").replace("è", "e").replace("ê", "e").replace("à", "a")

    private fun colorPair(a: String, b: String): Int {
        if (a == b) return 70
        val neutral = setOf("noir", "blanc", "beige", "gris", "marine", "denim", "camel")
        if (a in neutral || b in neutral) return 91
        val warm = setOf("rouge", "orange", "jaune", "camel", "marron", "rose")
        val cool = setOf("bleu", "vert", "violet", "gris", "marine")
        if ((a in warm && b in cool) || (b in warm && a in cool)) return 67
        return 78
    }
}
