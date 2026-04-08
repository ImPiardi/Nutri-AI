package com.example.nutriai

import android.app.DatePickerDialog
import android.graphics.Typeface
import android.os.Bundle
import android.text.InputType
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import com.google.android.material.progressindicator.CircularProgressIndicator
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import kotlin.concurrent.thread
import kotlin.random.Random

class MainActivity : AppCompatActivity() {

    private lateinit var screenOnboarding: View
    private lateinit var screenResult: View
    private lateinit var screenHome: View
    private lateinit var screenAnalysis: View
    private lateinit var questionContainer: LinearLayout
    private lateinit var onboardingProgress: ProgressBar
    private lateinit var nextButton: Button
    private lateinit var startButton: Button
    private lateinit var homeName: TextView
    private lateinit var homeGoal: TextView
    private lateinit var homeConsumed: TextView
    private lateinit var homeConsumedSecondary: TextView
    private lateinit var homeRemaining: TextView
    private lateinit var homeProtein: TextView
    private lateinit var homeCarbs: TextView
    private lateinit var homeFat: TextView
    private lateinit var homeRing: CircularProgressIndicator
    private lateinit var mealsContainer: LinearLayout
    private lateinit var resultKcal: TextView
    private lateinit var resultProtein: TextView
    private lateinit var resultCarbs: TextView
    private lateinit var resultFat: TextView
    private lateinit var resultDate: TextView
    private lateinit var resultTagline: TextView
    private lateinit var resultDescription: TextView
    private lateinit var descriptionInput: EditText
    private lateinit var manualFoodInput: EditText
    private lateinit var manualGramsInput: EditText
    private lateinit var analyzeButton: Button
    private lateinit var loadingIndicator: ProgressBar
    private lateinit var resultCard: View
    private lateinit var resultFoodName: TextView
    private lateinit var resultConfidence: TextView
    private lateinit var analysisKcal: TextView
    private lateinit var analysisProtein: TextView
    private lateinit var analysisCarbs: TextView
    private lateinit var analysisFat: TextView
    private lateinit var photoZoneIcon: TextView
    private lateinit var photoZoneText: TextView
    private lateinit var photoZoneSubtext: TextView
    private lateinit var addMealButton: Button

    private var currentInputSingle: EditText? = null
    private val currentDoubleInputs = mutableMapOf<String, EditText>()
    private var currentOptionViews = mutableListOf<View>()

    private val userData = mutableMapOf<String, String>()
    private val meals = mutableListOf<MealEntry>()
    private var currentQuestionIndex = 0
    private var dailyKcal = 2000
    private var lastAnalysisResult: AnalysisResult? = null

    private val questions = listOf(
        Question(
            id = "sex",
            label = "Paso 1 de 7",
            title = "¿Cuál es tu sexo biológico?",
            type = QuestionType.OPTIONS_GRID,
            options = listOf(
                OptionItem("M", "Hombre", value = "male"),
                OptionItem("F", "Mujer", value = "female")
            )
        ),
        Question("age", "Paso 2 de 7", "¿Cuántos años tienes?", QuestionType.INPUT_SINGLE, inputHint = "Tu edad", inputType = "number"),
        Question(
            id = "weight_height",
            label = "Paso 3 de 7",
            title = "¿Cuánto pesas y mides?",
            type = QuestionType.INPUT_DOUBLE,
            inputs = listOf(
                InputItem("weight", "Peso (kg)", "number"),
                InputItem("height", "Altura (cm)", "number")
            )
        ),
        Question("goal_weight", "Paso 4 de 7", "¿Cuál es tu peso objetivo?", QuestionType.INPUT_SINGLE, inputHint = "Peso objetivo (kg)", inputType = "number"),
        Question(
            id = "goal",
            label = "Paso 5 de 7",
            title = "¿Cuál es tu objetivo principal?",
            type = QuestionType.OPTIONS_LIST,
            options = listOf(
                OptionItem("-", "Perder peso", "Déficit calórico", "lose"),
                OptionItem("=", "Mantener peso", "Balance calórico", "maintain"),
                OptionItem("+", "Ganar músculo", "Superávit calórico", "gain")
            )
        ),
        Question(
            id = "activity",
            label = "Paso 6 de 7",
            title = "¿Cuánto ejercicio haces?",
            type = QuestionType.OPTIONS_LIST,
            options = listOf(
                OptionItem("S", "Sedentario", "Poco o nada de ejercicio", "1.2"),
                OptionItem("L", "Ligero", "1-3 días/semana", "1.375"),
                OptionItem("M", "Moderado", "3-5 días/semana", "1.55"),
                OptionItem("I", "Intenso", "6-7 días/semana", "1.725")
            )
        ),
        Question("target_date", "Paso 7 de 7", "¿Cuándo quieres lograrlo?", QuestionType.INPUT_SINGLE, inputHint = "Fecha objetivo", inputType = "date")
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)
        bindViews()
        seedMeals()
        setupListeners()
        renderQuestion()
        updateHomeStats()
        updateClock()
    }

    private fun bindViews() {
        screenOnboarding = findViewById(R.id.screenOnboarding)
        screenResult = findViewById(R.id.screenResult)
        screenHome = findViewById(R.id.screenHome)
        screenAnalysis = findViewById(R.id.screenAnalysis)
        questionContainer = findViewById(R.id.questionContainer)
        onboardingProgress = findViewById(R.id.onboardingProgress)
        nextButton = findViewById(R.id.nextButton)
        startButton = findViewById(R.id.startButton)
        homeName = findViewById(R.id.homeName)
        homeGoal = findViewById(R.id.homeGoal)
        homeConsumed = findViewById(R.id.homeConsumed)
        homeConsumedSecondary = findViewById(R.id.homeConsumedSecondary)
        homeRemaining = findViewById(R.id.homeRemaining)
        homeProtein = findViewById(R.id.homeProtein)
        homeCarbs = findViewById(R.id.homeCarbs)
        homeFat = findViewById(R.id.homeFat)
        homeRing = findViewById(R.id.homeRing)
        mealsContainer = findViewById(R.id.mealsContainer)
        resultKcal = findViewById(R.id.resultKcal)
        resultProtein = findViewById(R.id.resultProtein)
        resultCarbs = findViewById(R.id.resultCarbs)
        resultFat = findViewById(R.id.resultFat)
        resultDate = findViewById(R.id.resultDate)
        resultTagline = findViewById(R.id.resultTagline)
        resultDescription = findViewById(R.id.resultDescription)
        descriptionInput = findViewById(R.id.descriptionInput)
        manualFoodInput = findViewById(R.id.manualFoodInput)
        manualGramsInput = findViewById(R.id.manualGramsInput)
        analyzeButton = findViewById(R.id.analyzeButton)
        loadingIndicator = findViewById(R.id.loadingIndicator)
        resultCard = findViewById(R.id.resultCard)
        resultFoodName = findViewById(R.id.resultFoodName)
        resultConfidence = findViewById(R.id.resultConfidence)
        analysisKcal = findViewById(R.id.analysisKcal)
        analysisProtein = findViewById(R.id.analysisProtein)
        analysisCarbs = findViewById(R.id.analysisCarbs)
        analysisFat = findViewById(R.id.analysisFat)
        photoZoneIcon = findViewById(R.id.photoZoneIcon)
        photoZoneText = findViewById(R.id.photoZoneText)
        photoZoneSubtext = findViewById(R.id.photoZoneSubtext)
        addMealButton = findViewById(R.id.addMealButton)
    }

    private fun setupListeners() {
        nextButton.setOnClickListener { nextQuestion() }
        startButton.setOnClickListener { goHome() }
        findViewById<View>(R.id.addPhotoOption).setOnClickListener { goAnalysis("photo") }
        findViewById<View>(R.id.addTextOption).setOnClickListener { goAnalysis("text") }
        findViewById<View>(R.id.addManualOption).setOnClickListener { goAnalysis("manual") }
        findViewById<View>(R.id.addSearchOption).setOnClickListener { goAnalysis("search") }
        findViewById<View>(R.id.navAdd).setOnClickListener { goAnalysis("text") }
        findViewById<View>(R.id.backButton).setOnClickListener { goBack() }
        findViewById<View>(R.id.photoZone).setOnClickListener { simulatePhoto() }
        analyzeButton.setOnClickListener { analyzeFood() }
        addMealButton.setOnClickListener { addMeal() }
    }

    private fun seedMeals() {
        meals.clear()
        meals.add(MealEntry("B", "Avena con frutas", "Desayuno · 250g", 320, 14, 52, 7))
        meals.add(MealEntry("L", "Ensalada mediterránea", "Almuerzo · 350g", 410, 20, 34, 18))
        meals.add(MealEntry("S", "Plátano", "Snack · 120g", 89, 1, 24, 0))
        renderMeals()
    }
    private fun updateClock() {
        val timeView = findViewById<TextView>(R.id.statusTime)
        val formatter = SimpleDateFormat("H:mm", Locale.getDefault())
        timeView.text = formatter.format(System.currentTimeMillis())
    }

    private fun renderQuestion() {
        val question = questions[currentQuestionIndex]
        questionContainer.removeAllViews()
        currentInputSingle = null
        currentDoubleInputs.clear()
        currentOptionViews.clear()

        questionContainer.addView(createText(question.label, 12f, R.color.green_accent, true))
        questionContainer.addView(createText(question.title, 24f, R.color.gray_700, true, 8, 24))

        when (question.type) {
            QuestionType.OPTIONS_GRID -> renderGridOptions(question)
            QuestionType.OPTIONS_LIST -> renderListOptions(question)
            QuestionType.INPUT_SINGLE -> renderSingleInput(question)
            QuestionType.INPUT_DOUBLE -> renderDoubleInput(question)
        }

        onboardingProgress.progress = (((currentQuestionIndex + 1) / questions.size.toFloat()) * 100).toInt()
    }

    private fun renderGridOptions(question: Question) {
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
        }
        question.options.forEachIndexed { index, option ->
            val button = createOptionView(option, centered = true)
            val params = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
            if (index == 0) params.marginEnd = dp(6)
            else params.marginStart = dp(6)
            row.addView(button, params)
            currentOptionViews.add(button)
            button.setOnClickListener { selectOption(button, question.id, option.value) }
        }
        questionContainer.addView(row)
    }

    private fun renderListOptions(question: Question) {
        val list = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        question.options.forEachIndexed { index, option ->
            val button = createOptionView(option, centered = false)
            val params = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
            if (index > 0) params.topMargin = dp(10)
            list.addView(button, params)
            currentOptionViews.add(button)
            button.setOnClickListener { selectOption(button, question.id, option.value) }
        }
        questionContainer.addView(list)
    }

    private fun renderSingleInput(question: Question) {
        val input = createEditText(question.inputHint ?: "")
        when (question.inputType) {
            "number" -> input.inputType = InputType.TYPE_CLASS_NUMBER
            "date" -> {
                input.isFocusable = false
                input.isClickable = true
                input.setOnClickListener { openDatePicker(input) }
            }
        }
        currentInputSingle = input
        questionContainer.addView(input)
    }

    private fun renderDoubleInput(question: Question) {
        val row = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        question.inputs.forEachIndexed { index, item ->
            val input = createEditText(item.hint).apply {
                inputType = if (item.type == "number") InputType.TYPE_CLASS_NUMBER else InputType.TYPE_CLASS_TEXT
            }
            currentDoubleInputs[item.id] = input
            val params = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
            if (index == 0) params.marginEnd = dp(6) else params.marginStart = dp(6)
            row.addView(input, params)
        }
        questionContainer.addView(row)
    }

    private fun createOptionView(option: OptionItem, centered: Boolean): LinearLayout {
        return LinearLayout(this).apply {
            orientation = if (centered) LinearLayout.VERTICAL else LinearLayout.HORIZONTAL
            gravity = if (centered) Gravity.CENTER else Gravity.CENTER_VERTICAL
            background = ContextCompat.getDrawable(this@MainActivity, R.drawable.bg_option)
            setPadding(dp(16))
            addView(createEmojiText(option.icon, if (centered) 28f else 22f))
            val info = LinearLayout(this@MainActivity).apply {
                orientation = LinearLayout.VERTICAL
                if (!centered) {
                    layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply {
                        marginStart = dp(12)
                    }
                }
            }
            info.addView(createText(option.label, if (centered) 13f else 14f, R.color.gray_700, true, if (centered) 6 else 0, 0))
            option.subtitle?.takeIf { it.isNotBlank() }?.let {
                info.addView(createText(it, 11f, R.color.gray_400, false, 2, 0))
            }
            addView(info)
        }
    }

    private fun selectOption(selectedView: View, questionId: String, value: String) {
        currentOptionViews.forEach { it.background = ContextCompat.getDrawable(this, R.drawable.bg_option) }
        selectedView.background = ContextCompat.getDrawable(this, R.drawable.bg_option_selected)
        userData[questionId] = value
    }

    private fun nextQuestion() {
        val question = questions[currentQuestionIndex]
        when (question.type) {
            QuestionType.OPTIONS_GRID, QuestionType.OPTIONS_LIST -> {
                if (userData[question.id].isNullOrBlank()) {
                    toast("Selecciona una opción para continuar")
                    return
                }
            }
            QuestionType.INPUT_SINGLE -> {
                val value = currentInputSingle?.text?.toString()?.trim().orEmpty()
                if (value.isBlank()) {
                    toast("Completa este campo para continuar")
                    return
                }
                userData[question.id] = value
            }
            QuestionType.INPUT_DOUBLE -> {
                question.inputs.forEach {
                    val value = currentDoubleInputs[it.id]?.text?.toString()?.trim().orEmpty()
                    if (value.isBlank()) {
                        toast("Completa ambos campos para continuar")
                        return
                    }
                    userData[it.id] = value
                }
            }
        }

        currentQuestionIndex += 1
        if (currentQuestionIndex >= questions.size) showResult() else renderQuestion()
    }

    private fun showResult() {
        dailyKcal = calcKcal()
        val protein = ((dailyKcal * 0.28f) / 4f).toInt()
        val carbs = ((dailyKcal * 0.44f) / 4f).toInt()
        val fat = ((dailyKcal * 0.28f) / 9f).toInt()

        resultKcal.text = dailyKcal.toString()
        resultProtein.text = "${protein}g"
        resultCarbs.text = "${carbs}g"
        resultFat.text = "${fat}g"
        resultDate.text = userData["target_date"].orEmpty().ifBlank { "—" }

        when (userData["goal"]) {
            "lose" -> {
                resultTagline.text = "¡A por esa pérdida!"
                resultDescription.text = "Con este déficit calórico alcanzarás tu peso objetivo de forma saludable y sostenible."
            }
            "gain" -> {
                resultTagline.text = "¡Modo crecimiento activado!"
                resultDescription.text = "Un pequeño superávit para ganar músculo sin exceso de grasa. ¡Vamos a ello!"
            }
            else -> {
                resultTagline.text = "¡Equilibrio perfecto!"
                resultDescription.text = "Mantén tu peso actual con esta ingesta balanceada y llena de nutrientes."
            }
        }

        showScreen(screenResult)
    }

    private fun calcKcal(): Int {
        val sex = userData["sex"] ?: "male"
        val age = userData["age"]?.toIntOrNull() ?: 25
        val weight = userData["weight"]?.toIntOrNull() ?: 70
        val height = userData["height"]?.toIntOrNull() ?: 170
        val activity = userData["activity"]?.toDoubleOrNull() ?: 1.55
        val goal = userData["goal"] ?: "maintain"

        val bmr = if (sex == "male") {
            88.36 + (13.4 * weight) + (4.8 * height) - (5.7 * age)
        } else {
            447.6 + (9.2 * weight) + (3.1 * height) - (4.3 * age)
        }

        var tdee = (bmr * activity).toInt()
        if (goal == "lose") tdee -= 400
        if (goal == "gain") tdee += 300
        return maxOf(1200, tdee)
    }

    private fun goHome() {
        homeName.text = getString(R.string.hello_wave)
        updateHomeStats()
        showScreen(screenHome)
    }

    private fun updateHomeStats() {
        val consumed = meals.sumOf { it.kcal }
        val protein = meals.sumOf { it.protein }
        val carbs = meals.sumOf { it.carbs }
        val fat = meals.sumOf { it.fat }
        val remaining = maxOf(0, dailyKcal - consumed)

        homeGoal.text = dailyKcal.toString()
        homeConsumed.text = consumed.toString()
        homeConsumedSecondary.text = consumed.toString()
        homeRemaining.text = remaining.toString()
        homeProtein.text = "${protein}g"
        homeCarbs.text = "${carbs}g"
        homeFat.text = "${fat}g"
        homeRing.max = dailyKcal
        homeRing.setProgressCompat(consumed.coerceAtMost(dailyKcal), true)
        renderMeals()
    }

    private fun goAnalysis(mode: String) {
        if (mode == "photo") simulatePhoto() else if (mode != "text") {
            photoZoneText.text = "Completa los datos y analiza"
            photoZoneSubtext.text = "Puedes usar IA, texto o entrada manual"
            photoZoneIcon.text = "TXT"
        }
        resultCard.visibility = View.GONE
        showScreen(screenAnalysis)
    }

    private fun goBack() {
        resultCard.visibility = View.GONE
        showScreen(screenHome)
    }
    private fun simulatePhoto() {
        photoZoneIcon.text = "OK"
        photoZoneText.text = "Foto lista para analizar"
        photoZoneSubtext.text = "Pulsa Analizar con IA"
        descriptionInput.setText("Fotografía de plato con ensalada césar con pollo a la plancha")
    }

    private fun analyzeFood() {
        val description = descriptionInput.text.toString().trim()
        val manualFood = manualFoodInput.text.toString().trim()
        val manualGrams = manualGramsInput.text.toString().trim()
        val prompt = buildPrompt(description, manualFood, manualGrams)

        loadingIndicator.visibility = View.VISIBLE
        resultCard.visibility = View.GONE
        analyzeButton.isEnabled = false

        thread {
            val result = try {
                requestAnthropic(prompt) ?: fallbackResult(description, manualFood, manualGrams)
            } catch (_: Exception) {
                fallbackResult(description, manualFood, manualGrams)
            }

            runOnUiThread {
                lastAnalysisResult = result
                resultFoodName.text = result.food
                analysisKcal.text = result.kcal.toString()
                analysisProtein.text = "${result.protein}g"
                analysisCarbs.text = "${result.carbs}g"
                analysisFat.text = "${result.fat}g"
                resultConfidence.text = "${result.confidence} confianza"
                loadingIndicator.visibility = View.GONE
                resultCard.visibility = View.VISIBLE
                analyzeButton.isEnabled = true
            }
        }
    }

    private fun buildPrompt(description: String, manualFood: String, manualGrams: String): String {
        return when {
            manualFood.isNotBlank() && manualGrams.isNotBlank() -> {
                "Analiza los macronutrientes de ${manualGrams}g de ${manualFood}. Responde SOLO en JSON: {\"food\":\"nombre\",\"kcal\":numero,\"protein\":numero,\"carbs\":numero,\"fat\":numero,\"confidence\":\"Alta/Media/Baja\"}"
            }
            description.isNotBlank() -> {
                "Analiza los macronutrientes aproximados de este plato: \"${description}\". Responde SOLO en JSON: {\"food\":\"nombre del plato\",\"kcal\":numero,\"protein\":numero,\"carbs\":numero,\"fat\":numero,\"confidence\":\"Alta/Media/Baja\"}"
            }
            else -> {
                "Analiza los macronutrientes de una ensalada césar con pollo a la plancha (350g aprox). Responde SOLO en JSON: {\"food\":\"nombre del plato\",\"kcal\":numero,\"protein\":numero,\"carbs\":numero,\"fat\":numero,\"confidence\":\"Alta/Media/Baja\"}"
            }
        }
    }

    private fun requestAnthropic(prompt: String): AnalysisResult? {
        val apiKey = BuildConfig.ANTHROPIC_API_KEY.trim()
        if (apiKey.isBlank()) return null

        val connection = (URL("https://api.anthropic.com/v1/messages").openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            doInput = true
            doOutput = true
            setRequestProperty("Content-Type", "application/json")
            setRequestProperty("x-api-key", apiKey)
            setRequestProperty("anthropic-version", "2023-06-01")
        }

        val payload = JSONObject().apply {
            put("model", "claude-sonnet-4-20250514")
            put("max_tokens", 300)
            put("messages", JSONArray().put(JSONObject().apply {
                put("role", "user")
                put("content", prompt)
            }))
        }

        OutputStreamWriter(connection.outputStream).use { it.write(payload.toString()) }
        val stream = if (connection.responseCode in 200..299) connection.inputStream else connection.errorStream
        val response = BufferedReader(InputStreamReader(stream)).use { reader ->
            buildString {
                var line = reader.readLine()
                while (line != null) {
                    append(line)
                    line = reader.readLine()
                }
            }
        }
        connection.disconnect()

        val text = JSONObject(response)
            .getJSONArray("content")
            .getJSONObject(0)
            .getString("text")
            .replace("```json", "")
            .replace("```", "")
            .trim()

        val parsed = JSONObject(text)
        return AnalysisResult(
            food = parsed.optString("food", "Comida analizada"),
            kcal = parsed.optInt("kcal", 380),
            protein = parsed.optInt("protein", 24),
            carbs = parsed.optInt("carbs", 30),
            fat = parsed.optInt("fat", 14),
            confidence = parsed.optString("confidence", "Media")
        )
    }

    private fun fallbackResult(description: String, manualFood: String, manualGrams: String): AnalysisResult {
        val grams = manualGrams.toIntOrNull() ?: 350
        val text = listOf(description, manualFood).joinToString(" ").lowercase(Locale.getDefault())

        return when {
            text.contains("pasta") -> AnalysisResult("Pasta boloñesa", 420, 22, 55, 12, "Alta")
            text.contains("pollo") && text.contains("ensalada") -> AnalysisResult("Ensalada césar con pollo", 380, 32, 18, 19, "Alta")
            manualFood.isNotBlank() -> {
                val kcal = (grams * 1.8).toInt().coerceAtLeast(90)
                AnalysisResult(manualFood.replaceFirstChar { it.titlecase(Locale.getDefault()) }, kcal, (grams * 0.12).toInt(), (grams * 0.15).toInt(), (grams * 0.06).toInt(), "Media")
            }
            else -> AnalysisResult("Comida saludable", 360, 24, 28, 16, "Media")
        }
    }

    private fun addMeal() {
        val result = lastAnalysisResult ?: return
        val icons = listOf("+", "*", "o", "x", "#")
        meals.add(MealEntry(icons.random(), result.food, "Recién añadido", result.kcal, result.protein, result.carbs, result.fat))
        updateHomeStats()
        goBack()
    }

    private fun renderMeals() {
        mealsContainer.removeAllViews()
        meals.forEachIndexed { index, meal ->
            val row = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                background = ContextCompat.getDrawable(this@MainActivity, R.drawable.bg_card)
                elevation = dp(2).toFloat()
                setPadding(dp(14), dp(12), dp(14), dp(12))
            }
            val params = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
            if (index > 0) params.topMargin = dp(8)

            row.addView(createEmojiText(meal.emoji, 28f))
            row.addView(LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply { marginStart = dp(12) }
                addView(createText(meal.name, 14f, R.color.gray_700, true))
                addView(createText(meal.subtitle, 12f, R.color.gray_400, false, 2, 0))
            })
            row.addView(createText("${meal.kcal} kcal", 15f, R.color.green_primary, true))
            mealsContainer.addView(row, params)
        }
    }

    private fun createEditText(hint: String): EditText {
        return EditText(this).apply {
            this.hint = hint
            background = ContextCompat.getDrawable(this@MainActivity, R.drawable.bg_input)
            setPadding(dp(16), dp(14), dp(16), dp(14))
            setTextColor(ContextCompat.getColor(this@MainActivity, R.color.gray_700))
            setHintTextColor(ContextCompat.getColor(this@MainActivity, R.color.gray_400))
        }
    }

    private fun createText(text: String, size: Float, colorRes: Int, bold: Boolean, topMarginDp: Int = 0, bottomMarginDp: Int = 0): TextView {
        return TextView(this).apply {
            this.text = text
            textSize = size
            setTextColor(ContextCompat.getColor(this@MainActivity, colorRes))
            if (bold) setTypeface(typeface, Typeface.BOLD)
            layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
                topMargin = dp(topMarginDp)
                bottomMargin = dp(bottomMarginDp)
            }
        }
    }

    private fun createEmojiText(text: String, size: Float): TextView {
        return TextView(this).apply {
            this.text = text
            textSize = size
        }
    }

    private fun openDatePicker(target: EditText) {
        val calendar = Calendar.getInstance()
        DatePickerDialog(this, { _, year, month, dayOfMonth ->
            target.setText(String.format(Locale.getDefault(), "%02d/%02d/%04d", dayOfMonth, month + 1, year))
        }, calendar.get(Calendar.YEAR), calendar.get(Calendar.MONTH), calendar.get(Calendar.DAY_OF_MONTH)).show()
    }

    private fun showScreen(target: View) {
        listOf(screenOnboarding, screenResult, screenHome, screenAnalysis).forEach { it.visibility = View.GONE }
        target.visibility = View.VISIBLE
    }

    private fun toast(message: String) = Toast.makeText(this, message, Toast.LENGTH_SHORT).show()

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()
}

data class Question(
    val id: String,
    val label: String,
    val title: String,
    val type: QuestionType,
    val options: List<OptionItem> = emptyList(),
    val inputs: List<InputItem> = emptyList(),
    val inputHint: String? = null,
    val inputType: String? = null
)

enum class QuestionType { OPTIONS_GRID, OPTIONS_LIST, INPUT_SINGLE, INPUT_DOUBLE }

data class OptionItem(val icon: String, val label: String, val subtitle: String? = null, val value: String)
data class InputItem(val id: String, val hint: String, val type: String)
data class MealEntry(val emoji: String, val name: String, val subtitle: String, val kcal: Int, val protein: Int, val carbs: Int, val fat: Int)
data class AnalysisResult(val food: String, val kcal: Int, val protein: Int, val carbs: Int, val fat: Int, val confidence: String)

