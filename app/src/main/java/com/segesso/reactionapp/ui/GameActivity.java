package com.segesso.reactionapp.ui;

import android.media.AudioAttributes;
import android.media.SoundPool;
import android.graphics.Color;
import android.os.Bundle;
import android.os.CountDownTimer;
import android.view.Gravity;
import android.widget.Button;
import android.widget.TextView;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import com.segesso.reactionapp.R;
import java.util.Random;
import com.google.android.material.snackbar.Snackbar;
import android.view.View;
import android.widget.FrameLayout;

public class GameActivity extends AppCompatActivity {

    private long tiempoRestanteMillis = 0;

    private String nombreJugador;
    private boolean esConfiguracionDefault;
    private SoundPool soundPool;
    private int sonidoAciertoId;
    private int sonidoErrorId;

    private TextView tvIteracion, tvPuntos, tvTiempo, tvEstimulo;
    private Button btnReaccionar, btnIgnorar;

    private String modoDificultad;
    private String dificultadInicial; // Para guardar en el Top correcto
    private int maxIteraciones; // Funciona como "rondas para pasar de subnivel"
    private int tiempoMaximoSegundos;

    // VARIABLES DEL MODO ARCADE (Infinito y con Vidas)
    private int iteracionActual = 1; // Rondas totales jugadas
    private int puntos = 0;
    private int vidas = 3;
    private int subNivel = 1;
    private int rondasEnSubNivel = 0;

    private CountDownTimer timer;

    private final String[] nombresColores = {"ROJO", "AZUL", "VERDE", "AMARILLO", "NARANJA", "MAGENTA", "CIAN", "GRIS"};
    private final int[] valoresColores = {
            Color.RED, Color.BLUE, Color.GREEN, Color.YELLOW,
            Color.rgb(255, 165, 0),
            Color.MAGENTA,
            Color.CYAN,
            Color.GRAY
    };

    private int limiteColoresDificultad = 4;
    private boolean coincidenciaActual = false;
    private boolean esEstimuloInverso = false;

    private String palabraTrampa = "";
    private Random random;

    private Snackbar snackbarActual;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_game);

        random = new Random();

        tvIteracion = findViewById(R.id.tvIteracion);
        tvPuntos = findViewById(R.id.tvPuntos);
        tvTiempo = findViewById(R.id.tvTiempo);
        tvEstimulo = findViewById(R.id.tvEstimulo);
        btnReaccionar = findViewById(R.id.btnReaccionar);
        btnIgnorar = findViewById(R.id.btnIgnorar);

        // Limpieza del nombre para evitar bugs al guardar
        nombreJugador = getIntent().getStringExtra("NOMBRE_JUGADOR");
        if (nombreJugador == null || nombreJugador.trim().isEmpty()) {
            nombreJugador = "Jugador";
        } else {
            nombreJugador = nombreJugador.replace(",", "").replace(";", "");
        }

        esConfiguracionDefault = getIntent().getBooleanExtra("ES_DEFAULT", true);

        Button btnVolverMenu = findViewById(R.id.btnVolverMenu);
        btnVolverMenu.setOnClickListener(v -> {
            new AlertDialog.Builder(this)
                    .setTitle("¿Abandonar partida?")
                    .setMessage("Se perderá el progreso actual.")
                    .setPositiveButton("Sí, salir", (dialog, which) -> {
                        if (timer != null) timer.cancel();
                        finish();
                    })
                    .setNegativeButton("No", null)
                    .show();
        });

        modoDificultad = getIntent().getStringExtra("MODO_DIFICULTAD");
        if (modoDificultad == null) modoDificultad = "Fácil";
        dificultadInicial = modoDificultad; // Memoria del nivel base

        maxIteraciones = getIntent().getIntExtra("CANTIDAD_ITERACIONES", 20);
        tiempoMaximoSegundos = getIntent().getIntExtra("TIEMPO_MAXIMO", 20);

        btnReaccionar.setOnClickListener(v -> procesarRespuesta("REACCIONAR"));
        btnIgnorar.setOnClickListener(v -> procesarRespuesta("IGNORAR"));

        AudioAttributes audioAttributes = new AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_GAME)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build();

        soundPool = new SoundPool.Builder()
                .setMaxStreams(2)
                .setAudioAttributes(audioAttributes)
                .build();

        sonidoAciertoId = soundPool.load(this, R.raw.acierto, 1);
        sonidoErrorId = soundPool.load(this, R.raw.error, 1);

        prepararInicio();
    }

    private void prepararInicio() {
        // ASIGNACIÓN CORRECTA DE COLORES
        if (modoDificultad.equals("Fácil")) {
            limiteColoresDificultad = 4;
        } else {
            limiteColoresDificultad = 8;
        }

        if (modoDificultad.equals("Difícil")) {
            palabraTrampa = nombresColores[random.nextInt(limiteColoresDificultad)];

            new AlertDialog.Builder(this)
                    .setTitle("¡Regla de Reacción Inversa!")
                    .setMessage("Nivel: " + subNivel + "\n\nLa palabra maldita es: " + palabraTrampa + "\n\nSi ves esa palabra, ¡NO TOQUES NINGÚN BOTÓN y dejá que el tiempo se acabe!")
                    .setCancelable(false)
                    .setPositiveButton("¡Entendido!", (dialog, which) -> {
                        iniciarRonda();
                    })
                    .show();
        } else {
            iniciarRonda();
        }
    }

    private void mostrarMensajeRapido(String mensaje) {
        if (snackbarActual != null) {
            snackbarActual.dismiss(); // Corta el mensaje viejo al instante
        }

        // Agarramos la vista principal de la pantalla
        View rootView = findViewById(android.R.id.content);
        snackbarActual = Snackbar.make(rootView, mensaje, Snackbar.LENGTH_SHORT);

        // Magia negra para empujarlo arriba a la fuerza
        View view = snackbarActual.getView();
        android.view.ViewGroup.LayoutParams rawParams = view.getLayoutParams();

        if (rawParams instanceof FrameLayout.LayoutParams) {
            FrameLayout.LayoutParams params = (FrameLayout.LayoutParams) rawParams;
            params.gravity = Gravity.TOP;
            params.topMargin = 150; // Margen para que no tape la hora y batería
            view.setLayoutParams(params);
        }

        snackbarActual.show();
    }

    private void iniciarRonda() {
        // SISTEMA DE SUBNIVELES INFINITOS
        if (rondasEnSubNivel >= maxIteraciones && !modoDificultad.equals("Entrenamiento")) {
            subNivel++;
            rondasEnSubNivel = 0;
            mostrarMensajeRapido("¡Subiste al nivel " + dificultadInicial + " " + subNivel + "!");

            // Si es difícil, pausamos y generamos una nueva trampa
            if (modoDificultad.equals("Difícil")) {
                prepararInicio();
                return;
            }
        }

        actualizarTextosInformativos();
        generarEstimuloStroop();
        iniciarTemporizador();
    }

    private void generarEstimuloStroop() {
        int indiceTexto = random.nextInt(limiteColoresDificultad);
        int indiceColor = random.nextInt(limiteColoresDificultad);

        // Probabilidad dinámica basada en el progreso del subnivel actual
        float progreso = (float) rondasEnSubNivel / maxIteraciones;
        int probabilidadCoincidencia;

        if (progreso < 0.33f) {
            probabilidadCoincidencia = 70;
        } else if (progreso < 0.66f) {
            probabilidadCoincidencia = 40;
        } else {
            probabilidadCoincidencia = 15;
        }

        if (random.nextInt(100) < probabilidadCoincidencia) {
            indiceColor = indiceTexto;
        } else {
            while (indiceColor == indiceTexto) {
                indiceColor = random.nextInt(limiteColoresDificultad);
            }
        }

        coincidenciaActual = (indiceTexto == indiceColor);

        // LÓGICA DE TRAMPA INVISIBLE
        if (modoDificultad.equals("Difícil") && nombresColores[indiceTexto].equals(palabraTrampa)) {
            esEstimuloInverso = true;
        } else {
            esEstimuloInverso = false;
        }

        tvEstimulo.setText(nombresColores[indiceTexto]);
        tvEstimulo.setTextColor(valoresColores[indiceColor]);
    }

    private void iniciarTemporizador() {
        if (timer != null) timer.cancel();

        // EL TIEMPO DISMINUYE 10% POR CADA SUBNIVEL
        double factorReduccion = Math.pow(0.9, subNivel - 1);
        long tiempoBaseMillis = (long) (tiempoMaximoSegundos * 1000L * factorReduccion);

        // Tiempo mínimo jugable: 1 segundo
        long tiempoFinal = Math.max(1000L, tiempoBaseMillis);

        // Si sale la trampa, el tiempo es muy corto (2 seg maximo)
        long tiempoRonda = esEstimuloInverso ? Math.min(2000L, tiempoFinal) : tiempoFinal;

        timer = new CountDownTimer(tiempoRonda, 100) {
            @Override
            public void onTick(long millisUntilFinished) {
                tiempoRestanteMillis = millisUntilFinished;
                tvTiempo.setText("Tiempo: " + String.format("%.1f", (float)millisUntilFinished / 1000) + "s");
            }

            @Override
            public void onFinish() {
                tiempoRestanteMillis = 0;
                procesarRespuesta("TIEMPO_AGOTADO");
            }
        }.start();
    }

    private void procesarRespuesta(String accion) {
        if (timer != null) timer.cancel();

        boolean acerto = false;

        // VALIDACIÓN DE LA TRAMPA Y PALABRAS NORMALES
        if (esEstimuloInverso) {
            // En la trampa, NO TOCAR NADA (Tiempo Agotado) es ganar
            if (accion.equals("TIEMPO_AGOTADO")) {
                acerto = true;
            } else {
                acerto = false; // Tocar un botón es error
            }
        } else {
            // En palabras normales
            if (accion.equals("TIEMPO_AGOTADO")) {
                acerto = false; // Se quedó dormido, es error
            } else if (accion.equals("REACCIONAR") && coincidenciaActual) {
                acerto = true;
            } else if (accion.equals("IGNORAR") && !coincidenciaActual) {
                acerto = true;
            }
        }

        // GESTIÓN DE VIDAS Y PUNTOS
        if (acerto) {
            int bono = 0;
            // Solo hay bono si tocó un botón rápido. Si ganó esperando la trampa, gana 10 pts sin bono.
            if (!accion.equals("TIEMPO_AGOTADO")) {
                bono = (int) (tiempoRestanteMillis / 500);
            }
            puntos += (10 + bono);
            reproducirSonido(true);

        } else {
            reproducirSonido(false);

            if (!modoDificultad.equals("Entrenamiento")) {
                vidas--; // PIERDE UNA VIDA
                mostrarMensajeRapido("¡Error! Vidas restantes: " + vidas);

                if (vidas <= 0) {
                    finalizarJuego();
                    return;
                }
            } else {
                puntos -= 5;
                if (puntos < 0) puntos = 0;
            }
        }

        rondasEnSubNivel++;
        iteracionActual++;
        iniciarRonda();
    }

    private void reproducirSonido(boolean esAcierto) {
        int soundId = esAcierto ? sonidoAciertoId : sonidoErrorId;
        if (soundPool != null) {
            soundPool.play(soundId, 1.0f, 1.0f, 0, 0, 1.0f);
        }
    }

    private void actualizarTextosInformativos() {
        if (modoDificultad.equals("Entrenamiento")) {
            tvIteracion.setText("Entrenamiento | Vidas: ∞");
        } else {
            tvIteracion.setText("Nivel: " + dificultadInicial + " " + subNivel + " | Vidas: " + vidas);
        }
        tvPuntos.setText("Puntos: " + puntos);
    }

    private void finalizarJuego() {
        if (timer != null) timer.cancel();
        if (soundPool != null) {
            soundPool.release();
            soundPool = null;
        }

        if (!modoDificultad.equals("Entrenamiento")) {
            String mensajeFinal;

            if (esConfiguracionDefault) {
                // Guardamos y preparamos el mensaje de éxito
                guardarEnTop(nombreJugador, puntos, dificultadInicial);
                mensajeFinal = "Sobreviviste hasta el Nivel " + subNivel + ".\n\n¡Tu puntaje de " + puntos + " pts lo veras en el Estadísticas si entra en el TOP 3 " + dificultadInicial + "!";
            } else {
                // Mensaje para los que jugaron con reglas personalizadas
                mensajeFinal = "Puntaje final: " + puntos + " pts.\n\n(No aplica al Top porque personalizaste las reglas de tiempo o iteraciones).";
            }

            // Mostramos el Pop-up de Game Over
            new AlertDialog.Builder(this)
                    .setTitle("¡Juego Terminado!")
                    .setMessage(mensajeFinal)
                    .setCancelable(false) // Obliga al jugador a tocar el botón
                    .setPositiveButton("Ver Estadísticas", (dialog, which) -> {
                        android.content.Intent intent = new android.content.Intent(GameActivity.this, StatsActivity.class);
                        startActivity(intent);
                        finish(); // Recién acá cerramos la pantalla del juego
                    })
                    .show();

        } else {
            // Pop-up para el modo Entrenamiento
            new AlertDialog.Builder(this)
                    .setTitle("Entrenamiento Finalizado")
                    .setMessage("Puntaje acumulado: " + puntos + " pts.")
                    .setCancelable(false)
                    .setPositiveButton("Volver al Menú", (dialog, which) -> {
                        finish();
                    })
                    .show();
        }
    }

    private void guardarEnTop(String nombre, int nuevosPuntos, String dificultad) {
        android.content.SharedPreferences prefs = getSharedPreferences("StroopStats", MODE_PRIVATE);

        // Coincide exacto con la búsqueda de StatsActivity (ej: "TOP_Fácil")
        String key = "TOP_" + dificultad;
        String topActual = prefs.getString(key, "");

        java.util.Map<String, Integer> mapaPuntajes = new java.util.HashMap<>();

        if (!topActual.isEmpty()) {
            String[] registros = topActual.split(";");
            for (String reg : registros) {
                String[] info = reg.split(",");
                if (info.length == 2) {
                    mapaPuntajes.put(info[0], Integer.parseInt(info[1]));
                }
            }
        }

        if (!mapaPuntajes.containsKey(nombre) || nuevosPuntos > mapaPuntajes.get(nombre)) {
            mapaPuntajes.put(nombre, nuevosPuntos);
        }

        java.util.List<java.util.Map.Entry<String, Integer>> listaOrdenada = new java.util.ArrayList<>(mapaPuntajes.entrySet());
        listaOrdenada.sort((a, b) -> Integer.compare(b.getValue(), a.getValue()));

        StringBuilder nuevoTop = new StringBuilder();
        int limite = Math.min(listaOrdenada.size(), 3);
        for (int i = 0; i < limite; i++) {
            nuevoTop.append(listaOrdenada.get(i).getKey()).append(",").append(listaOrdenada.get(i).getValue());
            if (i < limite - 1) nuevoTop.append(";");
        }

        prefs.edit().putString(key, nuevoTop.toString()).apply();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (timer != null) {
            timer.cancel();
        }
        if (soundPool != null) {
            soundPool.release();
            soundPool = null;
        }

        if (snackbarActual != null) {
            snackbarActual.dismiss();
        }
    }
}