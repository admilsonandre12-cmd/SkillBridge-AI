
package com.skillbridge.ai

import android.app.Activity
import android.os.Bundle
import android.content.Context
import android.content.res.Configuration
import android.graphics.Color
import android.view.Gravity
import android.view.View
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import android.content.res.ColorStateList
import android.app.AlertDialog
import java.util.Locale

class MainActivity : Activity() {

    private val azulEscuro = Color.rgb(11, 27, 51)
    private val azul = Color.rgb(35, 115, 220)
    private val branco = Color.WHITE

    private enum class Screen {
        HOME, DASHBOARD, LEARNING, OPPORTUNITIES,
        ASSISTANT, SETTINGS
    }

    private var currentScreen = Screen.HOME
    private val navigationStack = mutableListOf<Screen>()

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
        }

        renderScreen()
    }

    override fun onSaveInstanceState(outState: Bundle) {
        outState.putString("screen", currentScreen.name)
        outState.putStringArrayList(
            "stack",
            ArrayList(navigationStack.map { it.name })
        )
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

    private fun criarBotao(
        texto: String,
        acao: () -> Unit
    ): Button {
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
            "settings" to listOf(
                "Definições", "Settings", "Configuración",
                "Paramètres", "Einstellungen", "الإعدادات", "设置"
            ),
            "language" to listOf(
                "Idioma", "Language", "Idioma",
                "Langue", "Sprache", "اللغة", "语言"
            ),
            "learning_title" to listOf(
                "Aprendizagem", "Learning", "Aprendizaje",
                "Apprentissage", "Lernen", "التعلم", "学习"
            ),
            "opportunities_title" to listOf(
                "Oportunidades", "Opportunities", "Oportunidades",
                "Opportunités", "Möglichkeiten", "الفرص", "机会"
            ),
            "assistant_title" to listOf(
                "Assistente AI", "AI Assistant", "Asistente AI",
                "Assistant IA", "KI-Assistent",
                "مساعد الذكاء الاصطناعي", "AI 助手"
            ),
            "back" to listOf(
                "Voltar", "Back", "Volver", "Retour",
                "Zurück", "رجوع", "返回"
            ),
            "choose_language" to listOf(
                "Escolher idioma", "Choose language",
                "Elegir idioma", "Choisir la langue",
                "Sprache auswählen", "اختر اللغة", "选择语言"
            ),
            "coming_soon" to listOf(
                "Em breve teremos novidades nesta área.",
                "More features coming soon.",
                "Próximamente habrá novedades.",
                "De nouvelles fonctionnalités bientôt.",
                "Weitere Funktionen folgen bald.",
                "المزيد من الميزات قريبًا.",
                "更多功能即将推出。"
            )
        )

        val index = when {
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

    private fun addButton(
        layout: LinearLayout,
        text: String,
        action: () -> Unit
    ) {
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
            Screen.LEARNING -> showArea(Screen.LEARNING)
            Screen.OPPORTUNITIES -> showArea(Screen.OPPORTUNITIES)
            Screen.ASSISTANT -> showArea(Screen.ASSISTANT)
            Screen.SETTINGS -> showSettings()
        }
    }

    private fun showHome() {
        val layout = createLayout()

        addTitle(layout, "✦\n${getString(R.string.home_title)}")

        val subtitle = TextView(this).apply {
            text = getString(R.string.home_subtitle)
            textSize = 18f
            setTextColor(Color.LTGRAY)
            gravity = Gravity.CENTER
            setPadding(0, dp(15), 0, dp(28))
        }

        layout.addView(subtitle)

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

        val subtitle = TextView(this).apply {
            text = getString(R.string.dashboard_subtitle)
            textSize = 17f
            setTextColor(Color.LTGRAY)
            gravity = Gravity.CENTER
        }

        layout.addView(subtitle)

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

    private fun showArea(screen: Screen) {
        val layout = createLayout()

        val title = when (screen) {
            Screen.LEARNING -> "📚 ${label("learning_title")}"
            Screen.OPPORTUNITIES -> "🌍 ${label("opportunities_title")}"
            else -> "🤖 ${label("assistant_title")}"
        }

        addTitle(layout, title)

        val message = TextView(this).apply {
            text = label("coming_soon")
            textSize = 18f
            setTextColor(Color.LTGRAY)
            gravity = Gravity.CENTER
            setPadding(dp(12), dp(20), dp(12), dp(30))
        }

        layout.addView(message)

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
                    "SkillBridgeSettings",
                    MODE_PRIVATE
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
