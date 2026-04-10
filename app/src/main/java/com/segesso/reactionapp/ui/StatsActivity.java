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