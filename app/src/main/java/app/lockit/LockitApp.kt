package app.lockit

import android.app.Application
import app.lockit.data.Prefs

class LockitApp : Application() {
    override fun onCreate() {
        super.onCreate()
        Prefs.get(this)
    }
}
