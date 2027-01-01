package com.wasterec.app.utils

import android.content.Context

object TrainingConfigStore {
    private const val PREFS_NAME = "training_config_prefs"
    private const val KEY_LEARNING_RATE = "selected_learning_rate"
    const val DEFAULT_LEARNING_RATE = 0.001f
    val AVAILABLE_LEARNING_RATES: List<Float> = listOf(0.01f, 0.001f)

    fun getLearningRate(context: Context): Float {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return prefs.getFloat(KEY_LEARNING_RATE, DEFAULT_LEARNING_RATE)
    }

    fun saveLearningRate(context: Context, learningRate: Float) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putFloat(KEY_LEARNING_RATE, learningRate).apply()
    }
}
