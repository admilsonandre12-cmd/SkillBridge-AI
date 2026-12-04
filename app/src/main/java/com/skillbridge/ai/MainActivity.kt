
package com.skillbridge.ai

import android.app.Activity
import android.os.Bundle
import android.graphics.Color
import android.view.Gravity
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import android.content.res.ColorStateList

class MainActivity : Activity() {

    private val azulEscuro = Color.rgb(11, 27, 51)
    private val azul = Color.rgb(35, 115, 220)
    private val branco = Color.WHITE

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        showHome()
    }

    private fun dp(value: Int): Int {
        return (value * resources.displayMetrics.density).toInt()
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

    private fun showHome() {
        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(dp(28), dp(28), dp(28), dp(28))
            setBackgroundColor(azulEscuro)
        }

        val icon = TextView(this).apply {
            text = "✦"
            textSize = 55f
            setTextColor(Color.CYAN)
            gravity = Gravity.CENTER
        }

        val title = TextView(this).apply {
            text = getString(R.string.home_title)
            textSize = 34f
            setTextColor(branco)
            gravity = Gravity.CENTER
        }

        val subtitle = TextView(this).apply {
            text = getString(R.string.home_subtitle)
            textSize = 18f
            setTextColor(Color.LTGRAY)
            gravity = Gravity.CENTER
            setPadding(0, dp(24), 0, dp(32))
        }

        val button = criarBotao(getString(R.string.start_button)) {
            showDashboard()
        }

        layout.addView(icon)
        layout.addView(title)
        layout.addView(subtitle)
        layout.addView(button)

        setContentView(layout)
    }

    private fun showDashboard() {
        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(dp(24), dp(24), dp(24), dp(24))
            setBackgroundColor(azulEscuro)
        }

        val title = TextView(this).apply {
            text = getString(R.string.welcome_title)
            textSize = 26f
            setTextColor(branco)
            gravity = Gravity.CENTER
        }

        val subtitle = TextView(this).apply {
            text = getString(R.string.dashboard_subtitle)
            textSize = 17f
            setTextColor(Color.LTGRAY)
            gravity = Gravity.CENTER
            setPadding(0, dp(12), 0, dp(28))
        }

        layout.addView(title)
        layout.addView(subtitle)

        val areas = listOf(
            getString(R.string.learning),
            getString(R.string.opportunities),
            getString(R.string.ai_assistant)
        )

        for (area in areas) {
            val card = TextView(this).apply {
                text = area
                textSize = 19f
                setTextColor(branco)
                gravity = Gravity.CENTER
                setPadding(dp(12), dp(22), dp(12), dp(22))
                setBackgroundColor(Color.rgb(25, 55, 90))
            }

            val params = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                bottomMargin = dp(16)
            }

            layout.addView(card, params)
        }

        val backButton = criarBotao(getString(R.string.back_button)) {
            showHome()
        }

        layout.addView(backButton)

        setContentView(layout)
    }

    @Deprecated("Deprecated in Android")
    override fun onBackPressed() {
        showHome()
    }
}
