package com.dailydua.tracker.data

/**
 * Adhkar recited at set times, after prayer and in everyday moments. Quran passages: Tanzil
 * Uthmani text with the Saheeh International translation. Hadith wording: the common narrations,
 * with references in each source note. [Dua.repeat] is how many times each is said.
 */
object Adhkar {
    val all = listOf(
        Dua(id = "quls-3x", title = "The three Quls", tag = "Al-Ikhlas, Al-Falaq, An-Nas · ×3 each", time = TimeOfDay.ANYTIME, category = "Morning & evening adhkar", repeat = 3,
            arabic = "بِسۡمِ ٱللَّهِ ٱلرَّحۡمَٰنِ ٱلرَّحِيمِ
قُلۡ هُوَ ٱللَّهُ أَحَدٌ ٱللَّهُ ٱلصَّمَدُ لَمۡ يَلِدۡ وَلَمۡ يُولَدۡ وَلَمۡ يَكُن لَّهُۥ كُفُوًا أَحَدُۢ

بِسۡمِ ٱللَّهِ ٱلرَّحۡمَٰنِ ٱلرَّحِيمِ
قُلۡ أَعُوذُ بِرَبِّ ٱلۡفَلَقِ مِن شَرِّ مَا خَلَقَ وَمِن شَرِّ غَاسِقٍ إِذَا وَقَبَ وَمِن شَرِّ ٱلنَّفَّـٰثَٰتِ فِي ٱلۡعُقَدِ وَمِن شَرِّ حَاسِدٍ إِذَا حَسَدَ

بِسۡمِ ٱللَّهِ ٱلرَّحۡمَٰنِ ٱلرَّحِيمِ
قُلۡ أَعُوذُ بِرَبِّ ٱلنَّاسِ مَلِكِ ٱلنَّاسِ إِلَٰهِ ٱلنَّاسِ مِن شَرِّ ٱلۡوَسۡوَاسِ ٱلۡخَنَّاسِ ٱلَّذِي يُوَسۡوِسُ فِي صُدُورِ ٱلنَّاسِ مِنَ ٱلۡجِنَّةِ وَٱلنَّاسِ",
            transliteration = "Qul huwa Allahu ahadun Allahu alssamadu Lam yalid walam yooladu Walam yakun lahu kufuwan ahadun

Qul aAAoothu birabbi alfalaqi Min sharri ma khalaqa Wamin sharri ghasiqin itha waqaba Wamin sharri alnnaffathati fee alAAuqadi Wamin sharri hasidin itha hasada

Qul aAAoothu birabbi alnnasi Maliki alnnasi Ilahi alnnasi Min sharri alwaswasi alkhannasi Allathee yuwaswisu fee sudoori alnnasi Mina aljinnati wa alnnasm",
            translation = "Say, \"He is Allah, [who is] One Allah, the Eternal Refuge He neither begets nor is born Nor is there to Him any equivalent

Say, \"I seek refuge in the Lord of daybreak From the evil of that which He created And from the evil of darkness when it settles And from the evil of the blowers in knots And from the evil of an envier when he envies

Say, \"I seek refuge in the Lord of mankind The Sovereign of mankind The God of mankind From the evil of the retreating whisperer Who whispers [evil] into the breasts of mankind From among the jinn and mankind",
            source = "Quran 112, 113, 114. Recite each three times in the morning and evening: “they will suffice you against everything” (Abu Dawud 5082, Tirmidhi 3575). Arabic: Tanzil. English: Saheeh International."),
        Dua(id = "bismillah-la-yadurr", title = "Nothing can harm with His name", tag = "Bismillahil-ladhi la yadurru · ×3", time = TimeOfDay.ANYTIME, category = "Morning & evening adhkar", repeat = 3,
            arabic = "بِسْمِ اللَّهِ الَّذِي لَا يَضُرُّ مَعَ اسْمِهِ شَيْءٌ فِي الْأَرْضِ وَلَا فِي السَّمَاءِ وَهُوَ السَّمِيعُ الْعَلِيمُ",
            transliteration = "Bismillahil-ladhi la yadurru ma'asmihi shay'un fil-ardi wa la fis-sama'i wa huwas-sami'ul-'alim",
            translation = "In the name of Allah, with whose name nothing on earth or in the heaven can cause harm, and He is the All-Hearing, the All-Knowing.",
            source = "Three times in the morning and three in the evening. Abu Dawud 5088, Tirmidhi 3388."),
        Dua(id = "subhanallah-100", title = "Glory and praise to Allah", tag = "SubhanAllahi wa bihamdihi · ×100", time = TimeOfDay.ANYTIME, category = "Morning & evening adhkar", repeat = 100,
            arabic = "سُبْحَانَ اللَّهِ وَبِحَمْدِهِ",
            transliteration = "SubhanAllahi wa bihamdihi",
            translation = "Glory is to Allah and praise is to Him.",
            source = "A hundred times in the morning and in the evening. Muslim 2692."),
        Dua(id = "kalimat-tammat", title = "Refuge in Allah's perfect words", tag = "A'udhu bi-kalimatillahit-tammat · ×3", time = TimeOfDay.ANYTIME, category = "Morning & evening adhkar", repeat = 3,
            arabic = "أَعُوذُ بِكَلِمَاتِ اللَّهِ التَّامَّاتِ مِنْ شَرِّ مَا خَلَقَ",
            transliteration = "A'udhu bi-kalimatillahit-tammati min sharri ma khalaq",
            translation = "I seek refuge in the perfect words of Allah from the evil of what He has created.",
            source = "Muslim 2709. Three times in the evening: Tirmidhi 3604."),
        Dua(id = "kursi", title = "Ayat al-Kursi", tag = "Allahu la ilaha illa huwa · 2:255", time = TimeOfDay.ANYTIME, category = "Morning & evening adhkar", repeat = 1,
            arabic = "ٱللَّهُ لَآ إِلَٰهَ إِلَّا هُوَ ٱلۡحَيُّ ٱلۡقَيُّومُۚ لَا تَأۡخُذُهُۥ سِنَةࣱ وَلَا نَوۡمࣱۚ لَّهُۥ مَا فِي ٱلسَّمَٰوَٰتِ وَمَا فِي ٱلۡأَرۡضِۗ مَن ذَا ٱلَّذِي يَشۡفَعُ عِندَهُۥٓ إِلَّا بِإِذۡنِهِۦۚ يَعۡلَمُ مَا بَيۡنَ أَيۡدِيهِمۡ وَمَا خَلۡفَهُمۡۖ وَلَا يُحِيطُونَ بِشَيۡءࣲ مِّنۡ عِلۡمِهِۦٓ إِلَّا بِمَا شَآءَۚ وَسِعَ كُرۡسِيُّهُ ٱلسَّمَٰوَٰتِ وَٱلۡأَرۡضَۖ وَلَا يَـُٔودُهُۥ حِفۡظُهُمَاۚ وَهُوَ ٱلۡعَلِيُّ ٱلۡعَظِيمُ",
            transliteration = "Allahu la ilaha illa huwa alhayyu alqayyoomu la takhuthuhu sinatun wala nawmun lahu ma fee alssamawati wama fee alardi man tha allathee yashfaAAu AAindahu illa biithnihi yaAAlamu ma bayna aydeehim wama khalfahum wala yuheetoona bishayin min AAilmihi illa bima shaa wasiAAa kursiyyuhu alssamawati waalarda wala yaooduhu hifthuhuma wahuwa alAAaliyyu alAAatheemu",
            translation = "Allah - there is no deity except Him, the Ever-Living, the Sustainer of [all] existence. Neither drowsiness overtakes Him nor sleep. To Him belongs whatever is in the heavens and whatever is on the earth. Who is it that can intercede with Him except by His permission? He knows what is [presently] before them and what will be after them, and they encompass not a thing of His knowledge except for what He wills. His Kursi extends over the heavens and the earth, and their preservation tires Him not. And He is the Most High, the Most Great",
            source = "Quran 2:255. Read before sleeping (Bukhari 2311) and after each prayer (an-Nasa'i, as-Sunan al-Kubra 9928). Arabic: Tanzil. English: Saheeh International."),
        Dua(id = "astaghfirullah-3", title = "Right after the salam", tag = "Astaghfirullah · ×3", time = TimeOfDay.ANYTIME, category = "After every prayer", repeat = 3,
            arabic = "أَسْتَغْفِرُ اللَّهَ",
            transliteration = "Astaghfirullah",
            translation = "I ask Allah for forgiveness.",
            source = "Said three times when the prayer ends. Muslim 591."),
        Dua(id = "antas-salam", title = "You are Peace", tag = "Allahumma antas-salam", time = TimeOfDay.ANYTIME, category = "After every prayer", repeat = 1,
            arabic = "اللَّهُمَّ أَنْتَ السَّلَامُ وَمِنْكَ السَّلَامُ تَبَارَكْتَ يَا ذَا الْجَلَالِ وَالْإِكْرَامِ",
            transliteration = "Allahumma antas-salamu wa minkas-salamu tabarakta ya dhal-jalali wal-ikram",
            translation = "O Allah, You are Peace and from You comes peace. Blessed are You, O Owner of majesty and honour.",
            source = "Said after the three istighfar. Muslim 591."),
        Dua(id = "tasbih-33", title = "SubhanAllah", tag = "Glory be to Allah · ×33", time = TimeOfDay.ANYTIME, category = "After every prayer", repeat = 33,
            arabic = "سُبْحَانَ اللَّهِ",
            transliteration = "SubhanAllah",
            translation = "Glory be to Allah.",
            source = "Thirty-three times after each prayer. Muslim 597."),
        Dua(id = "tahmid-33", title = "Alhamdulillah", tag = "All praise is for Allah · ×33", time = TimeOfDay.ANYTIME, category = "After every prayer", repeat = 33,
            arabic = "الْحَمْدُ لِلَّهِ",
            transliteration = "Alhamdulillah",
            translation = "All praise is for Allah.",
            source = "Thirty-three times after each prayer. Muslim 597."),
        Dua(id = "takbir-33", title = "Allahu akbar", tag = "Allah is the Greatest · ×33", time = TimeOfDay.ANYTIME, category = "After every prayer", repeat = 33,
            arabic = "اللَّهُ أَكْبَرُ",
            transliteration = "Allahu akbar",
            translation = "Allah is the Greatest.",
            source = "Thirty-three times after each prayer. Muslim 597."),
        Dua(id = "tahlil-100th", title = "To complete the hundred", tag = "La ilaha illallahu wahdahu", time = TimeOfDay.ANYTIME, category = "After every prayer", repeat = 1,
            arabic = "لَا إِلَٰهَ إِلَّا اللَّهُ وَحْدَهُ لَا شَرِيكَ لَهُ، لَهُ الْمُلْكُ وَلَهُ الْحَمْدُ وَهُوَ عَلَى كُلِّ شَيْءٍ قَدِيرٌ",
            transliteration = "La ilaha illallahu wahdahu la sharika lah, lahul-mulku wa lahul-hamd, wa huwa 'ala kulli shay'in qadir",
            translation = "None has the right to be worshipped but Allah alone, without partner. His is the dominion and His is the praise, and He is over all things competent.",
            source = "Said once after the 33 of each, to make a hundred: his sins are forgiven even if they are like the foam of the sea. Muslim 597."),
        Dua(id = "fatiha", title = "Al-Fatihah", tag = "The Opening · recited in every prayer", time = TimeOfDay.ANYTIME, category = "After every prayer", repeat = 1,
            arabic = "بِسۡمِ ٱللَّهِ ٱلرَّحۡمَٰنِ ٱلرَّحِيمِ
ٱلۡحَمۡدُ لِلَّهِ رَبِّ ٱلۡعَٰلَمِينَ ٱلرَّحۡمَٰنِ ٱلرَّحِيمِ مَٰلِكِ يَوۡمِ ٱلدِّينِ إِيَّاكَ نَعۡبُدُ وَإِيَّاكَ نَسۡتَعِينُ ٱهۡدِنَا ٱلصِّرَٰطَ ٱلۡمُسۡتَقِيمَ صِرَٰطَ ٱلَّذِينَ أَنۡعَمۡتَ عَلَيۡهِمۡ غَيۡرِ ٱلۡمَغۡضُوبِ عَلَيۡهِمۡ وَلَا ٱلضَّآلِّينَ",
            transliteration = "Bismi Allahi alrrahmani alrraheemi Alhamdu lillahi rabbi alAAalameena Alrrahmani alrraheemi Maliki yawmi alddeeni Iyyaka naAAbudu waiyyaka nastaAAeenu Ihdina alssirata almustaqeema Sirata allatheena anAAamta AAalayhim ghayri almaghdoobi AAalayhim wala alddalleena",
            translation = "In the name of Allah, the Entirely Merciful, the Especially Merciful [All] praise is [due] to Allah, Lord of the worlds The Entirely Merciful, the Especially Merciful Sovereign of the Day of Recompense It is You we worship and You we ask for help Guide us to the straight path The path of those upon whom You have bestowed favor, not of those who have evoked [Your] anger or of those who are astray",
            source = "Quran 1. “There is no prayer for one who does not recite the Opening of the Book” (Bukhari 756). Arabic: Tanzil. English: Saheeh International."),
        Dua(id = "toilet-enter", title = "Entering the toilet", tag = "Allahumma inni a'udhu bika minal-khubuthi", time = TimeOfDay.ANYTIME, category = "Everyday moments", repeat = 1,
            arabic = "اللَّهُمَّ إِنِّي أَعُوذُ بِكَ مِنَ الْخُبُثِ وَالْخَبَائِثِ",
            transliteration = "Allahumma inni a'udhu bika minal-khubuthi wal-khaba'ith",
            translation = "O Allah, I seek refuge in You from the male and female devils.",
            source = "Bukhari 142, Muslim 375."),
        Dua(id = "toilet-leave", title = "Leaving the toilet", tag = "Ghufranak", time = TimeOfDay.ANYTIME, category = "Everyday moments", repeat = 1,
            arabic = "غُفْرَانَكَ",
            transliteration = "Ghufranak",
            translation = "I ask You for forgiveness.",
            source = "Abu Dawud 30, Tirmidhi 7."),
        Dua(id = "mosque-enter", title = "Entering the mosque", tag = "Allahummaf-tah li abwaba rahmatik", time = TimeOfDay.ANYTIME, category = "Everyday moments", repeat = 1,
            arabic = "اللَّهُمَّ افْتَحْ لِي أَبْوَابَ رَحْمَتِكَ",
            transliteration = "Allahummaf-tah li abwaba rahmatik",
            translation = "O Allah, open for me the gates of Your mercy.",
            source = "Muslim 713."),
        Dua(id = "mosque-leave", title = "Leaving the mosque", tag = "Allahumma inni as'aluka min fadlik", time = TimeOfDay.ANYTIME, category = "Everyday moments", repeat = 1,
            arabic = "اللَّهُمَّ إِنِّي أَسْأَلُكَ مِنْ فَضْلِكَ",
            transliteration = "Allahumma inni as'aluka min fadlik",
            translation = "O Allah, I ask You of Your bounty.",
            source = "Muslim 713."),
        Dua(id = "dressing", title = "Putting on clothes", tag = "Alhamdu lillahil-ladhi kasani", time = TimeOfDay.ANYTIME, category = "Everyday moments", repeat = 1,
            arabic = "الْحَمْدُ لِلَّهِ الَّذِي كَسَانِي هَذَا وَرَزَقَنِيهِ مِنْ غَيْرِ حَوْلٍ مِنِّي وَلَا قُوَّةٍ",
            transliteration = "Alhamdu lillahil-ladhi kasani hadha wa razaqanihi min ghayri hawlin minni wa la quwwah",
            translation = "All praise is for Allah who clothed me with this and provided it for me without any might or power from me.",
            source = "Abu Dawud 4023, graded hasan by a number of scholars."),
        Dua(id = "sneezing", title = "When someone sneezes", tag = "Alhamdulillah · Yarhamukallah", time = TimeOfDay.ANYTIME, category = "Everyday moments", repeat = 1,
            arabic = "الْحَمْدُ لِلَّهِ

يَرْحَمُكَ اللَّهُ

يَهْدِيكُمُ اللَّهُ وَيُصْلِحُ بَالَكُمْ",
            transliteration = "Alhamdulillah (the one who sneezed)

Yarhamukallah (the one who hears)

Yahdikumullahu wa yuslihu balakum (the reply)",
            translation = "All praise is for Allah.

May Allah have mercy on you.

May Allah guide you and set your affairs right.",
            source = "Bukhari 6224."),
        Dua(id = "riding", title = "Riding or setting off on a journey", tag = "Subhanal-ladhi sakhkhara lana hadha", time = TimeOfDay.ANYTIME, category = "Everyday moments", repeat = 1,
            arabic = "سُبْحَانَ الَّذِي سَخَّرَ لَنَا هَذَا وَمَا كُنَّا لَهُ مُقْرِنِينَ، وَإِنَّا إِلَى رَبِّنَا لَمُنْقَلِبُونَ",
            transliteration = "Subhanal-ladhi sakhkhara lana hadha wa ma kunna lahu muqrinin, wa inna ila rabbina lamunqalibun",
            translation = "Glory be to the One who has placed this at our service, and we could not have done it ourselves. And to our Lord we will surely return.",
            source = "Quran 43:13-14, said when mounting a ride (Muslim 1342, Abu Dawud 2602)."),
    )
}
