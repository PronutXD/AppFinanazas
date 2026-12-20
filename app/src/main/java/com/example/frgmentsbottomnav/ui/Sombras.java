package com.example.frgmentsbottomnav.ui;

import android.os.Build;
import android.view.View;

import androidx.cardview.widget.CardView;

/** Sombra de color sutil con la forma de la tarjeta (el color de la sombra requiere Android 9+). */
public final class Sombras {

    private Sombras() {}

    public static void aplicar(View tarjeta, int color) {
        float dp = tarjeta.getResources().getDisplayMetrics().density;
        if (tarjeta instanceof CardView) {
            CardView cv = (CardView) tarjeta;
            cv.setMaxCardElevation(8 * dp);
            cv.setCardElevation(8 * dp);
        } else {
            tarjeta.setElevation(8 * dp);
        }
        if (Build.VERSION.SDK_INT >= 28) {
            tarjeta.setOutlineSpotShadowColor(color);
            tarjeta.setOutlineAmbientShadowColor(color);
        }
    }
}
