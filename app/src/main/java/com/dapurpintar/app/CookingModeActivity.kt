package com.dapurpintar.app

import android.os.Bundle
import android.os.CountDownTimer
import android.widget.Button
import android.widget.EditText
import android.widget.ProgressBar
import android.widget.TextView
import android.widget.Toast
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.dapurpintar.app.data.AppDatabase
import com.dapurpintar.app.data.CookingHistoryEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class CookingModeActivity : AppCompatActivity() {

    private var recipeId: String? = null
    private var recipeName = ""
    private var steps: List<String> = emptyList()
    private var currentStep = 0

    private var timer: CountDownTimer? = null
    private var remainingMillis = 0L
    private var resumeTimerAfterLoad = false

    private lateinit var tvRecipeName: TextView
    private lateinit var tvStepCounter: TextView
    private lateinit var tvInstruction: TextView
    private lateinit var tvTimer: TextView
    private lateinit var progress: ProgressBar
    private lateinit var btnPrevious: Button
    private lateinit var btnNext: Button
    private lateinit var btnDone: Button
    private lateinit var etTimerMinutes: EditText

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_cooking_mode)

        recipeId = intent.getStringExtra("recipe_id")

        if (recipeId.isNullOrBlank()) {
            finish()
            return
        }

        if (savedInstanceState != null) {
            currentStep = savedInstanceState.getInt("current_step", 0)
            remainingMillis = savedInstanceState.getLong("remaining_millis", 0L)
            resumeTimerAfterLoad =
                savedInstanceState.getBoolean("timer_running", false)
        }

        tvRecipeName = findViewById(R.id.tvCookingRecipeName)
        tvStepCounter = findViewById(R.id.tvCookingStepCounter)
        tvInstruction = findViewById(R.id.tvCookingInstruction)
        tvTimer = findViewById(R.id.tvTimerDisplay)
        progress = findViewById(R.id.progressCooking)
        btnPrevious = findViewById(R.id.btnPreviousStep)
        btnNext = findViewById(R.id.btnNextStep)
        btnDone = findViewById(R.id.btnCookingDone)
        etTimerMinutes = findViewById(R.id.etTimerMinutes)

        btnPrevious.setOnClickListener {
            if (currentStep > 0) {
                currentStep--
                showCurrentStep()
            }
        }

        btnNext.setOnClickListener {
            if (currentStep < steps.lastIndex) {
                currentStep++
                showCurrentStep()
            }
        }

        findViewById<Button>(R.id.btnTimerStart).setOnClickListener {
            startTimer()
        }

        findViewById<Button>(R.id.btnTimerPause).setOnClickListener {
            pauseTimer()
        }

        findViewById<Button>(R.id.btnTimerReset).setOnClickListener {
            resetTimer()
        }

        btnDone.setOnClickListener {
            if (currentStep == steps.lastIndex && steps.isNotEmpty()) {
                MaterialAlertDialogBuilder(this)
                    .setTitle("Selesai Memasak?")
                    .setMessage("Apakah resep $recipeName sudah selesai dimasak?")
                    .setNegativeButton("Belum", null)
                    .setPositiveButton("Ya, Selesai") { _, _ ->
                        timer?.cancel()
                        timer = null

                        lifecycleScope.launch {
                            try {
                                withContext(Dispatchers.IO) {
                                    AppDatabase.get(applicationContext)
                                        .cookingHistoryDao()
                                        .insert(
                                            CookingHistoryEntity(
                                                recipeId = recipeId!!,
                                                recipeName = recipeName,
                                                completedAt = System.currentTimeMillis()
                                            )
                                        )
                                }

                                Toast.makeText(
                                    this@CookingModeActivity,
                                    "Selamat! $recipeName selesai dimasak.",
                                    Toast.LENGTH_LONG
                                ).show()

                                finish()

                            } catch (error: Exception) {
                                Toast.makeText(
                                    this@CookingModeActivity,
                                    "Riwayat gagal disimpan. Silakan coba lagi.",
                                    Toast.LENGTH_LONG
                                ).show()
                            }
                        }
                    }
                    .show()
            }
        }

        updateTimerDisplay()
        loadRecipe()
    }

    private fun loadRecipe() {
        lifecycleScope.launch {
            try {
                val recipe = withContext(Dispatchers.IO) {
                    AppDatabase.get(applicationContext)
                        .recipeDao()
                        .getById(recipeId!!)
                }

                if (recipe == null) {
                    Toast.makeText(
                        this@CookingModeActivity,
                        "Resep tidak ditemukan.",
                        Toast.LENGTH_SHORT
                    ).show()
                    finish()
                    return@launch
                }

                recipeName = recipe.name

                steps = recipe.steps
                    .split(Regex("\\n\\s*\\n"))
                    .map {
                        it.trim().replace(Regex("^\\d+\\.\\s*"), "")
                    }
                    .filter { it.isNotBlank() }

                if (steps.isEmpty()) {
                    Toast.makeText(
                        this@CookingModeActivity,
                        "Langkah memasak belum tersedia.",
                        Toast.LENGTH_LONG
                    ).show()
                    finish()
                    return@launch
                }

                currentStep = currentStep.coerceIn(0, steps.lastIndex)

                tvRecipeName.text = recipeName
                progress.max = steps.size

                showCurrentStep()
                updateTimerDisplay()

                if (resumeTimerAfterLoad && remainingMillis > 0L) {
                    resumeTimerAfterLoad = false
                    startTimer()
                }

            } catch (error: Exception) {
                Toast.makeText(
                    this@CookingModeActivity,
                    "Gagal memuat langkah memasak.",
                    Toast.LENGTH_LONG
                ).show()
                finish()
            }
        }
    }

    private fun showCurrentStep() {
        if (steps.isEmpty()) return

        tvStepCounter.text =
            "LANGKAH ${currentStep + 1} DARI ${steps.size}"

        tvInstruction.text = steps[currentStep]
        progress.progress = currentStep + 1

        btnPrevious.isEnabled = currentStep > 0
        btnNext.isEnabled = currentStep < steps.lastIndex
        btnDone.isEnabled = currentStep == steps.lastIndex

        btnPrevious.alpha = if (btnPrevious.isEnabled) 1f else 0.45f
        btnNext.alpha = if (btnNext.isEnabled) 1f else 0.45f
        btnDone.alpha = if (btnDone.isEnabled) 1f else 0.45f
    }

    private fun startTimer() {
        if (timer != null) return

        if (remainingMillis <= 0L) {
            val minutes = etTimerMinutes.text.toString().toLongOrNull()

            if (minutes == null || minutes <= 0L || minutes > 999L) {
                etTimerMinutes.error = "Masukkan waktu 1 sampai 999 menit"
                return
            }

            remainingMillis = minutes * 60_000L
        }

        timer = object : CountDownTimer(remainingMillis, 1000L) {

            override fun onTick(millisUntilFinished: Long) {
                remainingMillis = millisUntilFinished
                updateTimerDisplay()
            }

            override fun onFinish() {
                timer = null
                remainingMillis = 0L
                updateTimerDisplay()

                Toast.makeText(
                    this@CookingModeActivity,
                    "Waktu memasak selesai!",
                    Toast.LENGTH_LONG
                ).show()
            }
        }.start()
    }

    private fun pauseTimer() {
        timer?.cancel()
        timer = null
        updateTimerDisplay()
    }

    private fun resetTimer() {
        timer?.cancel()
        timer = null
        remainingMillis = 0L
        tvTimer.text = "00:00"
        etTimerMinutes.text?.clear()
        etTimerMinutes.error = null
    }

    private fun updateTimerDisplay() {
        val totalSeconds = remainingMillis / 1000L
        val minutes = totalSeconds / 60L
        val seconds = totalSeconds % 60L

        tvTimer.text = String.format(
            java.util.Locale.getDefault(),
            "%02d:%02d",
            minutes,
            seconds
        )
    }

    override fun onSaveInstanceState(outState: Bundle) {
        outState.putInt("current_step", currentStep)
        outState.putLong("remaining_millis", remainingMillis)
        outState.putBoolean("timer_running", timer != null)
        super.onSaveInstanceState(outState)
    }

    override fun onDestroy() {
        timer?.cancel()
        timer = null
        super.onDestroy()
    }
}
