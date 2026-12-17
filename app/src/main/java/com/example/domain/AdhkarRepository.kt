package com.example.domain

enum class DhikrCategory(val id: String, val arabicTitle: String) {
  MORNING("morning", "أذكار الصباح"),
  EVENING("evening", "أذكار المساء"),
  AFTER_PRAYER("after_prayer", "بعد الصلاة"),
  DUAS("duas", "أدعية مأثورة"),
}

data class DhikrItem(
  val id: String,
  val category: DhikrCategory,
  val text: String,
  val reference: String,
  val targetCount: Int,
)

object AdhkarRepository {
  val tasbihPhrases: List<Pair<String, Int>> = listOf(
    "سبحان الله" to 33,
    "الحمد لله" to 33,
    "الله أكبر" to 33,
    "لا إله إلا الله وحده لا شريك له" to 100,
    "أستغفر الله العظيم وأتوب إليه" to 100,
    "اللهم صل وسلم على نبينا محمد" to 100,
  )

  val items: List<DhikrItem> = listOf(
    DhikrItem(
      id = "m1",
      category = DhikrCategory.MORNING,
      text = "أَصْبَحْنَا وَأَصْبَحَ الْمُلْكُ لِلَّهِ، وَالْحَمْدُ لِلَّهِ، لاَ إِلَهَ إِلاَّ اللَّهُ وَحْدَهُ لاَ شَرِيكَ لَهُ، لَهُ الْمُلْكُ وَلَهُ الْحَمْدُ وَهُوَ عَلَى كُلِّ شَيْءٍ قَدِيرٌ.",
      reference = "أذكار الصباح - رواه مسلم",
      targetCount = 1,
    ),
    DhikrItem(
      id = "m2",
      category = DhikrCategory.MORNING,
      text = "اللَّهُمَّ بِكَ أَصْبَحْنَا، وَبِكَ أَمْسَيْنَا، وَبِكَ نَحْيَا، وَبِكَ نَمُوتُ، وَإِلَيْكَ النُّشُورُ.",
      reference = "أذكار الصباح - رواه الترمذي",
      targetCount = 1,
    ),
    DhikrItem(
      id = "m3",
      category = DhikrCategory.MORNING,
      text = "بِسْمِ اللَّهِ الَّذِي لاَ يَضُرُّ مَعَ اسْمِهِ شَيْءٌ فِي الأَرْضِ وَلاَ فِي السَّمَاءِ وَهُوَ السَّمِيعُ الْعَلِيمُ.",
      reference = "ثلاث مرات صباحاً - رواه أبو داود والترمذي",
      targetCount = 3,
    ),
    DhikrItem(
      id = "m4",
      category = DhikrCategory.MORNING,
      text = "حَسْبِيَ اللَّهُ لاَ إِلَهَ إِلاَّ هُوَ عَلَيْهِ تَوَكَّلْتُ وَهُوَ رَبُّ الْعَرْشِ الْعَظِيمِ.",
      reference = "سبع مرات - من قالها كفاه الله ما أهمه",
      targetCount = 7,
    ),
    DhikrItem(
      id = "e1",
      category = DhikrCategory.EVENING,
      text = "أَمْسَيْنَا وَأَمْسَى الْمُلْكُ لِلَّهِ، وَالْحَمْدُ لِلَّهِ، لاَ إِلَهَ إِلاَّ اللَّهُ وَحْدَهُ لاَ شَرِيكَ لَهُ، لَهُ الْمُلْكُ وَلَهُ الْحَمْدُ وَهُوَ عَلَى كُلِّ شَيْءٍ قَدِيرٌ.",
      reference = "أذكار المساء - رواه مسلم",
      targetCount = 1,
    ),
    DhikrItem(
      id = "e2",
      category = DhikrCategory.EVENING,
      text = "اللَّهُمَّ أَنْتَ رَبِّي لاَ إِلَهَ إِلاَّ أَنْتَ، خَلَقْتَنِي وَأَنَا عَبْدُكَ، وَأَنَا عَلَى عَهْدِكَ وَوَعْدِكَ مَا اسْتَطَعْتُ، أَعُوذُ بِكَ مِنْ شَرِّ مَا صَنَعْتُ، أَبُوءُ لَكَ بِنِعْمَتِكَ عَلَيَّ، وَأَبُوءُ بِذَنْبِي فَاغْفِرْ لِي فَإِنَّهُ لاَ يَغْفِرُ الذُّنُوبَ إِلاَّ أَنْتَ.",
      reference = "سيد الاستغفار - رواه البخاري",
      targetCount = 1,
    ),
    DhikrItem(
      id = "e3",
      category = DhikrCategory.EVENING,
      text = "أَعُوذُ بِكَلِمَاتِ اللَّهِ التَّامَّاتِ مِنْ شَرِّ مَا خَلَقَ.",
      reference = "ثلاث مرات مساءً - رواه مسلم",
      targetCount = 3,
    ),
    DhikrItem(
      id = "ap1",
      category = DhikrCategory.AFTER_PRAYER,
      text = "أَسْتَغْفِرُ اللَّهَ (ثَلاثاً) اللَّهُمَّ أَنْتَ السَّلاَمُ، وَمِنْكَ السَّلاَمُ، تَبَارَكْتَ يَا ذَا الْجَلاَلِ وَالإِكْرَامِ.",
      reference = "عقب السلام من الصلاة - رواه مسلم",
      targetCount = 1,
    ),
    DhikrItem(
      id = "ap2",
      category = DhikrCategory.AFTER_PRAYER,
      text = "لاَ إِلَهَ إِلاَّ اللَّهُ وَحْدَهُ لاَ شَرِيكَ لَهُ، لَهُ الْمُلْكُ وَلَهُ الْحَمْدُ وَهُوَ عَلَى كُلِّ شَيْءٍ قَدِيرٌ، اللَّهُمَّ لاَ مَانِعَ لِمَا أَعْطَيْتَ، وَلاَ مُعْطِيَ لِمَا مَنَعْتَ، وَلاَ يَنْفَعُ ذَا الْجَدِّ مِنْكَ الْجَدُّ.",
      reference = "متفق عليه",
      targetCount = 1,
    ),
    DhikrItem(
      id = "ap3",
      category = DhikrCategory.AFTER_PRAYER,
      text = "اللَّهُمَّ أَعِنِّي عَلَى ذِكْرِكَ، وَشُكْرِكَ، وَحُسْنِ عِبَادَتِكَ.",
      reference = "دبر كل صلاة - رواه أبو داود",
      targetCount = 1,
    ),
    DhikrItem(
      id = "d1",
      category = DhikrCategory.DUAS,
      text = "اللَّهُمَّ رَبَّ هَذِهِ الدَّعْوَةِ التَّامَّةِ، وَالصَّلاَةِ الْقَائِمَةِ، آتِ مُحَمَّداً الْوَسِيلَةَ وَالْفَضِيلَةَ، وَابْعَثْهُ مَقَاماً مَحْمُوداً الَّذِي وَعَدْتَهُ.",
      reference = "الدعاء بعد سماع الأذان - رواه البخاري",
      targetCount = 1,
    ),
    DhikrItem(
      id = "d2",
      category = DhikrCategory.DUAS,
      text = "رَبَّنَا آتِنَا فِي الدُّنْيَا حَسَنَةً وَفِي الآخِرَةِ حَسَنَةً وَقِنَا عَذَابَ النَّارِ.",
      reference = "سورة البقرة - الآية 201",
      targetCount = 1,
    ),
    DhikrItem(
      id = "d3",
      category = DhikrCategory.DUAS,
      text = "يَا حَيُّ يَا قَيُّومُ بِرَحْمَتِكَ أَسْتَغِيثُ أَصْلِحْ لِي شَأْنِي كُلَّهُ وَلاَ تَكِلْنِي إِلَى نَفْسِي طَرْفَةَ عَيْنٍ.",
      reference = "دعاء الكرب والاستعانة - رواه النسائي",
      targetCount = 1,
    ),
  )
}
