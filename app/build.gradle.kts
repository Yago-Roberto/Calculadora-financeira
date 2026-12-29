// SPDX-License-Identifier: Apache-2.0
// Copyright (C) 2026 Yago Roberto Reis Costa
plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
}

android {
    namespace = "com.fincalc.yrrc"
    compileSdk {
        version = release(37) { minorApiLevel = 1 }
    }

    defaultConfig {
        applicationId = "com.fincalc.yrrc"
        minSdk = 31
        targetSdk = 37
        versionCode = 12
        versionName = "1.1.0"
    }

    // Chave fixa de assinatura. Ela fica fora do repositório: o CI recebe o arquivo e as senhas pelos
    // secrets do GitHub (ver o README). Sem eles, o APK de release sai sem assinatura.
    val chave = System.getenv("ASSINATURA_ARQUIVO")?.let { file(it) }?.takeIf { it.exists() }
    signingConfigs {
        if (chave != null) {
            create("release") {
                storeFile = chave
                storePassword = System.getenv("ASSINATURA_SENHA")
                keyAlias = System.getenv("ASSINATURA_ALIAS")
                // o CI passa a variável vazia quando o secret não existe; aí vale a senha do arquivo
                keyPassword = System.getenv("ASSINATURA_SENHA_CHAVE")?.takeIf { it.isNotEmpty() } ?: System.getenv("ASSINATURA_SENHA")
            }
        }
    }

    buildTypes {
        release {
            if (chave != null) signingConfig = signingConfigs.getByName("release")
        }
        debug {
            applicationIdSuffix = ".debug"
            // É este o APK instalado no celular: em modo de depuração o Android roda o código bem mais devagar.
            // Para depurar no Android Studio, troque para true.
            isDebuggable = false
        }
        // R8: tira do APK o código e os recursos que o app não usa
        configureEach {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    buildFeatures { compose = true }

    // Lista os idiomas do app para o Android oferecer a troca só dele, em Configurações
    androidResources { generateLocaleConfig = true }
}

dependencies {
    implementation(project(":engine"))
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.datastore.preferences)
    implementation(libs.androidx.window)
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.foundation)
    implementation(libs.androidx.compose.material3)
    testImplementation(libs.kotlin.test.junit)
}
