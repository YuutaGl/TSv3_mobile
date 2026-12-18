package com.tsv3.mobile

import android.app.Application
import com.tsv3.mobile.data.config.ServerConfigStore
import com.tsv3.mobile.data.network.ApiClient
import com.tsv3.mobile.data.network.PersistentCookieJar
import com.tsv3.mobile.data.repository.AuthRepository
import com.tsv3.mobile.data.repository.TicketsRepository
import org.osmdroid.config.Configuration

class App : Application() {
    lateinit var serverConfig: ServerConfigStore
        private set
    lateinit var cookies: PersistentCookieJar
        private set
    lateinit var api: ApiClient
        private set
    lateinit var auth: AuthRepository
        private set
    lateinit var tickets: TicketsRepository
        private set

    override fun onCreate() {
        super.onCreate()
        Configuration.getInstance().userAgentValue = "TSv3Mobile/V0.2 (android)"
        serverConfig = ServerConfigStore(this)
        cookies = PersistentCookieJar(this)
        api = ApiClient({ serverConfig.baseUrl }, cookies) { auth.csrf }
        auth = AuthRepository(api, cookies) { }
        tickets = TicketsRepository(api)
    }
}
