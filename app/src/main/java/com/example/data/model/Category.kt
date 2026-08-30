package com.example.data.model

import androidx.compose.ui.graphics.Color
import com.example.ui.theme.*

enum class GameCategory(
    val id: String,
    val defaultTitle: String,
    val defaultEmoji: String,
    val defaultSubtitle: String,
    val defaultColor: Color
) {
    ALL("ALL", "أسئلة متنوعة", "🎲", "مزيج عشوائي وشامل من جميع التصنيفات", BrandPrimaryLight),
    ALGERIA("ALGERIA", "أسئلة عن الجزائر", "🇩🇿", "ولايات، مدن، معالم، أكلات وتاريخ", CatAlgeria),
    FOOTBALL("FOOTBALL", "كرة القدم", "⚽", "أندية، نجوم، بطولات وملاعب", CatFootball),
    COUNTRIES("COUNTRIES", "دول وعواصم", "🌍", "دول، عواصم ومعالم جغرافية", CatCountries),
    ANIMALS("ANIMALS", "حيوانات", "🐯", "كائنات برية وبحرية وطيور", CatAnimals),
    CARS("CARS", "سيارات", "🚗", "ماركات وموديلات واختراعات", CatCars),
    CINEMA("CINEMA", "أفلام وشخصيات", "🎬", "سينما، أنمي وشخصيات خيالية", CatCinema),
    GENERAL("GENERAL", "معلومات عامة", "🧠", "علوم وفضاء وثقافة عامة", CatGeneral),
    HISTORY("HISTORY", "شخصيات تاريخية", "🏛️", "قادة وعلماء ومكتشفون", CatHistory);

    val title: String get() = defaultTitle
    val emoji: String get() = defaultEmoji
    val subtitle: String get() = defaultSubtitle
    val color: Color get() = defaultColor

    fun getTitle(country: CountryFocus): String = getDisplayTitle(country)
    fun getEmoji(country: CountryFocus): String = getDisplayEmoji(country)
    fun getSubtitle(country: CountryFocus): String = getDisplaySubtitle(country)
    fun getColor(country: CountryFocus): Color = getDisplayColor(country)

    fun getDisplayTitle(country: CountryFocus): String {
        return if (this == ALGERIA) {
            "أسئلة عن ${country.name}"
        } else {
            defaultTitle
        }
    }

    fun getDisplayEmoji(country: CountryFocus): String {
        return if (this == ALGERIA) {
            country.flag
        } else {
            defaultEmoji
        }
    }

    fun getDisplaySubtitle(country: CountryFocus): String {
        return if (this == ALGERIA) {
            country.categorySubtitle
        } else {
            defaultSubtitle
        }
    }

    fun getDisplayColor(country: CountryFocus): Color {
        return if (this == ALGERIA) {
            country.color
        } else {
            defaultColor
        }
    }

    companion object {
        fun fromId(id: String): GameCategory {
            return entries.find { it.id.equals(id, ignoreCase = true) } ?: ALL
        }
    }
}
