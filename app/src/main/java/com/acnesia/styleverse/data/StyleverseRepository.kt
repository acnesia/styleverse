package com.acnesia.styleverse.data

import kotlinx.coroutines.flow.Flow

class StyleverseRepository(private val dao: StyleverseDao) {
    val clothing: Flow<List<ClothingEntity>> = dao.observeClothing()
    val looks: Flow<List<LookEntity>> = dao.observeLooks()

    suspend fun allClothing() = dao.allClothing()
    suspend fun allLooks() = dao.allLooks()
    suspend fun saveClothing(item: ClothingEntity) = dao.saveClothing(item)
    suspend fun deleteClothing(id: Long) = dao.deleteClothing(id)
    suspend fun setFavorite(id: Long, favorite: Boolean) = dao.setFavorite(id, favorite)
    suspend fun setLaundry(id: Long, laundry: Boolean) = dao.setLaundry(id, laundry)
    suspend fun saveLook(look: LookEntity) = dao.saveLook(look)
    suspend fun rateLook(id: Long, rating: Int) = dao.rateLook(id, rating)
    suspend fun markWorn(id: Long) {
        val now = System.currentTimeMillis()
        dao.markLookWorn(id, now)
        dao.markWorn(dao.lookById(id)?.ids().orEmpty(), now)
    }
    suspend fun deleteLook(id: Long) = dao.deleteLook(id)
}
