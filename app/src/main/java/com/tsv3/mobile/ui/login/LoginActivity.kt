package com.tsv3.mobile.ui.login

import android.content.Intent
import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.tsv3.mobile.App
import com.tsv3.mobile.R
import com.tsv3.mobile.data.network.ApiException
import com.tsv3.mobile.ui.main.MainActivity
import com.tsv3.mobile.ui.server.ServerSetupActivity
import kotlinx.coroutines.launch

class LoginActivity : AppCompatActivity() {
    private lateinit var username: EditText
    private lateinit var password: EditText
    private lateinit var status: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_login)
        username = findViewById(R.id.usernameInput)
        password = findViewById(R.id.passwordInput)
        status = findViewById(R.id.status)
        val app = application as App
        findViewById<TextView>(R.id.serverLabel).text = app.serverConfig.baseUrl.orEmpty()

        lifecycleScope.launch {
            runCatching { app.auth.session() }
                .onSuccess { if (it.authenticated) goMain() }
                .onFailure { status.text = it.message ?: getString(R.string.error_generic) }
        }

        findViewById<Button>(R.id.loginButton).setOnClickListener {
            status.text = "Входим…"
            findViewById<Button>(R.id.loginButton).isEnabled = false
            lifecycleScope.launch {
                runCatching {
                    app.auth.login(username.text.toString().trim(), password.text.toString())
                }.onSuccess { result ->
                    when {
                        result.getOrNull()?.ok == true -> goMain()
                        result.getOrNull()?.error == "too_many_attempts" ->
                            status.text = "Слишком много попыток. Подождите 15 минут."
                        else -> status.text = "Неверный логин или пароль"
                    }
                }.onFailure { error ->
                    status.text = when (error) {
                        is ApiException -> error.message
                        else -> getString(R.string.error_generic)
                    }
                }
                findViewById<Button>(R.id.loginButton).isEnabled = true
            }
        }
    }

    private fun goMain() {
        startActivity(Intent(this, MainActivity::class.java))
        finish()
    }

    @Deprecated("Deprecated in Java")
    override fun onBackPressed() {
        startActivity(Intent(this, ServerSetupActivity::class.java))
        finish()
    }
}
