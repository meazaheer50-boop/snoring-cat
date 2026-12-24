"""Writes LifeDuas.kt. The Arabic is cut word for word from the hadith collections, never typed.

Collections: https://github.com/fawazahmed0/hadith-api (editions/ara-<book>.min.json), saved in one folder.
Run: python3 tools/build_duas.py <folder>
Each piece is (book, hadith number, first words, last words); the words only mark where to cut.
"""
import json, re, sys
SRC, OUT = sys.argv[1], sys.argv[2] if len(sys.argv) > 2 else "app/src/main/java/com/dailydua/tracker/data/LifeDuas.kt"

def skel(w):
    w = re.sub(r"[\u0610-\u061A\u064B-\u065F\u0670\u06D6-\u06ED\u0640\u200c-\u200f]", "", w)
    for a in "ٱأإآ": w = w.replace(a, "ا")
    w = w.replace("ى", "ي").replace("ة", "ه").replace("ؤ", "و").replace("ئ", "ي").replace("ء", "")
    return re.sub(r"[^\u0621-\u064A]", "", w)

books = {}
def cut(book, no, first, last):
    if book == "hisn" and book not in books:  # Hisnul Muslim: github.com/wafaaelmaandy/Hisn-Muslim-Json
        d = json.load(open(f"{SRC}/Hisn-Muslim-Json/husn_en.json", encoding="utf-8-sig"))["English"]
        books[book] = [{"hadithnumber": t["ID"], "text": t.get("ARABIC_TEXT", "")} for s in d for t in s["TEXT"]]
    if book not in books: books[book] = json.load(open(f"{SRC}/ara-{book}.json", encoding="utf-8"))["hadiths"]
    for h in books[book]:
        if str(h.get("arabicnumber") or h["hadithnumber"]) != str(no): continue
        toks = [t for t in h["text"].split() if skel(t)]
        s = [skel(t) for t in toks]; a = [skel(t) for t in first.split()]; b = [skel(t) for t in last.split()]
        for i in range(len(s)):
            if s[i:i+len(a)] == a:
                for j in range(i, len(s)):
                    if s[j:j+len(b)] == b:
                        t = " ".join(toks[i:j+len(b)])
                        t = re.sub(r"[()\u200e\u200f\"“”‏ـ]", "", t)
                        return re.sub(r"[\s،.]+$", "", re.sub(r"\s+", " ", t))
    raise SystemExit(f"not found: {book} {no} {first} … {last}")

PR, EV, ME, IL, WE, RA, SU = ("Adhan, wudu & prayer", "Everyday moments", "Morning & evening adhkar", "Illness & loss",
                             "Rain, wind & storms", "Ramadan", "Success & guidance")
D = [
 ("asbahna", "Reaching the morning and evening", "Allahumma bika asbahna", ME, 1,
  [("abudawud",5068,"اللهم بك اصبحنا","واليك النشور"),("ibnmajah",3868,"اللهم بك امسينا","واليك المصير")],
  "Morning: Allahumma bika asbahna wa bika amsayna, wa bika nahya wa bika namutu wa ilaykan-nushur\n\nEvening: Allahumma bika amsayna wa bika asbahna, wa bika nahya wa bika namutu wa ilaykal-masir",
  "Morning: O Allah, by You we reach the morning and by You we reach the evening, by You we live and by You we die, and to You is the resurrection.\n\nEvening: O Allah, by You we reach the evening and by You we reach the morning, by You we live and by You we die, and to You is the final return.",
  "The first is for the morning (Abu Dawud 5068), the second for the evening (Ibn Majah 3868)."),
 ("raditu", "Pleased with Allah as Lord", "Raditu billahi rabba · ×3", ME, 3,
  [("ibnmajah",3870,"رضيت بالله ربا","نبيا")],
  "Raditu billahi rabban, wa bil-islami dinan, wa bi-Muhammadin nabiyya",
  "I am pleased with Allah as my Lord, with Islam as my religion and with Muhammad as my Prophet.",
  "Morning and evening. Ibn Majah 3870; similar in Abu Dawud 5072 and Tirmidhi 3389. Scholars differ on its grade. Hisnul Muslim gives it three times."),
 ("adhan-after", "After the adhan", "Allahumma rabba hadhihid-da'watit-tammah", PR, 1,
  [("bukhari",614,"اللهم رب هذه الدعوه","الذي وعدته")],
  "Allahumma rabba hadhihid-da'watit-tammah, was-salatil-qa'imah, ati Muhammadanil-wasilata wal-fadilah, wab'ath-hu maqaman mahmudanil-ladhi wa'adtah",
  "O Allah, Lord of this perfect call and of the prayer about to be established, grant Muhammad the wasilah and the high rank, and raise him to the praised station You promised him.",
  "Bukhari 614. While the adhan is called, repeat what you hear, and at “Hayya 'alas-salah” and “Hayya 'alal-falah” say “La hawla wa la quwwata illa billah” (Muslim 385). Then send salawat before this dua (Muslim 384)."),
 ("wudu-before", "Before wudu", "Bismillah", PR, 1,
  [("abudawud",5095,"بسم الله","الله")],
  "Bismillah", "In the name of Allah.",
  "Mentioning Allah's name at the start of wudu: Abu Dawud 101."),
 ("wudu-after", "After wudu", "Ashhadu an la ilaha illallah", PR, 1,
  [("tirmidhi",55,"اشهد ان لا اله","من المتطهرين")],
  "Ashhadu an la ilaha illallahu wahdahu la sharika lah, wa ashhadu anna Muhammadan 'abduhu wa rasuluh. Allahummaj-'alni minat-tawwabina waj-'alni minal-mutatahhirin",
  "I bear witness that none has the right to be worshipped but Allah alone, without partner, and I bear witness that Muhammad is His servant and Messenger. O Allah, make me one of those who often repent and one of those who purify themselves.",
  "The testimony after wudu is in Muslim 234. The second sentence is added in Tirmidhi 55."),
 ("salah-opening", "Opening the prayer", "Subhanakallahumma wa bihamdik", PR, 1,
  [("abudawud",775,"سبحانك اللهم وبحمدك","ولا اله غيرك")],
  "Subhanakallahumma wa bihamdika, wa tabarakasmuka, wa ta'ala jadduka, wa la ilaha ghayruk",
  "Glory and praise be to You, O Allah. Blessed is Your name, exalted is Your majesty, and none has the right to be worshipped but You.",
  "After the first takbir, before Al-Fatihah. Abu Dawud 775, Tirmidhi 243."),
 ("ruku", "In ruku (bowing)", "Subhana rabbiyal-'azim · ×3", PR, 3,
  [("muslim",772,"سبحان ربي العظيم","العظيم")],
  "Subhana rabbiyal-'azim", "Glory be to my Lord, the Magnificent.",
  "Muslim 772. Scholars recommend saying it at least three times."),
 ("rising-ruku", "Rising from ruku", "Sami'allahu liman hamidah", PR, 1,
  [("bukhari",799,"سمع الله لمن حمده","حمده"),("bukhari",799,"ربنا ولك الحمد","مباركا فيه")],
  "Sami'allahu liman hamidah\n\nRabbana wa lakal-hamd, hamdan kathiran tayyiban mubarakan fih",
  "Allah hears the one who praises Him.\n\nOur Lord, praise is Yours: abundant, good and blessed praise.",
  "The first while rising, the second once standing. Bukhari 799."),
 ("sujud", "In sujud (prostration)", "Subhana rabbiyal-a'la · ×3", PR, 3,
  [("muslim",772,"سبحان ربي الاعلي","الاعلي")],
  "Subhana rabbiyal-a'la", "Glory be to my Lord, the Most High.",
  "Muslim 772. Scholars recommend saying it at least three times."),
 ("between-sujud", "Between the two sujud", "Rabbighfir li", PR, 1,
  [("abudawud",874,"رب اغفر لي","لي رب اغفر لي")],
  "Rabbighfir li, rabbighfir li", "My Lord, forgive me. My Lord, forgive me.",
  "Abu Dawud 874."),
 ("tashahhud", "Tashahhud", "At-tahiyyatu lillah", PR, 1,
  [("bukhari",831,"التحيات لله","عباد الله الصالحين"),("bukhari",831,"اشهد ان لا اله","عبده ورسوله")],
  "At-tahiyyatu lillahi was-salawatu wat-tayyibat. As-salamu 'alayka ayyuhan-nabiyyu wa rahmatullahi wa barakatuh. As-salamu 'alayna wa 'ala 'ibadillahis-salihin\n\nAshhadu an la ilaha illallah, wa ashhadu anna Muhammadan 'abduhu wa rasuluh",
  "All greetings, prayers and good things are for Allah. Peace be upon you, O Prophet, and the mercy of Allah and His blessings. Peace be upon us and upon the righteous servants of Allah.\n\nI bear witness that none has the right to be worshipped but Allah, and I bear witness that Muhammad is His servant and Messenger.",
  "Said sitting in the prayer. Bukhari 831. Other authentic wordings exist, so keep to the one you were taught."),
 ("salat-ibrahim", "Salat Ibrahim", "Allahumma salli 'ala Muhammad", PR, 1,
  [("bukhari",3370,"اللهم صل علي محمد","حميد مجيد"),("bukhari",3370,"اللهم بارك علي محمد","حميد مجيد")],
  "Allahumma salli 'ala Muhammadin wa 'ala ali Muhammad, kama sallayta 'ala Ibrahima wa 'ala ali Ibrahim, innaka hamidun majid\n\nAllahumma barik 'ala Muhammadin wa 'ala ali Muhammad, kama barakta 'ala Ibrahima wa 'ala ali Ibrahim, innaka hamidun majid",
  "O Allah, send prayers upon Muhammad and the family of Muhammad, as You sent prayers upon Ibrahim and the family of Ibrahim. You are Praiseworthy, Glorious.\n\nO Allah, bless Muhammad and the family of Muhammad, as You blessed Ibrahim and the family of Ibrahim. You are Praiseworthy, Glorious.",
  "After the tashahhud in the last sitting. Bukhari 3370."),
 ("house-enter", "Entering the house", "Bismillahi walajna", EV, 1,
  [("abudawud",5096,"اللهم اني اسالك خير المولج","ربنا توكلنا")],
  "Allahumma inni as'aluka khayral-mawliji wa khayral-makhraj. Bismillahi walajna, wa bismillahi kharajna, wa 'alallahi rabbina tawakkalna",
  "O Allah, I ask You for a good entering and a good leaving. In the name of Allah we enter, in the name of Allah we leave, and upon Allah our Lord we rely.",
  "Abu Dawud 5096; several scholars grade its chain weak. Remembering Allah when you enter, even with just “Bismillah”, is in Muslim 2018. Then greet your family with salam."),
 ("anger", "When you feel angry", "A'udhu billahi minash-shaytan", EV, 1,
  [("bukhari",6115,"اعوذ بالله من الشيطان","الرجيم")],
  "A'udhu billahi minash-shaytanir-rajim", "I seek refuge in Allah from the accursed devil.",
  "The Prophet ﷺ said these words would make a man's anger leave him. Bukhari 6115."),
 ("bad-dream", "After a bad dream", "Seek refuge · ×3", EV, 3,
  [("bukhari",6115,"اعوذ بالله من الشيطان","الرجيم")],
  "A'udhu billahi minash-shaytanir-rajim", "I seek refuge in Allah from the accursed devil.",
  "Blow lightly to your left three times, seek refuge in Allah three times and turn onto your other side (Muslim 2262). Tell no one about it (Bukhari 7045), and get up and pray if you wish (Muslim 2263). It will not harm you."),
 ("journey-return", "Returning from a journey", "Ayibuna ta'ibuna 'abiduna", EV, 1,
  [("bukhari",1797,"لا اله الا الله وحده","الاحزاب وحده")],
  "La ilaha illallahu wahdahu la sharika lah, lahul-mulku wa lahul-hamd, wa huwa 'ala kulli shay'in qadir. Ayibuna ta'ibuna 'abiduna sajiduna li-rabbina hamidun. Sadaqallahu wa'dah, wa nasara 'abdah, wa hazamal-ahzaba wahdah",
  "None has the right to be worshipped but Allah alone, without partner. His is the dominion and His is the praise, and He is able to do all things. We return, repenting, worshipping, prostrating and praising our Lord. Allah kept His promise, helped His servant and alone defeated the confederates.",
  "Said on the way back from a journey, Hajj or Umrah, after saying Allahu akbar three times at each high place. Bukhari 1797."),
 ("istikhara", "Istikhara, for a decision", "Allahumma inni astakhiruka bi-'ilmik", SU, 1,
  [("bukhari",1166,"اللهم اني استخيرك","خير لي في ديني ومعاشي وعاقبه امري"),
   ("bukhari",1166,"فاقدره لي ويسره","شر لي في ديني ومعاشي وعاقبه امري"," "),
   ("bukhari",1166,"فاصرفه عني","ارضني به"," ")],
  "Allahumma inni astakhiruka bi-'ilmik, wa astaqdiruka bi-qudratik, wa as'aluka min fadlikal-'azim, fa-innaka taqdiru wa la aqdir, wa ta'lamu wa la a'lam, wa anta 'allamul-ghuyub. Allahumma in kunta ta'lamu anna hadhal-amra khayrun li fi dini wa ma'ashi wa 'aqibati amri faqdurhu li wa yassirhu li thumma barik li fih. Wa in kunta ta'lamu anna hadhal-amra sharrun li fi dini wa ma'ashi wa 'aqibati amri fasrifhu 'anni wasrifni 'anh, waqdur liyal-khayra haythu kana thumma ardini bih",
  "O Allah, I ask You for guidance through Your knowledge, for ability through Your power, and for Your great bounty. You are able and I am not, You know and I do not, and You are the Knower of all that is hidden. O Allah, if You know that this matter is good for me in my religion, my livelihood and the outcome of my affairs, then decree it for me, make it easy for me and bless me in it. And if You know that this matter is bad for me in my religion, my livelihood and the outcome of my affairs, then turn it away from me and turn me away from it, decree for me what is good wherever it may be, and make me content with it.",
  "Pray two rak'ahs that are not one of the obligatory prayers, then say this and name your matter where it says “this matter”. Bukhari 1166, which also records “my affairs now and later” as another wording for “the outcome of my affairs”."),
 ("visit-sick", "Visiting someone who is sick", "La ba'sa tahurun in sha' Allah", IL, 1,
  [("bukhari",3616,"لا باس طهور","ان شاء الله")],
  "La ba'sa, tahurun in sha' Allah", "No harm. It is a purification, if Allah wills.",
  "Bukhari 3616."),
 ("heal-sick", "Asking Allah to heal them", "As'alullahal-'azim · ×7", IL, 7,
  [("abudawud",3106,"اسال الله العظيم","ان يشفيك")],
  "As'alullahal-'azima rabbal-'arshil-'azimi an yashfiyak",
  "I ask Allah the Magnificent, Lord of the magnificent Throne, to heal you.",
  "Seven times beside the sick person. Abu Dawud 3106, Tirmidhi 2083."),
 ("own-pain", "When you feel pain", "A'udhu billahi wa qudratihi · ×7", IL, 7,
  [("muslim",2202,"باسم الله","الله"),("muslim",2202,"اعوذ بالله وقدرته","واحاذر")],
  "Bismillah\n\nA'udhu billahi wa qudratihi min sharri ma ajidu wa uhadhir",
  "In the name of Allah.\n\nI seek refuge in Allah and His power from the evil of what I feel and what I fear.",
  "Put your hand where it hurts and say Bismillah three times, then the second line seven times. Muslim 2202."),
 ("calamity", "When someone dies or tragedy strikes", "Inna lillahi wa inna ilayhi raji'un", IL, 1,
  [("muslim","918.01","انا لله وانا اليه","خيرا منها")],
  "Inna lillahi wa inna ilayhi raji'un. Allahumma'-jurni fi musibati wa akhlif li khayran minha",
  "To Allah we belong and to Him we return. O Allah, reward me in my affliction and replace it for me with something better.",
  "Muslim 918."),
 ("condolence", "Comforting the bereaved", "Inna lillahi ma akhadh", IL, 1,
  [("bukhari",1284,"ان لله ما اخذ","باجل مسمي")],
  "Inna lillahi ma akhadha wa lahu ma a'ta, wa kullun 'indahu bi-ajalin musamma",
  "To Allah belongs what He took and to Him belongs what He gave, and everything with Him has an appointed time.",
  "The Prophet ﷺ sent these words to his daughter, then asked her to be patient and seek the reward. Bukhari 1284."),
 ("graveyard", "Visiting the graveyard", "As-salamu 'alaykum ahlad-diyar", IL, 1,
  [("muslim",975,"السلام عليكم اهل الديار","ولكم العافيه")],
  "As-salamu 'alaykum ahlad-diyari minal-mu'minina wal-muslimin, wa inna in sha' Allahu lalahiqun. As'alullaha lana wa lakumul-'afiyah",
  "Peace be upon you, people of these dwellings, believers and Muslims. We will, if Allah wills, be joining you. I ask Allah for well-being for us and for you.",
  "Muslim 975."),
 ("rain", "When it rains", "Allahummaj-'alhu sayyiban nafi'a", WE, 1,
  [("nasai",1523,"اللهم اجعله صيبا","نافعا")],
  "Allahummaj-'alhu sayyiban nafi'a", "O Allah, make it a beneficial rain.",
  "Nasa'i 1523. Bukhari 1032 has it as “Sayyiban nafi'a”."),
 ("after-rain", "After it rains", "Mutirna bi-fadlillah", WE, 1,
  [("bukhari",846,"مطرنا بفضل الله","ورحمته")],
  "Mutirna bi-fadlillahi wa rahmatih", "We were given rain by the bounty and mercy of Allah.",
  "Bukhari 846."),
 ("too-much-rain", "When the rain is too heavy", "Allahumma hawalayna wa la 'alayna", WE, 1,
  [("bukhari",1014,"اللهم حوالينا","ومنابت الشجر")],
  "Allahumma hawalayna wa la 'alayna. Allahumma 'alal-akami waz-zirab, wa butunil-awdiyah, wa manabitish-shajar",
  "O Allah, around us and not upon us. O Allah, upon the hills and the high ground, the valley floors and the places where trees grow.",
  "Bukhari 1014. Follow the official cyclone and flood warnings as well."),
 ("strong-wind", "Strong wind and storms", "Allahumma inni as'aluka khayraha", WE, 1,
  [("muslim","899.02","اللهم اني اسالك خيرها","وشر ما ارسلت به")],
  "Allahumma inni as'aluka khayraha wa khayra ma fiha wa khayra ma ursilat bih, wa a'udhu bika min sharriha wa sharri ma fiha wa sharri ma ursilat bih",
  "O Allah, I ask You for its good, the good within it and the good it was sent with. And I seek refuge in You from its evil, the evil within it and the evil it was sent with.",
  "Muslim 899."),
 ("thunder", "When you hear thunder", "Subhanal-ladhi yusabbihur-ra'du", WE, 1,
  [("hisn",168,"سبحان الذي يسبح","من خيفته")],
  "Subhanal-ladhi yusabbihur-ra'du bi-hamdihi wal-mala'ikatu min khifatih",
  "Glory be to the One whom the thunder glorifies with His praise, and the angels too, out of awe of Him.",
  "Said by 'Amir ibn 'Abdullah ibn az-Zubayr in this narration (Muwatta Malik), from the words of Quran 13:13. Wording as in Hisnul Muslim."),
 ("new-moon", "Seeing the new moon", "Allahumma ahlilhu 'alayna", RA, 1,
  [("tirmidhi",3451,"اللهم اهلله علينا","وربك الله")],
  "Allahumma ahlilhu 'alayna bil-yumni wal-iman, was-salamati wal-islam. Rabbi wa rabbukallah",
  "O Allah, bring it over us with blessing and faith, with safety and Islam. My Lord and your Lord is Allah.",
  "For the new moon of any month. Tirmidhi 3451, who graded it hasan."),
 ("break-fast", "Breaking the fast", "Dhahabaz-zama'u", RA, 1,
  [("abudawud",2357,"ذهب الظما","ان شاء الله")],
  "Dhahabaz-zama'u wabtallatil-'uruqu wa thabatal-ajru in sha' Allah",
  "The thirst is gone, the veins are moistened and the reward is confirmed, if Allah wills.",
  "Abu Dawud 2357, graded hasan."),
 ("iftar-guest", "Breaking the fast at someone's home", "Aftara 'indakumus-sa'imun", RA, 1,
  [("abudawud",3854,"افطر عندكم الصايمون","الملايكه")],
  "Aftara 'indakumus-sa'imun, wa akala ta'amakumul-abrar, wa sallat 'alaykumul-mala'ikah",
  "May those who fast break their fast with you, may the righteous eat your food, and may the angels pray for you.",
  "Said to your host. Abu Dawud 3854, Ibn Majah 1747."),
 ("laylatul-qadr", "Laylatul Qadr", "Allahumma innaka 'afuwwun", RA, 1,
  [("ibnmajah",3850,"اللهم انك عفو","فاعف عني")],
  "Allahumma innaka 'afuwwun tuhibbul-'afwa fa'fu 'anni",
  "O Allah, You are Pardoning and You love to pardon, so pardon me.",
  "Taught to 'Aishah for this night. Ibn Majah 3850, Tirmidhi 3513."),
]
q = lambda s: '"' + s.replace("\\", "\\\\").replace('"', '\\"').replace("\n", "\\n").replace("$", "\\$") + '"'
out = ["package com.dailydua.tracker.data\n", "/**", " * Prayer, home, illness, weather and Ramadan duas. Made by tools/build_duas.py, which cuts the Arabic word for", " * word from the hadith collections named in each source note. Change the script, not this file.", " */", "object LifeDuas {", "    val all = listOf("]
for i, t, tag, cat, rep, cuts, tr, en, src in D:
    ar = ""
    for c in cuts: ar += (c[4] if len(c) > 4 else "\n\n" if ar else "") + cut(*c[:4])
    print(i, "|", ar.replace("\n\n", " // "))
    out += [f"        Dua(id = {q(i)}, title = {q(t)}, tag = {q(tag)}, time = TimeOfDay.ANYTIME, category = {q(cat)}, repeat = {rep},",
            f"            arabic = {q(ar)},", f"            transliteration = {q(tr)},", f"            translation = {q(en)},", f"            source = {q(src)}),"]
out += ["    )", "}"]
open(OUT, "w", encoding="utf-8").write("\n".join(out) + "\n"); print(len(D))
