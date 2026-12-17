package vn.hcmus.uniflow

import android.app.Application
import vn.hcmus.uniflow.core.firebase.FirebaseServices
import vn.hcmus.uniflow.core.settings.UserSettingsRepository

class UniFlowApplication : Application() {
    lateinit var settings: UserSettingsRepository
        private set
    override fun onCreate() {
        super.onCreate()
        settings = UserSettingsRepository(this)
        FirebaseServices.initialize(this)
    }
}
