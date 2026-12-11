package org.team9410.phoneds

import android.app.Application
import org.team9410.phoneds.ui.OnScreenController
import org.team9410.phoneds.ui.UiPreviewController

// Lives as long as the app process, so state like e-stop survives the activity being recreated.
// The real connection and safety controller will live here too.
class PhoneDsApp : Application() {
    val robot = UiPreviewController()
    val onScreenController = OnScreenController()
}
