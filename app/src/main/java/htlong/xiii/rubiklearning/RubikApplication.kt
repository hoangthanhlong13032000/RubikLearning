package htlong.xiii.rubiklearning

import android.app.Application
import htlong.xiii.rubiklearning.di.AppContainer

class RubikApplication : Application() {
    val container: AppContainer by lazy { AppContainer(this) }
}
