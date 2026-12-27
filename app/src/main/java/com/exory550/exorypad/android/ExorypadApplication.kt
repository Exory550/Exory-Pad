package com.exory550.exorypad.android

import android.content.Context
import com.exory550.exorypad.utils.Language
import android.app.Application
import com.exory550.exorypad.di.exorypadModule
import org.koin.android.ext.koin.androidContext
import org.koin.core.context.GlobalContext.startKoin

class ExorypadApplication: Application() {
    override fun attachBaseContext(base: Context) {
        super.attachBaseContext(Language.wrap(base))
    }

    override fun onCreate() {
        super.onCreate()
        startKoin {
            androidContext(this@ExorypadApplication)
            modules(exorypadModule)
        }
    }
}
