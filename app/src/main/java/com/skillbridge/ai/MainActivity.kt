
package com.skillbridge.ai

import android.app.Activity
import android.os.Bundle
import android.content.Context
import android.content.res.Configuration
import android.graphics.Color
import android.view.Gravity
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.ScrollView
import android.content.res.ColorStateList
import android.app.AlertDialog
import java.util.Locale

class MainActivity : Activity() {

    private val azulEscuro = Color.rgb(11, 27, 51)
    private val azul = Color.rgb(35, 115, 220)
    private val branco = Color.WHITE

    private enum class Screen {
        HOME, DASHBOARD, LEARNING, COURSE, LESSON,
        OPPORTUNITIES, ASSISTANT, SETTINGS
    }

    private var currentScreen = Screen.HOME
    private val navigationStack = mutableListOf<Screen>()
    private var selectedCourse = 0
    private var lessonCompleted = false

    override fun attachBaseContext(base: Context) {
        val prefs = base.getSharedPreferences(
            "SkillBridgeSettings", Context.MODE_PRIVATE
        )
        val language = prefs.getString("app_language", "") ?: ""

        val context = if (language.isEmpty()) {
            base
        } else {
            val locale = Locale.forLanguageTag(language)
            Locale.setDefault(locale)
            val config = Configuration(base.resources.configuration)
            config.setLocale(locale)
            config.setLayoutDirection(locale)
            base.createConfigurationContext(config)
        }

        super.attachBaseContext(context)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        if (savedInstanceState != null) {
            currentScreen = Screen.valueOf(
                savedInstanceState.getString("screen", "HOME")!!
            )
            val savedStack = savedInstanceState.getStringArrayList("stack")
            if (savedStack != null) {
                navigationStack.addAll(savedStack.map { Screen.valueOf(it) })
            }
            selectedCourse = savedInstanceState.getInt("course", 0)
            lessonCompleted = savedInstanceState.getBoolean("completed", false)
        }

        renderScreen()
    }

    override fun onSaveInstanceState(outState: Bundle) {
        outState.putString("screen", currentScreen.name)
        outState.putStringArrayList(
            "stack", ArrayList(navigationStack.map { it.name })
        )
        outState.putInt("course", selectedCourse)
        outState.putBoolean("completed", lessonCompleted)
        super.onSaveInstanceState(outState)
    }

    private fun dp(value: Int): Int =
        (value * resources.displayMetrics.density).toInt()

    private fun navigateTo(screen: Screen) {
        navigationStack.add(currentScreen)
        currentScreen = screen
        renderScreen()
    }

    private fun goBack() {
        if (navigationStack.isNotEmpty()) {
            currentScreen = navigationStack.removeAt(
                navigationStack.lastIndex
            )
            renderScreen()
        } else if (currentScreen != Screen.HOME) {
            currentScreen = Screen.HOME
            renderScreen()
        }
    }

    private fun criarBotao(texto: String, acao: () -> Unit): Button {
        return Button(this).apply {
            text = texto
            textSize = 16f
            setTextColor(branco)
            backgroundTintList = ColorStateList.valueOf(azul)
            setOnClickListener { acao() }
        }
    }

    private fun label(key: String): String {
        val tag = resources.configuration.locales[0].toLanguageTag()

        val translations = mapOf(
            "settings" to listOf("Definições", "Settings", "Configuración", "Paramètres", "Einstellungen", "الإعدادات", "设置"),
            "language" to listOf("Idioma", "Language", "Idioma", "Langue", "Sprache", "اللغة", "语言"),
            "learning_title" to listOf("Aprendizagem", "Learning", "Aprendizaje", "Apprentissage", "Lernen", "التعلم", "学习"),
            "opportunities_title" to listOf("Oportunidades", "Opportunities", "Oportunidades", "Opportunités", "Möglichkeiten", "الفرص", "机会"),
            "assistant_title" to listOf("Assistente AI", "AI Assistant", "Asistente AI", "Assistant IA", "KI-Assistent", "مساعد الذكاء الاصطناعي", "AI 助手"),
            "back" to listOf("Voltar", "Back", "Volver", "Retour", "Zurück", "رجوع", "返回"),
            "choose_language" to listOf("Escolher idioma", "Choose language", "Elegir idioma", "Choisir la langue", "Sprache auswählen", "اختر اللغة", "选择语言"),
            "coming_soon" to listOf("Em breve teremos novidades nesta área.", "More features coming soon.", "Próximamente habrá novedades.", "De nouvelles fonctionnalités bientôt.", "Weitere Funktionen folgen bald.", "المزيد من الميزات قريبًا.", "更多功能即将推出。"),

            "course1" to listOf("Programação e Desenvolvimento", "Programming and Development", "Programación y Desarrollo", "Programmation et développement", "Programmierung und Entwicklung", "البرمجة والتطوير", "编程与开发"),
            "course2" to listOf("Inteligência Artificial", "Artificial Intelligence", "Inteligencia Artificial", "Intelligence artificielle", "Künstliche Intelligenz", "الذكاء الاصطناعي", "人工智能"),
            "course3" to listOf("Inglês para o Trabalho", "English for Work", "Inglés para el trabajo", "Anglais professionnel", "Englisch für den Beruf", "الإنجليزية للعمل", "职场英语"),

            "course_description" to listOf("Aprende competências práticas para o mundo digital.", "Learn practical skills for the digital world.", "Aprende habilidades prácticas para el mundo digital.", "Apprenez des compétences pratiques pour le monde numérique.", "Lerne praktische Fähigkeiten für die digitale Welt.", "تعلم مهارات عملية للعالم الرقمي.", "学习数字世界的实用技能。"),
            "course_ai_description" to listOf("Descobre como funciona a inteligência artificial e como utilizá-la.", "Discover how artificial intelligence works and how to use it.", "Descubre cómo funciona la inteligencia artificial y cómo utilizarla.", "Découvrez le fonctionnement de l'intelligence artificielle et comment l'utiliser.", "Entdecke, wie künstliche Intelligenz funktioniert und wie du sie nutzt.", "اكتشف كيف يعمل الذكاء الاصطناعي وكيفية استخدامه.", "了解人工智能的工作原理及其应用。"),
            "course_english_description" to listOf("Desenvolve o inglês necessário para oportunidades profissionais.", "Build the English skills needed for professional opportunities.", "Desarrolla el inglés necesario para oportunidades profesionales.", "Développez l'anglais nécessaire aux opportunités professionnelles.", "Entwickle Englischkenntnisse für berufliche Chancen.", "طور مهارات اللغة الإنجليزية اللازمة للفرص المهنية.", "培养职业发展所需的英语能力。"),

            "start_course" to listOf("Começar curso", "Start course", "Empezar curso", "Commencer le cours", "Kurs starten", "ابدأ الدورة", "开始课程"),
            "first_lesson" to listOf("Primeira lição", "First lesson", "Primera lección", "Première leçon", "Erste Lektion", "الدرس الأول", "第一课"),
            "lesson1_title" to listOf("Introdução aos conceitos básicos", "Introduction to basic concepts", "Introducción a los conceptos básicos", "Introduction aux concepts de base", "Einführung in die Grundlagen", "مقدمة إلى المفاهيم الأساسية", "基础概念介绍"),
            "lesson2_title" to listOf("O que é a tecnologia?", "What is technology?", "¿Qué es la tecnología?", "Qu'est-ce que la technologie ?", "Was ist Technologie?", "ما هي التكنولوجيا؟", "什么是技术？"),
            "lesson3_title" to listOf("Comunicação no trabalho", "Communication at work", "Comunicación en el trabajo", "Communication au travail", "Kommunikation am Arbeitsplatz", "التواصل في العمل", "职场沟通"),

            "lesson1_body" to listOf(
                "Bem-vindo ao teu primeiro curso!\n\nA programação consiste em dar instruções a um computador para realizar tarefas.\n\nAs aplicações, os sites e muitos serviços digitais são criados através de código.\n\nO primeiro passo é aprender a resolver problemas de forma organizada e dividir tarefas grandes em pequenos passos.",
                "Welcome to your first course!\n\nProgramming means giving instructions to a computer to perform tasks.\n\nApps, websites and many digital services are created using code.\n\nThe first step is learning to solve problems in an organised way and divide large tasks into smaller steps.",
                "¡Bienvenido a tu primer curso!\n\nProgramar consiste en dar instrucciones a un ordenador para realizar tareas.\n\nLas aplicaciones, los sitios web y muchos servicios digitales se crean mediante código.\n\nEl primer paso es aprender a resolver problemas de forma organizada.",
                "Bienvenue dans votre premier cours !\n\nLa programmation consiste à donner des instructions à un ordinateur pour effectuer des tâches.\n\nLes applications et les sites web sont créés à l'aide de code.\n\nLa première étape consiste à apprendre à résoudre les problèmes de manière organisée.",
                "Willkommen zu deinem ersten Kurs!\n\nProgrammieren bedeutet, einem Computer Anweisungen zu geben, damit er Aufgaben ausführt.\n\nApps und Websites werden mit Code erstellt.\n\nDer erste Schritt ist, Probleme strukturiert zu lösen.",
                "مرحبًا بك في دورتك الأولى!\n\nالبرمجة تعني إعطاء تعليمات للحاسوب لتنفيذ المهام.\n\nيتم إنشاء التطبيقات والمواقع باستخدام التعليمات البرمجية.\n\nالخطوة الأولى هي تعلم حل المشكلات بطريقة منظمة.",
                "欢迎来到你的第一门课程！\n\n编程就是向计算机发出指令，让它执行任务。\n\n应用程序和网站都是通过代码创建的。\n\n第一步是学习有条理地解决问题。"
            ),
            "lesson_ai_body" to listOf(
                "A Inteligência Artificial (IA) é uma tecnologia que permite aos computadores realizar tarefas que normalmente exigem capacidades humanas.\n\nPode ajudar a analisar informação, compreender linguagem, criar conteúdos e apoiar decisões.\n\nA IA é uma ferramenta: os resultados devem ser sempre verificados.",
                "Artificial Intelligence (AI) is technology that allows computers to perform tasks that usually require human abilities.\n\nIt can help analyse information, understand language, create content and support decisions.\n\nAI is a tool: its results should always be checked.",
                "La Inteligencia Artificial (IA) permite que los ordenadores realicen tareas que normalmente requieren capacidades humanas.\n\nPuede analizar información, comprender lenguaje y crear contenido.\n\nLa IA es una herramienta: sus resultados siempre deben verificarse.",
                "L'intelligence artificielle (IA) permet aux ordinateurs d'effectuer des tâches qui nécessitent généralement des capacités humaines.\n\nElle peut analyser des informations, comprendre le langage et créer du contenu.\n\nLes résultats doivent toujours être vérifiés.",
                "Künstliche Intelligenz (KI) ermöglicht Computern Aufgaben, für die normalerweise menschliche Fähigkeiten nötig sind.\n\nSie kann Informationen analysieren, Sprache verstehen und Inhalte erstellen.\n\nErgebnisse sollten immer überprüft werden.",
                "الذكاء الاصطناعي تقنية تتيح للحواسيب تنفيذ مهام تتطلب عادةً قدرات بشرية.\n\nيمكنه تحليل المعلومات وفهم اللغة وإنشاء المحتوى.\n\nيجب دائمًا التحقق من النتائج.",
                "人工智能是一种让计算机执行通常需要人类能力的任务的技术。\n\n它可以分析信息、理解语言并创建内容。\n\n人工智能是一种工具，结果应始终经过核实。"
            ),
            "lesson_english_body" to listOf(
                "O inglês é uma competência importante em muitos ambientes profissionais.\n\nComeça por aprender expressões simples:\n\nHello — Olá\nThank you — Obrigado\nPlease — Por favor\nGood morning — Bom dia\n\nPratica um pouco todos os dias.",
                "English is an important skill in many professional environments.\n\nStart by learning simple expressions:\n\nHello\nThank you\nPlease\nGood morning\n\nPractise a little every day.",
                "El inglés es una habilidad importante en muchos entornos profesionales.\n\nEmpieza aprendiendo expresiones sencillas:\n\nHello — Hola\nThank you — Gracias\nPlease — Por favor\nGood morning — Buenos días\n\nPractica un poco cada día.",
                "L'anglais est une compétence importante dans de nombreux environnements professionnels.\n\nCommencez par apprendre des expressions simples :\n\nHello — Bonjour\nThank you — Merci\nPlease — S'il vous plaît\nGood morning — Bonjour\n\nPratiquez chaque jour.",
                "Englisch ist in vielen beruflichen Umgebungen wichtig.\n\nBeginne mit einfachen Ausdrücken:\n\nHello — Hallo\nThank you — Danke\nPlease — Bitte\nGood morning — Guten Morgen\n\nÜbe jeden Tag ein wenig.",
                "اللغة الإنجليزية مهارة مهمة في العديد من بيئات العمل.\n\nابدأ بتعلم عبارات بسيطة:\n\nHello — مرحبًا\nThank you — شكرًا\nPlease — من فضلك\nGood morning — صباح الخير\n\nتدرب قليلًا كل يوم.",
                "英语在许多工作环境中是一项重要技能。\n\n先学习一些简单表达：\n\nHello — 你好\nThank you — 谢谢\nPlease — 请\nGood morning — 早上好\n\n每天练习一点。"
            ),
            "complete_lesson" to listOf("Concluir lição", "Complete lesson", "Completar lección", "Terminer la leçon", "Lektion abschließen", "إكمال الدرس", "完成课程"),
            "lesson_done" to listOf("Lição concluída!", "Lesson completed!", "¡Lección completada!", "Leçon terminée !", "Lektion abgeschlossen!", "تم إكمال الدرس!", "课程已完成！"),
            "course_progress" to listOf("Progresso", "Progress", "Progreso", "Progression", "Fortschritt", "التقدم", "学习进度"),
            "select_course" to listOf("Escolhe um curso para começar.", "Choose a course to get started.", "Elige un curso para comenzar.", "Choisissez un cours pour commencer.", "Wähle einen Kurs aus.", "اختر دورة للبدء.", "选择一门课程开始学习。")
        )

        val index = when {
            tag.startsWith("pt-BR", true) -> 0
            tag.startsWith("pt") -> 0
            tag.startsWith("en") -> 1
            tag.startsWith("es") -> 2
            tag.startsWith("fr") -> 3
            tag.startsWith("de") -> 4
            tag.startsWith("ar") -> 5
            tag.startsWith("zh") -> 6
            else -> 0
        }

        return translations[key]?.get(index) ?: key
    }

    private fun createLayout(): LinearLayout {
        return LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(dp(24), dp(24), dp(24), dp(24))
            setBackgroundColor(azulEscuro)
        }
    }

    private fun createScrollLayout(): LinearLayout {
        val content = createLayout()
        val scroll = ScrollView(this)
        scroll.addView(content)
        setContentView(scroll)
        return content
    }

    private fun addTitle(layout: LinearLayout, text: String) {
        val title = TextView(this).apply {
            this.text = text
            textSize = 27f
            setTextColor(branco)
            gravity = Gravity.CENTER
            setPadding(0, 0, 0, dp(25))
        }
        layout.addView(title)
    }

    private fun addText(layout: LinearLayout, text: String, size: Float = 17f) {
        val view = TextView(this).apply {
            this.text = text
            textSize = size
            setTextColor(Color.LTGRAY)
            gravity = Gravity.CENTER
            setPadding(dp(8), dp(12), dp(8), dp(20))
        }
        layout.addView(view)
    }

    private fun addButton(layout: LinearLayout, text: String, action: () -> Unit) {
        val button = criarBotao(text, action)
        val params = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        )
        params.bottomMargin = dp(14)
        layout.addView(button, params)
    }

    private fun addBackButton(layout: LinearLayout) {
        addButton(layout, "← ${label("back")}") {
            goBack()
        }
    }

    private fun renderScreen() {
        when (currentScreen) {
            Screen.HOME -> showHome()
            Screen.DASHBOARD -> showDashboard()
            Screen.LEARNING -> showLearning()
            Screen.COURSE -> showCourse()
            Screen.LESSON -> showLesson()
            Screen.OPPORTUNITIES -> showArea(Screen.OPPORTUNITIES)
            Screen.ASSISTANT -> showArea(Screen.ASSISTANT)
            Screen.SETTINGS -> showSettings()
        }
    }

    private fun showHome() {
        val layout = createLayout()
        addTitle(layout, "✦\n${getString(R.string.home_title)}")
        addText(layout, getString(R.string.home_subtitle), 18f)

        addButton(layout, getString(R.string.start_button)) {
            navigateTo(Screen.DASHBOARD)
        }

        addButton(layout, "🌐 ${label("language")}") {
            navigateTo(Screen.SETTINGS)
        }

        setContentView(layout)
    }

    private fun showDashboard() {
        val layout = createLayout()
        addTitle(layout, getString(R.string.welcome_title))
        addText(layout, getString(R.string.dashboard_subtitle))

        addButton(layout, "📚 ${label("learning_title")}") {
            navigateTo(Screen.LEARNING)
        }

        addButton(layout, "🌍 ${label("opportunities_title")}") {
            navigateTo(Screen.OPPORTUNITIES)
        }

        addButton(layout, "🤖 ${label("assistant_title")}") {
            navigateTo(Screen.ASSISTANT)
        }

        addButton(layout, "⚙️ ${label("settings")}") {
            navigateTo(Screen.SETTINGS)
        }

        addBackButton(layout)
        setContentView(layout)
    }

    private fun showLearning() {
        val layout = createScrollLayout()
        addTitle(layout, "📚 ${label("learning_title")}")
        addText(layout, label("select_course"))

        addButton(layout, "💻 ${label("course1")}") {
            selectedCourse = 0
            lessonCompleted = false
            navigateTo(Screen.COURSE)
        }

        addButton(layout, "🤖 ${label("course2")}") {
            selectedCourse = 1
            lessonCompleted = false
            navigateTo(Screen.COURSE)
        }

        addButton(layout, "🌍 ${label("course3")}") {
            selectedCourse = 2
            lessonCompleted = false
            navigateTo(Screen.COURSE)
        }

        addBackButton(layout)
    }

    private fun showCourse() {
        val layout = createScrollLayout()

        val title = when (selectedCourse) {
            0 -> label("course1")
            1 -> label("course2")
            else -> label("course3")
        }

        val description = when (selectedCourse) {
            0 -> label("course_description")
            1 -> label("course_ai_description")
            else -> label("course_english_description")
        }

        addTitle(layout, "📘\n$title")
        addText(layout, description)
        addText(layout, label("first_lesson"), 20f)
        addText(layout, label("lesson1_title"))

        if (lessonCompleted) {
            addText(layout, "✓ ${label("lesson_done")}")
        }

        addButton(layout, label("start_course")) {
            navigateTo(Screen.LESSON)
        }

        addBackButton(layout)
    }

    private fun showLesson() {
        val layout = createScrollLayout()

        val title = when (selectedCourse) {
            0 -> label("course1")
            1 -> label("course2")
            else -> label("course3")
        }

        val body = when (selectedCourse) {
            0 -> label("lesson1_body")
            1 -> label("lesson_ai_body")
            else -> label("lesson_english_body")
        }

        addTitle(layout, "📖 $title")
        addText(layout, label("lesson1_title"), 21f)
        addText(layout, body, 17f)

        if (lessonCompleted) {
            addText(layout, "✓ ${label("lesson_done")}")
        } else {
            addButton(layout, "✓ ${label("complete_lesson")}") {
                lessonCompleted = true
                renderScreen()
            }
        }

        addBackButton(layout)
    }

    private fun showArea(screen: Screen) {
        val layout = createLayout()

        val title = when (screen) {
            Screen.OPPORTUNITIES -> "🌍 ${label("opportunities_title")}"
            else -> "🤖 ${label("assistant_title")}"
        }

        addTitle(layout, title)
        addText(layout, label("coming_soon"))
        addBackButton(layout)
        setContentView(layout)
    }

    private fun showSettings() {
        val layout = createLayout()
        addTitle(layout, "⚙️ ${label("settings")}")

        addButton(layout, "🌐 ${label("choose_language")}") {
            showLanguageDialog()
        }

        addBackButton(layout)
        setContentView(layout)
    }

    private fun showLanguageDialog() {
        val languages = arrayOf(
            "Automático (idioma do telemóvel)",
            "🇵🇹 Português",
            "🇧🇷 Português (Brasil)",
            "🇬🇧 English",
            "🇪🇸 Español",
            "🇫🇷 Français",
            "🇩🇪 Deutsch",
            "🇸🇦 العربية",
            "🇨🇳 中文"
        )

        val codes = arrayOf(
            "", "pt", "pt-BR", "en", "es",
            "fr", "de", "ar", "zh-CN"
        )

        AlertDialog.Builder(this)
            .setTitle("🌐 ${label("language")}")
            .setItems(languages) { _, which ->
                getSharedPreferences(
                    "SkillBridgeSettings", MODE_PRIVATE
                ).edit()
                    .putString("app_language", codes[which])
                    .apply()
                recreate()
            }
            .setNegativeButton("Cancelar", null)
            .show()
    }

    @Deprecated("Deprecated in Android")
    override fun onBackPressed() {
        goBack()
    }
}
