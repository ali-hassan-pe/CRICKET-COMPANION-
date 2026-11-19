# ProGuard rules for Jetpack Compose
-keep class androidx.compose.** { *; }
-dontwarn androidx.compose.**

# Hilt (Dagger)
-keep class dagger.hilt.** { *; }
-keep class * extends dagger.hilt.android.internal.lifecycle.HiltViewModelFactory { *; }

# Retrofit / OkHttp / Gson
-keep class retrofit2.** { *; }
-keep class okhttp3.** { *; }
-keep class com.google.gson.** { *; }

# DataStore / Coroutines
-keep class androidx.datastore.** { *; }
-keep class kotlinx.coroutines.** { *; }

# Security Crypto
-keep class androidx.security.crypto.** { *; }

# Template package
-keep class com.yourcompany.androidbase.** { *; }

# ViewModels
-keep class * extends androidx.lifecycle.ViewModel { *; }

# Application / Activities
-keep class * extends android.app.Application { *; }
-keep class * extends android.app.Activity { *; }
