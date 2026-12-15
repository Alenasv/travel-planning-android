package com.example.travel_planning.repository

import android.content.Context
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class InterestPreferences @Inject constructor(@ApplicationContext context: Context) {
    private val preferences = context.getSharedPreferences("interests", Context.MODE_PRIVATE)

    fun isFirstChoiceComplete(): Boolean = preferences.getBoolean("firstChoiceComplete", false)

    fun selectedInterests(): List<String> =
        preferences.getStringSet("selectedInterests", emptySet()).orEmpty().sorted()

    fun completeFirstChoice(interests: List<String>) {
        preferences.edit()
            .putStringSet("selectedInterests", interests.toSet())
            .putBoolean("firstChoiceComplete", true)
            .apply()
    }
}
