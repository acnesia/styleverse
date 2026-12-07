package com.acnesia.styleverse.ai

import com.acnesia.styleverse.data.ClothingEntity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class RecommendationEngineTest {
    private val closet = listOf(
        ClothingEntity(id = 1, name = "T-shirt blanc", category = "T-shirts", primaryColor = "Blanc", style = "Casual"),
        ClothingEntity(id = 2, name = "Jean bleu", category = "Jeans", primaryColor = "Denim", style = "Casual"),
        ClothingEntity(id = 3, name = "Baskets noires", category = "Chaussures", primaryColor = "Noir", style = "Casual"),
        ClothingEntity(id = 4, name = "Chemise", category = "Chemises", primaryColor = "Bleu", style = "Chic")
    )

    @Test fun localPlanOnlyUsesExistingIdsAndHasRequiredPieces() {
        val result = RecommendationEngine.create(closet, "Casual", "Quotidien") as OutfitResult.Ready
        assertTrue(result.plan.itemIds.all { id -> closet.any { it.id == id } })
        assertEquals(result.plan.itemIds.size, result.plan.itemIds.distinct().size)
        assertTrue(result.plan.itemIds.any { id -> closet.single { it.id == id }.category in ClothingCategories.tops })
        assertTrue(result.plan.itemIds.any { id -> closet.single { it.id == id }.category in ClothingCategories.bottoms })
        assertTrue(result.plan.itemIds.any { id -> closet.single { it.id == id }.category == "Chaussures" })
    }

    @Test fun unavailableItemsAreRejectedFromRemotePlans() {
        val result = RecommendationEngine.validateRemote(listOf(1, 2, 3, 900), closet, "Casual", "Quotidien", "")
        assertTrue(result is OutfitResult.Invalid)
    }

    @Test fun duplicateItemsAreRejectedFromRemotePlans() {
        val result = RecommendationEngine.validateRemote(listOf(1, 1, 2, 3), closet, "Casual", "Quotidien", "")
        assertTrue(result is OutfitResult.Invalid)
    }

    @Test fun remotePlanMustBeStructurallyComplete() {
        val result = RecommendationEngine.validateRemote(listOf(1, 3), closet, "Casual", "Quotidien", "")
        assertTrue(result is OutfitResult.Invalid)
    }

    @Test fun userCanRequireARealWardrobeItem() {
        val bag = ClothingEntity(id = 5, name = "Sac beige", category = "Sacs", primaryColor = "Beige")
        val result = RecommendationEngine.create(closet + bag, "Casual", "Quotidien", requiredItemId = 5) as OutfitResult.Ready
        assertTrue(result.plan.itemIds.contains(5))
    }

    @Test fun incompleteWardrobeReturnsActionableRequirements() {
        val result = RecommendationEngine.create(listOf(closet.first()), "Casual", "Quotidien") as OutfitResult.Missing
        assertTrue(result.categories.contains("des chaussures"))
        assertTrue(result.categories.contains("un bas"))
    }

    @Test fun endpointRejectsSecretsInQueryOrUserInfo() {
        assertTrue(endpointContainsCredential("https://example.test/v1?api_key=secret"))
        assertTrue(endpointContainsCredential("https://example.test/v1?api%5Fkey=secret"))
        assertTrue(endpointContainsCredential("https://user:password@example.test/v1"))
    }

    @Test fun endpointAcceptsCleanBaseAddress() {
        assertTrue(!endpointContainsCredential("https://example.test/v1"))
    }

    @Test fun recentPiecesAreAvoidedWhenAnotherValidLookExists() {
        val avoid = setOf(1L, 2L, 3L)
        val result = RecommendationEngine.create(closet, "Casual", "Quotidien", avoidIds = avoid) as OutfitResult.Ready
        assertTrue(result.plan.itemIds.any { it !in avoid })
    }
}
