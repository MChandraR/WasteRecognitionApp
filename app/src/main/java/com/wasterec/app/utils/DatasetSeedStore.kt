package com.wasterec.app.utils

import android.content.Context
import kotlin.random.Random

object DatasetSeedConfig {
    // Ubah ke false sebelum push ke production untuk menyembunyikan menu seed
    // dan mengembalikan perilaku ke pure random.
    const val SHOW_SEED_SELECTOR: Boolean = true
    val AVAILABLE_SEEDS: List<Int?> = listOf(null, 42, 52, 62)
}

object DatasetSeedStore {
    private const val PREFS_NAME = "dataset_seed_prefs"
    private const val KEY_SELECTED_SEED = "selected_seed"
    private const val RANDOM_SENTINEL = -1

    fun getSavedSeed(context: Context): Int? {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val raw = prefs.getInt(KEY_SELECTED_SEED, RANDOM_SENTINEL)
        return if (raw == RANDOM_SENTINEL) null else raw
    }

    fun saveSeed(context: Context, seed: Int?) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putInt(KEY_SELECTED_SEED, seed ?: RANDOM_SENTINEL).apply()
    }

    fun getEffectiveSeed(context: Context): Int? {
        if (!DatasetSeedConfig.SHOW_SEED_SELECTOR) return null
        return getSavedSeed(context)
    }

    fun createRandom(seed: Int?): Random {
        return if (seed != null) Random(seed) else Random.Default
    }
}
