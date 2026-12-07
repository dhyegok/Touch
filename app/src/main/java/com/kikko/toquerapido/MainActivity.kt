package com.kikko.toquerapido

import android.app.Activity
import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.provider.Settings
import android.view.Gravity
import android.widget.Button
import android.widget.LinearLayout
import android.widget.Switch
import android.widget.TextView

class MainActivity : Activity() {

    private lateinit var status: TextView

    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(24), dp(48), dp(24), dp(24))
            setBackgroundColor(Color.WHITE)
        }

        root.addView(TextView(this).apply {
            text = "Toque Rápido"
            textSize = 28f
            setTextColor(Color.parseColor("#222222"))
        })

        root.addView(TextView(this).apply {
            text = "Botão flutuante para bloquear a tela (e mais), igual ao AssistiveTouch."
            textSize = 15f
            setTextColor(Color.parseColor("#555555"))
            setPadding(0, dp(8), 0, dp(24))
        })

        status = TextView(this).apply {
            textSize = 16f
            setPadding(0, 0, 0, dp(16))
        }
        root.addView(status)

        root.addView(Button(this).apply {
            text = "Abrir Ajustes de Acessibilidade"
            setOnClickListener {
                startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
            }
        })

        val prefs = getSharedPreferences("prefs", MODE_PRIVATE)
        root.addView(Switch(this).apply {
            text = "Toque único bloqueia direto (sem menu)"
            textSize = 15f
            isChecked = prefs.getBoolean("quick", false)
            setPadding(0, dp(24), 0, dp(24))
            setOnCheckedChangeListener { _, checked ->
                prefs.edit().putBoolean("quick", checked).apply()
            }
        })

        root.addView(TextView(this).apply {
            text = "Como ativar:\n" +
                "1. Toque no botão acima.\n" +
                "2. Entre em \"Apps instalados\" (ou \"Serviços baixados\") > Toque Rápido.\n" +
                "3. Ative e confirme.\n\n" +
                "Se a opção estiver cinza (Android 13+): Ajustes > Apps > Toque Rápido > ⋮ > " +
                "\"Permitir configurações restritas\". Depois ative de novo.\n\n" +
                "Arraste o botão para mover. Ele gruda na borda da tela."
            textSize = 14f
            gravity = Gravity.START
            setTextColor(Color.parseColor("#444444"))
        })

        setContentView(root)
    }

    override fun onResume() {
        super.onResume()
        val enabled = Settings.Secure.getString(
            contentResolver, Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES
        )?.contains(packageName) == true
        status.text = if (enabled) "✅ Serviço ativo" else "⚠️ Serviço desativado"
        status.setTextColor(Color.parseColor(if (enabled) "#1B7F3B" else "#B3261E"))
    }
}
