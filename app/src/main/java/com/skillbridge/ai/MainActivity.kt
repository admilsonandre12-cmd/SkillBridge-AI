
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
        HOME, DASHBOARD, LEARNING, COURSE,
        MODULE, LESSON, QUIZ,
        OPPORTUNITIES, ASSISTANT, SETTINGS
    }

    private var currentScreen = Screen.HOME
    private val navigationStack = mutableListOf<Screen>()

    private var selectedCourse = 0
    private var selectedModule = 0
    private var selectedLesson = 0
    private var selectedAnswer = -1
    private var quizAnswered = false
    private var score = 0

    private val completedLessons = mutableSetOf<String>()

    private data class Lesson(
        val title: String,
        val content: String,
        val question: String,
        val answers: List<String>,
        val correctAnswer: Int,
        val explanation: String
    )

    private data class Module(
        val title: String,
        val lessons: List<Lesson>
    )

    private val programmingModules = listOf(

        Module(
            "Módulo 1 — Introdução à programação",
            listOf(
                Lesson(
                    "O que é programação?",
                    "A programação é o processo de criar instruções que um computador consegue executar.\n\n" +
                    "Essas instruções são escritas através de linguagens de programação.\n\n" +
                    "A programação permite criar aplicações, sites, jogos e muitos outros sistemas.\n\n" +
                    "Exemplo: uma aplicação de calculadora recebe números, realiza operações e apresenta resultados.",
                    "O que é programação?",
                    listOf(
                        "Dar instruções a um computador",
                        "Carregar a bateria de um telemóvel",
                        "Ligar a televisão"
                    ),
                    0,
                    "Correto! Programar significa criar instruções para que o computador execute tarefas."
                ),
                Lesson(
                    "Como funciona um programa?",
                    "Um programa é formado por instruções organizadas.\n\n" +
                    "O computador interpreta essas instruções e executa as tarefas indicadas.\n\n" +
                    "Um programa pode receber dados, processá-los e apresentar um resultado.\n\n" +
                    "Exemplo: numa calculadora, introduzes dois números, escolhes uma operação e recebes o resultado.",
                    "Quais são três etapas comuns de um programa?",
                    listOf(
                        "Receber dados, processar e apresentar resultados",
                        "Desligar, partir e reiniciar",
                        "Desenhar, imprimir e apagar"
                    ),
                    0,
                    "Muito bem! Muitos programas recebem dados, processam-nos e apresentam resultados."
                )
            )
        ),

        Module(
            "Módulo 2 — Lógica e algoritmos",
            listOf(
                Lesson(
                    "O que é um algoritmo?",
                    "Um algoritmo é uma sequência organizada de passos para resolver um problema.\n\n" +
                    "Usamos algoritmos diariamente, mesmo sem perceber.\n\n" +
                    "Exemplo para preparar um chá:\n\n" +
                    "1. Aquecer a água.\n" +
                    "2. Colocar o chá numa chávena.\n" +
                    "3. Adicionar a água.\n" +
                    "4. Esperar alguns minutos.\n\n" +
                    "Na programação, os algoritmos ajudam a organizar a solução antes de escrever o código.",
                    "O que é um algoritmo?",
                    listOf(
                        "Uma sequência de passos para resolver um problema",
                        "Um tipo de computador",
                        "Uma ligação à Internet"
                    ),
                    0,
                    "Correto! Um algoritmo organiza os passos necessários para resolver um problema."
                ),
                Lesson(
                    "Variáveis e informação",
                    "Uma variável é um espaço utilizado por um programa para guardar informação.\n\n" +
                    "Por exemplo, podemos guardar o nome de uma pessoa ou a sua idade.\n\n" +
                    "Exemplo em pseudocódigo:\n\n" +
                    "nome = \"Ana\"\n" +
                    "idade = 25\n\n" +
                    "O programa pode utilizar esses valores durante a sua execução.",
                    "Para que serve uma variável?",
                    listOf(
                        "Guardar informação",
                        "Aumentar o volume do computador",
                        "Ligar um cabo de rede"
                    ),
                    0,
                    "Correto! As variáveis permitem guardar e utilizar informação num programa."
                )
            )
        ),

        Module(
            "Módulo 3 — Primeiros passos com código",
            listOf(
                Lesson(
                    "Conhecer uma linguagem de programação",
                    "Existem várias linguagens de programação.\n\n" +
                    "Python é uma linguagem conhecida pela sua sintaxe simples e pela sua utilização em diferentes áreas.\n\n" +
                    "Também existem Kotlin, Java, JavaScript e muitas outras.\n\n" +
                    "Cada linguagem tem características próprias e pode ser utilizada para diferentes projetos.",
                    "Qual destas opções é uma linguagem de programação?",
                    listOf(
                        "Python",
                        "Wi-Fi",
                        "Bluetooth"
                    ),
                    0,
                    "Correto! Python é uma linguagem de programação."
                ),
                Lesson(
                    "O teu primeiro exemplo",
                    "Vamos observar um exemplo simples em Python:\n\n" +
                    "print(\"Olá, mundo!\")\n\n" +
                    "A instrução print apresenta informação no ecrã.\n\n" +
                    "Neste exemplo, o computador apresenta a mensagem:\n\n" +
                    "Olá, mundo!\n\n" +
                    "Este é um dos primeiros exemplos utilizados por quem começa a aprender programação.",
                    "O que faz a instrução print?",
                    listOf(
                        "Apresenta informação no ecrã",
                        "Desliga o computador",
                        "Apaga todos os ficheiros"
                    ),
                    0,
                    "Excelente! A instrução print apresenta informação no ecrã."
                )
            )
        )
    )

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
            selectedModule = savedInstanceState.getInt("module", 0)
            selectedLesson = savedInstanceState.getInt("lesson", 0)
            score = savedInstanceState.getInt("score", 0)

            completedLessons.addAll(
                savedInstanceState.getStringArrayList("completed") ?: arrayListOf()
            )
        }

        renderScreen()
    }

    override fun onSaveInstanceState(outState: Bundle) {
        outState.putString("screen", currentScreen.name)
        outState.putStringArrayList(
            "stack", ArrayList(navigationStack.map { it.name })
        )
        outState.putInt("course", selectedCourse)
        outState.putInt("module", selectedModule)
        outState.putInt("lesson", selectedLesson)
        outState.putInt("score", score)
        outState.putStringArrayList("completed", ArrayList(completedLessons))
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
            "start_course" to listOf("Ver módulos", "View modules", "Ver módulos", "Voir les modules", "Module ansehen", "عرض الوحدات", "查看模块"),
            "select_course" to listOf("Escolhe um curso para começar.", "Choose a course to get started.", "Elige un curso para comenzar.", "Choisissez un cours pour commencer.", "Wähle einen Kurs aus.", "اختر دورة للبدء.", "选择一门课程开始学习。"),
            "modules" to listOf("Módulos do curso", "Course modules", "Módulos del curso", "Modules du cours", "Kursmodule", "وحدات الدورة", "课程模块"),
            "lessons" to listOf("Lições", "Lessons", "Lecciones", "Leçons", "Lektionen", "الدروس", "课程"),
            "start_lesson" to listOf("Abrir lição", "Open lesson", "Abrir lección", "Ouvrir la leçon", "Lektion öffnen", "افتح الدرس", "打开课程"),
            "complete_lesson" to listOf("Concluir lição", "Complete lesson", "Completar lección", "Terminer la leçon", "Lektion abschließen", "إكمال الدرس", "完成课程"),
            "lesson_done" to listOf("Lição concluída!", "Lesson completed!", "¡Lección completada!", "Leçon terminée !", "Lektion abgeschlossen!", "تم إكمال الدرس!", "课程已完成！"),
            "course_progress" to listOf("Progresso", "Progress", "Progreso", "Progression", "Fortschritt", "التقدم", "学习进度"),
            "quiz" to listOf("Exercício", "Exercise", "Ejercicio", "Exercice", "Übung", "تمرين", "练习"),
            "check_answer" to listOf("Verificar resposta", "Check answer", "Comprobar respuesta", "Vérifier la réponse", "Antwort prüfen", "تحقق من الإجابة", "检查答案"),
            "correct" to listOf("Resposta correta!", "Correct answer!", "¡Respuesta correcta!", "Bonne réponse !", "Richtige Antwort!", "إجابة صحيحة!", "回答正确！"),
            "incorrect" to listOf("Resposta incorreta.", "Incorrect answer.", "Respuesta incorrecta.", "Mauvaise réponse.", "Falsche Antwort.", "إجابة غير صحيحة.", "回答错误。"),
            "score" to listOf("Pontuação", "Score", "Puntuación", "Score", "Punktzahl", "النتيجة", "分数"),
            "continue" to listOf("Continuar", "Continue", "Continuar", "Continuer", "Weiter", "متابعة", "继续")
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
            textSize = 25f
            setTextColor(branco)
            gravity = Gravity.CENTER
            setPadding(0, 0, 0, dp(20))
        }
        layout.addView(title)
    }

    private fun addText(layout: LinearLayout, text: String, size: Float = 17f) {
        val view = TextView(this).apply {
            this.text = text
            textSize = size
            setTextColor(Color.LTGRAY)
            gravity = Gravity.CENTER
            setPadding(dp(8), dp(10), dp(8), dp(16))
        }
        layout.addView(view)
    }

    private fun addButton(layout: LinearLayout, text: String, action: () -> Unit) {
        val button = criarBotao(text, action)
        val params = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        )
        params.bottomMargin = dp(12)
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
            Screen.MODULE -> showModule()
            Screen.LESSON -> showLesson()
            Screen.QUIZ -> showQuiz()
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
            navigateTo(Screen.COURSE)
        }

        addButton(layout, "🤖 ${label("course2")}") {
            selectedCourse = 1
            navigateTo(Screen.COURSE)
        }

        addButton(layout, "🌍 ${label("course3")}") {
            selectedCourse = 2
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

        if (selectedCourse == 0) {
            val total = programmingModules.sumOf { it.lessons.size }
            addText(layout, "${label("course_progress")}: ${completedLessons.size}/$total")

            addButton(layout, "📚 ${label("modules")}") {
                navigateTo(Screen.MODULE)
            }
        } else {
            addText(layout, "Este curso será desenvolvido na próxima etapa.")
        }

        addBackButton(layout)
    }

    private fun showModule() {
        val layout = createScrollLayout()
        addTitle(layout, "📚 ${label("modules")}")

        programmingModules.forEachIndexed { index, module ->
            val completed = module.lessons.count { lesson ->
                completedLessons.contains("${index}_${module.lessons.indexOf(lesson)}")
            }

            addText(
                layout,
                "${module.title}\n${completed}/${module.lessons.size} ${label("lessons")}"
            )

            addButton(layout, "Abrir módulo ${index + 1}") {
                selectedModule = index
                navigateTo(Screen.LESSON)
            }
        }

        addBackButton(layout)
    }

    private fun showLesson() {
        val layout = createScrollLayout()

        val module = programmingModules[selectedModule]
        val lesson = module.lessons[selectedLesson]
        val lessonKey = "${selectedModule}_${selectedLesson}"
        val isCompleted = completedLessons.contains(lessonKey)

        addTitle(layout, "📖 ${lesson.title}")
        addText(layout, module.title, 15f)
        addText(layout, lesson.content, 17f)

        if (isCompleted) {
            addText(layout, "✓ ${label("lesson_done")}")
        }

        addButton(layout, "✍️ ${label("quiz")}") {
            selectedAnswer = -1
            quizAnswered = false
            navigateTo(Screen.QUIZ)
        }

        if (!isCompleted) {
            addButton(layout, "✓ ${label("complete_lesson")}") {
                completedLessons.add(lessonKey)
                renderScreen()
            }
        }

        if (selectedLesson < module.lessons.lastIndex) {
            addButton(layout, label("continue")) {
                selectedLesson++
                renderScreen()
            }
        } else if (selectedModule < programmingModules.lastIndex) {
            addButton(layout, "Próximo módulo →") {
                selectedModule++
                selectedLesson = 0
                renderScreen()
            }
        }

        addBackButton(layout)
    }

    private fun showQuiz() {
        val layout = createScrollLayout()
        val lesson = programmingModules[selectedModule].lessons[selectedLesson]

        addTitle(layout, "📝 ${label("quiz")}")
        addText(layout, lesson.question, 20f)

        lesson.answers.forEachIndexed { index, answer ->
            val prefix = if (selectedAnswer == index) "● " else "○ "

            addButton(layout, prefix + answer) {
                if (!quizAnswered) {
                    selectedAnswer = index
                    renderScreen()
                }
            }
        }

        if (!quizAnswered) {
            addButton(layout, label("check_answer")) {
                if (selectedAnswer >= 0) {
                    quizAnswered = true

                    if (selectedAnswer == lesson.correctAnswer) {
                        score++
                    }

                    renderScreen()
                }
            }
        } else {
            val correct = selectedAnswer == lesson.correctAnswer

            addText(
                layout,
                if (correct) "✓ ${label("correct")}" else "✗ ${label("incorrect")}"
            )

            addText(layout, lesson.explanation)
            addText(layout, "${label("score")}: $score")

            addButton(layout, label("continue")) {
                goBack()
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
