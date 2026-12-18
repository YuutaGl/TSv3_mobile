package com.tsv3.mobile.ui.main

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.text.TextWatcher
import android.view.Menu
import android.view.MenuItem
import android.view.View
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.lifecycle.MutableLiveData
import androidx.viewpager2.adapter.FragmentStateAdapter
import com.google.android.material.tabs.TabLayoutMediator
import com.tsv3.mobile.App
import com.tsv3.mobile.R
import com.tsv3.mobile.databinding.ActivityMainBinding
import com.tsv3.mobile.data.network.UnauthorizedException
import com.tsv3.mobile.ui.login.LoginActivity
import com.tsv3.mobile.ui.server.ServerSetupActivity

class MainActivity : AppCompatActivity() {
    private lateinit var binding: ActivityMainBinding
    val query = MutableLiveData("")
    val refreshTick = MutableLiveData(0L)

    /** Общий фильтр статуса для списка и карты. Пустая строка = все. */
    val statusFilter = MutableLiveData("")

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)
        setSupportActionBar(binding.toolbar)
        supportActionBar?.title = getString(R.string.app_name)
        supportActionBar?.subtitle = (application as App).serverConfig.baseUrl

        binding.pager.adapter = object : FragmentStateAdapter(this) {
            override fun getItemCount() = 2
            override fun createFragment(position: Int): Fragment = when (position) {
                0 -> TicketsListFragment()
                else -> TicketsMapFragment()
            }
        }
        TabLayoutMediator(binding.tabs, binding.pager) { tab, position ->
            tab.text = getString(if (position == 0) R.string.tab_list else R.string.tab_map)
        }.attach()

        var watcher: TextWatcher? = null
        watcher = object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                query.value = s?.toString().orEmpty()
                binding.clearSearch.visibility =
                    if (s.isNullOrEmpty()) View.GONE else View.VISIBLE
            }
            override fun afterTextChanged(s: android.text.Editable?) {}
        }
        binding.searchInput.addTextChangedListener(watcher)
        binding.clearSearch.setOnClickListener {
            binding.searchInput.text?.clear()
            query.value = ""
        }

        if (ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) !=
            PackageManager.PERMISSION_GRANTED
        ) {
            ActivityCompat.requestPermissions(
                this, arrayOf(Manifest.permission.ACCESS_FINE_LOCATION), REQ_LOCATION
            )
        }
    }

    fun requestRefresh() {
        refreshTick.value = (refreshTick.value ?: 0L) + 1L
    }

    fun handleError(error: Throwable) {
        if (error is UnauthorizedException) {
            Toast.makeText(this, R.string.session_expired, Toast.LENGTH_LONG).show()
            (application as App).auth.logout()
            startActivity(Intent(this, LoginActivity::class.java))
            finish()
        } else {
            Toast.makeText(this, error.message ?: getString(R.string.error_generic), Toast.LENGTH_LONG).show()
        }
    }

    override fun onCreateOptionsMenu(menu: Menu): Boolean {
        menuInflater.inflate(R.menu.menu_main, menu)
        return true
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean = when (item.itemId) {
        R.id.action_server -> {
            startActivity(Intent(this, ServerSetupActivity::class.java))
            true
        }
        R.id.action_logout -> {
            (application as App).auth.logout()
            startActivity(Intent(this, LoginActivity::class.java))
            finish()
            true
        }
        else -> super.onOptionsItemSelected(item)
    }

    companion object {
        const val REQ_LOCATION = 41
    }
}
