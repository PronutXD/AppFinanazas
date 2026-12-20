package com.example.frgmentsbottomnav;

import com.example.frgmentsbottomnav.ui.Paleta;
import android.graphics.Color;
import android.os.Bundle;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentManager;
import androidx.fragment.app.FragmentTransaction;
import com.example.frgmentsbottomnav.databinding.ActivityMainBinding;

public class MainActivity extends AppCompatActivity {

    ActivityMainBinding binding;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityMainBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        // Barra de botones del sistema del mismo color que el menú inferior (sigue el tema)
        getWindow().setNavigationBarColor(Paleta.dialogo(this));
        boolean claro = (getResources().getConfiguration().uiMode
                & android.content.res.Configuration.UI_MODE_NIGHT_MASK)
                != android.content.res.Configuration.UI_MODE_NIGHT_YES;
        androidx.core.view.WindowCompat.getInsetsController(getWindow(), binding.getRoot())
                .setAppearanceLightNavigationBars(claro);

        // Manejo de insets original para evitar superposición con la cámara / status bar
        ViewCompat.setOnApplyWindowInsetsListener(binding.getRoot(), (v, insets) -> {
            int statusBarHeight = insets.getInsets(WindowInsetsCompat.Type.statusBars()).top;
            v.setPadding(0, statusBarHeight, 0, 0);
            return insets;
        });

        // Solo la primera vez: al recrearse (por ejemplo al cambiar de tema) Android restaura
        // la pestaña y el fragmento donde estaba la persona
        if (savedInstanceState == null) {
            binding.bottomNavigationView.setSelectedItemId(R.id.home);
            replaceFragments(new HomeFragment());
        }

        // Escucha los clics de la barra de navegación inferior
        binding.bottomNavigationView.setOnItemSelectedListener(menuItem -> {
            int itemId = menuItem.getItemId();

            // Usamos if-else en lugar de switch-case debido a las restricciones de los R.id modernos
            if (itemId == R.id.home) {
                replaceFragments(new HomeFragment());
            } else if (itemId == R.id.profile) {
                replaceFragments(new ProfileFragment());
            } else if (itemId == R.id.ahorros) {
                replaceFragments(new AhorrosFragment());
            } else if (itemId == R.id.settings) {
                replaceFragments(new SettingsFragment());
            } else if (itemId == R.id.ajustes) {
                replaceFragments(new config());
            }

            return true;
        });
    }

    // Método encargado de intercambiar los fragmentos en el FrameLayout
    private void replaceFragments(Fragment fragment) {
        FragmentManager fragmentManager = getSupportFragmentManager();
        FragmentTransaction fragmentTransaction = fragmentManager.beginTransaction();
        fragmentTransaction.replace(R.id.frameLayout, fragment);
        fragmentTransaction.commit();
    }
}