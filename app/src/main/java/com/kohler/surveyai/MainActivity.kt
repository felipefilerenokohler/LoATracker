package com.kohler.surveyai

import android.app.Activity
import android.content.Intent
import android.graphics.Color
import android.net.Uri
import android.os.Bundle
import android.text.InputType
import android.view.Gravity
import android.view.ViewGroup
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions

class MainActivity : Activity() {
    private lateinit var profile: EditText
    private lateinit var extracted: EditText
    private lateinit var guidance: TextView
    private val pickerCode = 41
    private val prefs by lazy { getSharedPreferences("kohler_survey_profile", MODE_PRIVATE) }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        buildScreen()
        profile.setText(prefs.getString("profile", ""))
        handleIncomingImage(intent)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIncomingImage(intent)
    }

    private fun buildScreen() {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(20, 22, 20, 20)
            setBackgroundColor(Color.rgb(247, 245, 252))
        }
        val scroll = ScrollView(this)
        val content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(0, 0, 0, 24)
        }
        scroll.addView(content)
        root.addView(scroll, LinearLayout.LayoutParams(-1, 0, 1f))

        content.addView(label("KOHLER SURVEY AI", 27, Color.rgb(72, 42, 145)))
        content.addView(label("Assistente de leitura e organização de pesquisas", 14, Color.DKGRAY))
        content.addView(label("1. Teu perfil verdadeiro", 19, Color.BLACK))
        content.addView(label("Registra fatos reais que ajudam a lembrar tuas informações. Evita dados sensíveis.", 13, Color.DKGRAY))
        profile = EditText(this).apply {
            hint = "Ex.: faixa etária, profissão, região, produtos que realmente uso, hábitos reais..."
            minLines = 4
            maxLines = 7
            gravity = Gravity.TOP
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_MULTI_LINE
            setTextColor(Color.BLACK)
            setBackgroundColor(Color.WHITE)
        }
        content.addView(profile, matchWrap())
        content.addView(button("Salvar perfil") {
            prefs.edit().putString("profile", profile.text.toString()).apply()
            Toast.makeText(this, "Perfil salvo somente neste aparelho.", Toast.LENGTH_SHORT).show()
        })
        content.addView(label("2. Ler uma pesquisa", 19, Color.BLACK))
        content.addView(label("Escolhe uma captura de tela ou compartilha uma imagem com este app. O OCR extrai o texto.", 13, Color.DKGRAY))
        content.addView(button("Selecionar imagem da pesquisa") {
            val i = Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
                addCategory(Intent.CATEGORY_OPENABLE)
                type = "image/*"
            }
            startActivityForResult(i, pickerCode)
        })
        content.addView(label("Texto identificado", 15, Color.BLACK))
        extracted = EditText(this).apply {
            hint = "O texto da pesquisa aparecerá aqui..."
            minLines = 6
            maxLines = 14
            gravity = Gravity.TOP
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_MULTI_LINE
            setTextColor(Color.BLACK)
            setBackgroundColor(Color.WHITE)
        }
        content.addView(extracted, matchWrap())
        content.addView(button("Analisar pergunta e conferir consistência") { analyze() })
        guidance = label("A análise aparecerá aqui. O app não inventa respostas nem garante aprovação.", 14, Color.rgb(55, 45, 75))
        content.addView(guidance)
        content.addView(button("Copiar texto identificado") {
            val text = extracted.text.toString()
            if (text.isNotBlank()) {
                val cm = getSystemService(CLIPBOARD_SERVICE) as android.content.ClipboardManager
                cm.setPrimaryClip(android.content.ClipData.newPlainText("Pesquisa", text))
                Toast.makeText(this, "Texto copiado.", Toast.LENGTH_SHORT).show()
            }
        })
        content.addView(label("Privacidade: perfil e texto ficam localmente no aparelho. Esta versão não envia dados a servidores nem preenche questionários automaticamente.", 12, Color.DKGRAY))
        setContentView(root)
    }

    private fun label(value: String, size: Int, color: Int) = TextView(this).apply {
        text = value
        textSize = size.toFloat()
        setTextColor(color)
        setPadding(0, 12, 0, 10)
    }

    private fun button(value: String, action: () -> Unit) = Button(this).apply {
        text = value
        isAllCaps = false
        setOnClickListener { action() }
    }

    private fun matchWrap() = LinearLayout.LayoutParams(
        ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
    ).apply { bottomMargin = 10 }

    private fun handleIncomingImage(i: Intent?) {
        if (i?.action == Intent.ACTION_SEND) {
            @Suppress("DEPRECATION")
            val uri: Uri? = if (android.os.Build.VERSION.SDK_INT >= 33) {
                i.getParcelableExtra(Intent.EXTRA_STREAM, Uri::class.java)
            } else {
                i.getParcelableExtra(Intent.EXTRA_STREAM) as? Uri
            }
            if (uri != null) recognize(uri)
        }
    }

    @Deprecated("Legacy activity result used for broad Android compatibility")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == pickerCode && resultCode == RESULT_OK) {
            data?.data?.let { recognize(it) }
        }
    }

    private fun recognize(uri: Uri) {
        Toast.makeText(this, "Lendo imagem...", Toast.LENGTH_SHORT).show()
        try {
            val image = InputImage.fromFilePath(this, uri)
            TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
                .process(image)
                .addOnSuccessListener { result ->
                    extracted.setText(result.text)
                    guidance.text = if (result.text.isBlank()) "Não encontrei texto legível. Tenta uma captura mais nítida."
                    else "Leitura concluída. Confere se o texto foi reconhecido corretamente e toca em analisar."
                }
                .addOnFailureListener {
                    Toast.makeText(this, "Não foi possível ler essa imagem.", Toast.LENGTH_LONG).show()
                }
        } catch (_: Exception) {
            Toast.makeText(this, "Não foi possível abrir a imagem selecionada.", Toast.LENGTH_LONG).show()
        }
    }

    private fun analyze() {
        val text = extracted.text.toString().trim()
        if (text.isBlank()) {
            guidance.text = "Primeiro seleciona uma imagem para extrair o texto."
            return
        }
        val lines = text.lines().map { it.trim() }.filter { it.length > 12 }
        val profileText = profile.text.toString().trim()
        val questionHints = listOf("?", "qual", "quantos", "quando", "você", "voce", "costuma", "comprou", "utiliza")
        val likelyQuestions = lines.filter { line ->
            line.contains("?") || questionHints.any { line.lowercase().contains(it) }
        }.take(8)
        val output = StringBuilder()
        output.append("Pontos para revisar antes de responder:\n")
        if (likelyQuestions.isEmpty()) output.append("• Não consegui separar perguntas automaticamente; lê o texto extraído.\n")
        else likelyQuestions.forEach { output.append("• ").append(it).append("\n") }
        output.append("\nChecklist:\n")
        output.append("• Responde conforme tua experiência real.\n")
        output.append("• Se não souber ou não lembrar, não adivinha.\n")
        output.append("• Confere períodos como “últimos 3 meses” e “último ano”.\n")
        output.append("• Não contradiz respostas anteriores; corrige o perfil se algo mudou.\n")
        if (profileText.isBlank()) output.append("\nTeu perfil ainda está vazio. Registra apenas informações verdadeiras.")
        else output.append("\nTeu perfil local está salvo. Compara cada pergunta com ele, sem alterar fatos para tentar passar na triagem.")
        guidance.text = output.toString()
    }
}
