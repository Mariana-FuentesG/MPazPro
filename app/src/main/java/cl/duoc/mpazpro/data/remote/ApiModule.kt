package cl.duoc.mpazpro.data.remote

import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.util.concurrent.TimeUnit

/** Construye los clientes Retrofit. Una instancia de cada uno vive en AppContainer. */
object ApiModule {

    // Wikimedia pide identificar la app con un User-Agent propio.
    private const val USER_AGENT = "MPazPro2/1.0 (app academica DSY1105, datos ficticios)"

    fun clienteHttp(registrarTrafico: Boolean): OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(8, TimeUnit.SECONDS)
        .readTimeout(10, TimeUnit.SECONDS)
        .addInterceptor { cadena ->
            cadena.proceed(cadena.request().newBuilder().header("User-Agent", USER_AGENT).build())
        }
        .apply {
            if (registrarTrafico) {
                // En debug se ve cada petición en Logcat (filtro "okhttp")
                addInterceptor(HttpLoggingInterceptor().setLevel(HttpLoggingInterceptor.Level.BASIC))
            }
        }
        .build()

    private fun retrofit(urlBase: String, cliente: OkHttpClient): Retrofit = Retrofit.Builder()
        .baseUrl(urlBase)
        .client(cliente)
        .addConverterFactory(GsonConverterFactory.create())
        .build()

    fun mpazApi(urlBase: String, cliente: OkHttpClient): MPazApi =
        retrofit(urlBase, cliente).create(MPazApi::class.java)

    /** EFT: segundo microservicio propio (usuarios, registro, login, recuperación y perfil). */
    fun usuariosApi(urlBase: String, cliente: OkHttpClient): UsuariosApi =
        retrofit(urlBase, cliente).create(UsuariosApi::class.java)

    fun diccionarioApi(urlBase: String, cliente: OkHttpClient): DiccionarioApi =
        retrofit(urlBase, cliente).create(DiccionarioApi::class.java)
}
