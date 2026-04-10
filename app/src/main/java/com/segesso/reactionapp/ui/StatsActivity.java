package com.segesso.reactionapp.ui;

import android.content.SharedPreferences;
import android.os.Bundle;
import android.widget.Button;
import android.widget.TextView;
import androidx.appcompat.app.AppCompatActivity;
import com.segesso.reactionapp.R;

public class StatsActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_stats);

        TextView tvMejorFacil = findViewById(R.id.tvMejorFacil);
        TextView tvMejorMedio = findViewById(R.id.tvMejorMedio);
        TextView tvMejorDificil = findViewById(R.id.tvMejorDificil);
        Button btnVolver = findViewById(R.id.btnVolver);

        SharedPreferences prefs = getSharedPreferences("StroopStats", MODE_PRIVATE);

        // Formateamos y mostramos cada Top
        tvMejorFacil.setText(formatearTop("FÁCIL", prefs.getString("TOP_Fácil", "Sin registros")));
        tvMejorMedio.setText(formatearTop("MEDIO", prefs.getString("TOP_Medio", "Sin registros")));
        tvMejorDificil.setText(formatearTop("DIFÍCIL", prefs.getString("TOP_Difícil", "Sin registros")));

        btnVolver.setOnClickListener(v -> finish());


        Button btnBorrarStats = findViewById(R.id.btnBorrarStats);

        btnBorrarStats.setOnClickListener(v -> {
            new androidx.appcompat.app.AlertDialog.Builder(this)
                    .setTitle("Borrar Estadísticas")
                    .setMessage("¿Estás seguro de que querés borrar todos los récords? Esta acción no se puede deshacer.")
                    .setPositiveButton("Sí, borrar", (dialog, which) -> {

                        // 1. Limpiamos el archivo de guardado
                        SharedPreferences.Editor editor = prefs.edit();
                        editor.clear(); // Esto borra TODO lo que haya adentro
                        editor.apply();

                        // 2. Actualizamos los textos de la pantalla al instante
                        tvMejorFacil.setText(formatearTop("FÁCIL", "Sin registros"));
                        tvMejorMedio.setText(formatearTop("MEDIO", "Sin registros"));
                        tvMejorDificil.setText(formatearTop("DIFÍCIL", "Sin registros"));

                        android.widget.Toast.makeText(this, "Estadísticas borradas", android.widget.Toast.LENGTH_SHORT).show();
                    })
                    .setNegativeButton("Cancelar", null)
                    .show();
        });
    }

    private String formatearTop(String titulo, String datosCrudos) {
        if (datosCrudos.equals("Sin registros")) {
            return titulo + "\n1. ---\n2. ---\n3. ---";
        }

        StringBuilder resultado = new StringBuilder(titulo + "\n");
        String[] jugadores = datosCrudos.split(";");

        for (int i = 0; i < 3; i++) {
            if (i < jugadores.length) {
                String[] info = jugadores[i].split(",");
                resultado.append((i + 1)).append(". ").append(info[0]).append(" - ").append(info[1]).append(" pts\n");
            } else {
                resultado.append((i + 1)).append(". ---\n");
            }
        }
        return resultado.toString();
    }
}