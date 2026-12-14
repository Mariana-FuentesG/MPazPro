# Room genera sus implementaciones; se conservan entidades y DAOs.
-keep class cl.duoc.mpazpro.data.local.entity.** { *; }
-keep class * extends androidx.room.RoomDatabase

# Gson lee los DTO por reflexión: no renombrar sus campos.
-keep class cl.duoc.mpazpro.data.remote.dto.** { *; }
-keepattributes Signature, *Annotation*, InnerClasses, EnclosingMethod

# Retrofit con funciones suspend (R8 en modo completo)
-keep,allowobfuscation,allowshrinking interface retrofit2.Call
-keep,allowobfuscation,allowshrinking class retrofit2.Response
-keep,allowobfuscation,allowshrinking class kotlin.coroutines.Continuation
-keep interface cl.duoc.mpazpro.data.remote.** { *; }
