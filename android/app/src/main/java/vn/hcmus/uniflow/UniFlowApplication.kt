package vn.hcmus.uniflow

import android.app.Application
import vn.hcmus.uniflow.core.firebase.FirebaseServices

class UniFlowApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        FirebaseServices.initialize(this)
    }
}
