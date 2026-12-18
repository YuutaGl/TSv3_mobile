package com.tsv3.mobile.ui.server

import android.content.Intent
import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.tsv3.mobile.App
import com.tsv3.mobile.R
import com.tsv3.mobile.data.config.ServerConfigStore
import com.tsv3.mobile.ui.login.LoginActivity
import com.tsv3.mobile.ui.main.MainActivity
import kotlinx.coroutines.launch

class ServerSetupActivity : AppCompatActivity() {
    private lateinit var input: EditText
    private lateinit var status: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_server_setup)
        input = findViewById(R.id.urlInput)
        status = findViewById(R.id.status)
        val app = application as App
        app.serverConfig.baseUrl?.let { input.setText(it) }

        val button = findViewById<Button>(R.id.checkButton)
        button.setOnClickListener {
            val url = ServerConfigStore.normalize(input.text.toString())
            if (url == null) {
                status.setText(R.string.error_generic)
                return@setOnClickListener
            }
            app.serverConfig.save(url)
            status.text = "Проверяем $url …"
            button.isEnabled = false
            lifecycleScope.launch {
                runCatching { app.auth.session() }
                    .onSuccess { result ->
                        val target = if (result.authenticated) MainActivity::class.java
                        else LoginActivity::class.java
                        startActivity(Intent(this@ServerSetupActivity, target))
                        finish()
                    }
                    .onFailure { status.text = it.message ?: getString(R.string.error_generic) }
                button.isEnabled = true
            }
        }
    }
}
