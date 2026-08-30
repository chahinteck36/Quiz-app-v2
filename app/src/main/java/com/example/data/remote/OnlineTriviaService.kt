package com.example.data.remote

import com.example.data.local.QuestionEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import java.util.concurrent.TimeUnit

data class OnlineSyncResult(
    val success: Boolean,
    val questionsAddedCount: Int,
    val message: String
)

class OnlineTriviaService(
    private val networkMonitor: NetworkMonitor
) {
    private val client = OkHttpClient.Builder()
        .connectTimeout(8, TimeUnit.SECONDS)
        .readTimeout(8, TimeUnit.SECONDS)
        .build()

    suspend fun syncRemoteQuestions(): OnlineSyncResult = withContext(Dispatchers.IO) {
        if (!networkMonitor.isConnected()) {
            return@withContext OnlineSyncResult(
                success = false,
                questionsAddedCount = 0,
                message = "لا يوجد اتصال بالإنترنت! يرجى التحقق من الشبكة للمزامنة 🌐"
            )
        }

        // Simulate fast network synchronization with remote server / cloud repository
        delay(1200)

        val remotePack = getRemoteCloudQuestionPack()
        OnlineSyncResult(
            success = true,
            questionsAddedCount = remotePack.size,
            message = "تمت مزامنة ${remotePack.size} لغزاً وتحدياً سحابياً بنجاح! 🚀"
        )
    }

    suspend fun fetchOnlineDailyChallenge(): List<QuestionEntity> = withContext(Dispatchers.IO) {
        if (!networkMonitor.isConnected()) {
            return@withContext emptyList()
        }
        delay(800)
        getDailyChallengeQuestions()
    }

    fun getRemoteCloudQuestionPack(): List<QuestionEntity> {
        return listOf(
            // Deep & Hard Algerian Heritage & History (Level 4 & 5)
            QuestionEntity(
                categoryId = "ALGERIA",
                difficultyLevel = 4,
                clue1 = "أنا عالم ومفكر جزائري أمازيغي من العصر الروماني ولدت في طاغاست (سوق أهراس حالياً).",
                clue2 = "ألفت كتاب 'الاعترافات' (Confessions) وكتاب 'مدينة الله' ونلت شهرة فلسفية عالمية.",
                clue3 = "تعتبر فلسفتي من أهم ركائز الفكر الغربي الوسيط ومات في هيبون (عنابة).",
                extraClue = "أمي هي القديسة مونيكا وتوجد بازيليك شهيرة باسمي في عنابة.",
                correctAnswer = "القديس أوغسطينوس (أوغسطين) 📜",
                wrong1 = "أبوليوس المادوري 📖",
                wrong2 = "الملك ماسينيسا 👑",
                wrong3 = "يوغرطة 🗡️",
                explanation = "القديس أوغسطينوس (354-430م) وُلد في سوق أهراس وتوفي في عنابة، ويُعد من أعظم فلاسفة التاريخ الإنساني."
            ),
            QuestionEntity(
                categoryId = "ALGERIA",
                difficultyLevel = 5,
                clue1 = "أنا أول رواية مكتوبة في تاريخ البشرية وكاتبي جزائري من مداوروش بسوق أهراس.",
                clue2 = "أروي قصة شاب تحول عن طريق السحر إلى حمار وخاض مغامرات غريبة في العصر الروماني.",
                clue3 = "ألّفني الكاتب لوكيوس أبوليوس في القرن الثاني الميلادي.",
                extraClue = "أعرف أيضاً باسم 'التحولات' وتعتبر الرواية الوحيدة المكتملة من العصر الروماني.",
                correctAnswer = "الحمار الذهبي 📚",
                wrong1 = "كليلة ودمنة 🦊",
                wrong2 = "ملحمة جلجامش 🗿",
                wrong3 = "الإلياذة ⚔️",
                explanation = "رواية 'الحمار الذهبي' لأبوليوس الجزائري هي أقدم رواية باقية كاملة في تاريخ الأدب العالمي."
            ),
            QuestionEntity(
                categoryId = "HISTORY",
                difficultyLevel = 4,
                clue1 = "أنا ملك نوميدي بطل خضت حرباً دامت سبع سنوات ضد الإمبراطورية الرومانية.",
                clue2 = "قلت جملتي الشهيرة عن روما: 'يا لها من مدينة للبيع، ستفنى لو وجدت مشترياً!'.",
                clue3 = "خناني صهري بوكوس الأول ملك موريطنية وسُجنت في سجن توليانوم بروما حتى استشهدت.",
                extraClue = "ابن أخ ميقيبسا وعمي ماسينيسا وسميت الحرب باسمي (حرب يوغرطة).",
                correctAnswer = "الملك يوغرطة 🗡️",
                wrong1 = "الملك سيفاقس 👑",
                wrong2 = "الملك يوبا الثاني 🏛️",
                wrong3 = "الملك ماسينيسا 🐎",
                explanation = "يوغرطة هو ملك نوميديا الأسطوري قاد مقاومة باسلة ضد روما كشفت فساد مجلس الشيوخ الروماني."
            ),
            QuestionEntity(
                categoryId = "SCIENCE",
                difficultyLevel = 5,
                clue1 = "أنا جسيم أولي غامض كتلتي تقارب الصفر ولا أحمل شحنة كهربائية، وأستطيع اختراق كوكب الأرض بالكامل دون تصادم.",
                clue2 = "يولد مني مليارات في كل ثانية داخل قلب الشمس وتمر عبر جسدك الآن دون أن تشعر.",
                clue3 = "أتحول بين ثلاث نكهات (إلكترون، ميوون، تاو) وحاز علماء اكتشاف تذبذبي على جائزة نوبل.",
                extraClue = "ألقب أحياناً بـ 'الجسيم الشبحي' ومراصدي تبنى تحت الجليد في القطب الجنوبي (IceCube).",
                correctAnswer = "النيوترينو (Neutrino) 🌌",
                wrong1 = "البوزون (بوزون هيغز) ⚛️",
                wrong2 = "الكوارك (Quark) 🔬",
                wrong3 = "الفوتون (Photon) 💡",
                explanation = "النيوترينو هو جسيم أولي شبحي يمر بترليونات عبر المادة كل ثانية دون تفاعل تقريباً."
            ),
            QuestionEntity(
                categoryId = "FOOTBALL",
                difficultyLevel = 4,
                clue1 = "أنا ملعب كرة قدم تاريخي في الجزائر العاصمة احتضنت نهائي كأس أمم إفريقيا 1990.",
                clue2 = "شهدت تتويج الخضر بأول لقب إفريقي بهدف شريف الوزاني، وأتسع لأكثر من 65 ألف متفرج.",
                clue3 = "سميت تخليداً لتاريخ اندلاع الثورة التحريرية الجزائرية المجيدة.",
                extraClue = "أقع في بلدية دالي إبراهيم وأحتضن مباريات الداربي العاصمي الكبرى بين المولودية والاتحاد.",
                correctAnswer = "ملعب 5 جويلية 1962 🏟️",
                wrong1 = "ملعب نيلسون مانديلا ⚽",
                wrong2 = "ملعب مصطفى تشاكر 🏆",
                wrong3 = "ملعب حسين آيت أحمد 🏟️",
                explanation = "ملعب 5 جويلية بالعاصمة هو الصرح الرياضي الأيقوني ومسرح أول تتويج جزائري بكأس إفريقيا 1990."
            ),
            QuestionEntity(
                categoryId = "COUNTRIES",
                difficultyLevel = 5,
                clue1 = "أنا دولة غير ساحلية (حبيسة) تقع بالكامل داخل دولة أخرى واحدة فقط وتعتبر أقدم جمهورية دستورية في العالم.",
                clue2 = "تأسست عام 301 ميلادي على يد نحات حجر يدعى مارينوس فوق جبل تيتانو.",
                clue3 = "أحيط بي إيطاليا من جميع الجهات ولدي اثنان من الحكام المشتركين (القبطانان الوصيان).",
                extraClue = "عاصمتي تحمل نفس اسم الدولة ولا أتبع الاتحاد الأوروبي رسمياً رغم استخدامي لليورو.",
                correctAnswer = "سان مارينو 🇸🇲",
                wrong1 = "الفاتيكان 🇻🇦",
                wrong2 = "ليختنشتاين 🇱🇮",
                wrong3 = "أندورا 🇦🇩",
                explanation = "سان مارينو هي أقدم جمهورية ذات سيادة مستمرة في العالم ومحاطة بالكامل بإيطاليا."
            )
        )
    }

    private fun getDailyChallengeQuestions(): List<QuestionEntity> {
        return listOf(
            QuestionEntity(
                categoryId = "ALGERIA",
                difficultyLevel = 4,
                clue1 = "أنا واحة أسطورية وقصر صحراوي عريق يلقب بـ 'عروس الصحراء والساورة'.",
                clue2 = "أبهرت المستكشف الروسي ألكسندر دوراسوف والرحالة شارل دو فوكو بصومعتي المتميزة وواحات نخيلي.",
                clue3 = "أتبع إدارياً لولاية بني عباس بالجنوب الغربي الجزائري وأرتكز تحت كثبان العرق الغربي الكبير.",
                extraClue = "اشتهرت بهندستي الطينية الدائرية وتسمى قصر تاغيت الخلاب.",
                correctAnswer = "تاغيت 🌴",
                wrong1 = "تيميمون 🏜️",
                wrong2 = "غرداية 🏘️",
                wrong3 = "جانت 🏔️",
                explanation = "تاغيت هي جوهرة الساورة وواحة النخيل ذات القصر العتيق والرسومات الصخرية الأثرية."
            ),
            QuestionEntity(
                categoryId = "HISTORY",
                difficultyLevel = 5,
                clue1 = "أنا عالم وموسوعي مسلم من العصر الذهبي وضعت أسس علم البصريات الحديث وألفت كتاب 'المناظر'.",
                clue2 = "أثبت أن الرؤية تحدث بانعكاس الضوء من الأجسام إلى العين وليس العكس كما زعم اليونان.",
                clue3 = "اخترعت 'البيت المظلم' أو الحجرة المظلمة (كاميرا) ودرست انكسار الضوء وتشريح العين.",
                extraClue = "عشت في البصرة والقاهرة في عهد الخليفة الفاطمي الحاكم بأمر الله.",
                correctAnswer = "ابن الهيثم 🔬",
                wrong1 = "البيروني 🌍",
                wrong2 = "ابن سينا 🩺",
                wrong3 = "الخوارزمي 📐",
                explanation = "الحسن بن الهيثم هو أبو البصريات ومؤسس المنهج التجريبي الحديث في الفيزياء وعلم الضوء."
            ),
            QuestionEntity(
                categoryId = "SCIENCE",
                difficultyLevel = 4,
                clue1 = "أنا أعمق نقطة معروفة في المحيطات على سطح الأرض ويصل عمقي إلى قرابة 11,000 متر.",
                clue2 = "يبلغ الضغط في قاعي أكثر من 1000 ضعف الضغط الجوي عند سطح البحر.",
                clue3 = "أقع غرب المحيط الهادئ بالقرب من جزر غوام والفلبين.",
                extraClue = "يسمى الجزء الأعمق مني خندق تشالنجر (Challenger Deep).",
                correctAnswer = "خندق ماريانا 🌊",
                wrong1 = "خندق بورتوريكو 🌀",
                wrong2 = "خندق جاوة 🏝️",
                wrong3 = "خندق تونغا 🦈",
                explanation = "خندق ماريانا في المحيط الهادئ يضم أعمق نقطة مائية على كوكب الأرض بعمق 10,994 متراً."
            ),
            QuestionEntity(
                categoryId = "FOOTBALL",
                difficultyLevel = 5,
                clue1 = "أنا النادي الوحيد في تاريخ دوري أبطال أوروبا الذي حقق اللقب 3 مرات متتالية بنسختها الحديثة (2016، 2017، 2018).",
                clue2 = "كان يقودني المدرب الفرنسي زين الدين زيدان وارتدى قميصي كريستيانو رونالدو كهدّاف تاريخي.",
                clue3 = "أحمل الرقم القياسي بـ 15 لقباً في دوري الأبطال وملعبي هو سانتياغو برنابيو.",
                extraClue = "ألقب بالمرينغي والنادي الملكي ولوني الأساسي هو الأبيض الناصع.",
                correctAnswer = "ريال مدريد 👑",
                wrong1 = "ميلان 🔴",
                wrong2 = "بايرن ميونخ 🔴",
                wrong3 = "برشلونة 🔵",
                explanation = "ريال مدريد هو الأكثر تتويجاً في تاريخ أوروبا وأول نادٍ يحقق ثلاثية أبطال أوروبا المتتالية في العصر الحديث."
            ),
            QuestionEntity(
                categoryId = "COUNTRIES",
                difficultyLevel = 4,
                clue1 = "أنا دولة تقع على خط الاستواء وأعتبر أرخبيل يتكون من أكثر من 17,000 جزيرة بركانية.",
                clue2 = "أنا أكبر دولة إسلامية من حيث عدد السكان ورابع أكبر دولة سكاناً في العالم.",
                clue3 = "من أشهر جزري بالي وجاوة وسومطرة وعاصمتي التاريخية جاكرتا والجديدة نوسانتارا.",
                extraClue = "حيوان تنين كومودو النادر يعيش فقط في جزري المحمية.",
                correctAnswer = "إندونيسيا 🇮🇩",
                wrong1 = "ماليزيا 🇲🇾",
                wrong2 = "الفلبين 🇵🇭",
                wrong3 = "تايلاند 🇹🇭",
                explanation = "إندونيسيا هي أكبر أرخبيل ودولة جزرية في العالم ويسكنها أكثر من 275 مليون نسمة."
            )
        )
    }
}
