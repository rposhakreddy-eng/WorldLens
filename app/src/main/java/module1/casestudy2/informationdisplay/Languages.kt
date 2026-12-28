package module1.casestudy2.informationdisplay

data class Lang(val code: String, val name: String, val nativeName: String, val localeTag: String)

object Languages {
    val all = listOf(
        Lang("en", "English", "English", "en-IN"),
        Lang("te", "Telugu", "తెలుగు", "te-IN"),
        Lang("hi", "Hindi", "हिन्दी", "hi-IN"),
        Lang("ta", "Tamil", "தமிழ்", "ta-IN"),
        Lang("kn", "Kannada", "ಕನ್ನಡ", "kn-IN"),
        Lang("ml", "Malayalam", "മലയാളം", "ml-IN"),
        Lang("bn", "Bengali", "বাংলা", "bn-IN"),
        Lang("mr", "Marathi", "मराठी", "mr-IN"),
        Lang("es", "Spanish", "Español", "es-ES"),
        Lang("fr", "French", "Français", "fr-FR"),
        Lang("ar", "Arabic", "العربية", "ar-SA"),
        Lang("ja", "Japanese", "日本語", "ja-JP")
    )
    fun byCode(code: String): Lang = all.firstOrNull { it.code == code } ?: all[0]

    // UI labels in every language. Keys: explore, favourites, history, ai, translate,
    // search, featured, read, ask, morning, afternoon, evening, welcome
    private val ui: Map<String, Map<String, String>> = mapOf(
        "en" to mapOf("explore" to "Explore", "favourites" to "Favourites", "history" to "History", "ai" to "AI Guide", "translate" to "Translate", "search" to "Search places, figures, oceans…", "featured" to "Featured for you", "read" to "Read aloud", "ask" to "Ask AI", "morning" to "Good morning", "afternoon" to "Good afternoon", "evening" to "Good evening", "welcome" to "Welcome to WorldLens"),
        "te" to mapOf("explore" to "అన్వేషించండి", "favourites" to "ఇష్టమైనవి", "history" to "చరిత్ర", "ai" to "AI గైడ్", "translate" to "అనువదించండి", "search" to "ప్రదేశాలు, వ్యక్తులు, సముద్రాలు వెతకండి…", "featured" to "మీ కోసం ప్రత్యేకం", "read" to "చదివి వినిపించు", "ask" to "AI ని అడగండి", "morning" to "శుభోదయం", "afternoon" to "శుభ మధ్యాహ్నం", "evening" to "శుభ సాయంత్రం", "welcome" to "WorldLens కు స్వాగతం"),
        "hi" to mapOf("explore" to "खोजें", "favourites" to "पसंदीदा", "history" to "इतिहास", "ai" to "AI गाइड", "translate" to "अनुवाद", "search" to "स्थान, व्यक्तित्व, महासागर खोजें…", "featured" to "आपके लिए खास", "read" to "पढ़कर सुनाओ", "ask" to "AI से पूछें", "morning" to "सुप्रभात", "afternoon" to "शुभ दोपहर", "evening" to "शुभ संध्या", "welcome" to "WorldLens में स्वागत है"),
        "ta" to mapOf("explore" to "ஆராயுங்கள்", "favourites" to "பிடித்தவை", "history" to "வரலாறு", "ai" to "AI வழிகாட்டி", "translate" to "மொழிபெயர்", "search" to "இடங்கள், நபர்கள், கடல்கள் தேடுங்கள்…", "featured" to "உங்களுக்காக", "read" to "படித்துக் காட்டு", "ask" to "AI யிடம் கேள்", "morning" to "காலை வணக்கம்", "afternoon" to "மதிய வணக்கம்", "evening" to "மாலை வணக்கம்", "welcome" to "WorldLens க்கு வரவேற்கிறோம்"),
        "kn" to mapOf("explore" to "ಅನ್ವೇಷಿಸಿ", "favourites" to "ನೆಚ್ಚಿನವು", "history" to "ಇತಿಹಾಸ", "ai" to "AI ಮಾರ್ಗದರ್ಶಿ", "translate" to "ಅನುವಾದಿಸಿ", "search" to "ಸ್ಥಳಗಳು, ವ್ಯಕ್ತಿಗಳು, ಸಾಗರಗಳನ್ನು ಹುಡುಕಿ…", "featured" to "ನಿಮಗಾಗಿ ವಿಶೇಷ", "read" to "ಓದಿ ಕೇಳಿಸಿ", "ask" to "AI ಕೇಳಿ", "morning" to "ಶುಭೋದಯ", "afternoon" to "ಶುಭ ಮಧ್ಯಾಹ್ನ", "evening" to "ಶುಭ ಸಂಜೆ", "welcome" to "WorldLens ಗೆ ಸ್ವಾಗತ"),
        "ml" to mapOf("explore" to "പര്യവേക്ഷണം", "favourites" to "പ്രിയപ്പെട്ടവ", "history" to "ചരിത്രം", "ai" to "AI ഗൈഡ്", "translate" to "വിവർത്തനം", "search" to "സ്ഥലങ്ങൾ, വ്യക്തികൾ, സമുദ്രങ്ങൾ തിരയുക…", "featured" to "നിങ്ങൾക്കായി", "read" to "വായിച്ചു കേൾപ്പിക്കൂ", "ask" to "AI യോട് ചോദിക്കൂ", "morning" to "സുപ്രഭാതം", "afternoon" to "ശുഭ ഉച്ച", "evening" to "ശുഭ സന്ധ്യ", "welcome" to "WorldLens ലേക്ക് സ്വാഗതം"),
        "bn" to mapOf("explore" to "অন্বেষণ", "favourites" to "পছন্দের", "history" to "ইতিহাস", "ai" to "AI গাইড", "translate" to "অনুবাদ", "search" to "স্থান, ব্যক্তিত্ব, মহাসাগর খুঁজুন…", "featured" to "আপনার জন্য", "read" to "পড়ে শোনাও", "ask" to "AI কে জিজ্ঞেস করুন", "morning" to "সুপ্রভাত", "afternoon" to "শুভ দুপুর", "evening" to "শুভ সন্ধ্যা", "welcome" to "WorldLens এ স্বাগতম"),
        "mr" to mapOf("explore" to "शोधा", "favourites" to "आवडते", "history" to "इतिहास", "ai" to "AI मार्गदर्शक", "translate" to "भाषांतर", "search" to "ठिकाणे, व्यक्ती, महासागर शोधा…", "featured" to "तुमच्यासाठी खास", "read" to "वाचून दाखव", "ask" to "AI ला विचारा", "morning" to "सुप्रभात", "afternoon" to "शुभ दुपार", "evening" to "शुभ संध्याकाळ", "welcome" to "WorldLens मध्ये स्वागत आहे"),
        "es" to mapOf("explore" to "Explorar", "favourites" to "Favoritos", "history" to "Historial", "ai" to "Guía AI", "translate" to "Traducir", "search" to "Busca lugares, figuras, océanos…", "featured" to "Destacado para ti", "read" to "Leer en voz alta", "ask" to "Preguntar a AI", "morning" to "Buenos días", "afternoon" to "Buenas tardes", "evening" to "Buenas tardes", "welcome" to "Bienvenido a WorldLens"),
        "fr" to mapOf("explore" to "Explorer", "favourites" to "Favoris", "history" to "Historique", "ai" to "Guide AI", "translate" to "Traduire", "search" to "Rechercher lieux, figures, océans…", "featured" to "Pour vous", "read" to "Lire à voix haute", "ask" to "Demander à l'IA", "morning" to "Bonjour", "afternoon" to "Bon après-midi", "evening" to "Bonsoir", "welcome" to "Bienvenue sur WorldLens"),
        "ar" to mapOf("explore" to "استكشف", "favourites" to "المفضلة", "history" to "السجل", "ai" to "مرشد AI", "translate" to "ترجمة", "search" to "ابحث عن أماكن وشخصيات ومحيطات…", "featured" to "مميز لك", "read" to "اقرأ بصوت عالٍ", "ask" to "اسأل AI", "morning" to "صباح الخير", "afternoon" to "طاب يومك", "evening" to "مساء الخير", "welcome" to "مرحباً بك في WorldLens"),
        "ja" to mapOf("explore" to "探検", "favourites" to "お気に入り", "history" to "履歴", "ai" to "AIガイド", "translate" to "翻訳", "search" to "場所・人物・海を検索…", "featured" to "おすすめ", "read" to "読み上げ", "ask" to "AIに聞く", "morning" to "おはようございます", "afternoon" to "こんにちは", "evening" to "こんばんは", "welcome" to "WorldLensへようこそ")
    )

    fun t(code: String, key: String): String =
        ui[code]?.get(key) ?: ui["en"]?.get(key) ?: key

    // Quick travel phrases for the Translator tab: English -> translation per language
    val phrases: List<String> = listOf(
        "Hello", "Thank you", "Where is this place?",
        "How much does it cost?", "I love India", "See you again"
    )
    private val phraseMap: Map<String, List<String>> = mapOf(
        "te" to listOf("హలో", "ధన్యవాదాలు", "ఈ ప్రదేశం ఎక్కడ ఉంది?", "దీని ధర ఎంత?", "నాకు భారతదేశం అంటే ఇష్టం", "మళ్ళీ కలుద్దాం"),
        "hi" to listOf("नमस्ते", "धन्यवाद", "यह जगह कहाँ है?", "इसकी कीमत कितनी है?", "मुझे भारत पसंद है", "फिर मिलेंगे"),
        "ta" to listOf("வணக்கம்", "நன்றி", "இந்த இடம் எங்கே?", "இதன் விலை எவ்வளவு?", "எனக்கு இந்தியா பிடிக்கும்", "மீண்டும் சந்திப்போம்"),
        "kn" to listOf("ಹಲೋ", "ಧನ್ಯವಾದಗಳು", "ಈ ಸ್ಥಳ ಎಲ್ಲಿದೆ?", "ಇದರ ಬೆಲೆ ಎಷ್ಟು?", "ನನಗೆ ಭಾರತ ಇಷ್ಟ", "ಮತ್ತೆ ಸಿಗೋಣ"),
        "ml" to listOf("ഹലോ", "നന്ദി", "ഈ സ്ഥലം എവിടെയാണ്?", "ഇതിന് എത്ര വിലയാണ്?", "എനിക്ക് ഇന്ത്യ ഇഷ്ടമാണ്", "വീണ്ടും കാണാം"),
        "bn" to listOf("হ্যালো", "ধন্যবাদ", "এই জায়গাটি কোথায়?", "এর দাম কত?", "আমি ভারতকে ভালোবাসি", "আবার দেখা হবে"),
        "mr" to listOf("नमस्कार", "धन्यवाद", "हे ठिकाण कुठे आहे?", "याची किंमत किती आहे?", "मला भारत आवडतो", "पुन्हा भेटू"),
        "es" to listOf("Hola", "Gracias", "¿Dónde está este lugar?", "¿Cuánto cuesta?", "Me encanta la India", "Hasta luego"),
        "fr" to listOf("Bonjour", "Merci", "Où est cet endroit ?", "Combien ça coûte ?", "J'aime l'Inde", "À bientôt"),
        "ar" to listOf("مرحباً", "شكراً لك", "أين هذا المكان؟", "كم يكلف هذا؟", "أحب الهند", "أراك لاحقاً"),
        "ja" to listOf("こんにちは", "ありがとう", "この場所はどこですか？", "いくらですか？", "インドが大好きです", "また会いましょう")
    )
    fun phrase(code: String, index: Int): String =
        phraseMap[code]?.getOrNull(index) ?: phrases[index]
}
