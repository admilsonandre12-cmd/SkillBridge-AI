
package com.skillbridge.ai

import androidx.activity.ComponentActivity
import android.app.AlertDialog
import android.os.Bundle
import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import android.content.res.ColorStateList
import android.graphics.Color
import android.view.Gravity
import android.view.View
import android.text.InputType
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.ScrollView
import android.widget.Toast
import androidx.lifecycle.lifecycleScope
import java.util.Locale
import kotlinx.coroutines.launch
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import io.github.jan.supabase.createSupabaseClient
import io.github.jan.supabase.auth.Auth
import io.github.jan.supabase.auth.FlowType
import io.github.jan.supabase.auth.handleDeeplinks
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.auth.providers.builtin.Email
import io.github.jan.supabase.postgrest.Postgrest
import kotlinx.serialization.Serializable
import io.github.jan.supabase.postgrest.from
import io.github.jan.supabase.postgrest.query.Order
import android.net.Uri
import android.widget.ImageView
import io.github.jan.supabase.storage.Storage
import io.github.jan.supabase.storage.storage
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import java.io.ByteArrayOutputStream
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.net.URL
import com.google.firebase.messaging.FirebaseMessaging
import android.content.ContentValues
import android.provider.MediaStore
import androidx.activity.result.contract.ActivityResultContracts

@kotlinx.serialization.Serializable
private data class ContactMessageInsert(
    val name: String,
    val email: String,
    val subject: String,
    val message: String,
    val user_id: String
)
@kotlinx.serialization.Serializable
private data class ContactMessage(
    val id: Int,
    val name: String,
    val email: String,
    val subject: String,
    val message: String,
    val created_at: String,
    val user_id: String? = null,
    val admin_reply: String? = null,
    val replied_at: String? = null,
val admin_reply_read: Boolean = false,
val status: String = "pending"
)

@kotlinx.serialization.Serializable
private data class Publication(
    val id: String,
    val author_id: String,
    val organization_id: String? = null,
    val publication_type: String,
    val title: String,
    val description: String,
    val country: String? = null,
    val city: String? = null,
    val image_urls: List<String> = emptyList(),
    val contact_email: String? = null,
    val external_url: String? = null,
    val price: Double? = null,
    val currency: String? = null,
    val status: String = "pending",
    val expires_at: String? = null,
    val created_at: String,
    val updated_at: String
)

@kotlinx.serialization.Serializable
private data class PublicationInsert(
    val author_id: String,
    val organization_id: String? = null,
    val publication_type: String,
    val title: String,
    val description: String,
    val country: String? = null,
    val city: String? = null,
    val image_urls: List<String> = emptyList(),
    val contact_email: String? = null,
    val external_url: String? = null,
    val price: Double? = null,
    val currency: String? = null,
    val status: String = "pending",
    val expires_at: String? = null
)


@kotlinx.serialization.Serializable
private data class OrganizationProfile(
    val id: String,
    val owner_id: String,
    val name: String,
    val organization_type: String,
    val description: String? = null,
    val email: String? = null,
    val phone: String? = null,
    val website: String? = null,
    val country: String? = null,
    val city: String? = null,
    val logo_url: String? = null,
    val verification_status: String = "pending",
    val created_at: String,
    val updated_at: String
)

@kotlinx.serialization.Serializable
private data class OrganizationProfileInsert(
    val owner_id: String,
    val name: String,
    val organization_type: String,
    val description: String? = null,
    val email: String? = null,
    val phone: String? = null,
    val website: String? = null,
    val country: String? = null,
    val city: String? = null,
    val verification_status: String = "pending"
)


@kotlinx.serialization.Serializable
private data class DeviceTokenInsert(
    val token: String,
    val user_id: String
)

@kotlinx.serialization.Serializable
private data class Announcement(
    val id: Long,
    val title: String,
    val category: String,
    val description: String,
    val link: String? = null,
    val is_published: Boolean = false,
    val created_at: String,
    val published_at: String? = null
)

@kotlinx.serialization.Serializable
private data class AdminAnnouncement(
    val id: Long,
    val title: String,
    val description: String,
    val category: String,
    val organization: String? = null,
    val requirements: String? = null,
    val deadline: String? = null,
    val application_url: String? = null,
    val country: String? = null,
    val created_at: String,
    val created_by: String? = null,
    val is_published: Boolean = true
)


@kotlinx.serialization.Serializable
private data class AnnouncementInsert(
    val title: String,
    val category: String,
    val description: String,
    val link: String? = null,
    val is_published: Boolean = false
)

class MainActivity : ComponentActivity() {
    
private val avatarPicker =
    registerForActivityResult(
        androidx.activity.result.contract.ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null) {
            uploadAvatar(uri)
        }
    }
    

private val avatarCameraLauncher =
    registerForActivityResult(
        androidx.activity.result.contract.ActivityResultContracts.TakePicturePreview()
    ) { bitmap ->

        if (bitmap != null) {
            lifecycleScope.launch {
                try {
                    val imageBytes = withContext(Dispatchers.IO) {
                        val output = ByteArrayOutputStream()

                        bitmap.compress(
                            Bitmap.CompressFormat.JPEG,
                            90,
                            output
                        )

                        output.toByteArray()
                    }

                    uploadAvatarBytes(imageBytes)

                } catch (e: Exception) {
                    android.util.Log.e(
                        "SKILLBRIDGE_AVATAR",
                        "Erro ao enviar fotografia da câmara",
                        e
                    )

                    showMessage(
                        "Erro ao enviar fotografia: ${e.message}"
                    )
                } finally {
                    bitmap.recycle()
                }
            }
        }
    }



    private var profileImageView: ImageView? = null

private var selectedProfileImageUri: Uri? = null

    private val azulEscuro = Color.rgb(11, 27, 51)
    private val azul = Color.rgb(35, 115, 220)
    private val branco = Color.WHITE
    private val cinzento = Color.LTGRAY

private val supabase = createSupabaseClient(
    supabaseUrl = "https://yncxhiemdxsiucmacmog.supabase.co",
    supabaseKey = "sb_publishable_Zd52Z6UfjVqCAFjtZHxFlQ_J5K_RV13"
) {
    install(Auth) {
        host = "auth-callback"
        scheme = "skillbridge"
        flowType = FlowType.PKCE
    }

    install(Postgrest)
    install(Storage)
}


private val authRedirectUrl = "skillbridge://auth-callback"
    
    private var isAuthenticated = false
    private var isAdmin = false
    private var authReady = false
    private var unreadNotificationsCount = 0

    
private enum class Screen {
    HOME,
    DASHBOARD,

    // Aprendizagem
    LEARNING,
    COURSE,
    MODULE,
    LESSON,
    QUIZ,

    // Oportunidades
    OPPORTUNITIES,
    EMPLOYMENT,
    SCHOLARSHIPS,
    TRAINING,
    REMOTE_WORK,

    // Marketplace e publicações
    EXPLORE_PUBLICATIONS,
    CREATE_PUBLICATION,
    MY_PUBLICATIONS,
    PUBLICATION_DETAILS,

    // Empresas e instituições
    ORGANIZATION_PROFILE,
    CREATE_ORGANIZATION,

    // Outras funcionalidades
    ASSISTANT,
    SETTINGS,
    ACCOUNT,
    PROFILE,
    ABOUT,
    CONTACT,

    // Administração e mensagens
    ADMIN_MESSAGES,
    ADMIN_ANNOUNCEMENTS,
    USER_MESSAGES,
    NOTIFICATIONS
}


    private var currentScreen = Screen.HOME
    
    private var selectedPublication: Publication? = null
    private var selectedPublicationCategory: String? = null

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
                    "A programação é o processo de criar instruções que um computador consegue executar.\n\nEssas instruções são escritas através de linguagens de programação.\n\nA programação permite criar aplicações, sites, jogos e muitos outros sistemas.\n\nExemplo: uma aplicação de calculadora recebe números, realiza operações e apresenta resultados.",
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
                    "Um programa é formado por instruções organizadas.\n\nO computador interpreta essas instruções e executa as tarefas indicadas.\n\nUm programa pode receber dados, processá-los e apresentar um resultado.\n\nExemplo: numa calculadora, introduzes dois números, escolhes uma operação e recebes o resultado.",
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
                    "Um algoritmo é uma sequência organizada de passos para resolver um problema.\n\nUsamos algoritmos diariamente, mesmo sem perceber.\n\nExemplo para preparar um chá:\n\n1. Aquecer a água.\n2. Colocar o chá numa chávena.\n3. Adicionar a água.\n4. Esperar alguns minutos.\n\nNa programação, os algoritmos ajudam a organizar a solução antes de escrever o código.",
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
                    "Uma variável é um espaço utilizado por um programa para guardar informação.\n\nPor exemplo, podemos guardar o nome de uma pessoa ou a sua idade.\n\nExemplo em pseudocódigo:\n\nnome = \"Ana\"\nidade = 25\n\nO programa pode utilizar esses valores durante a sua execução.",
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
                    "Existem várias linguagens de programação.\n\nPython é uma linguagem conhecida pela sua sintaxe simples e pela sua utilização em diferentes áreas.\n\nTambém existem Kotlin, Java, JavaScript e muitas outras.\n\nCada linguagem tem características próprias e pode ser utilizada para diferentes projetos.",
                    "Qual destas opções é uma linguagem de programação?",
                    listOf("Python", "Wi-Fi", "Bluetooth"),
                    0,
                    "Correto! Python é uma linguagem de programação."
                ),
                Lesson(
                    "O teu primeiro exemplo",
                    "Vamos observar um exemplo simples em Python:\n\nprint(\"Olá, mundo!\")\n\nA instrução print apresenta informação no ecrã.\n\nNeste exemplo, o computador apresenta a mensagem:\n\nOlá, mundo!\n\nEste é um dos primeiros exemplos utilizados por quem começa a aprender programação.",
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
    if (android.os.Build.VERSION.SDK_INT >= 33) {
    if (
        checkSelfPermission(
            android.Manifest.permission.POST_NOTIFICATIONS
        ) != android.content.pm.PackageManager.PERMISSION_GRANTED
    ) {
        requestPermissions(
            arrayOf(android.Manifest.permission.POST_NOTIFICATIONS),
            1001
        )
    }
    }

    val isRecoveryLink =
        intent.data?.scheme == "skillbridge" &&
        intent.data?.host == "auth-callback" &&
        getSharedPreferences(
            "SkillBridgeSettings",
            MODE_PRIVATE
        ).getBoolean("password_recovery_pending", false)

    // Processa a ligação recebida do Supabase.
    supabase.handleDeeplinks(intent)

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

    if (
        getSharedPreferences("SkillBridgeSettings", MODE_PRIVATE)
            .getBoolean("welcome_completed", false)
    ) {
        renderScreen()
    } else {
        showWelcomeScreen()
    }

    lifecycleScope.launch {
        try {
            supabase.auth.awaitInitialization()
            val session = supabase.auth.currentSessionOrNull()
            android.util.Log.d(
    "SKILLBRIDGE_ADMIN",
    "UID recebido: ${session?.user?.id}"
)

isAuthenticated = session != null
            session?.user?.id?.let { userId ->
    registerFcmToken(userId)
            }

isAdmin = session?.user?.id == "4e720742-f7d9-4c77-9334-d3fea7338665"
            android.util.Log.d(
    "SKILLBRIDGE_ADMIN",
    "Sessão: ${session != null} | Administrador: $isAdmin"
)
        } catch (e: Exception) {
    isAuthenticated = false
    isAdmin = false

    android.util.Log.e(
        "SKILLBRIDGE_ADMIN",
        "Erro ao recuperar sessão do Supabase",
        e
    )
        }

        authReady = true
        if (isAuthenticated) {
    try {
        refreshUnreadNotificationsCount()
    } catch (e: Exception) {
        android.util.Log.e(
            "SKILLBRIDGE_NOTIFICATIONS",
            "Erro ao actualizar notificações",
            e
        )
    }
        }
android.widget.Toast.makeText(
    this@MainActivity,
    "Sessão: $isAuthenticated | Administrador: $isAdmin",
    android.widget.Toast.LENGTH_LONG
).show()
        
if (isRecoveryLink && isAuthenticated) {

    getSharedPreferences(
        "SkillBridgeSettings",
        MODE_PRIVATE
    ).edit()
        .putBoolean("password_recovery_pending", false)
        .apply()

    showChangePasswordDialog()

} else {

    val notificationScreen =
        intent.getStringExtra("screen")

    when (notificationScreen) {
        "USER_MESSAGES" -> {
            currentScreen = Screen.USER_MESSAGES
        }

        "NOTIFICATIONS" -> {
            currentScreen = Screen.NOTIFICATIONS
        }
    }

    renderScreen()
}

    }
}
    override fun onResume() {
    super.onResume()

    if (authReady && isAuthenticated) {
        lifecycleScope.launch {
            try {
                refreshUnreadNotificationsCount()
                renderScreen()
            } catch (e: Exception) {
                android.util.Log.e(
                    "SKILLBRIDGE_NOTIFICATIONS",
                    "Erro ao actualizar o contador",
                    e
                )
            }
        }
    }
    }
    



private fun loadAvatar(
    userId: String,
    imageView: ImageView
) {
    imageView.setImageResource(
        R.drawable.avatar_default
    )

    if (userId.isBlank()) return

    if (supabase.auth.currentUserOrNull() == null) return

    imageView.tag = userId

    lifecycleScope.launch {
        try {
            val imageBytes = withContext(Dispatchers.IO) {
                supabase.storage
                    .from("avatars")
                    .downloadAuthenticated("$userId/avatar.jpg")
            }

            // Evita mostrar a fotografia errada numa imagem reutilizada.
            if (imageView.tag != userId) return@launch

            // Confirma novamente que existe uma sessão.
            if (supabase.auth.currentUserOrNull() == null) {
                imageView.setImageResource(
                    R.drawable.avatar_default
                )
                return@launch
            }

            val bitmap = BitmapFactory.decodeByteArray(
                imageBytes,
                0,
                imageBytes.size
            )

            if (bitmap != null && imageView.tag == userId) {
                imageView.setImageBitmap(bitmap)
            }

        } catch (e: Exception) {
            android.util.Log.e(
                "SKILLBRIDGE_AVATAR",
                "Erro ao carregar fotografia do utilizador: $userId",
                e
            )

            if (imageView.tag == userId) {
                imageView.setImageResource(
                    R.drawable.avatar_default
                )
            }
        }
    }
}


private fun createPublicationAuthorAvatar(
    authorId: String
): ImageView {
    val avatar = ImageView(this)

    val size = (44 * resources.displayMetrics.density).toInt()

    avatar.layoutParams = android.widget.LinearLayout.LayoutParams(
        size,
        size
    )

    avatar.scaleType = ImageView.ScaleType.CENTER_CROP
    avatar.setImageResource(R.drawable.avatar_default)

    if (supabase.auth.currentUserOrNull() != null) {
        loadAvatar(authorId, avatar)
    }

    return avatar
}



    
private suspend fun refreshUnreadNotificationsCount() {
    if (!isAuthenticated) {
        unreadNotificationsCount = 0
        return
    }

    val session = supabase.auth.currentSessionOrNull()

    val userId = session?.user?.id ?: run {
        unreadNotificationsCount = 0
        return
    }

    val messages = supabase
        .from("contact_messages")
        .select {
            filter {
                eq("user_id", userId)
                eq("admin_reply_read", false)
            }
        }
        .decodeList<ContactMessage>()

    unreadNotificationsCount = messages.count {
        !it.admin_reply.isNullOrBlank() &&
        it.status == "answered"
    }
}


private fun registerFcmToken(userId: String) {
    FirebaseMessaging.getInstance().token
        .addOnCompleteListener { task ->

            if (!task.isSuccessful) {
                android.util.Log.e(
                    "SKILLBRIDGE_FCM",
                    "Não foi possível obter o token Firebase.",
                    task.exception
                )
                return@addOnCompleteListener
            }

            val token = task.result

            lifecycleScope.launch {
                try {
                    supabase
                        .from("device_tokens")
                        .upsert(
                            DeviceTokenInsert(
                                token = token,
                                user_id = userId
                            )
                        )

                    android.util.Log.d(
                        "SKILLBRIDGE_FCM",
                        "Token registado no Supabase."
                    )

                } catch (e: Exception) {
                    android.util.Log.e(
                        "SKILLBRIDGE_FCM",
                        "Erro ao guardar o token no Supabase.",
                        e
                    )
                }
            }
        }
}


    
override fun onNewIntent(intent: Intent) {
    super.onNewIntent(intent)
    setIntent(intent)

    val isRecoveryLink =
        intent.data?.scheme == "skillbridge" &&
        intent.data?.host == "auth-callback" &&
        getSharedPreferences(
            "SkillBridgeSettings",
            MODE_PRIVATE
        ).getBoolean("password_recovery_pending", false)

    supabase.handleDeeplinks(intent)

    lifecycleScope.launch {
        try {
            isAuthenticated =
                supabase.auth.currentSessionOrNull() != null
        } catch (_: Exception) {
            isAuthenticated = false
        }

        authReady = true

        if (isRecoveryLink && isAuthenticated) {

            getSharedPreferences(
                "SkillBridgeSettings",
                MODE_PRIVATE
            ).edit()
                .putBoolean("password_recovery_pending", false)
                .apply()

            showChangePasswordDialog()

        } else {

            val notificationScreen =
                intent.getStringExtra("screen")

            val destination = when (notificationScreen) {
                "USER_MESSAGES" -> Screen.USER_MESSAGES
                "NOTIFICATIONS" -> Screen.NOTIFICATIONS
                else -> null
            }

            if (destination != null && isAuthenticated) {
                currentScreen = destination
                renderScreen()

            } else if (currentScreen == Screen.ACCOUNT) {
                renderScreen()
            }
        }
    }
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


private fun chooseAvatar() {
    if (!isAuthenticated) {
        showMessage("Inicia sessão para alterar a fotografia.")
        return
    }

    val options = arrayOf(
        "📷 Tirar fotografia",
        "🖼️ Escolher da Galeria"
    )

    AlertDialog.Builder(this)
        .setTitle("Alterar fotografia de perfil")
        .setItems(options) { _, which ->
            when (which) {
                0 -> avatarCameraLauncher.launch(null)
                1 -> avatarPicker.launch("image/*")
            }
        }
        .setNegativeButton("Cancelar", null)
        .show()
}





private fun uploadAvatar(uri: android.net.Uri) {
    lifecycleScope.launch {
        try {
            val imageBytes = withContext(Dispatchers.IO) {
                compressAvatar(uri)
            }

            uploadAvatarBytes(imageBytes)

        } catch (e: Exception) {
            android.util.Log.e(
                "SKILLBRIDGE_AVATAR",
                "Erro ao processar fotografia",
                e
            )

            showMessage(
                "Erro ao enviar fotografia: ${e.message ?: "Erro desconhecido"}"
            )
        }
    }
}

private suspend fun uploadAvatarBytes(imageBytes: ByteArray) {
    supabase.auth.awaitInitialization()

    val user = supabase.auth.currentUserOrNull()

    if (user == null) {
        showMessage("Inicia sessão primeiro.")
        return
    }

    if (imageBytes.isEmpty()) {
        showMessage("Não foi possível processar a fotografia.")
        return
    }

    if (imageBytes.size > 5 * 1024 * 1024) {
        showMessage("A fotografia ultrapassa o limite de 5 MB.")
        return
    }

    supabase.storage
        .from("avatars")
        .upload(
            path = "${user.id}/avatar.jpg",
            data = imageBytes
        ) {
            upsert = true
        }

    showMessage("Fotografia enviada com sucesso!")
    showProfile()
}




private fun compressAvatar(uri: android.net.Uri): ByteArray {

    val maxDimension = 1024

    // Ler a fotografia uma única vez.
    val inputBytes = contentResolver
        .openInputStream(uri)
        ?.use { it.readBytes() }
        ?: throw Exception("Não foi possível carregar a fotografia.")

    if (inputBytes.isEmpty()) {
        throw Exception("A fotografia está vazia.")
    }

    // Obter as dimensões.
    val bounds = BitmapFactory.Options().apply {
        inJustDecodeBounds = true
    }

    BitmapFactory.decodeByteArray(
        inputBytes, 0, inputBytes.size, bounds
    )

    if (bounds.outWidth <= 0 || bounds.outHeight <= 0) {
        throw Exception("Formato de fotografia inválido.")
    }

    var sampleSize = 1

    while (
        bounds.outWidth / sampleSize > maxDimension * 2 ||
        bounds.outHeight / sampleSize > maxDimension * 2
    ) {
        sampleSize *= 2
    }

    val options = BitmapFactory.Options().apply {
        inSampleSize = sampleSize
    }

    val originalBitmap = BitmapFactory.decodeByteArray(
        inputBytes, 0, inputBytes.size, options
    ) ?: throw Exception("Não foi possível processar a fotografia.")

    var finalBitmap: Bitmap? = null

    try {
        val scale = minOf(
            1f,
            maxDimension.toFloat() / originalBitmap.width,
            maxDimension.toFloat() / originalBitmap.height
        )

        finalBitmap = if (scale < 1f) {
            Bitmap.createScaledBitmap(
                originalBitmap,
                (originalBitmap.width * scale).toInt().coerceAtLeast(1),
                (originalBitmap.height * scale).toInt().coerceAtLeast(1),
                true
            )
        } else {
            originalBitmap
        }

        val output = ByteArrayOutputStream()

        if (!finalBitmap.compress(
                Bitmap.CompressFormat.JPEG,
                90,
                output
            )
        ) {
            throw Exception("Não foi possível comprimir a fotografia.")
        }

        return output.toByteArray()

    } finally {
        if (finalBitmap !== originalBitmap) {
            finalBitmap?.recycle()
        }

        originalBitmap.recycle()
    }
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
    val corBotao = when {
        texto.contains("Explorar", ignoreCase = true) ->
            Color.rgb(36, 99, 235)

        texto.contains("sessão", ignoreCase = true) ||
        texto.contains("conta", ignoreCase = true) ->
            Color.rgb(16, 43, 80)

        texto.contains("Aprendizagem", ignoreCase = true) ->
            Color.rgb(54, 163, 247)

        texto.contains("Oportunidades", ignoreCase = true) ->
            Color.rgb(22, 160, 133)

        texto.contains("Emprego", ignoreCase = true) ->
            Color.rgb(38, 119, 190)

        texto.contains("Bolsas", ignoreCase = true) ->
            Color.rgb(244, 183, 64)

        texto.contains("Formação", ignoreCase = true) ->
            Color.rgb(119, 86, 190)

        texto.contains("remoto", ignoreCase = true) ->
            Color.rgb(35, 155, 180)

        texto.contains("Assistente", ignoreCase = true) ->
            Color.rgb(112, 82, 210)

        texto.contains("idioma", ignoreCase = true) ->
            Color.rgb(90, 110, 135)

        else -> Color.rgb(36, 99, 235)
    }

    return Button(this).apply {
        text = texto
        textSize = 15f
        isAllCaps = false

        setTextColor(
            if (texto.contains("Bolsas", ignoreCase = true)) {
                Color.rgb(16, 43, 80)
            } else {
                Color.WHITE
            }
        )

        background = android.graphics.drawable.GradientDrawable().apply {
            setColor(corBotao)
            cornerRadius = dp(14).toFloat()
        }

        setPadding(dp(18), dp(12), dp(18), dp(12))
        minHeight = dp(54)
        elevation = dp(4).toFloat()

        setOnClickListener { acao() }
    }
}

private fun criarBotaoNotificacoes(): android.widget.FrameLayout {
    val container = android.widget.FrameLayout(this)

    val temNotificacoes = unreadNotificationsCount > 0

    val sino = TextView(this).apply {
        text = "🔔"
        textSize = 23f
        gravity = Gravity.CENTER
        setTextColor(Color.WHITE)

        background = android.graphics.drawable.GradientDrawable().apply {
            setColor(
                if (temNotificacoes) {
                    Color.rgb(36, 99, 235)
                } else {
                    Color.rgb(16, 43, 80)
                }
            )
            cornerRadius = dp(14).toFloat()
        }

        setPadding(dp(12), 0, dp(12), 0)
        minWidth = dp(48)
        minimumHeight = dp(48)
        contentDescription = "Notificações"
        setOnClickListener {
            navigateTo(Screen.NOTIFICATIONS)
        }
    }

    container.addView(
        sino,
        android.widget.FrameLayout.LayoutParams(
            dp(52),
            dp(52)
        )
    )

    if (temNotificacoes) {
        val contador = TextView(this).apply {
            text = if (unreadNotificationsCount > 99) {
                "99+"
            } else {
                unreadNotificationsCount.toString()
            }

            textSize = 11f
            gravity = Gravity.CENTER
            setTextColor(Color.WHITE)
            setTypeface(null, android.graphics.Typeface.BOLD)

            background = android.graphics.drawable.GradientDrawable().apply {
                setColor(Color.rgb(220, 38, 38))
                cornerRadius = dp(20).toFloat()
            }

            setPadding(dp(5), 0, dp(5), 0)
        }

        val contadorParams =
            android.widget.FrameLayout.LayoutParams(
                dp(25),
                dp(22),
                Gravity.TOP or Gravity.END
            )

        container.addView(contador, contadorParams)
    }

    return container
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
            "coming_soon" to listOf("Esta área está em preparação.", "This area is being prepared.", "Esta área está en preparación.", "Cette section est en préparation.", "Dieser Bereich wird vorbereitet.", "هذا القسم قيد الإعداد.", "此区域正在准备中。"),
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
            "complete_lesson" to listOf("Concluir lição", "Complete lesson", "Completar lección", "Terminer la leçon", "Lektion abschließen", "إكمال الدرس", "完成课程"),
            "lesson_done" to listOf("Lição concluída!", "Lesson completed!", "¡Lección completada!", "Leçon terminée !", "Lektion abgeschlossen!", "تم إكمال الدرس!", "课程已完成！"),
            "course_progress" to listOf("Progresso", "Progress", "Progreso", "Progression", "Fortschritt", "التقدم", "学习进度"),
            "quiz" to listOf("Exercício", "Exercise", "Ejercicio", "Exercice", "Übung", "تمرين", "练习"),
            "check_answer" to listOf("Verificar resposta", "Check answer", "Comprobar respuesta", "Vérifier la réponse", "Antwort prüfen", "تحقق من الإجابة", "检查答案"),
            "correct" to listOf("Resposta correta!", "Correct answer!", "¡Respuesta correcta!", "Bonne réponse !", "Richtige Antwort!", "إجابة صحيحة!", "回答正确！"),
            "incorrect" to listOf("Resposta incorreta.", "Incorrect answer.", "Respuesta incorrecta.", "Mauvaise réponse.", "Falsche Antwort.", "إجابة غير صحيحة.", "回答错误。"),
            "score" to listOf("Pontuação", "Score", "Puntuación", "Score", "Punktzahl", "النتيجة", "分数"),
            "continue" to listOf("Continuar", "Continue", "Continuar", "Continuer", "Weiter", "متابعة", "继续"),
                    "my_publications" to listOf("As minhas publicações", "My publications", "Mis publicaciones", "Mes publications", "Meine Veröffentlichungen", "منشوراتي", "我的 публикаations"),
            "my_publications_description" to listOf(
                "Aqui podes acompanhar as publicações que criaste e consultar o respetivo estado.",
                "Here you can track the publications you created and check their status.",
                "Aquí puedes consultar las publicaciones que has creado y su estado.",
                "Ici, vous pouvez suivre vos publications et consulter leur état.",
                "Hier kannst du deine Veröffentlichungen und ihren Status verfolgen.",
                "هنا يمكنك متابعة المنشورات التي أنشأتها والتحقق من حالتها.",
                "在这里，你可以查看自己创建的发布内容及其状态。"
            ),
            "publication_not_found" to listOf("Publicação não encontrada", "Publication not found", "Publicación no encontrada", "Publication introuvable", "Veröffentlichung nicht gefunden", "المنشور غير موجود", "未找到发布内容"),
            "publication_category" to listOf("Categoria", "Category", "Categoría", "Catégorie", "Kategorie", "الفئة", "类别"),
            "publication_status" to listOf("Estado", "Status", "Estado", "Statut", "Status", "الحالة", "状态"),
            "publication_country" to listOf("País", "Country", "País", "Pays", "Land", "البلد", "国家"),
            "country_not_indicated" to listOf("Não indicado", "Not specified", "No indicado", "Non indiqué", "Nicht angegeben", "غير محدد", "未注明"),
            "no_publications" to listOf("Ainda não criaste nenhuma publicação.", "You haven't created any publications yet.", "Todavía no has creado ninguna publicación.", "Vous n'avez encore créé aucune publication.", "Du hast noch keine Veröffentlichungen erstellt.", "لم تنشئ أي منشورات بعد.", "你还没有创建任何发布内容。"),
            "status_pending" to listOf("A aguardar aprovação", "Awaiting approval", "Pendiente de aprobación", "En attente d'approbation", "Wartet auf Genehmigung", "بانتظار الموافقة", "等待审核"),
            "status_published" to listOf("Publicada", "Published", "Publicada", "Publiée", "Veröffentlicht", "تم النشر", "已发布"),
            "status_rejected" to listOf("Rejeitada", "Rejected", "Rechazada", "Rejetée", "Abgelehnt", "مرفوضة", "已拒绝"),
            "status_closed" to listOf("Encerrada", "Closed", "Cerrada", "Clôturée", "Geschlossen", "مغلقة", "已关闭"),
            "session_expired" to listOf("A tua sessão terminou. Inicia sessão novamente.", "Your session has expired. Please sign in again.", "Tu sesión ha caducado. Inicia sesión de nuevo.", "Votre session a expiré. Veuillez vous reconnecter.", "Deine Sitzung ist abgelaufen. Bitte melde dich erneut an.", "انتهت جلستك. يرجى تسجيل الدخول مرة أخرى.", "你的会话已过期，请重新登录。"),
            "user_not_identified" to listOf("Não foi possível identificar o utilizador.", "Unable to identify the user.", "No se pudo identificar al usuario.", "Impossible d'identifier l'utilisateur.", "Der Benutzer konnte nicht identifiziert werden.", "تعذر تحديد هوية المستخدم.", "无法识别用户。"),
            "error_loading_publications" to listOf("Erro ao carregar as tuas publicações", "Error loading your publications", "Error al cargar tus publicaciones", "Erreur lors du chargement de vos publications", "Fehler beim Laden deiner Veröffentlichungen", "حدث خطأ أثناء تحميل منشوراتك", "加载你的发布内容时出错")
        )

        val index = when {
            tag.startsWith("pt", true) -> 0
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
    
private fun translatePublicationCategory(category: String): String {
    val language = resources.configuration.locales[0].language

    val index = when (language) {
        "pt" -> 0
        "en" -> 1
        "es" -> 2
        "fr" -> 3
        "de" -> 4
        "ar" -> 5
        "zh" -> 6
        else -> 0
    }

    val translations = mapOf(
        "employment" to listOf(
            "Emprego", "Employment", "Empleo",
            "Emploi", "Beschäftigung", "التوظيف", "就业"
        ),
        "scholarships" to listOf(
            "Bolsas de estudo", "Scholarships", "Becas",
            "Bourses d'études", "Stipendien", "المنح الدراسية", "奖学金"
        ),
        "training" to listOf(
            "Formação", "Training", "Formación",
            "Formation", "Ausbildung", "التدريب", "培训"
        ),
        "remote_work" to listOf(
            "Trabalho remoto", "Remote Work", "Trabajo remoto",
            "Télétravail", "Fernarbeit", "العمل عن بعد", "远程工作"
        ),
        "sales" to listOf(
            "Vendas", "Sales", "Ventas",
            "Ventes", "Verkauf", "المبيعات", "销售"
        )
    )

    return translations[category]?.get(index) ?: category
}


    
private fun createLayout(): LinearLayout {
    val layout = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        gravity = Gravity.TOP or Gravity.CENTER_HORIZONTAL
        setPadding(dp(20), dp(12), dp(20), dp(24))
        setBackgroundColor(Color.rgb(243, 246, 251))
    }

    addMenuBar(layout)
    return layout
}


    private fun createScrollLayout(): LinearLayout {
        val content = createLayout()
        val scroll = ScrollView(this)
        scroll.addView(content)
        setContentView(scroll)
        return content
    }

    

private fun addMenuBar(layout: LinearLayout) {

    val bar = android.widget.FrameLayout(this).apply {
        setPadding(dp(14), dp(6), dp(10), dp(6))
        background = android.graphics.drawable.GradientDrawable().apply {
            setColor(Color.WHITE)
            cornerRadius = dp(16).toFloat()
        }
        elevation = dp(3).toFloat()
    }

    // Logótipo rigorosamente ao centro
    val brand = TextView(this).apply {
        text = "✦ SkillBridge AI"
        textSize = 19f
        setTextColor(Color.rgb(16, 43, 80))
        setTypeface(null, android.graphics.Typeface.BOLD)
        gravity = Gravity.CENTER
    }

    val brandParams = android.widget.FrameLayout.LayoutParams(
        android.widget.FrameLayout.LayoutParams.MATCH_PARENT,
        dp(52),
        Gravity.CENTER
    )
    bar.addView(brand, brandParams)

    // Menu à esquerda
    val menuButton = criarBotao("☰ Menu") {
        showMainMenu()
    }

    val menuParams = android.widget.FrameLayout.LayoutParams(
        android.widget.FrameLayout.LayoutParams.WRAP_CONTENT,
        dp(48),
        Gravity.START or Gravity.CENTER_VERTICAL
    )
    bar.addView(menuButton, menuParams)

    // Sino de notificações à direita
    val notificationButton = criarBotaoNotificacoes()

    val notificationParams =
        android.widget.FrameLayout.LayoutParams(
            dp(52),
            dp(52),
            Gravity.END or Gravity.CENTER_VERTICAL
        )
    bar.addView(notificationButton, notificationParams)

    val barParams = LinearLayout.LayoutParams(
        LinearLayout.LayoutParams.MATCH_PARENT,
        dp(64)
    )
    barParams.bottomMargin = dp(16)
    layout.addView(bar, barParams)

    val divider = View(this).apply {
        setBackgroundColor(Color.rgb(220, 229, 241))
    }

    val dividerParams = LinearLayout.LayoutParams(
        LinearLayout.LayoutParams.MATCH_PARENT,
        dp(1)
    )
    dividerParams.bottomMargin = dp(20)
    layout.addView(divider, dividerParams)
}



    
private fun showMainMenu() {
    val options = mutableListOf(
        "Iniciar sessão / Criar conta",
        "Início",
        "Aprendizagem",
        "Oportunidades",
        "Emprego",
        "Bolsas de estudo",
        "Formação",
        "Trabalho remoto",
        "Assistente AI",
        "Sobre nós",
        "Contacto",
        "Definições"
    )

    val destinations = mutableListOf(
        Screen.ACCOUNT,
        Screen.HOME,
        Screen.LEARNING,
        Screen.OPPORTUNITIES,
        Screen.EMPLOYMENT,
        Screen.SCHOLARSHIPS,
        Screen.TRAINING,
        Screen.REMOTE_WORK,
        Screen.ASSISTANT,
        Screen.ABOUT,
        Screen.CONTACT,
        Screen.SETTINGS
    )

    // Opções exclusivas do administrador
    if (isAdmin) {
        options.add("📢 Administração – Anúncios")
        destinations.add(Screen.ADMIN_ANNOUNCEMENTS)
    }

    AlertDialog.Builder(this)
        .setTitle("SkillBridge AI")
        .setItems(options.toTypedArray()) { _, which ->
            navigateTo(destinations[which])
        }
        .setNegativeButton("Fechar", null)
        .show()
}

    
private fun addTitle(layout: LinearLayout, text: String) {
    val title = TextView(this).apply {
        this.text = text
        textSize = 26f
        setTextColor(Color.rgb(16, 43, 80))
        gravity = Gravity.CENTER
        setPadding(dp(8), dp(14), dp(8), dp(20))
        setTypeface(null, android.graphics.Typeface.BOLD)
    }
    layout.addView(title)
}


    
private fun addText(layout: LinearLayout, text: String, size: Float = 17f) {
    val view = TextView(this).apply {
        this.text = text
        textSize = size
        setTextColor(Color.rgb(38, 52, 73))
        gravity = Gravity.CENTER
        setPadding(dp(10), dp(10), dp(10), dp(16))
        setLineSpacing(dp(3).toFloat(), 1f)
    }
    layout.addView(view)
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
        params.bottomMargin = dp(10)
        layout.addView(button, params)
    }
    private fun showMessage(message: String) {
    android.widget.Toast.makeText(
        this,
        message,
        android.widget.Toast.LENGTH_LONG
    ).show()
    }

private fun sendContactMessage(
    name: String,
    email: String,
    subject: String,
    message: String
) {
    lifecycleScope.launch {
        try {
            val session = supabase.auth.currentSessionOrNull()

            if (session == null) {
                isAuthenticated = false
                showMessage(
                    "Inicia sessão para poderes enviar uma mensagem."
                )
                return@launch
            }

            isAuthenticated = true

            supabase.from("contact_messages").insert(
                ContactMessageInsert(
                    name = name,
                    email = email,
                    subject = subject,
                    message = message,
                    user_id = session.user?.id
    ?: throw IllegalStateException("Sessão sem identificador de utilizador.")
                )
            )

            showMessage("Mensagem enviada com sucesso!")

        } catch (e: Exception) {
            showMessage(
                "Não foi possível enviar a mensagem: ${e.message}"
            )
        }
    }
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

        // Aprendizagem
        Screen.LEARNING -> showLearning()
        Screen.COURSE -> showCourse()
        Screen.MODULE -> showModule()
        Screen.LESSON -> showLesson()
        Screen.QUIZ -> showQuiz()

        // Oportunidades
        Screen.OPPORTUNITIES -> showOpportunities()
        Screen.EMPLOYMENT -> showCategory(
            "💼 Emprego",
            "Oportunidades profissionais de diferentes países e setores."
        )
        Screen.SCHOLARSHIPS -> showCategory(
            "🎓 Bolsas de estudo",
            "Bolsas, apoios e programas de financiamento dos estudos."
        )
        Screen.TRAINING -> showCategory(
            "📖 Formação",
            "Cursos, programas de formação e desenvolvimento de competências."
        )
        Screen.REMOTE_WORK -> showCategory(
            "🌐 Trabalho remoto",
            "Oportunidades de trabalho remoto e colaboração internacional."
        )

        // Marketplace e publicações
        Screen.EXPLORE_PUBLICATIONS -> showExplorePublications()
        Screen.CREATE_PUBLICATION -> showPublicationCategories()
        Screen.MY_PUBLICATIONS -> showMyPublications()
        Screen.PUBLICATION_DETAILS -> showPublicationDetails()

        // Empresas e instituições
        Screen.ORGANIZATION_PROFILE -> showOrganizationProfile()
        Screen.CREATE_ORGANIZATION -> showCreateOrganization()

        // Outras funcionalidades
        Screen.ASSISTANT -> showAssistant()
        Screen.SETTINGS -> showSettings()
        Screen.ACCOUNT -> showAccount()
        Screen.PROFILE -> showProfile()
        Screen.ABOUT -> showAbout()
        Screen.CONTACT -> showContact()

        // Mensagens e notificações
        Screen.USER_MESSAGES -> showUserMessages()
        Screen.NOTIFICATIONS -> showNotifications()

        // Administração
        Screen.ADMIN_MESSAGES -> {
            try {
                if (isAdmin) {
                    showAdminMessages()
                } else {
                    showHome()
                    showAccessDenied()
                }
            } catch (e: Exception) {
                android.util.Log.e(
                    "SKILLBRIDGE_ADMIN",
                    "Erro ao abrir painel de administração",
                    e
                )
                showMessage(
                    "Erro ao abrir administração: ${e.message}"
                )
            }
        }

        Screen.ADMIN_ANNOUNCEMENTS -> {
            if (isAdmin) {
                showAdminAnnouncements()
            } else {
                showHome()
                showAccessDenied()
            }
        }
    }
}

private fun showAccessDenied() {
    showMessage("Acesso de administrador não autorizado.")
}



private fun showWelcomeScreen() {
    val layout = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        gravity = Gravity.CENTER
        setPadding(dp(28), dp(24), dp(28), dp(24))
        setBackgroundColor(azulEscuro)
    }

    val title = TextView(this).apply {
        text = "SkillBridge AI"
        textSize = 30f
        setTextColor(branco)
        gravity = Gravity.CENTER
        setTypeface(null, android.graphics.Typeface.BOLD)
    }
    layout.addView(title)

    val subtitle = TextView(this).apply {
        text = "Aprende competências. Descobre oportunidades. Constrói o teu futuro."
        textSize = 17f
        setTextColor(branco)
        gravity = Gravity.CENTER
        setPadding(0, dp(18), 0, dp(28))
    }
    layout.addView(subtitle)

    addButton(layout, "Começar") {
        android.widget.Toast.makeText(
            this,
            "Botão Começar foi pressionado!",
            android.widget.Toast.LENGTH_LONG
        ).show()

        try {
            getSharedPreferences("SkillBridgeSettings", MODE_PRIVATE)
                .edit()
                .putBoolean("welcome_completed", true)
                .apply()

            currentScreen = Screen.HOME
            navigationStack.clear()

            renderScreen()

        } catch (e: Exception) {
            android.widget.Toast.makeText(
                this,
                "Erro ao abrir a página inicial: ${e.message}",
                android.widget.Toast.LENGTH_LONG
            ).show()
        }
    }

    addButton(layout, "Idioma") {
        showLanguageDialog()
    }

    setContentView(layout)
}




private fun showHome() {
    val layout = createScrollLayout()


    // Apresentação
    addTitle(layout, "O teu futuro começa aqui.")

    val intro = TextView(this).apply {
        text = "Aprende competências, descobre oportunidades e utiliza a inteligência artificial para construir o teu futuro."
        textSize = 17f
        setTextColor(Color.rgb(38, 52, 73))
        gravity = Gravity.CENTER
        setPadding(dp(12), dp(8), dp(12), dp(20))
    }
    layout.addView(intro)

    // Botões independentes de autenticação
    val authButtons = LinearLayout(this).apply {
        orientation = LinearLayout.HORIZONTAL
        gravity = Gravity.CENTER
    }

    val loginButton = criarBotao("Iniciar sessão") {
    showLoginDialog()
}.apply {
    setBackgroundTintList(
        android.content.res.ColorStateList.valueOf(
            Color.rgb(25, 118, 210)
        )
    )
}

val registerButton = criarBotao("Criar conta") {
    showRegisterDialog()
}.apply {
    setBackgroundTintList(
        android.content.res.ColorStateList.valueOf(
            Color.rgb(46, 125, 50)
        )
    )
}

    val loginParams = LinearLayout.LayoutParams(
        0,
        dp(52),
        1f
    )
    loginParams.setMargins(dp(4), 0, dp(6), 0)

    val registerParams = LinearLayout.LayoutParams(
        0,
        dp(52),
        1f
    )
    registerParams.setMargins(dp(6), 0, dp(4), 0)

    authButtons.addView(loginButton, loginParams)
    authButtons.addView(registerButton, registerParams)

    val authParams = LinearLayout.LayoutParams(
        LinearLayout.LayoutParams.MATCH_PARENT,
        LinearLayout.LayoutParams.WRAP_CONTENT
    )
    authParams.setMargins(0, dp(8), 0, dp(18))
    layout.addView(authButtons, authParams)

    // Explorar plataforma
    addButton(layout, "🚀 Explorar a plataforma") {
        navigateTo(Screen.DASHBOARD)
    }

    addButton(layout, "Aprendizagem") {
        navigateTo(Screen.LEARNING)
    }

    addButton(layout, "Oportunidades") {
        navigateTo(Screen.OPPORTUNITIES)
    }

    addButton(layout, "🤖 Assistente AI") {
    navigateTo(Screen.ASSISTANT)
    }
    val announcementsButton = criarBotao("📢 Criar anúncios e Novidades") {
    showCreatePublication()
}.apply {
    setBackgroundTintList(
        android.content.res.ColorStateList.valueOf(
            Color.rgb(239, 108, 0)
        )
    )
}

layout.addView(announcementsButton)

    val sectionTitle = TextView(this).apply {
        text = "DESCOBRE O QUE PODES ALCANÇAR"
        textSize = 17f
        setTextColor(Color.rgb(16, 43, 80))
        setTypeface(null, android.graphics.Typeface.BOLD)
        setPadding(dp(8), dp(24), dp(8), dp(14))
    }
    layout.addView(sectionTitle)

    
    // Quadro único das categorias
    val categoriesPanel = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        setPadding(dp(10), dp(12), dp(10), dp(12))
        background = android.graphics.drawable.GradientDrawable().apply {
            setColor(Color.WHITE)
            cornerRadius = dp(20).toFloat()
            setStroke(dp(1), Color.rgb(225, 233, 244))
        }
        elevation = dp(3).toFloat()
    }

    var currentRow = LinearLayout(this).apply {
        orientation = LinearLayout.HORIZONTAL
    }
    var cardsInRow = 0

    fun addHomeCard(
        imageRes: Int,
        title: String,
        description: String,
        buttonText: String,
        publicationCategory: String
    ) {
        val card = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(8), dp(8), dp(8), dp(10))
            background = android.graphics.drawable.GradientDrawable().apply {
                setColor(Color.rgb(248, 250, 253))
                cornerRadius = dp(14).toFloat()
                setStroke(dp(1), Color.rgb(225, 233, 244))
            }
        }

        val image = ImageView(this).apply {
            setImageResource(imageRes)
            scaleType = ImageView.ScaleType.CENTER_CROP
        }

        card.addView(image, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            dp(105)
        ))

        val heading = TextView(this).apply {
            text = title
            textSize = 16f
            setTextColor(Color.rgb(16, 43, 80))
            setTypeface(null, android.graphics.Typeface.BOLD)
            gravity = Gravity.CENTER
            setPadding(0, dp(8), 0, dp(6))
        }
        card.addView(heading)

        val detail = TextView(this).apply {
            text = description
            textSize = 12f
            setTextColor(Color.rgb(85, 101, 122))
            gravity = Gravity.CENTER
        }
        card.addView(detail)

        card.addView(criarBotao(buttonText) {
            selectedPublicationCategory = publicationCategory
            navigateTo(Screen.EXPLORE_PUBLICATIONS)
        })

        val params = LinearLayout.LayoutParams(
            0,
            LinearLayout.LayoutParams.WRAP_CONTENT,
            1f
        )
        params.setMargins(dp(4), dp(4), dp(4), dp(8))
        currentRow.addView(card, params)

        cardsInRow++

        if (cardsInRow == 2) {
            categoriesPanel.addView(currentRow)
            currentRow = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
            }
            cardsInRow = 0
        }
    }


    // 01 - Emprego
    addHomeCard(
        R.drawable.img_01_emprego,
        "Emprego",
        "Encontra oportunidades profissionais.",
        "Explorar emprego",
        "job"
    )

    // 02 - Bolsas de estudo
    addHomeCard(
        R.drawable.img_02_bolsas_de_estudo,
        "Bolsas de estudo",
        "Descobre bolsas e possibilidades de financiamento.",
        "Ver bolsas de estudo",
        "scholarship"
    )

    // 03 - Formação
    addHomeCard(
        R.drawable.img_03_formacao,
        "Formação",
        "Encontra formações para desenvolver o teu potencial.",
        "Ver formações",
        "training"
    )

    // 04 - Cursos
    addHomeCard(
        R.drawable.img_04_cursos,
        "Cursos",
        "Descobre cursos e novas oportunidades de aprendizagem.",
        "Explorar cursos",
        "course"
    )

    // 05 - Estágios
    addHomeCard(
        R.drawable.img_05_estagios,
        "Estágios",
        "Encontra oportunidades para ganhar experiência profissional.",
        "Ver estágios",
        "internship"
    )

    // 06 - Trabalho remoto
    addHomeCard(
        R.drawable.img_06_trabalho_remoto,
        "Trabalho remoto",
        "Explora oportunidades de trabalho à distância.",
        "Ver trabalho remoto",
        "remote_work"
    )

    // 07 - Compra e venda
    addHomeCard(
        R.drawable.img_07_compra_e_venda,
        "Compra e venda",
        "Descobre oportunidades de compra e venda na plataforma.",
        "Explorar compra e venda",
        "product"
    )

    // 08 - Produtos
    addHomeCard(
        R.drawable.img_08_produtos,
        "Produtos",
        "Descobre produtos publicados na SkillBridge AI.",
        "Ver produtos",
        "product"
    )

    // 09 - Serviços
    addHomeCard(
        R.drawable.img_09_servicos,
        "Serviços",
        "Encontra serviços e soluções disponíveis.",
        "Ver serviços",
        "service"
    )

    // 10 - Projetos
    addHomeCard(
        R.drawable.img_10_projetos,
        "Projetos",
        "Descobre projetos e novas possibilidades de colaboração.",
        "Explorar projetos",
        "project"
    )

    // 11 - Talentos
    addHomeCard(
        R.drawable.img_11_talentos,
        "Talentos",
        "Descobre profissionais e os seus talentos.",
        "Explorar talentos",
        "talent"
    )

    // 12 - Parcerias
    addHomeCard(
        R.drawable.img_12_parcerias,
        "Parcerias",
        "Encontra oportunidades de colaboração e parceria.",
        "Ver parcerias",
        "partnership"
    )

    // 13 - Eventos
    addHomeCard(
        R.drawable.img_13_eventos,
        "Eventos",
        "Descobre eventos e atividades relevantes.",
        "Ver eventos",
        "event"
    )

    // 14 - Iniciativas
    addHomeCard(
        R.drawable.img_14_iniciativas,
        "Iniciativas",
        "Conhece iniciativas e oportunidades de participação.",
        "Ver iniciativas",
        "initiative"
    )

    // 15 - Outras publicações
    addHomeCard(
        R.drawable.img_15_outras_publicacoes,
        "Outras publicações",
        "Descobre outras oportunidades e publicações.",
        "Ver publicações",
        "other"
    )
    
    // Adicionar a última linha, mesmo que tenha apenas um cartão
    if (cardsInRow > 0) {
        categoriesPanel.addView(currentRow)
    }

    // Mostrar o quadro completo na página inicial
    val panelParams = LinearLayout.LayoutParams(
        LinearLayout.LayoutParams.MATCH_PARENT,
        LinearLayout.LayoutParams.WRAP_CONTENT
    )
    panelParams.bottomMargin = dp(18)

    layout.addView(categoriesPanel, panelParams)


    addText(
        layout,
        "Explora gratuitamente as áreas públicas. Algumas funcionalidades, como candidaturas e serviços pessoais, exigirão uma conta."
    )

    addButton(layout, "🌐 Alterar idioma") {
        navigateTo(Screen.SETTINGS)
    }

    if (isAuthenticated) {
        addButton(layout, "👤 O meu perfil") {
            navigateTo(Screen.PROFILE)
        }

        addButton(layout, "📥 Mensagens recebidas") {
            navigateTo(Screen.USER_MESSAGES)
        }
    }

    if (isAdmin) {
        addButton(layout, "🔒 Administração — Mensagens") {
            navigateTo(Screen.ADMIN_MESSAGES)
        }
    }
}





    private fun showDashboard() {
        val layout = createScrollLayout()

        addTitle(layout, "Bem-vindo à SkillBridge AI!")
        addText(layout, "Escolhe uma área para começar.")

        addButton(layout, "📚 ${label("learning_title")}") {
            navigateTo(Screen.LEARNING)
        }

        addButton(layout, "🌍 ${label("opportunities_title")}") {
            navigateTo(Screen.OPPORTUNITIES)
        }

        addButton(layout, "💼 Emprego") {
            navigateTo(Screen.EMPLOYMENT)
        }

        addButton(layout, "🎓 Bolsas de estudo") {
            navigateTo(Screen.SCHOLARSHIPS)
        }

        addButton(layout, "📖 Formação") {
            navigateTo(Screen.TRAINING)
        }

        addButton(layout, "🌐 Trabalho remoto") {
            navigateTo(Screen.REMOTE_WORK)
        }

        addButton(layout, "🤖 ${label("assistant_title")}") {
            navigateTo(Screen.ASSISTANT)
        }
        addButton(layout, "💬 As minhas mensagens") {
    navigateTo(Screen.USER_MESSAGES)
        }
        if (isAdmin) {
    addButton(layout, "📥 Mensagens recebidas") {
        navigateTo(Screen.ADMIN_MESSAGES)
    }
        }

        addButton(layout, "🔐 A minha conta") {
            navigateTo(Screen.ACCOUNT)
        }

        addBackButton(layout)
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

            addText(
                layout,
                "${label("course_progress")}: ${completedLessons.size}/$total"
            )

            addButton(layout, "📚 ${label("modules")}") {
                navigateTo(Screen.MODULE)
            }
        } else {
            addText(
                layout,
                "O conteúdo deste curso será desenvolvido numa próxima etapa."
            )
        }

        addBackButton(layout)
    }

    private fun showModule() {
        val layout = createScrollLayout()

        addTitle(layout, "📚 ${label("modules")}")

        programmingModules.forEachIndexed { index, module ->
            val completed = module.lessons.indices.count { lessonIndex ->
                completedLessons.contains("${index}_$lessonIndex")
            }

            addText(
                layout,
                "${module.title}\n${completed}/${module.lessons.size} ${label("lessons")}"
            )

            addButton(layout, "Abrir módulo ${index + 1}") {
                selectedModule = index
                selectedLesson = 0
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

    
private fun showOpportunities() {
    val layout = createScrollLayout()

    addTitle(layout, "🌍 Explorar a SkillBridge AI")

    addText(
        layout,
        "Descobre oportunidades, empresas, instituições, produtos, serviços, projetos e talentos numa plataforma internacional."
    )

    addButton(layout, "🔎 Explorar todas as publicações") {
        navigateTo(Screen.EXPLORE_PUBLICATIONS)
    }

    addButton(layout, "➕ Criar uma publicação") {
        navigateTo(Screen.CREATE_PUBLICATION)
    }

    addButton(layout, "📂 As minhas publicações") {
        navigateTo(Screen.MY_PUBLICATIONS)
    }

    addButton(layout, "🏢 Criar perfil empresarial ou institucional") {
        navigateTo(Screen.CREATE_ORGANIZATION)
    }

    addButton(layout, "💼 Emprego") {
        navigateTo(Screen.EMPLOYMENT)
    }

    addButton(layout, "🎓 Bolsas de estudo") {
        navigateTo(Screen.SCHOLARSHIPS)
    }

    addButton(layout, "📖 Formação e cursos") {
        navigateTo(Screen.TRAINING)
    }

    addButton(layout, "🌐 Trabalho remoto") {
        navigateTo(Screen.REMOTE_WORK)
    }

    addBackButton(layout)
}




private fun showExplorePublications() {
    val layout = createScrollLayout()

    val selectedCategory = selectedPublicationCategory

    addTitle(
        layout,
        if (selectedCategory == null) {
            "🔎 Explorar publicações"
        } else {
            "🔎 ${translatePublicationCategory(selectedCategory)}"
        }
    )

    addText(
        layout,
        "Descobre oportunidades, empresas, instituições, produtos, serviços, projetos e talentos de diferentes países."
    )

    addButton(layout, "🌍 Ver todas as publicações") {
        selectedPublicationCategory = null
        renderScreen()
    }

    lifecycleScope.launch {
        try {
            val allPublications = supabase
                .from("publications")
                .select {
                    filter {
                        eq("status", "published")
                    }
                    order("created_at", Order.DESCENDING)
                }
                .decodeList<Publication>()

            val publications = if (selectedCategory.isNullOrBlank()) {
                allPublications
            } else {
                allPublications.filter {
                    it.publication_type.equals(
                        selectedCategory,
                        ignoreCase = true
                    )
                }
            }

            if (publications.isEmpty()) {
                addText(
                    layout,
                    if (selectedCategory == null) {
                        "Ainda não existem publicações disponíveis. Volta mais tarde para descobrir novidades."
                    } else {
                        "Ainda não existem publicações nesta categoria."
                    }
                )
            } else {
                
publications.forEach { item ->

    // Fotografia do autor e título da publicação.
    val authorRow = android.widget.LinearLayout(this).apply {
        orientation = android.widget.LinearLayout.HORIZONTAL
        gravity = android.view.Gravity.CENTER_VERTICAL
        setPadding(0, 8, 0, 8)
    }

    if (supabase.auth.currentUserOrNull() != null) {
        authorRow.addView(
            createPublicationAuthorAvatar(item.author_id)
        )

        val authorLabel = android.widget.TextView(this).apply {
            text = "Autor da publicação"
            textSize = 14f
            setPadding(12, 0, 0, 0)
        }

        authorRow.addView(authorLabel)
    }

    layout.addView(authorRow)

    addTitle(layout, item.title)

    addText(
        layout,
        "Categoria: ${translatePublicationCategory(item.publication_type)}"
    )

    addText(layout, item.description)

    if (!item.country.isNullOrBlank()) {
        addText(layout, "País: ${item.country}")
    }

    if (!item.city.isNullOrBlank()) {
        addText(layout, "Cidade: ${item.city}")
    }

    if (!item.contact_email.isNullOrBlank()) {
        addText(layout, "Contacto: ${item.contact_email}")
    }

    if (!item.external_url.isNullOrBlank()) {
        addText(layout, "Ligação: ${item.external_url}")
    }

    addButton(layout, "🔎 Ver detalhes") {
        selectedPublication = item
        navigateTo(Screen.PUBLICATION_DETAILS)
    }

    addText(layout, "────────────────────")
}


                    addText(
                        layout,
                        "Categoria: ${translatePublicationCategory(item.publication_type)}"
                    )

                    addText(layout, item.description)

                    if (!item.country.isNullOrBlank()) {
                        addText(layout, "País: ${item.country}")
                    }

                    if (!item.city.isNullOrBlank()) {
                        addText(layout, "Cidade: ${item.city}")
                    }

                    if (!item.contact_email.isNullOrBlank()) {
                        addText(
                            layout,
                            "Contacto: ${item.contact_email}"
                        )
                    }

                    if (!item.external_url.isNullOrBlank()) {
                        addText(
                            layout,
                            "Ligação: ${item.external_url}"
                        )
                    }

                    addButton(layout, "🔎 Ver detalhes") {
                        selectedPublication = item
                        navigateTo(Screen.PUBLICATION_DETAILS)
                    }

                    addText(layout, "────────────────────")
                }
            }

        } catch (e: Exception) {
            android.util.Log.e(
                "SKILLBRIDGE_PUBLICATIONS",
                "Erro ao carregar publicações",
                e
            )

            showMessage(
                "Não foi possível carregar as publicações: ${e.message}"
            )
        }
    }

    addBackButton(layout)
}




private fun showMyPublications() {
    if (!isAuthenticated) {
        showMessage(label("session_expired"))
        showLoginDialog()
        return
    }

    val layout = createScrollLayout()

    addTitle(layout, "📂 ${label("my_publications")}")

    addText(
        layout,
        label("my_publications_description")
    )

    lifecycleScope.launch {
        try {
            val session = supabase.auth.currentSessionOrNull()

            if (session == null) {
                isAuthenticated = false
                showMessage(label("session_expired"))
                showLoginDialog()
                return@launch
            }

            val userId = session.user?.id
                ?: throw IllegalStateException(
                    label("user_not_identified")
                )

            val publications = supabase
                .from("publications")
                .select {
                    filter {
                        eq("author_id", userId)
                    }
                    order("created_at", Order.DESCENDING)
                }
                .decodeList<Publication>()

            if (publications.isEmpty()) {
                addText(
                    layout,
                    label("no_publications")
                )
            } else {
                publications.forEach { item ->

                    addTitle(layout, item.title)

                    addText(
                        layout,
                        translatePublicationCategory(item.publication_type)
                    )

                    addText(layout, item.description)

                    val translatedStatus = when (item.status) {
                        "pending" -> label("status_pending")
                        "published" -> label("status_published")
                        "rejected" -> label("status_rejected")
                        "closed" -> label("status_closed")
                        else -> item.status
                    }

                    addText(
                        layout,
                        "${label("publication_status")}: $translatedStatus"
                    )

                    addText(
                        layout,
                        "${label("publication_country")}: ${
                            item.country ?: label("country_not_indicated")
                        }"
                    )

                    addText(
                        layout,
                        "────────────────────"
                    )
                }
            }

        } catch (e: Exception) {
            android.util.Log.e(
                "SKILLBRIDGE_PUBLICATIONS",
                "Erro ao consultar publicações do utilizador",
                e
            )

            showMessage(
                "${label("error_loading_publications")}: ${e.message}"
            )
        }
    }

    addBackButton(layout)
}

private fun showPublicationCategories() {
    val layout = createScrollLayout()

    addTitle(layout, "📢 Criar publicação")

    addText(
        layout,
        "Escolhe uma categoria para partilhares oportunidades com a comunidade internacional."
    )

    val categories = listOf(
        Triple("job", "Emprego", "pub_emprego"),
        Triple("scholarship", "Bolsas de estudo", "pub_bolsas"),
        Triple("training", "Formação", "pub_formacao"),
        Triple("course", "Cursos", "pub_cursos"),
        Triple("internship", "Estágios", "pub_estagios"),
        Triple("remote_work", "Trabalho remoto", "pub_trabalho_remoto"),
        Triple("sales", "Compra e venda", "pub_compra_venda"),
        Triple("product", "Produtos", "pub_produtos"),
        Triple("service", "Serviços", "pub_servicos"),
        Triple("project", "Projetos", "pub_projetos"),
        Triple("talent", "Talentos", "pub_talentos"),
        Triple("partnership", "Parcerias", "pub_parcerias"),
        Triple("event", "Eventos", "pub_eventos"),
        Triple("initiative", "Iniciativas", "pub_iniciativas"),
        Triple("other", "Outras publicações", "pub_outras_publicacoes")
    )

    fun dp(value: Int): Int =
        (value * resources.displayMetrics.density).toInt()

    val grid = android.widget.GridLayout(this).apply {
        columnCount = 2
        useDefaultMargins = false
    }

    categories.forEach { category ->

        val (type, title, imageName) = category

        val imageId = resources.getIdentifier(
            imageName,
            "drawable",
            packageName
        )

        val card = android.widget.LinearLayout(this).apply {
            orientation = android.widget.LinearLayout.VERTICAL
            gravity = android.view.Gravity.CENTER
            isClickable = true
            isFocusable = true
            background = android.graphics.drawable.GradientDrawable().apply {
                setColor(android.graphics.Color.WHITE)
                cornerRadius = dp(14).toFloat()
                setStroke(
                    dp(1),
                    android.graphics.Color.LTGRAY
                )
            }
            clipToOutline = true
            elevation = dp(3).toFloat()
        }

        val image = android.widget.ImageView(this).apply {
            layoutParams = android.widget.LinearLayout.LayoutParams(
                android.view.ViewGroup.LayoutParams.MATCH_PARENT,
                dp(125)
            )
            scaleType = android.widget.ImageView.ScaleType.CENTER_CROP
            contentDescription = title

            if (imageId != 0) {
                setImageResource(imageId)
            } else {
                setImageResource(android.R.drawable.ic_menu_gallery)
            }
        }

        val label = android.widget.TextView(this).apply {
            text = title
            textSize = 15f
            setTextColor(android.graphics.Color.WHITE)
            setTypeface(null, android.graphics.Typeface.BOLD)
            gravity = android.view.Gravity.CENTER
            setPadding(dp(6), dp(12), dp(6), dp(12))
            setBackgroundColor(
                android.graphics.Color.rgb(13, 71, 135)
            )
            layoutParams = android.widget.LinearLayout.LayoutParams(
                android.view.ViewGroup.LayoutParams.MATCH_PARENT,
                android.view.ViewGroup.LayoutParams.WRAP_CONTENT
            )
        }

        card.addView(image)
        card.addView(label)

        card.setOnClickListener {
            showCreatePublication(type)
        }

        val params = android.widget.GridLayout.LayoutParams().apply {
            width = 0
            height = android.view.ViewGroup.LayoutParams.WRAP_CONTENT
            columnSpec = android.widget.GridLayout.spec(
                android.widget.GridLayout.UNDEFINED,
                1f
            )
            setMargins(dp(6), dp(7), dp(6), dp(7))
        }

        grid.addView(card, params)
    }

    layout.addView(grid)

    addBackButton(layout)
}



private fun showCreatePublication(initialCategory: String? = null) {
    if (!isAuthenticated) {
        showMessage("Inicia sessão para criar uma publicação.")
        showLoginDialog()
        return
    }

    val layout = createScrollLayout()

    addTitle(layout, "➕ Criar publicação")

    addText(
        layout,
        "Partilha oportunidades, conhecimentos, serviços, produtos, projetos e iniciativas com a comunidade internacional."
    )

    addTitle(layout, "Categoria")

    val publicationTypes = listOf(
        "job",
        "scholarship",
        "training",
        "course",
        "internship",
        "remote_work",
        "sales",
        "product",
        "service",
        "project",
        "talent",
        "partnership",
        "event",
        "initiative",
        "other"
    )

    val typeLabels = listOf(
        "Emprego",
        "Bolsa de estudo",
        "Formação",
        "Curso",
        "Estágio",
        "Trabalho remoto",
        "Compra e venda",
        "Produto",
        "Serviço",
        "Projeto",
        "Talento",
        "Parceria",
        "Evento",
        "Iniciativa",
        "Outras publicações"
    )

    val typeSpinner = android.widget.Spinner(this)

    typeSpinner.adapter = android.widget.ArrayAdapter(
        this,
        android.R.layout.simple_spinner_dropdown_item,
        typeLabels
    )
    val initialPosition = publicationTypes.indexOf(initialCategory)

if (initialPosition >= 0) {
    typeSpinner.setSelection(initialPosition)
}

    layout.addView(typeSpinner)

    fun createInput(
        hintText: String,
        multiline: Boolean = false
    ): android.widget.EditText {
        return android.widget.EditText(this).apply {
            hint = hintText
            if (multiline) {
                minLines = 3
                gravity = android.view.Gravity.TOP
            }
        }
    }

    val titleInput = createInput("Título da publicação")
    layout.addView(titleInput)

    val descriptionInput = createInput(
        "Descrição completa",
        true
    )
    layout.addView(descriptionInput)

    val countryInput = createInput("País")
    layout.addView(countryInput)

    val cityInput = createInput("Cidade")
    layout.addView(cityInput)

    val emailInput = createInput("E-mail de contacto")
    emailInput.inputType =
        android.text.InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS
    layout.addView(emailInput)

    val urlInput = createInput("Ligação oficial ou página de candidatura")
    layout.addView(urlInput)

    addButton(layout, "📨 Submeter publicação") {
        val title = titleInput.text.toString().trim()
        val description = descriptionInput.text.toString().trim()
        val country = countryInput.text.toString().trim()
        val city = cityInput.text.toString().trim()
        val email = emailInput.text.toString().trim()
        val externalUrl = urlInput.text.toString().trim()

        val selectedType =
            publicationTypes[typeSpinner.selectedItemPosition]

        if (title.isBlank() || description.isBlank()) {
            showMessage("Preenche o título e a descrição.")
            return@addButton
        }

        lifecycleScope.launch {
            try {
                val session = supabase.auth.currentSessionOrNull()
                    ?: throw IllegalStateException(
                        "A tua sessão terminou. Inicia sessão novamente."
                    )

                val userId = session.user?.id
                    ?: throw IllegalStateException(
                        "Não foi possível identificar o utilizador."
                    )

                val publication = PublicationInsert(
                    author_id = userId,
                    publication_type = selectedType,
                    title = title,
                    description = description,
                    country = country.ifBlank { null },
                    city = city.ifBlank { null },
                    contact_email = email.ifBlank { null },
                    external_url = externalUrl.ifBlank { null },
                    status = "published"
                )

                supabase
                    .from("publications")
                    .insert(publication)

                showMessage(
    "Publicação publicada com sucesso!"
)

                navigateTo(Screen.MY_PUBLICATIONS)

            } catch (e: Exception) {
                android.util.Log.e(
                    "SKILLBRIDGE_PUBLICATIONS",
                    "Erro ao criar publicação",
                    e
                )

                showMessage(
                    "Não foi possível submeter a publicação: ${e.message}"
                )
            }
        }
    }

    addBackButton(layout)
}



private fun showPublicationDetails() {
    val layout = createScrollLayout()

    val publication = selectedPublication

    if (publication == null) {
        addTitle(layout, "Publicação não encontrada")

        addText(
            layout,
            "Não foi possível encontrar os detalhes desta publicação."
        )

        addBackButton(layout)
        return
    }

    val categoryLabel = when (publication.publication_type) {
        "job" -> "Emprego"
        "scholarship" -> "Bolsa de estudo"
        "training" -> "Formação"
        "course" -> "Curso"
        "internship" -> "Estágio"
        "remote_work" -> "Trabalho remoto"
        "sales" -> "Compra e venda"
        "product" -> "Produto"
        "service" -> "Serviço"
        "project" -> "Projeto"
        "talent" -> "Talento"
        "partnership" -> "Parceria"
        "event" -> "Evento"
        "initiative" -> "Iniciativa"
        "other" -> "Outras publicações"
        else -> "Outra publicação"
    }

    addTitle(layout, "📄 Detalhes da publicação")

    addTitle(layout, publication.title)

    addText(
        layout,
        "Categoria: $categoryLabel"
    )

    addTitle(layout, "Descrição")

    addText(layout, publication.description)

    addTitle(layout, "Localização")

    addText(
        layout,
        "País: ${publication.country ?: "Não indicado"}"
    )

    addText(
        layout,
        "Cidade: ${publication.city ?: "Não indicada"}"
    )

    addTitle(layout, "Informações de contacto")

    if (!publication.contact_email.isNullOrBlank()) {
        addText(
            layout,
            "E-mail: ${publication.contact_email}"
        )
    }

    if (!publication.external_url.isNullOrBlank()) {
        addText(
            layout,
            "Ligação oficial: ${publication.external_url}"
        )
    }

    if (!publication.organization_id.isNullOrBlank()) {
        addText(
            layout,
            "Identificador da organização: ${publication.organization_id}"
        )
    }

    if (
        publication.price != null &&
        publication.price > 0
    ) {
        val priceLabel = if (
            publication.publication_type == "sales" ||
            publication.publication_type == "product"
        ) {
            "Preço de venda"
        } else {
            "Preço"
        }

        addText(
            layout,
            "$priceLabel: ${publication.price} ${publication.currency ?: ""}"
        )
    }

    addText(
        layout,
        "Data de publicação: ${publication.created_at}"
    )

    if (!publication.expires_at.isNullOrBlank()) {
        addText(
            layout,
            "Prazo: ${publication.expires_at}"
        )
    }

    if (publication.image_urls.isNotEmpty()) {
        addTitle(layout, "Imagens")

        publication.image_urls.forEach { imageUrl ->
            addText(layout, imageUrl)
        }
    }

    addBackButton(layout)
}



    private fun showCategory(title: String, description: String) {
        val layout = createScrollLayout()

        addTitle(layout, title)
        addText(layout, description)

        addText(
            layout,
            "Estamos a preparar esta área para apresentar oportunidades reais, com fontes oficiais e informações verificáveis."
        )

        addText(
            layout,
            "Ainda não existem anúncios publicados nesta secção."
        )

        addBackButton(layout)
    }

    private fun showAssistant() {
        val layout = createScrollLayout()

        addTitle(layout, "🤖 Assistente AI")

        addText(
            layout,
            "Um assistente inteligente para aprender, esclarecer dúvidas, traduzir textos, preparar currículos, treinar entrevistas e desenvolver ideias."
        )

        addText(
            layout,
            "O acesso à conversa com a inteligência artificial será reservado aos utilizadores com conta."
        )

        addButton(layout, "🔐 Iniciar sessão / Criar conta") {
            navigateTo(Screen.ACCOUNT)
        }

        addText(
            layout,
            "A ligação ao serviço de inteligência artificial será implementada através de um servidor seguro."
        )

        addBackButton(layout)
    }

    // Ecrã de conta e autenticação Supabase.
    
private fun showAccount() {
    val layout = createScrollLayout()

    addTitle(layout, "🔐 A tua conta")

    if (!authReady) {
        addText(layout, "A verificar o estado da tua conta...")
        addBackButton(layout)
        return
    }

    if (isAuthenticated) {

        // PAINEL DE BOAS-VINDAS
        val welcomeCard = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(20), dp(20), dp(20))
            background = android.graphics.drawable.GradientDrawable().apply {
                setColor(Color.rgb(235, 243, 255))
                cornerRadius = dp(18).toFloat()
                setStroke(dp(1), Color.rgb(205, 220, 240))
            }
            elevation = dp(3).toFloat()
        }

        val welcomeTitle = TextView(this).apply {
            text = "Olá! 👋"
            textSize = 25f
            setTextColor(Color.rgb(16, 43, 80))
            setTypeface(null, android.graphics.Typeface.BOLD)
        }
        welcomeCard.addView(welcomeTitle)

        val welcomeSubtitle = TextView(this).apply {
            text = "Seja bem-vindo à SkillBridge AI!"
            textSize = 17f
            setTextColor(Color.rgb(38, 52, 73))
            setPadding(0, dp(8), 0, dp(12))
        }
        welcomeCard.addView(welcomeSubtitle)

        val sessionStatus = TextView(this).apply {
            text = "✓ Sessão iniciada"
            textSize = 14f
            setTextColor(Color.rgb(20, 130, 75))
        }
        welcomeCard.addView(sessionStatus)

        val cardParams = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        )
        cardParams.bottomMargin = dp(20)

        layout.addView(welcomeCard, cardParams)

        
        // OBTER O PRIMEIRO NOME DO UTILIZADOR AUTENTICADO
        lifecycleScope.launch {
            try {
                val session = supabase.auth.currentSessionOrNull()
                    ?: return@launch

                val firstName = session.user?.userMetadata
                    ?.get("first_name")
                    ?.toString()
                    ?.trim()
                    ?.removeSurrounding("\"")
                    ?.takeIf { it.isNotBlank() }

                welcomeTitle.text = if (firstName != null) {
                    "Olá, $firstName! 👋"
                } else {
                    "Olá! 👋"
                }

            } catch (e: Exception) {
                android.util.Log.e(
                    "SKILLBRIDGE_ACCOUNT",
                    "Erro ao carregar o primeiro nome",
                    e
                )

                welcomeTitle.text = "Olá! 👋"
            }
        }


        // ALTERAR PALAVRA-PASSE
        addButton(layout, "🔑 Alterar palavra-passe") {
            showChangePasswordDialog()
        }

        // TERMINAR SESSÃO COM CONFIRMAÇÃO
        addButton(layout, "🚪 Terminar sessão") {

            android.app.AlertDialog.Builder(this@MainActivity)
                .setTitle("Terminar sessão")
                .setMessage(
                    "Tens a certeza de que pretendes terminar a sessão?"
                )
                .setNegativeButton("Cancelar") { dialog, _ ->
                    dialog.dismiss()
                }
                .setPositiveButton("OK") { _, _ ->

                    lifecycleScope.launch {
                        try {
                            supabase.auth.signOut()

                            isAuthenticated = false

                            Toast.makeText(
                                this@MainActivity,
                                "Sessão terminada.",
                                Toast.LENGTH_SHORT
                            ).show()

                            renderScreen()

                        } catch (e: Exception) {
                            showAuthMessage(
                                "Não foi possível terminar a sessão: ${e.message}"
                            )
                        }
                    }
                }
                .setCancelable(true)
                .show()
        }

    } else {

        addText(
            layout,
            "Cria uma conta SkillBridge AI para gerir o teu perfil, guardar oportunidades e acompanhar as tuas candidaturas."
        )

        addButton(layout, "📝 Criar conta") {
            showRegisterDialog()
        }

        addButton(layout, "🔑 Iniciar sessão") {
            showLoginDialog()
        }

        addButton(layout, "❓ Recuperar palavra-passe") {
            showRecoveryDialog()
        }
    }

    addBackButton(layout)
}


private fun showProfile() {

    val layout = createScrollLayout()

    if (!authReady) {
        addText(layout, "A verificar a tua conta...")
        addBackButton(layout)
        return
    }

    if (!isAuthenticated) {
        addText(
            layout,
            "Inicia sessão para consultar os teus dados pessoais."
        )

        addButton(layout, "🔑 Iniciar sessão") {
            showLoginDialog()
        }

        addBackButton(layout)
        return
    }
    profileImageView = ImageView(this).apply {
    layoutParams = LinearLayout.LayoutParams(
        LinearLayout.LayoutParams.MATCH_PARENT,
        dp(180)
    ).apply {
        setMargins(0, dp(16), 0, dp(12))
    }

    scaleType = ImageView.ScaleType.CENTER_CROP
    setBackgroundColor(Color.LTGRAY)
}

profileImageView?.let {
    layout.addView(it)
}

    // Fotografia de perfil
    addButton(layout, "📷 Alterar fotografia") {
        chooseAvatar()
    }

    val loadingText = TextView(this).apply {
        text = "A carregar os teus dados..."
        textSize = 15f
        setTextColor(Color.DKGRAY)
        setPadding(0, dp(16), 0, dp(16))
    }

    layout.addView(loadingText)

    addBackButton(layout)

    lifecycleScope.launch {
        try {
            val session = supabase.auth.currentSessionOrNull()

            if (session == null) {
                isAuthenticated = false
                loadingText.text =
                    "A tua sessão terminou. Inicia sessão novamente."
                return@launch
            }

            val user = session.user
            user?.id?.let {
    profileImageView?.let { imageView ->
    loadAvatar(it, imageView)
    }
            }

            val firstName = user?.userMetadata
                ?.get("first_name")
                ?.toString()
                ?.removeSurrounding("\"")
                ?.trim()
                ?.takeIf { it.isNotBlank() }
                ?: "Não indicado"

            val lastName = user?.userMetadata
                ?.get("last_name")
                ?.toString()
                ?.removeSurrounding("\"")
                ?.trim()
                ?.takeIf { it.isNotBlank() }
                ?: "Não indicado"

            val email = user?.email
                ?.takeIf { it.isNotBlank() }
                ?: "Não disponível"

            loadingText.text = ""

            addText(layout, "👤 Dados pessoais")
            addText(layout, "Primeiro nome: $firstName")
            addText(layout, "Último nome: $lastName")
            addText(layout, "📧 Email: $email")

            addText(
                layout,
                "🔒 A tua palavra-passe está protegida e nunca será apresentada nesta página."
            )

            addButton(layout, "🔑 Alterar palavra-passe") {
                showChangePasswordDialog()
            }

        } catch (e: Exception) {

            android.util.Log.e(
                "SKILLBRIDGE_PROFILE",
                "Erro ao carregar o perfil",
                e
            )

            loadingText.text =
                "Não foi possível carregar os teus dados. Tenta novamente."
        }
    }
}


private val profileImagePicker =
    registerForActivityResult(
        androidx.activity.result.contract.ActivityResultContracts.GetContent()
    ) { uri ->

        if (uri != null) {
            selectedProfileImageUri = uri

            profileImageView?.setImageURI(uri)
        }
    }

    private fun createAuthField(
        hintText: String,
        password: Boolean = false
    ): EditText {
        return EditText(this).apply {
            hint = hintText
            textSize = 16f
            setSingleLine(true)

            inputType = if (password) {
                InputType.TYPE_CLASS_TEXT or
                    InputType.TYPE_TEXT_VARIATION_PASSWORD
            } else {
                InputType.TYPE_CLASS_TEXT
            }
        }
    }

    private fun showAuthMessage(message: String) {
        AlertDialog.Builder(this)
            .setMessage(message)
            .setPositiveButton("OK", null)
            .show()
    }

    
private fun showRegisterDialog() {
    val firstName = createAuthField("Primeiro nome")
    val lastName = createAuthField("Último nome")
    val email = createAuthField("E-mail")
    val password = createAuthField("Palavra-passe", true)

    var passwordVisible = false

    password.transformationMethod =
        android.text.method.PasswordTransformationMethod.getInstance()

    val passwordRow = LinearLayout(this).apply {
        orientation = LinearLayout.HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
    }

    password.layoutParams = LinearLayout.LayoutParams(
        0,
        LinearLayout.LayoutParams.WRAP_CONTENT,
        1f
    )

    val eyeButton = TextView(this).apply {
        text = "👁️"
        textSize = 23f
        gravity = Gravity.CENTER
        setPadding(dp(12), dp(12), dp(12), dp(12))

        setOnClickListener {
            passwordVisible = !passwordVisible

            password.transformationMethod =
                if (passwordVisible) {
                    android.text.method.HideReturnsTransformationMethod.getInstance()
                } else {
                    android.text.method.PasswordTransformationMethod.getInstance()
                }

            password.setSelection(password.text.length)
            text = if (passwordVisible) "🙈" else "👁️"
        }
    }

    passwordRow.addView(password)
    passwordRow.addView(eyeButton)

    val form = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        setPadding(dp(24), dp(12), dp(24), dp(8))
        addView(firstName)
        addView(lastName)
        addView(email)
        addView(passwordRow)
    }

    val dialog = AlertDialog.Builder(this)
        .setTitle("Criar conta")
        .setView(form)
        .setPositiveButton("Criar conta", null)
        .setNegativeButton("Cancelar", null)
        .create()

    dialog.setOnShowListener {
        dialog.getButton(AlertDialog.BUTTON_POSITIVE)
            .setOnClickListener {
                val first = firstName.text.toString().trim()
                val last = lastName.text.toString().trim()
                val mail = email.text.toString().trim()
                val pass = password.text.toString()

                if (first.isEmpty() || last.isEmpty() ||
                    mail.isEmpty() || pass.isEmpty()
                ) {
                    showAuthMessage("Preenche todos os campos.")
                    return@setOnClickListener
                }

                if (pass.length < 6) {
                    showAuthMessage(
                        "A palavra-passe deve ter pelo menos 6 caracteres."
                    )
                    return@setOnClickListener
                }

                lifecycleScope.launch {
                    try {
                        supabase.auth.signUpWith(
                            Email,
                            redirectUrl = authRedirectUrl
                        ) {
                            this.email = mail
                            this.password = pass
                            data = buildJsonObject {
                                put("first_name", first)
                                put("last_name", last)
                            }
                        }

                        dialog.dismiss()

                        showAuthMessage(
                            "A conta foi criada. Verifica a tua caixa de e-mail e confirma o endereço antes de iniciares sessão."
                        )
                    } catch (e: Exception) {
                        showAuthMessage(
                            "Não foi possível criar a conta: ${e.message}"
                        )
                    }
                }
            }
    }

    dialog.show()
}


    
private fun showLoginDialog() {
    val email = createAuthField("E-mail")
    val password = createAuthField("Palavra-passe", true)

    var passwordVisible = false

    password.transformationMethod =
        android.text.method.PasswordTransformationMethod.getInstance()

    val passwordRow = LinearLayout(this).apply {
        orientation = LinearLayout.HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
    }

    password.layoutParams = LinearLayout.LayoutParams(
        0,
        LinearLayout.LayoutParams.WRAP_CONTENT,
        1f
    )

    val eyeButton = TextView(this).apply {
        text = "👁️"
        textSize = 23f
        gravity = Gravity.CENTER
        setPadding(dp(12), dp(12), dp(12), dp(12))

        setOnClickListener {
            passwordVisible = !passwordVisible

            password.transformationMethod =
                if (passwordVisible) {
                    android.text.method.HideReturnsTransformationMethod.getInstance()
                } else {
                    android.text.method.PasswordTransformationMethod.getInstance()
                }

            password.setSelection(password.text.length)
            text = if (passwordVisible) "🙈" else "👁️"
        }
    }

    passwordRow.addView(password)
    passwordRow.addView(eyeButton)

    val form = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        setPadding(dp(24), dp(12), dp(24), dp(8))
        addView(email)
        addView(passwordRow)
    }

    val dialog = AlertDialog.Builder(this)
        .setTitle("Iniciar sessão")
        .setView(form)
        .setPositiveButton("Entrar", null)
        .setNegativeButton("Cancelar", null)
        .create()

    dialog.setOnShowListener {
        dialog.getButton(AlertDialog.BUTTON_POSITIVE)
            .setOnClickListener {
                val mail = email.text.toString().trim()
                val pass = password.text.toString()

                if (mail.isEmpty() || pass.isEmpty()) {
                    showAuthMessage(
                        "Preenche o e-mail e a palavra-passe."
                    )
                    return@setOnClickListener
                }

                lifecycleScope.launch {
                    try {
                        supabase.auth.signInWith(Email) {
                            this.email = mail
                            this.password = pass
                        }

                        val session = supabase.auth.currentSessionOrNull()

isAuthenticated = session != null

isAdmin = session?.user?.id ==
    "4e720742-f7d9-4c77-9334-d3fea7338665"
android.widget.Toast.makeText(
    this@MainActivity,
    "ADMINISTRADOR: $isAdmin",
    android.widget.Toast.LENGTH_LONG
).show()

android.util.Log.d(
    "SKILLBRIDGE_ADMIN",
    "Após login — UID: ${session?.user?.id} | Administrador: $isAdmin"
)

if (session == null) {
    showAuthMessage("O início de sessão não devolveu uma sessão válida.")
    return@launch
}
session.user?.id?.let { userId ->
    registerFcmToken(userId)
}
                        authReady = true
                        dialog.dismiss()
                        renderScreen()

                        showAuthMessage(
                            "Sessão iniciada com sucesso."
                        )
                    } catch (e: Exception) {
                        showAuthMessage(
                            "Não foi possível iniciar sessão. Verifica os teus dados e a confirmação do e-mail.\n\n${e.message}"
                        )
                    }
                }
            }
    }

    dialog.show()
}


    
private fun showRecoveryDialog() {
    val email = createAuthField("O teu endereço de e-mail")

    val form = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        setPadding(dp(24), dp(12), dp(24), dp(8))
        addView(email)
    }

    val dialog = AlertDialog.Builder(this)
        .setTitle("Recuperar palavra-passe")
        .setMessage(
            "Vamos enviar uma ligação de recuperação para o teu e-mail."
        )
        .setView(form)
        .setPositiveButton("Enviar", null)
        .setNegativeButton("Cancelar", null)
        .create()

    dialog.setOnShowListener {
        dialog.getButton(AlertDialog.BUTTON_POSITIVE)
            .setOnClickListener {
                val mail = email.text.toString().trim()

                if (mail.isEmpty()) {
                    showAuthMessage(
                        "Introduz o teu endereço de e-mail."
                    )
                    return@setOnClickListener
                }

                lifecycleScope.launch {
                    try {
                        supabase.auth.resetPasswordForEmail(
                            email = mail,
                            redirectUrl = authRedirectUrl
                        )

                        getSharedPreferences(
                            "SkillBridgeSettings",
                            MODE_PRIVATE
                        ).edit()
                            .putBoolean(
                                "password_recovery_pending",
                                true
                            )
                            .apply()

                        dialog.dismiss()

                        showAuthMessage(
                            "Se o endereço estiver registado, receberás uma ligação para recuperar o acesso."
                        )
                    } catch (e: Exception) {
                        showAuthMessage(
                            "Não foi possível enviar o pedido: ${e.message}"
                        )
                    }
                }
            }
    }

    dialog.show()
}


    
private fun showChangePasswordDialog() {
    val password = createAuthField(
        "Nova palavra-passe",
        true
    )

    var passwordVisible = false

    password.transformationMethod =
        android.text.method.PasswordTransformationMethod.getInstance()

    val passwordRow = LinearLayout(this).apply {
        orientation = LinearLayout.HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
    }

    password.layoutParams = LinearLayout.LayoutParams(
        0,
        LinearLayout.LayoutParams.WRAP_CONTENT,
        1f
    )

    val eyeButton = TextView(this).apply {
        text = "👁️"
        textSize = 23f
        gravity = Gravity.CENTER
        setPadding(dp(12), dp(12), dp(12), dp(12))

        setOnClickListener {
            passwordVisible = !passwordVisible

            password.transformationMethod =
                if (passwordVisible) {
                    android.text.method.HideReturnsTransformationMethod.getInstance()
                } else {
                    android.text.method.PasswordTransformationMethod.getInstance()
                }

            password.setSelection(password.text.length)
            text = if (passwordVisible) "🙈" else "👁️"
        }
    }

    passwordRow.addView(password)
    passwordRow.addView(eyeButton)

    val form = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        setPadding(dp(24), dp(12), dp(24), dp(8))
        addView(passwordRow)
    }

    val dialog = AlertDialog.Builder(this)
        .setTitle("Definir nova palavra-passe")
        .setView(form)
        .setPositiveButton("Guardar", null)
        .setNegativeButton("Cancelar", null)
        .create()

    dialog.setOnShowListener {
        dialog.getButton(AlertDialog.BUTTON_POSITIVE)
            .setOnClickListener {
                val pass = password.text.toString()

                if (pass.length < 6) {
                    showAuthMessage(
                        "A palavra-passe deve ter pelo menos 6 caracteres."
                    )
                    return@setOnClickListener
                }

                lifecycleScope.launch {
                    try {
                        supabase.auth.updateUser {
                            this.password = pass
                        }

                        dialog.dismiss()

                        showAuthMessage(
                            "A palavra-passe foi actualizada."
                        )
                    } catch (e: Exception) {
                        showAuthMessage(
                            "Não foi possível actualizar a palavra-passe: ${e.message}"
                        )
                    }
                }
            }
    }

    dialog.show()
}


    
private fun showAbout() {
    val layout = createScrollLayout()

    addTitle(layout, "Sobre a SkillBridge AI")

    addText(
        layout,
        "Learn. Connect. Grow."
    )

    addText(
        layout,
        "A SkillBridge AI é uma plataforma digital internacional que procura aproximar pessoas do conhecimento, desenvolver talentos e facilitar o acesso a oportunidades em diferentes partes do mundo."
    )

    addTitle(layout, "Quem somos")

    addText(
        layout,
        "Somos uma iniciativa tecnológica orientada para a educação, inovação, inclusão e desenvolvimento humano. Utilizamos a inteligência artificial e ferramentas digitais para ajudar pessoas a descobrir capacidades, adquirir conhecimentos e construir novas possibilidades para o futuro."
    )

    addTitle(layout, "A nossa missão")

    addText(
        layout,
        "Democratizar o acesso à aprendizagem, à tecnologia e às oportunidades, independentemente da idade, origem, condição económica ou experiência de cada pessoa."
    )

    addTitle(layout, "A nossa visão")

    addText(
        layout,
        "Construir um ecossistema global onde todas as pessoas possam aprender, ensinar, partilhar talentos, desenvolver projetos e participar na transformação da sociedade."
    )

    addTitle(layout, "A quem nos dirigimos")

    addText(
        layout,
        "A SkillBridge AI está aberta a crianças, adolescentes, jovens, adultos e idosos. Queremos valorizar estudantes, profissionais, empreendedores, artistas, atletas, investigadores e pessoas com talentos em diferentes áreas."
    )

    addTitle(layout, "O que oferecemos")

    addText(
        layout,
        "• Aprendizagem e desenvolvimento de competências.\n\n" +
        "• Cursos e formação profissional.\n\n" +
        "• Bolsas de estudo e oportunidades educativas.\n\n" +
        "• Emprego, estágios e trabalho remoto.\n\n" +
        "• Inteligência artificial e orientação personalizada.\n\n" +
        "• Descoberta e valorização de talentos.\n\n" +
        "• Desenvolvimento de projetos e empreendedorismo."
    )

    addTitle(layout, "Os nossos valores")

    addText(
        layout,
        "Inclusão, igualdade, respeito, diversidade, inovação, transparência, acessibilidade e valorização do potencial humano."
    )

    addTitle(layout, "Inclusão para todas as gerações")

    addText(
        layout,
        "Acreditamos que nunca é demasiado cedo ou demasiado tarde para aprender. Queremos criar oportunidades para crianças, jovens, adultos e idosos, respeitando as necessidades de cada geração e garantindo especial atenção à segurança e proteção dos menores."
    )

    addTitle(layout, "Parcerias internacionais")

    addText(
        layout,
        "Pretendemos colaborar com universidades, escolas, empresas, governos, organizações não governamentais, centros de investigação, instituições desportivas, fundações, investidores e parceiros tecnológicos."
    )

    addTitle(layout, "O nosso compromisso")

    addText(
        layout,
        "Acreditamos que o talento não tem idade, o conhecimento não tem fronteiras e todas as pessoas merecem a oportunidade de desenvolver o seu potencial."
    )

    addText(
        layout,
        "SkillBridge AI — O teu talento merece uma oportunidade. O teu futuro não tem fronteiras."
    )

    addTitle(layout, "O nosso impacto no mundo")

    addText(
        layout,
        "A SkillBridge AI pretende contribuir para uma sociedade mais informada, qualificada, inclusiva e conectada."
    )

    addText(
        layout,
        "🌍 Alcance internacional: aproximar pessoas e oportunidades de diferentes países.\n\n" +
        "🎓 Educação: facilitar o acesso à aprendizagem e ao conhecimento.\n\n" +
        "💡 Talentos: descobrir, desenvolver e valorizar capacidades individuais.\n\n" +
        "🤝 Colaboração: aproximar pessoas, instituições e organizações.\n\n" +
        "🚀 Empreendedorismo: incentivar ideias, projetos e inovação.\n\n" +
        "❤️ Inclusão: promover a igualdade de oportunidades para todas as gerações."
    )

    addTitle(layout, "Torna-te nosso parceiro")

    addText(
        layout,
        "Acreditamos que as grandes transformações acontecem quando pessoas e organizações trabalham em conjunto."
    )

    addText(
        layout,
        "Convidamos universidades, escolas, empresas, investidores, fundações, governos, organizações não governamentais e instituições internacionais a conhecer a nossa iniciativa e explorar possibilidades de colaboração."
    )

    addTitle(layout, "Vamos construir oportunidades juntos")

    addText(
        layout,
        "Se representas uma instituição, organização ou empresa e pretendes colaborar com a SkillBridge AI, queremos conhecer as tuas ideias e construir novas oportunidades em conjunto."
    )
addButton(layout, "🤝 Conhecer parcerias internacionais") {
    showPartnerships()
}
    addBackButton(layout)
}

private fun showPartnerships() {
    val layout = createScrollLayout()

    addTitle(layout, "Parcerias Internacionais")

    addText(
        layout,
        "A SkillBridge AI acredita que a colaboração internacional é essencial para criar oportunidades e transformar vidas."
    )

    addTitle(layout, "Quem pode ser nosso parceiro?")

    addText(
        layout,
        "🎓 Universidades e instituições de ensino\n\n" +
        "🏢 Empresas e organizações privadas\n\n" +
        "💼 Investidores e entidades financiadoras\n\n" +
        "❤️ Fundações e organizações não governamentais\n\n" +
        "🌍 Governos e instituições públicas\n\n" +
        "💻 Parceiros tecnológicos e centros de investigação"
    )

    addTitle(layout, "Oportunidades de colaboração")

    addText(
        layout,
        "Bolsas de estudo, formação profissional, estágios, emprego, investigação, inovação tecnológica, inclusão social e desenvolvimento de projetos internacionais."
    )

    addTitle(layout, "Vamos trabalhar juntos")

    addText(
        layout,
        "Queremos conhecer organizações que partilhem a nossa visão e estejam interessadas em construir oportunidades para pessoas de diferentes gerações e países."
    )

    addButton(layout, "🤝 Quero ser parceiro") {
        showPartnershipForm()
    }
addButton(layout, "🤝 Conhecer parcerias internacionais") {
    showPartnerships()
}
    addBackButton(layout)
}

private fun showPartnershipForm() {
    val layout = createScrollLayout()

    addTitle(layout, "Torna-te nosso parceiro")

    addText(
        layout,
        "Preenche os dados abaixo para apresentar uma proposta de colaboração à SkillBridge AI."
    )

    val institution = createAuthField("Nome da instituição ou empresa")
    val country = createAuthField("País")
    val organizationType = createAuthField("Tipo de organização")
    val representative = createAuthField("Nome do representante")

    val email = createAuthField("E-mail institucional").apply {
        inputType = android.text.InputType.TYPE_CLASS_TEXT or
            android.text.InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS
    }

    val proposal = createAuthField("Descrição da proposta").apply {
        setSingleLine(false)
        minLines = 4
        gravity = android.view.Gravity.TOP
        inputType = android.text.InputType.TYPE_CLASS_TEXT or
            android.text.InputType.TYPE_TEXT_FLAG_MULTI_LINE
    }

    layout.addView(institution)
    layout.addView(country)
    layout.addView(organizationType)
    layout.addView(representative)
    layout.addView(email)
    layout.addView(proposal)

    addText(
        layout,
        "Os dados fornecidos serão utilizados para analisar a proposta de parceria."
    )

    addBackButton(layout)
}


   private fun showContact() {
    val layout = createScrollLayout()

    addTitle(layout, "Contacto")

    addText(
        layout,
        "ADMINISTRAÇÃO DA SKILLBRIDGE AI"
    )

    addTitle(layout, "Admilson Sousa")

    addText(
        layout,
        "Fundador e Administrador"
    )

    addText(
        layout,
        "Responsável pela criação, visão e direção estratégica da SkillBridge AI."
    )

    addTitle(layout, "Contactar a Administração")

    addText(
        layout,
        "Este é o canal institucional para utilizadores, universidades, empresas, investidores, organizações e parceiros internacionais."
    )

    addText(
        layout,
        "Podes utilizar este espaço para apresentar dúvidas, sugestões, reclamações, propostas de parceria e outras questões relacionadas com a plataforma."
    )

    addTitle(layout, "Comunicação institucional")

    addText(
        layout,
        "A SkillBridge AI valoriza a transparência, o respeito e a comunicação directa com os seus utilizadores e parceiros."
    )

    addButton(layout, "✉️ Enviar mensagem à Administração") {
        showContactForm()
    }

    addBackButton(layout)
   }
   
private fun showCreateOrganization() {
    if (!isAuthenticated) {
        showMessage("Inicia sessão para registar uma organização.")
        showLoginDialog()
        return
    }

    val layout = createScrollLayout()

    addTitle(layout, "🏢 Registar organização")

    addText(
        layout,
        "Cria um perfil próprio para a tua empresa, universidade, instituição ou organização."
    )

    val nameInput = android.widget.EditText(this)
    nameInput.hint = "Nome da empresa ou instituição"
    layout.addView(nameInput)

    val typeInput = android.widget.EditText(this)
    typeInput.hint = "Tipo de organização (empresa, universidade, ONG...)"
    layout.addView(typeInput)

    val descriptionInput = android.widget.EditText(this)
    descriptionInput.hint = "Descrição da organização"
    descriptionInput.minLines = 3
    descriptionInput.gravity = android.view.Gravity.TOP
    layout.addView(descriptionInput)

    val emailInput = android.widget.EditText(this)
    emailInput.hint = "E-mail institucional"
    emailInput.inputType =
        android.text.InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS
    layout.addView(emailInput)

    val phoneInput = android.widget.EditText(this)
    phoneInput.hint = "Telefone"
    phoneInput.inputType = android.text.InputType.TYPE_CLASS_PHONE
    layout.addView(phoneInput)

    val websiteInput = android.widget.EditText(this)
    websiteInput.hint = "Website"
    layout.addView(websiteInput)

    val countryInput = android.widget.EditText(this)
    countryInput.hint = "País"
    layout.addView(countryInput)

    val cityInput = android.widget.EditText(this)
    cityInput.hint = "Cidade"
    layout.addView(cityInput)

    addButton(layout, "📨 Submeter para verificação") {
        val name = nameInput.text.toString().trim()
        val type = typeInput.text.toString().trim()
        val description = descriptionInput.text.toString().trim()
        val email = emailInput.text.toString().trim()
        val phone = phoneInput.text.toString().trim()
        val website = websiteInput.text.toString().trim()
        val country = countryInput.text.toString().trim()
        val city = cityInput.text.toString().trim()

        if (name.isBlank() || type.isBlank()) {
            showMessage("Preenche o nome e o tipo de organização.")
            return@addButton
        }

        lifecycleScope.launch {
            try {
                val session = supabase.auth.currentSessionOrNull()
                    ?: throw IllegalStateException(
                        "A tua sessão terminou. Inicia sessão novamente."
                    )

                val userId = session.user?.id
                    ?: throw IllegalStateException(
                        "Não foi possível identificar o utilizador."
                    )

                
val organization = OrganizationProfileInsert(
    owner_id = userId,
    name = name,
    organization_type = type,
    description = description.ifBlank { null },
    email = email.ifBlank { null },
    phone = phone.ifBlank { null },
    website = website.ifBlank { null },
    country = country.ifBlank { null },
    city = city.ifBlank { null },
    verification_status = "pending"
)


                supabase
                    .from("organization_profiles")
                    .insert(organization)

                showMessage(
                    "Perfil submetido! Aguarda a verificação da administração."
                )

                navigateTo(Screen.OPPORTUNITIES)

            } catch (e: Exception) {
                android.util.Log.e(
                    "SKILLBRIDGE_ORGANIZATION",
                    "Erro ao registar organização",
                    e
                )

                showMessage(
                    "Não foi possível registar a organização: ${e.message}"
                )
            }
        }
    }

    addBackButton(layout)
}

private fun showOrganizationProfile() {
    if (!isAuthenticated) {
        showMessage("Inicia sessão para consultar os teus perfis.")
        showLoginDialog()
        return
    }

    val layout = createScrollLayout()

    addTitle(layout, "🏢 Os meus perfis empresariais")

    addText(
        layout,
        "Consulta as empresas e instituições que registaste na SkillBridge AI."
    )

    lifecycleScope.launch {
        try {
            val session = supabase.auth.currentSessionOrNull()
                ?: throw IllegalStateException("Sessão não encontrada.")

            val userId = session.user?.id
                ?: throw IllegalStateException("Utilizador não identificado.")

            val organizations = supabase
                .from("organization_profiles")
                .select {
                    filter {
                        eq("owner_id", userId)
                    }
                }
                .decodeList<OrganizationProfile>()

            if (organizations.isEmpty()) {
                addText(
                    layout,
                    "Ainda não registaste nenhuma empresa ou instituição."
                )
            } else {
                organizations.forEach { organization ->

                    addTitle(layout, organization.name)

                    addText(
                        layout,
                        "Tipo: ${organization.organization_type}"
                    )

                    addText(
                        layout,
                        "Descrição: ${
                            organization.description ?: "Não indicada"
                        }"
                    )

                    addText(
                        layout,
                        "País: ${organization.country ?: "Não indicado"}"
                    )

                    addText(
                        layout,
                        "Cidade: ${organization.city ?: "Não indicada"}"
                    )

                    addText(
                        layout,
                        "Estado de verificação: ${
                            when (organization.verification_status) {
                                "pending" -> "A aguardar verificação"
                                "verified" -> "Verificada"
                                "rejected" -> "Não aprovada"
                                else -> organization.verification_status
                            }
                        }"
                    )

                    addText(layout, "────────────────────")
                }
            }

        } catch (e: Exception) {
            android.util.Log.e(
                "SKILLBRIDGE_ORGANIZATION",
                "Erro ao consultar organizações",
                e
            )

            showMessage(
                "Erro ao carregar os perfis: ${e.message}"
            )
        }
    }

    addBackButton(layout)
}

   

private fun showAdminMessages() {
    val layout = createScrollLayout()

    addTitle(layout, "Painel de Administração")
    

    addText(
        layout,
        "Acesso de administrador confirmado."
    )

    addText(
        layout,
        "Mensagens recebidas pela SkillBridge AI"
    )
    addButton(
    layout,
    "📢 Gerir publicações e novidades"
) {
    showAdminAnnouncements()
    }

    lifecycleScope.launch {
        try {
            if (!isAdmin) {
                showMessage("Acesso reservado ao administrador.")
                return@launch
            }

            val messages = supabase
                .from("contact_messages")
                .select {
                    order("created_at", Order.DESCENDING)
                }
                .decodeList<ContactMessage>()

            if (messages.isEmpty()) {
                addText(layout, "Ainda não existem mensagens recebidas.")
            } else {
                messages.forEach { item ->

                    addText(layout, "Nome: ${item.name}")
                    addText(layout, "E-mail: ${item.email}")
                    addText(layout, "Assunto: ${item.subject}")
                    addText(layout, "Mensagem: ${item.message}")
                    addText(layout, "Data de envio: ${item.created_at}")

                    if (!item.admin_reply.isNullOrBlank()) {
                        addText(layout, "Resposta enviada:")
                        addText(layout, item.admin_reply!!)
                    }

                    val replyField = EditText(this@MainActivity).apply {
                        hint = "Escreve a tua resposta..."
                        textSize = 16f
                        minLines = 3
                        maxLines = 6
                        gravity = Gravity.TOP
                        inputType =
                            InputType.TYPE_CLASS_TEXT or
                            InputType.TYPE_TEXT_FLAG_MULTI_LINE
                    }

                    layout.addView(replyField)

                    val replyButton = Button(this@MainActivity).apply {
                        text = "Enviar resposta"
                    }

                    layout.addView(replyButton)

                    replyButton.setOnClickListener {
                        val replyText =
                            replyField.text.toString().trim()

                        if (replyText.isBlank()) {
                            showMessage("Escreve uma resposta primeiro.")
                            return@setOnClickListener
                        }

                        lifecycleScope.launch {
                            try {
                                if (!isAdmin) {
                                    showMessage("Acesso reservado ao administrador.")
                                    return@launch
                                }

                                supabase
                                    .from("contact_messages")
                                    .update({
                                        set("admin_reply", replyText)
                                        set(
                                            "replied_at",
                                            java.time.Instant.now().toString()
                                        )
                                        set("status", "answered")
                                    }) {
                                        filter {
                                            eq("id", item.id)
                                        }
                                    }

                                showMessage("Resposta enviada com sucesso!")

                                showAdminMessages()

                            } catch (e: Exception) {
                                showMessage(
                                    "Erro ao enviar resposta: ${e.message}"
                                )
                            }
                        }
                    }

                    addText(layout, "────────────────────")
                }
            }

        } catch (e: Exception) {
            android.util.Log.e(
                "SKILLBRIDGE_MESSAGES",
                "Erro ao consultar contact_messages",
                e
            )

            AlertDialog.Builder(this@MainActivity)
                .setTitle("Erro ao carregar mensagens")
                .setMessage(e.message ?: e.toString())
                .setPositiveButton("OK", null)
                .show()
        }
    }

    addBackButton(layout)
}

private fun showAdminAnnouncements() {
    val layout = createScrollLayout()

    addTitle(layout, "📢 Gerir publicações e novidades")

    if (!isAdmin) {
        showHome()
        showAccessDenied()
        return
    }

    addText(
        layout,
        "Administração de anúncios da SkillBridge AI."
    )
    
addButton(layout, "➕ Criar novo anúncio") {
    showCreateAnnouncement()
}


    lifecycleScope.launch {
        try {
            val announcements = supabase
                .from("announcements")
                .select {
                    order("created_at", Order.DESCENDING)
                }
                .decodeList<AdminAnnouncement>()

            if (announcements.isEmpty()) {
                addText(layout, "Ainda não existem anúncios.")
            } else {
                announcements.forEach { item ->

                    addText(layout, "────────────────────")
                    addText(layout, "Título: ${item.title}")
                    addText(layout, "Categoria: ${item.category}")
                    addText(layout, "Descrição: ${item.description}")

                    item.organization?.let {
                        addText(layout, "Organização: $it")
                    }

                    item.country?.let {
                        addText(layout, "País: $it")
                    }

                    item.requirements?.let {
                        addText(layout, "Requisitos: $it")
                    }

                    item.deadline?.let {
                        addText(layout, "Prazo: $it")
                    }

                    item.application_url?.let {
                        addText(layout, "Candidatura: $it")
                    }

                    addText(
                        layout,
                        "Estado: ${
                            if (item.is_published) "Publicado"
                            else "Não publicado"
                        }"
                    )

                    addButton(
                        layout,
                        if (item.is_published)
                            "Ocultar anúncio"
                        else
                            "Publicar anúncio"
                    ) {
                        lifecycleScope.launch {
                            try {
                                supabase
                                    .from("announcements")
                                    .update({
                                        set(
                                            "is_published",
                                            !item.is_published
                                        )
                                    }) {
                                        filter {
                                            eq("id", item.id)
                                        }
                                    }

                                showMessage("Estado do anúncio atualizado.")
                                showAdminAnnouncements()

                            } catch (e: Exception) {
                                showMessage(
                                    "Erro ao atualizar anúncio: ${e.message}"
                                )
                            }
                        }
                    }

                    addButton(layout, "Eliminar anúncio") {
                        AlertDialog.Builder(this@MainActivity)
                            .setTitle("Eliminar anúncio")
                            .setMessage(
                                "Tens a certeza de que pretendes eliminar este anúncio?"
                            )
                            .setNegativeButton("Cancelar", null)
                            .setPositiveButton("Eliminar") { _, _ ->

                                lifecycleScope.launch {
                                    try {
                                        supabase
                                            .from("announcements")
                                            .delete {
                                                filter {
                                                    eq("id", item.id)
                                                }
                                            }

                                        showMessage("Anúncio eliminado.")
                                        showAdminAnnouncements()

                                    } catch (e: Exception) {
                                        showMessage(
                                            "Erro ao eliminar anúncio: ${e.message}"
                                        )
                                    }
                                }
                            }
                            .show()
                    }
                }
            }

        } catch (e: Exception) {
            android.util.Log.e(
                "SKILLBRIDGE_ANNOUNCEMENTS",
                "Erro ao carregar anúncios administrativos",
                e
            )

            AlertDialog.Builder(this@MainActivity)
                .setTitle("Erro ao carregar anúncios")
                .setMessage(e.message ?: e.toString())
                .setPositiveButton("OK", null)
                .show()
        }
    }

    addBackButton(layout)
}


private fun showCreateAnnouncement() {

    val container = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        setPadding(40, 20, 40, 20)
    }

    val titleInput = EditText(this).apply {
        hint = "Título do anúncio *"
    }

    val categoryInput = EditText(this).apply {
        hint = "Categoria * (Emprego, Bolsas, Formação...)"
    }

    val descriptionInput = EditText(this).apply {
        hint = "Descrição *"
        minLines = 3
        gravity = Gravity.TOP
        inputType = InputType.TYPE_CLASS_TEXT or
                InputType.TYPE_TEXT_FLAG_MULTI_LINE
    }

    val organizationInput = EditText(this).apply {
        hint = "Organização"
    }

    val countryInput = EditText(this).apply {
        hint = "País"
    }

    val requirementsInput = EditText(this).apply {
        hint = "Requisitos"
        minLines = 2
    }

    val deadlineInput = EditText(this).apply {
        hint = "Prazo de candidatura (DD/MM/AAAA)"
    }

    val urlInput = EditText(this).apply {
        hint = "Ligação para candidatura"
        inputType = InputType.TYPE_CLASS_TEXT or
                InputType.TYPE_TEXT_VARIATION_URI
    }

    val fields = listOf(
        titleInput,
        categoryInput,
        descriptionInput,
        organizationInput,
        countryInput,
        requirementsInput,
        deadlineInput,
        urlInput
    )

    fields.forEach { field ->
        container.addView(
            field,
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
        )
    }

    val scroll = ScrollView(this).apply {
        addView(container)
    }

    val dialog = AlertDialog.Builder(this)
        .setTitle("➕ Criar novo anúncio")
        .setView(scroll)
        .setNegativeButton("Cancelar", null)
        .setPositiveButton("Publicar", null)
        .create()

    dialog.setOnShowListener {

        dialog.getButton(AlertDialog.BUTTON_POSITIVE)
            .setOnClickListener {

                val title = titleInput.text.toString().trim()
                val category = categoryInput.text.toString().trim()
                val description = descriptionInput.text.toString().trim()

                if (title.isBlank() ||
                    category.isBlank() ||
                    description.isBlank()
                ) {
                    showMessage(
                        "Preenche o título, a categoria e a descrição."
                    )
                    return@setOnClickListener
                }

                val deadline = deadlineInput.text.toString().trim()

                // Converter a data portuguesa para ISO.
                val deadlineIso = if (deadline.isBlank()) {
                    null
                } else {
                    try {
                        val parsedDate = try {
                            java.time.LocalDate.parse(
                                deadline,
                                java.time.format.DateTimeFormatter
                                    .ofPattern("dd/MM/uuuu")
                                    .withResolverStyle(
                                        java.time.format.ResolverStyle.STRICT
                                    )
                            )
                        } catch (_: Exception) {
                            java.time.LocalDate.parse(
                                deadline,
                                java.time.format.DateTimeFormatter.ISO_LOCAL_DATE
                            )
                        }

                        parsedDate.toString()

                    } catch (_: Exception) {
                        showMessage(
                            "Data inválida. Utiliza DD/MM/AAAA, por exemplo 20/12/2026."
                        )
                        return@setOnClickListener
                    }
                }

                lifecycleScope.launch {
                    try {

                        val announcement = buildJsonObject {

                            put("title", title)
                            put("category", category)
                            put("description", description)
                            put("is_published", true)

                            val organization =
                                organizationInput.text.toString().trim()

                            val country =
                                countryInput.text.toString().trim()

                            val requirements =
                                requirementsInput.text.toString().trim()

                            val url =
                                urlInput.text.toString().trim()

                            if (organization.isNotBlank())
                                put("organization", organization)

                            if (country.isNotBlank())
                                put("country", country)

                            if (requirements.isNotBlank())
                                put("requirements", requirements)

                            if (deadlineIso != null)
                                put("deadline", deadlineIso)

                            if (url.isNotBlank())
                                put("application_url", url)
                        }

                        supabase
                            .from("announcements")
                            .insert(announcement)

                        showMessage("Anúncio publicado com sucesso!")

                        dialog.dismiss()
                        showAdminAnnouncements()

                    } catch (e: Exception) {

                        android.util.Log.e(
                            "SKILLBRIDGE_ANNOUNCEMENTS",
                            "Erro ao criar anúncio",
                            e
                        )

                        showMessage(
                            "Erro ao publicar: ${e.message}"
                        )
                    }
                }
            }
    }

    dialog.show()
}




private fun showUserMessages() {
    if (!isAuthenticated) {
        showMessage("Inicia sessão para consultar as tuas mensagens.")
        showLoginDialog()
        return
    }

    val layout = createScrollLayout()

    addTitle(layout, "📥 Mensagens recebidas")

    addText(
        layout,
        "Consulta as mensagens e notificações recebidas da administração."
    )

    lifecycleScope.launch {
        try {
            val session = supabase.auth.currentSessionOrNull()

            if (session == null) {
                isAuthenticated = false
                showMessage("A tua sessão terminou. Inicia sessão novamente.")
                showLoginDialog()
                return@launch
            }

            val userId = session.user?.id
                ?: throw IllegalStateException("Utilizador sem identificador.")

            val messages = supabase
                .from("contact_messages")
                .select {
                    filter {
                        eq("user_id", userId)
                    }
                    order("created_at", Order.DESCENDING)
                }
                .decodeList<ContactMessage>()

            if (messages.isEmpty()) {
                addText(layout, "Ainda não recebeste nenhuma mensagem.")
            } else {

                messages.forEach { item ->

                    addTitle(layout, item.subject)

                    addText(layout, "Mensagem enviada:")
                    addText(layout, item.message)

                    addText(
                        layout,
                        "Estado: ${
                            if (item.status == "answered")
                                "Respondida"
                            else
                                "Pendente"
                        }"
                    )

                    if (!item.admin_reply.isNullOrBlank()) {
                        addText(layout, "Resposta da administração:")
                        addText(layout, item.admin_reply!!)
                    } else {
                        addText(
                            layout,
                            "A administração ainda não respondeu."
                        )
                    }

                    addText(layout, "------------------------------")
                }

                // Marcar como lidas apenas depois de apresentar
                // as respostas ao utilizador.

                val unreadMessages = messages.filter {
                    it.status == "answered" &&
                    !it.admin_reply.isNullOrBlank() &&
                    !it.admin_reply_read
                }

                if (unreadMessages.isNotEmpty()) {
                    try {
                        unreadMessages.forEach { item ->
                            supabase
                                .from("contact_messages")
                                .update({
                                    set("admin_reply_read", true)
                                }) {
                                    filter {
                                        eq("id", item.id)
                                        eq("user_id", userId)
                                    }
                                }
                        }

                        refreshUnreadNotificationsCount()

                    } catch (e: Exception) {
                        android.util.Log.e(
                            "SKILLBRIDGE_MESSAGES",
                            "Erro ao marcar respostas como lidas",
                            e
                        )
                    }
                }
            }

        } catch (e: Exception) {
            showMessage("Erro ao carregar mensagens: ${e.message}")

            android.util.Log.e(
                "SKILLBRIDGE_MESSAGES",
                "Erro ao consultar mensagens do utilizador",
                e
            )
        }
    }

    addBackButton(layout)
}


private fun showNotifications() {
    if (!isAuthenticated) {
        showMessage("Inicia sessão para consultar as tuas notificações.")
        showLoginDialog()
        return
    }

    val layout = createScrollLayout()

    addTitle(layout, "🔔 Centro de Notificações")

    addText(
        layout,
        "Aqui encontrarás as respostas da administração e os avisos importantes da SkillBridge AI."
    )

    lifecycleScope.launch {
        try {
            val session = supabase.auth.currentSessionOrNull()

            val userId = session?.user?.id
                ?: throw IllegalStateException("Sessão não encontrada.")

            val messages = supabase
                .from("contact_messages")
                .select {
                    filter {
                        eq("user_id", userId)
                    }
                    order("created_at", Order.DESCENDING)
                }
                .decodeList<ContactMessage>()

            val notifications = messages.filter {
                !it.admin_reply.isNullOrBlank() &&
                it.status == "answered"
            }

            if (notifications.isEmpty()) {
                addText(
                    layout,
                    "Ainda não tens notificações. Quando a administração responder às tuas mensagens, encontrarás aqui as respostas."
                )
            } else {
                notifications.forEach { item ->

                    val unread = !item.admin_reply_read

                    addTitle(
                        layout,
                        if (unread) "🔴 Nova resposta" else "✓ Resposta recebida"
                    )

                    addText(layout, "Assunto: ${item.subject}")

                    addText(layout, "Resposta da administração:")
                    addText(layout, item.admin_reply!!)

                    addText(
                        layout,
                        "Data: ${item.replied_at ?: item.created_at}"
                    )

                    addText(layout, "────────────────────")
                }

                val unreadMessages = notifications.filter {
                    !it.admin_reply_read
                }

                unreadMessages.forEach { item ->
                    supabase
                        .from("contact_messages")
                        .update({
                            set("admin_reply_read", true)
                        }) {
                            filter {
                                eq("id", item.id)
                                eq("user_id", userId)
                            }
                        }
                }

                refreshUnreadNotificationsCount()
            }

        } catch (e: Exception) {
            android.util.Log.e(
                "SKILLBRIDGE_NOTIFICATIONS",
                "Erro ao carregar notificações",
                e
            )

            showMessage(
                "Não foi possível carregar as notificações: ${e.message}"
            )
        }
    }

    addBackButton(layout)
}


private fun showContactForm() {
    if (!isAuthenticated) {
    showMessage(
        "Inicia sessão para poderes contactar a administração."
    )
    showLoginDialog()
    return
    }
    val layout = createScrollLayout()

    addTitle(layout, "Contactar a Administração")

    addText(
        layout,
        "Envia a tua mensagem directamente à administração da SkillBridge AI."
    )

    val name = createAuthField("Nome")

    val email = createAuthField("Endereço de e-mail").apply {
        inputType = android.text.InputType.TYPE_CLASS_TEXT or
            android.text.InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS
    }

    val subject = createAuthField("Assunto")

    val message = createAuthField("Escreve a tua mensagem").apply {
        setSingleLine(false)
        minLines = 5
        gravity = android.view.Gravity.TOP
        inputType = android.text.InputType.TYPE_CLASS_TEXT or
            android.text.InputType.TYPE_TEXT_FLAG_MULTI_LINE
    }

    layout.addView(name)
    layout.addView(email)
    layout.addView(subject)
    layout.addView(message)

        addText(
        layout,
        "A tua mensagem será encaminhada para análise da administração."
    )

    val sendButton = Button(this).apply {
        text = "Enviar mensagem"
        setOnClickListener {
            val nameValue = name.text.toString().trim()
            val emailValue = email.text.toString().trim()
            val subjectValue = subject.text.toString().trim()
            val messageValue = message.text.toString().trim()

            if (nameValue.isEmpty() || emailValue.isEmpty() ||
                subjectValue.isEmpty() || messageValue.isEmpty()
            ) {
                showMessage("Preenche todos os campos.")
                return@setOnClickListener
            }

            if (!android.util.Patterns.EMAIL_ADDRESS.matcher(emailValue).matches()) {
                showMessage("Introduz um endereço de e-mail válido.")
                return@setOnClickListener
            }

            sendContactMessage(
                nameValue,
                emailValue,
                subjectValue,
                messageValue
            )
        }
    }

    layout.addView(sendButton)
    addBackButton(layout)
}
    private fun showSettings() {
        val layout = createScrollLayout()

        addTitle(layout, "⚙️ ${label("settings")}")

        addButton(layout, "🌐 ${label("choose_language")}") {
            showLanguageDialog()
        }

        addText(
            layout,
            "Podes escolher o idioma manualmente ou utilizar o idioma do teu telemóvel."
        )
addButton(layout, "🔔 Notificações") {
    val preferences = getSharedPreferences(
        "skillbridge_settings",
        MODE_PRIVATE
    )

    val options = arrayOf(
        "Notificações gerais",
        "Novas oportunidades",
        "Bolsas de estudo",
        "Cursos e formação",
        "Mensagens"
    )

    val keys = arrayOf(
        "notifications_general",
        "notifications_opportunities",
        "notifications_scholarships",
        "notifications_courses",
        "notifications_messages"
    )

    val checked = BooleanArray(options.size) { index ->
        preferences.getBoolean(keys[index], true)
    }

    android.app.AlertDialog.Builder(this)
        .setTitle("Definições de notificações")
        .setMultiChoiceItems(options, checked) { _, which, isChecked ->
            preferences.edit()
                .putBoolean(keys[which], isChecked)
                .apply()
        }
        .setPositiveButton("Concluir", null)
        .show()
}
addButton(layout, "🔊 Som e vibração") {
    val preferences = getSharedPreferences(
        "skillbridge_settings",
        MODE_PRIVATE
    )

    val options = arrayOf(
        "Ativar sons",
        "Ativar vibração"
    )

    val keys = arrayOf(
        "sound_enabled",
        "vibration_enabled"
    )

    val checked = BooleanArray(options.size) { index ->
        preferences.getBoolean(keys[index], true)
    }

    android.app.AlertDialog.Builder(this)
        .setTitle("Som e vibração")
        .setMultiChoiceItems(options, checked) { _, which, isChecked ->
            preferences.edit()
                .putBoolean(keys[which], isChecked)
                .apply()
        }
        .setPositiveButton("Concluir", null)
        .show()
}
addButton(layout, "🎨 Aparência") {
    val preferences = getSharedPreferences(
        "skillbridge_settings",
        MODE_PRIVATE
    )

    val options = arrayOf(
        "Modo claro",
        "Modo escuro",
        "Modo automático"
    )

    val current = preferences.getInt("appearance_mode", 0)

    android.app.AlertDialog.Builder(this)
        .setTitle("Escolher aparência")
        .setSingleChoiceItems(options, current) { dialog, which ->
            preferences.edit()
                .putInt("appearance_mode", which)
                .apply()

            dialog.dismiss()
        }
        .setNegativeButton("Cancelar", null)
        .show()
}
addButton(layout, "♿ Acessibilidade") {
    val preferences = getSharedPreferences(
        "skillbridge_settings",
        MODE_PRIVATE
    )

    val options = arrayOf(
        "Texto normal",
        "Texto grande",
        "Texto extra grande"
    )

    val current = preferences.getInt("text_size", 0)

    android.app.AlertDialog.Builder(this)
        .setTitle("Tamanho do texto")
        .setSingleChoiceItems(options, current) { dialog, which ->
            preferences.edit()
                .putInt("text_size", which)
                .apply()

            dialog.dismiss()
        }
        .setNegativeButton("Cancelar", null)
        .show()
}
addButton(layout, "🛡️ Privacidade e segurança") {
    android.app.AlertDialog.Builder(this)
        .setTitle("Privacidade e segurança")
        .setMessage(
            "A SkillBridge AI valoriza a proteção dos teus dados pessoais.\n\n" +
            "Utiliza uma palavra-passe segura e não partilhes os teus dados de acesso.\n\n" +
            "As opções de gestão de dados e segurança da conta serão desenvolvidas nesta secção."
        )
        .setPositiveButton("Compreendi", null)
        .show()
}
addButton(layout, "ℹ️ Sobre a SkillBridge AI") {
    android.app.AlertDialog.Builder(this)
        .setTitle("Sobre a SkillBridge AI")
        .setMessage(
            "SkillBridge AI\n\n" +
            "Aprende competências. Descobre oportunidades. Constrói o teu futuro.\n\n" +
            "Uma plataforma internacional dedicada à aprendizagem, ao desenvolvimento de talentos e à ligação entre pessoas e oportunidades.\n\n" +
            "Versão: 1.0"
        )
        .setPositiveButton("Fechar", null)
        .show()
}
        addBackButton(layout)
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

