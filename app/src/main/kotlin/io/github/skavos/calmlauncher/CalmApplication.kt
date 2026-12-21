package io.github.skavos.calmlauncher

import android.app.Application

class CalmApplication : Application() {

    val container: AppContainer by lazy { AppContainer(this) }
}
