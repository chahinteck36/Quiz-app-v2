package com.example.data.model

import androidx.compose.ui.graphics.Color
import com.example.ui.theme.*

data class CountryFocus(
    val code: String,
    val name: String,
    val flag: String,
    val categorySubtitle: String,
    val color: Color,
    val categoryId: String
) {
    companion object {
        val ALGERIA = CountryFocus(
            code = "DZ",
            name = "الجزائر",
            flag = "🇩🇿",
            categorySubtitle = "ولايات، مدن، معالم، أكلات وتاريخ الجزائر العريق",
            color = CatAlgeria,
            categoryId = "ALGERIA"
        )

        val SAUDI = CountryFocus(
            code = "SA",
            name = "السعودية",
            flag = "🇸🇦",
            categorySubtitle = "الحرمين الشريفين، مناطق، معالم، وتاريخ المملكة",
            color = EmeraldGreen,
            categoryId = "COUNTRY_SA"
        )

        val EGYPT = CountryFocus(
            code = "EG",
            name = "مصر",
            flag = "🇪🇬",
            categorySubtitle = "الأهرامات، محافظات، النيل، فراعنة وتاريخ أم الدنيا",
            color = GoldYellow,
            categoryId = "COUNTRY_EG"
        )

        val MOROCCO = CountryFocus(
            code = "MA",
            name = "المغرب",
            flag = "🇲🇦",
            categorySubtitle = "مدن عتيقة، جبال الأطلس، قصبات وتراث مغربي أصيل",
            color = CrimsonRed,
            categoryId = "COUNTRY_MA"
        )

        val TUNISIA = CountryFocus(
            code = "TN",
            name = "تونس",
            flag = "🇹🇳",
            categorySubtitle = "قرطاج، الزيتونة، معالم ساحلية وتاريخ الخضراء",
            color = CrimsonRed,
            categoryId = "COUNTRY_TN"
        )

        val PALESTINE = CountryFocus(
            code = "PS",
            name = "فلسطين",
            flag = "🇵🇸",
            categorySubtitle = "القدس، الأقصى، مدن عريقة وتاريخ أرض الزيتون",
            color = EmeraldGreen,
            categoryId = "COUNTRY_PS"
        )

        val IRAQ = CountryFocus(
            code = "IQ",
            name = "العراق",
            flag = "🇮🇶",
            categorySubtitle = "بابل، دجلة والفرات، حضارات وتاريخ بلاد الرافدين",
            color = BrandSecondary,
            categoryId = "COUNTRY_IQ"
        )

        val UAE = CountryFocus(
            code = "AE",
            name = "الإمارات",
            flag = "🇦🇪",
            categorySubtitle = "أبراج شاهقة، إمارات سبع، معالم وتراث زايد",
            color = BrandTertiary,
            categoryId = "COUNTRY_AE"
        )

        val JORDAN = CountryFocus(
            code = "JO",
            name = "الأردن",
            flag = "🇯🇴",
            categorySubtitle = "البتراء، البحر الميت، محافظات وتاريخ النشامى",
            color = OrangeFlame,
            categoryId = "COUNTRY_JO"
        )

        val SYRIA = CountryFocus(
            code = "SY",
            name = "سوريا",
            flag = "🇸🇾",
            categorySubtitle = "دمشق، قلاع تاريخية، أقدم العواصم وحضارات الشام",
            color = CatHistory,
            categoryId = "COUNTRY_SY"
        )

        val QATAR = CountryFocus(
            code = "QA",
            name = "قطر",
            flag = "🇶🇦",
            categorySubtitle = "الدوحة، لؤلؤ، معالم وثقافة وتراث عنابي",
            color = BrandPrimary,
            categoryId = "COUNTRY_QA"
        )

        val KUWAIT = CountryFocus(
            code = "KW",
            name = "الكويت",
            flag = "🇰🇼",
            categorySubtitle = "أبراج الكويت، جزر وتاريخ ديرة الخير",
            color = CatCountries,
            categoryId = "COUNTRY_KW"
        )

        val OMAN = CountryFocus(
            code = "OM",
            name = "عُمان",
            flag = "🇴🇲",
            categorySubtitle = "قلاع، صلالة، مسقط وتاريخ سلطنة عُمان",
            color = OrangeFlame,
            categoryId = "COUNTRY_OM"
        )

        val allCountries: List<CountryFocus> = listOf(
            ALGERIA,
            SAUDI,
            EGYPT,
            MOROCCO,
            TUNISIA,
            PALESTINE,
            IRAQ,
            UAE,
            JORDAN,
            SYRIA,
            QATAR,
            KUWAIT,
            OMAN
        )

        fun fromCode(code: String?): CountryFocus {
            if (code == null) return ALGERIA
            return allCountries.find { it.code.equals(code, ignoreCase = true) } ?: ALGERIA
        }

        fun fromFlag(flag: String?): CountryFocus {
            if (flag == null) return ALGERIA
            return allCountries.find { it.flag == flag } ?: ALGERIA
        }
    }
}
