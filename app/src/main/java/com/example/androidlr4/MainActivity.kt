package com.example.androidlr4

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.view.View
import android.widget.*
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.media3.common.MediaItem
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView

class MainActivity : AppCompatActivity() {

    private var player: ExoPlayer? = null

    private lateinit var playerView: PlayerView
    private lateinit var tvFileName: TextView
    private lateinit var tvStatus: TextView
    private lateinit var etUrl: EditText
    private lateinit var rgMediaType: RadioGroup
    private lateinit var rgSource: RadioGroup
    private lateinit var btnPickFile: Button

    private var selectedUri: Uri? = null

    // Лончер для вибору файлу з пристрою
    private val pickFileLauncher = registerForActivityResult(
        ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null) {
            selectedUri = uri
            tvFileName.text = "Обрано: ${uri.lastPathSegment}"
            tvStatus.text = "Статус: файл обрано"
        }
    }

    // Лончер для запиту дозволу
    private val requestPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        val granted = permissions.values.all { it }
        if (granted) {
            openFilePicker()
        } else {
            Toast.makeText(this, "Дозвіл не надано", Toast.LENGTH_SHORT).show()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        // Ініціалізація елементів
        playerView = findViewById(R.id.playerView)
        tvFileName = findViewById(R.id.tvFileName)
        tvStatus = findViewById(R.id.tvStatus)
        etUrl = findViewById(R.id.etUrl)
        rgMediaType = findViewById(R.id.rgMediaType)
        rgSource = findViewById(R.id.rgSource)
        btnPickFile = findViewById(R.id.btnPickFile)

        // Перемикання джерела: пристрій / інтернет
        rgSource.setOnCheckedChangeListener { _, checkedId ->
            if (checkedId == R.id.rbUrl) {
                etUrl.visibility = View.VISIBLE
                btnPickFile.visibility = View.GONE
                tvFileName.visibility = View.GONE
            } else {
                etUrl.visibility = View.GONE
                btnPickFile.visibility = View.VISIBLE
                tvFileName.visibility = View.VISIBLE
            }
        }

        // Кнопка вибору файлу
        btnPickFile.setOnClickListener {
            checkPermissionsAndPick()
        }

        // Кнопка Play
        findViewById<Button>(R.id.btnPlay).setOnClickListener {
            playMedia()
        }

        // Кнопка Pause
        findViewById<Button>(R.id.btnPause).setOnClickListener {
            player?.pause()
            tvStatus.text = "Статус: призупинено"
        }

        // Кнопка Stop
        findViewById<Button>(R.id.btnStop).setOnClickListener {
            player?.stop()
            player?.seekTo(0)
            tvStatus.text = "Статус: зупинено"
        }
    }

    private fun checkPermissionsAndPick() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            // Android 13+
            val isVideo = rgMediaType.checkedRadioButtonId == R.id.rbVideo
            val permission = if (isVideo)
                Manifest.permission.READ_MEDIA_VIDEO
            else
                Manifest.permission.READ_MEDIA_AUDIO

            if (ContextCompat.checkSelfPermission(this, permission)
                == PackageManager.PERMISSION_GRANTED) {
                openFilePicker()
            } else {
                requestPermissionLauncher.launch(arrayOf(permission))
            }
        } else {
            // Android 12 і нижче
            if (ContextCompat.checkSelfPermission(
                    this, Manifest.permission.READ_EXTERNAL_STORAGE)
                == PackageManager.PERMISSION_GRANTED) {
                openFilePicker()
            } else {
                requestPermissionLauncher.launch(
                    arrayOf(Manifest.permission.READ_EXTERNAL_STORAGE))
            }
        }
    }

    private fun openFilePicker() {
        val isVideo = rgMediaType.checkedRadioButtonId == R.id.rbVideo
        val mimeType = if (isVideo) "video/*" else "audio/*"
        pickFileLauncher.launch(mimeType)
    }

    private fun playMedia() {
        val isVideo = rgMediaType.checkedRadioButtonId == R.id.rbVideo
        val isUrl = rgSource.checkedRadioButtonId == R.id.rbUrl

        // Визначаємо URI для відтворення
        val uri: Uri = if (isUrl) {
            val url = etUrl.text.toString().trim()
            if (url.isEmpty()) {
                Toast.makeText(this, "Введіть URL", Toast.LENGTH_SHORT).show()
                return
            }
            Uri.parse(url)
        } else {
            selectedUri ?: run {
                Toast.makeText(this, "Оберіть файл", Toast.LENGTH_SHORT).show()
                return
            }
        }

        // Показуємо або ховаємо PlayerView
        playerView.visibility = if (isVideo) View.VISIBLE else View.GONE

        // Зупиняємо попередній плеєр якщо є
        player?.release()

        // Створюємо новий ExoPlayer
        player = ExoPlayer.Builder(this).build()
        playerView.player = player

        val mediaItem = MediaItem.fromUri(uri)
        player?.setMediaItem(mediaItem)
        player?.prepare()
        player?.playWhenReady = true

        tvStatus.text = "Статус: відтворення..."
    }

    override fun onDestroy() {
        super.onDestroy()
        player?.release()
        player = null
    }
}