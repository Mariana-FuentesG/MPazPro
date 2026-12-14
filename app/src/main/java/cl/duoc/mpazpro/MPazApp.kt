package cl.duoc.mpazpro

import android.app.Application
import cl.duoc.mpazpro.di.AppContainer
import coil.ImageLoader
import coil.ImageLoaderFactory

class MPazApp : Application(), ImageLoaderFactory {
    lateinit var contenedor: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        contenedor = AppContainer(this)
    }

    /** Las imágenes del diccionario (upload.wikimedia.org) usan el mismo cliente con User-Agent propio. */
    override fun newImageLoader(): ImageLoader =
        ImageLoader.Builder(this).okHttpClient { contenedor.http }.crossfade(true).build()
}
