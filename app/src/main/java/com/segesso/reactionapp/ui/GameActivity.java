package com.segesso.reactionapp.ui;

import android.media.AudioAttributes;
import android.media.SoundPool;
import android.graphics.Color;
import android.os.Bundle;
import android.os.CountDownTimer;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import com.segesso.reactionapp.R;
import java.util.Random;

public class GameActivity extends AppCompatActivity {

    private long tiempoRestanteMillis = 0;

    // Variables para el sonido instantáneo

    private String nombreJugador;
    private boolean esConfiguracionDefault;
    private SoundPool soundPool;
    private int sonidoAciertoId;
    private int sonidoErrorId;

    private TextView tvIteracion, tvPuntos, tvTiempo, tvEstimulo;
    private Button btnReaccionar, btnIgnorar;

    private String modoDificultad;
    private int maxIteraciones;
    private int tiempoMaximoSegundos;

    private int iteracionActual = 1;
    private int puntos = 0;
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

    // Nueva variable para guardar qué color es la trampa en ESTA partida
    private String palabraTrampa = "";
    private Random random;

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
        nombreJugador = getIntent().getStringExtra("NOMBRE_JUGADOR");
        esConfiguracionDefault = getIntent().getBooleanExtra("ES_DEFAULT", false);


        Button btnVolverMenu = findViewById(R.id.btnVolverMenu);
        btnVolverMenu.setOnClickListener(v -> {
            new AlertDialog.Builder(this)
                    .setTitle("¿Abandonar partida?")
                    .setMessage("Se perderá el progreso actual.")
                    .setPositiveButton("Sí, salir", (dialog, which) -> {
                        if (timer != null) timer.cancel();
                        finish(); // Cierra el juego y vuelve al MainActivity
                    })
                    .setNegativeButton("No", null)
                    .show();
        });

        modoDificultad = getIntent().getStringExtra("MODO_DIFICULTAD");
        if (modoDificultad == null) modoDificultad = "Fácil";
        maxIteraciones = getIntent().getIntExtra("CANTIDAD_ITERACIONES", 20);
        tiempoMaximoSegundos = getIntent().getIntExtra("TIEMPO_MAXIMO", 20);

        btnReaccionar.setOnClickListener(v -> procesarRespuesta("REACCIONAR"));
        btnIgnorar.setOnClickListener(v -> procesarRespuesta("IGNORAR"));

        // Configuración del SoundPool para sonidos sin delay
        AudioAttributes audioAttributes = new AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_GAME)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build();

        soundPool = new SoundPool.Builder()
                .setMaxStreams(2) // Cuántos sonidos pueden sonar a la vez
                .setAudioAttributes(audioAttributes)
                .build();

        // Cargamos los audios en memoria (1 es la prioridad)
        sonidoAciertoId = soundPool.load(this, R.raw.acierto, 1);
        sonidoErrorId = soundPool.load(this, R.raw.error, 1);
        // En vez de iniciar directamente, preparamos el nivel y avisamos al jugador
        prepararInicio();
    }




    private void prepararInicio() {
        if (modoDificultad.equals("Difícil")) {
            limiteColoresDificultad = 8;

            // Elegimos una palabra trampa al azar para toda esta partida
            palabraTrampa = nombresColores[random.nextInt(limiteColoresDificultad)];

            // Mostramos el cartel ANTES de que empiece a correr el tiempo
            new AlertDialog.Builder(this)
                    .setTitle("¡Regla de Reacción Inversa!")
                    .setMessage("En esta partida, la palabra maldita es: " + palabraTrampa + "\n\nSi ves esa palabra en pantalla, ¡NO TOQUES NINGÚN BOTÓN!")
                    .setCancelable(false) // No lo dejamos cerrar tocando afuera
                    .setPositiveButton("¡Entendido!", (dialog, which) -> {
                        iniciarRonda(); // Recién cuando toca este botón, arranca el juego
                    })
                    .show();

        } else {
            // Si es fácil o medio, no hay trampa, arrancamos normal
            limiteColoresDificultad = modoDificultad.equals("Medio") ? 8 : 4;
            iniciarRonda();
        }
    }

    private void iniciarRonda() {
        if (iteracionActual > maxIteraciones) {
            finalizarJuego();
            return;
        }

        actualizarTextosInformativos();
        generarEstimuloStroop();
        iniciarTemporizador();
    }

    private void generarEstimuloStroop() {
        int indiceTexto = random.nextInt(limiteColoresDificultad);
        int indiceColor = random.nextInt(limiteColoresDificultad);

        // 1. DIFICULTAD DINÁMICA: Calculamos en qué porcentaje del nivel estamos (ej: 0.5 es la mitad)
        float progreso = (float) iteracionActual / maxIteraciones;

        int probabilidadCoincidencia;
        if (progreso < 0.33f) {
            // Fase 1 (Principio): 70% de probabilidades de que el color y la palabra coincidan. Es relajado.
            probabilidadCoincidencia = 70;
        } else if (progreso < 0.66f) {
            // Fase 2 (Medio): 40% de probabilidades. Empieza a confundir.
            probabilidadCoincidencia = 40;
        } else {
            // Fase 3 (Final): Solo 15% de probabilidades. Casi siempre son distintos. Máximo esfuerzo mental.
            probabilidadCoincidencia = 15;
        }

        // 2. Aplicamos la probabilidad dinámica
        if (random.nextInt(100) < probabilidadCoincidencia) {
            // Forzamos a que coincidan
            indiceColor = indiceTexto;
        } else {
            // Forzamos a que NO coincidan
            while (indiceColor == indiceTexto) {
                indiceColor = random.nextInt(limiteColoresDificultad);
            }
        }

        coincidenciaActual = (indiceTexto == indiceColor);

        // 3. Evaluamos la trampa de la Reacción Inversa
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

        // Si es trampa, le damos solo 2 segundos para que se equivoque por reflejo
        long tiempoRonda = esEstimuloInverso ? 2000L : (tiempoMaximoSegundos * 1000L);

        timer = new CountDownTimer(tiempoRonda, 1000) {
            @Override
            public void onTick(long millisUntilFinished) {
                tiempoRestanteMillis = millisUntilFinished;
                tvTiempo.setText("Tiempo: " + (millisUntilFinished / 1000) + "s");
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

        // 1. Verificamos si acertó o no
        if (esEstimuloInverso) {
            if (accion.equals("TIEMPO_AGOTADO")) {
                acerto = true;

            } else {
                acerto = false;
            }
        } else {
            if (accion.equals("TIEMPO_AGOTADO")) {
                acerto = false;
            } else if (accion.equals("REACCIONAR") && coincidenciaActual) {
                acerto = true;
            } else if (accion.equals("IGNORAR") && !coincidenciaActual) {
                acerto = true;
            }
        }

        // 2. Sistema de puntos + BONO DE TIEMPO + Sonidos
        if (!modoDificultad.equals("Entrenamiento")) {
            if (acerto) {
                // Solo damos bono si acertó tocando un botón (no si fue por tiempo agotado en la trampa)
                int bono = 0;
                if (!accion.equals("TIEMPO_AGOTADO")) {
                    int segundosRestantes = (int) (tiempoRestanteMillis / 1000);
                    bono = segundosRestantes * 2; // Gana 2 puntos extra por cada segundo que sobró
                }

                puntos += (10 + bono);
                reproducirSonido(true); // ¡Ding!

            } else {
                puntos -= 5;
                reproducirSonido(false); // ¡Buzzer!
            }
        } else {
            // En modo entrenamiento no hay puntos, solo feedback sonoro
            reproducirSonido(acerto);
        }

        // 3. Pasamos a la siguiente ronda
        iteracionActual++;
        iniciarRonda();
    }

    private void reproducirSonido(boolean esAcierto) {
        int soundId = esAcierto ? sonidoAciertoId : sonidoErrorId;

        // play(ID del sonido, volumenIzq, volumenDer, prioridad, repeticiones, velocidad)
        if (soundPool != null) {
            soundPool.play(soundId, 1.0f, 1.0f, 0, 0, 1.0f);
        }
    }
    private void actualizarTextosInformativos() {
        tvIteracion.setText("Ronda: " + iteracionActual + "/" + maxIteraciones);
        tvPuntos.setText("Puntos: " + puntos);
    }

    private void finalizarJuego() {
        if (timer != null) timer.cancel();
        if (soundPool != null) {
            soundPool.release();
            soundPool = null;
        }

        // Solo evaluamos si no es entrenamiento Y si respetó las reglas por defecto
        if (!modoDificultad.equals("Entrenamiento")) {
            if (esConfiguracionDefault) {
                guardarEnTop(nombreJugador, puntos, modoDificultad);
                Toast.makeText(this, "Juego Terminado. ¡Puntaje de " + puntos + " guardado!", Toast.LENGTH_LONG).show();
            } else {
                Toast.makeText(this, "Juego Terminado: " + puntos + " pts.\n(No aplica al Top por reglas personalizadas)", Toast.LENGTH_LONG).show();
            }
            //Abrimos las estadisticas solo si es competitivo
            android.content.Intent intent = new android.content.Intent(GameActivity.this, StatsActivity.class);
            startActivity(intent);
        } else {
            Toast.makeText(this, "Entrenamiento finalizado.", Toast.LENGTH_SHORT).show();
        }

        finish();
    }
    private void guardarEnTop(String nombre, int nuevosPuntos, String dificultad) {
        android.content.SharedPreferences prefs = getSharedPreferences("StroopStats", MODE_PRIVATE);
        String key = "TOP_" + dificultad;

        String topActual = prefs.getString(key, "");

        // Usamos un HashMap para evitar nombres duplicados
        java.util.Map<String, Integer> mapaPuntajes = new java.util.HashMap<>();

        // 1. Cargamos los datos viejos al mapa
        if (!topActual.isEmpty()) {
            String[] registros = topActual.split(";");
            for (String reg : registros) {
                String[] info = reg.split(",");
                if (info.length == 2) {
                    mapaPuntajes.put(info[0], Integer.parseInt(info[1]));
                }
            }
        }

        // 2. Evaluamos al jugador actual
        // Si no existe, o si existe pero su nuevo puntaje es mayor, lo actualizamos
        if (!mapaPuntajes.containsKey(nombre) || nuevosPuntos > mapaPuntajes.get(nombre)) {
            mapaPuntajes.put(nombre, nuevosPuntos);
        }

        // 3. Pasamos el mapa a una lista para poder ordenarlo
        java.util.List<java.util.Map.Entry<String, Integer>> listaOrdenada = new java.util.ArrayList<>(mapaPuntajes.entrySet());

        // Ordenamos de mayor a menor puntaje
        listaOrdenada.sort((a, b) -> Integer.compare(b.getValue(), a.getValue()));

        // 4. Guardamos solo el Top 3 en formato String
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
        // Red de seguridad: Evitamos fugas de memoria (Memory Leaks)
        // si la activity se destruye por el botón "Atrás" o el sistema.
        if (timer != null) {
            timer.cancel();
        }
        if (soundPool != null) {
            soundPool.release();
            soundPool = null;
        }
    }
}