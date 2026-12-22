package com.family.recipefinder.data

import com.family.recipefinder.data.gemini.GeminiClient
import com.family.recipefinder.data.gemini.GeminiModel
import com.family.recipefinder.data.local.SettingDao
import com.family.recipefinder.data.local.SettingEntity
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class ModelRepository(private val client: GeminiClient, private val settings: SettingDao) {

    /** The name is stored too, so that Settings reads well offline. */
    val chosen: Flow<GeminiModel> = settings.observe(KEY).map { stored ->
        stored?.split('\n', limit = 2)?.takeIf { it.size == 2 }?.let { (id, name) -> GeminiModel(id, name) } ?: DEFAULT
    }

    suspend fun choose(model: GeminiModel) = settings.put(SettingEntity(KEY, "${model.id}\n${model.name}"))

    suspend fun available(): List<GeminiModel> = client.listModels()

    companion object {
        val DEFAULT = GeminiModel("gemini-3.5-flash-lite", "Gemini 3.5 Flash-Lite")
        private const val KEY = "model"
    }
}
