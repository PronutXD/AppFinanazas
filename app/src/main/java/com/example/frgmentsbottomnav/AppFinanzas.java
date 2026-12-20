package com.example.frgmentsbottomnav;

import android.app.Application;

import com.example.frgmentsbottomnav.notif.Notificador;
import com.example.frgmentsbottomnav.notif.ProgramadorAvisos;
import com.example.frgmentsbottomnav.util.TemaApp;

public class AppFinanzas extends Application {
    @Override
    public void onCreate() {
        super.onCreate();
        TemaApp.aplicarGuardado(this);
        Notificador.crearCanales(this);
        ProgramadorAvisos.programar(this); // deja la alarma diaria lista (o apagada)
    }
}
