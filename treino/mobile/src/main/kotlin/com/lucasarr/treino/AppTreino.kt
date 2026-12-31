package com.lucasarr.treino

import android.app.Application

/** Ligado junto com o processo, para o relógio conseguir pedir a voz com o app fechado. */
class AppTreino : Application() {
    override fun onCreate() {
        super.onCreate()
        Sync.aoPedirVoz = { Voz.doRelogio(applicationContext, it) }
    }
}
