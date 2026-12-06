
package com.sasha.booster

import android.app.Activity
import android.app.ActivityManager
import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.os.PowerManager
import android.os.StatFs
import android.provider.Settings
import android.view.Gravity
import android.widget.*
import java.util.Locale

class MainActivity : Activity() {

    private val bg = Color.rgb(12, 10, 25)
    private val panel = Color.rgb(27, 22, 48)
    private val purple = Color.rgb(165, 105, 255)
    private val cyan = Color.rgb(74, 224, 232)

    private lateinit var ramValue: TextView
    private lateinit var storageValue: TextView
    private lateinit var thermalValue: TextView
    private lateinit var statusValue: TextView

    private fun dp(v: Int) =
        (v * resources.displayMetrics.density).toInt()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        window.statusBarColor = bg
        window.navigationBarColor = bg

        val scroll = ScrollView(this)
        scroll.setBackgroundColor(bg)

        val page = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(25), dp(20), dp(30))
        }

        scroll.addView(page)

        page.addView(label("SASHA BOOSTER", 28f, Color.WHITE, true))
        page.addView(label("BETA 3.0 • GAMING CENTER", 13f, cyan, true))

        val hero = makeCard(page)
        hero.addView(label("CENTRO DE CONTROL", 14f, cyan, true))
        hero.addView(label("Tu dispositivo. Datos reales.", 19f, Color.WHITE, true))
        statusValue = label("Estado: listo", 13f, Color.LTGRAY)
        hero.addView(statusValue)

        val ram = makeCard(page)
        ram.addView(label("MEMORIA RAM", 15f, cyan, true))
        ramValue = label("Consultando...", 21f, Color.WHITE, true)
        ram.addView(ramValue)
        ram.addView(label("Memoria disponible del sistema.", 12f, Color.LTGRAY))

        val storage = makeCard(page)
        storage.addView(label("ALMACENAMIENTO", 15f, cyan, true))
        storageValue = label("Consultando...", 21f, Color.WHITE, true)
        storage.addView(storageValue)

        val thermal = makeCard(page)
        thermal.addView(label("ESTADO TÉRMICO", 15f, cyan, true))
        thermalValue = label("Consultando...", 21f, Color.WHITE, true)
        thermal.addView(thermalValue)
        thermal.addView(label("Nivel térmico informado por Android.", 12f, Color.LTGRAY))

        addButton(page, "ACTUALIZAR DATOS", purple) {
            refreshStats()
        }

        addButton(page, "LIMPIAR CACHÉ PROPIA", cyan) {
            val before = cacheSize(cacheDir) +
                    cacheSize(externalCacheDir)

            clearCache(cacheDir)
            clearCache(externalCacheDir)

            val after = cacheSize(cacheDir) +
                    cacheSize(externalCacheDir)

            val freed = (before - after).coerceAtLeast(0)

            Toast.makeText(
                this,
                "Caché limpiada: ${formatBytes(freed)}",
                Toast.LENGTH_LONG
            ).show()

            refreshStats()
        }

        addButton(page, "AJUSTES DE ALMACENAMIENTO", purple) {
            openSettings(Intent(Settings.ACTION_INTERNAL_STORAGE_SETTINGS))
        }

        addButton(page, "ADMINISTRAR APLICACIONES", cyan) {
            openSettings(Intent(Settings.ACTION_MANAGE_APPLICATIONS_SETTINGS))
        }

        page.addView(label(
            "Android administra la RAM automáticamente. " +
            "Esta aplicación no cierra otras apps ni garantiza más FPS.",
            12f,
            Color.LTGRAY
        ))

        setContentView(scroll)
        refreshStats()
    }

    private fun label(
        value: String,
        size: Float,
        color: Int,
        bold: Boolean = false
    ): TextView {
        return TextView(this).apply {
            text = value
            textSize = size
            setTextColor(color)
            if (bold) setTypeface(typeface, android.graphics.Typeface.BOLD)
            setPadding(0, dp(6), 0, dp(6))
        }
    }

    private fun makeCard(parent: LinearLayout): LinearLayout {
        val card = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(15), dp(16), dp(15))
            background = android.graphics.drawable.GradientDrawable().apply {
                setColor(panel)
                cornerRadius = dp(18).toFloat()
                setStroke(dp(1), purple)
            }
        }

        parent.addView(card, LinearLayout.LayoutParams(
            -1, -2
        ).apply {
            bottomMargin = dp(13)
        })

        return card
    }

    private fun addButton(
        parent: LinearLayout,
        title: String,
        color: Int,
        action: () -> Unit
    ) {
        val button = Button(this).apply {
            text = title
            textSize = 13f
            isAllCaps = false
            setTextColor(Color.WHITE)
            backgroundTintList =
                android.content.res.ColorStateList.valueOf(color)
            setOnClickListener { action() }
        }

        parent.addView(button, LinearLayout.LayoutParams(
            -1, dp(52)
        ).apply {
            bottomMargin = dp(9)
        })
    }

    private fun refreshStats() {
        try {
            val manager =
                getSystemService(ACTIVITY_SERVICE) as ActivityManager

            val info = ActivityManager.MemoryInfo()
            manager.getMemoryInfo(info)

            ramValue.text =
                "${formatBytes(info.availMem)} disponibles / " +
                "${formatBytes(info.totalMem)}"

            statusValue.text =
                if (info.lowMemory) "Android indica memoria baja"
                else "Memoria disponible normal"

        } catch (e: Exception) {
            ramValue.text = "No disponible"
        }

        try {
            val stat = StatFs(dataDir.absolutePath)

            storageValue.text =
                "${formatBytes(stat.availableBytes)} libres / " +
                "${formatBytes(stat.totalBytes)}"

        } catch (e: Exception) {
            storageValue.text = "No disponible"
        }

        try {
            val pm = getSystemService(POWER_SERVICE) as PowerManager

            if (android.os.Build.VERSION.SDK_INT >= 29) {
                thermalValue.text = when (pm.currentThermalStatus) {
                    PowerManager.THERMAL_STATUS_NONE -> "Normal"
                    PowerManager.THERMAL_STATUS_LIGHT -> "Leve"
                    PowerManager.THERMAL_STATUS_MODERATE -> "Moderado"
                    PowerManager.THERMAL_STATUS_SEVERE -> "Alto"
                    PowerManager.THERMAL_STATUS_CRITICAL -> "Crítico"
                    PowerManager.THERMAL_STATUS_EMERGENCY -> "Emergencia"
                    PowerManager.THERMAL_STATUS_SHUTDOWN -> "Apagado térmico"
                    else -> "Desconocido"
                }
            } else {
                thermalValue.text = "No compatible"
            }

        } catch (e: Exception) {
            thermalValue.text = "No disponible"
        }
    }

    private fun formatBytes(bytes: Long): String {
        val gb = bytes / (1024.0 * 1024.0 * 1024.0)

        return if (gb >= 1) {
            String.format(Locale.getDefault(), "%.2f GB", gb)
        } else {
            String.format(
                Locale.getDefault(),
                "%.0f MB",
                bytes / (1024.0 * 1024.0)
            )
        }
    }

    private fun cacheSize(file: java.io.File?): Long {
        if (file == null || !file.exists()) return 0L

        return if (file.isFile) file.length()
        else file.listFiles()?.sumOf { cacheSize(it) } ?: 0L
    }

    private fun clearCache(file: java.io.File?): Long {
        if (file == null || !file.exists()) return 0L

        var removed = 0L

        file.listFiles()?.forEach {
            val size = cacheSize(it)
            if (it.deleteRecursively()) removed += size
        }

        return removed
    }

    private fun openSettings(intent: Intent) {
        try {
            startActivity(intent)
        } catch (e: Exception) {
            Toast.makeText(
                this,
                "Ajuste no disponible",
                Toast.LENGTH_SHORT
            ).show()
        }
    }
}
