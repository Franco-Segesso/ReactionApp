package com.segesso.reactionapp.ui // Uso el paquete que me pasaste antes

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.AdapterView
import android.widget.Button
import android.widget.EditText
import android.widget.Spinner
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.segesso.reactionapp.R

class MainActivity : AppCompatActivity() {


    private lateinit var spinnerDificultad: Spinner
    private lateinit var etIteraciones: EditText
    private lateinit var etTiempo: EditText
    private lateinit var btnJugar: Button
    private lateinit var btnEstadisticas: Button

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        // 1. Enlazamos las variables con los IDs del XML
        spinnerDificultad = findViewById(R.id.spinnerDificultad)
        etIteraciones = findViewById(R.id.etIteraciones)
        etTiempo = findViewById(R.id.etTiempo)
        btnJugar = findViewById(R.id.btnJugar)
        btnEstadisticas = findViewById(R.id.btnEstadisticas)

        // 2. Configuramos los eventos
        configurarSpinner()

        btnJugar.setOnClickListener { validarEIniciarJuego() }

        btnEstadisticas.setOnClickListener {
            val intent = Intent(this, StatsActivity::class.java)
            startActivity(intent)
        }
    }

    private fun configurarSpinner() {
        spinnerDificultad.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>, view: View?, position: Int, id: Long) {
                val dificultadSeleccionada = parent.getItemAtPosition(position).toString()

                // En Kotlin el "switch" se llama "when" y es mucho más legible
                when (dificultadSeleccionada) {
                    "Fácil" -> etTiempo.setText("20")
                    "Medio" -> etTiempo.setText("15")
                    "Difícil" -> etTiempo.setText("10")
                    "Entrenamiento" -> etTiempo.setText("20")
                }
            }

            override fun onNothingSelected(parent: AdapterView<*>) {
                // No hacemos nada
            }
        }
    }

    private fun validarEIniciarJuego() {
        val nombre = findViewById<EditText>(R.id.etNombre).text.toString()
        val dificultad = spinnerDificultad.selectedItem.toString()
        val iteracionesStr = etIteraciones.text.toString()
        val tiempoStr = etTiempo.text.toString()

        if (nombre.trim().isEmpty()) {
            Toast.makeText(this, "Por favor, ingresá tu nombre", Toast.LENGTH_SHORT).show()
            return
        }

        // Definimos cuáles son los tiempos por defecto según el documento
        val tiempoDefecto = when (dificultad) {
            "Fácil" -> 20
            "Medio" -> 15
            "Difícil" -> 10
            else -> 0
        }

        val iteraciones = if (iteracionesStr.isEmpty()) 20 else iteracionesStr.toInt()
        val tiempo = if (tiempoStr.isEmpty()) tiempoDefecto else tiempoStr.toInt()

        if (iteraciones < 1) {
            Toast.makeText(this, "Error: Debes jugar al menos 1 ronda por nivel", Toast.LENGTH_LONG).show()
            return
        }

        if (tiempo > 30) {
            Toast.makeText(this, "Error: El tiempo máximo no puede superar los 30 segundos", Toast.LENGTH_LONG).show()
            return
        }

        if (tiempo < 1) {
            Toast.makeText(this, "Error: El tiempo debe ser de al menos 1 segundo", Toast.LENGTH_LONG).show()
            return
        }

        // REGLA ANTI-TRAMPAS: Evaluamos si alteró los valores
        val esConfiguracionDefault = (iteraciones == 20) && (tiempo == tiempoDefecto)

        val intent = Intent(this, GameActivity::class.java).apply {
            putExtra("NOMBRE_JUGADOR", nombre)
            putExtra("MODO_DIFICULTAD", dificultad)
            putExtra("CANTIDAD_ITERACIONES", iteraciones)
            putExtra("TIEMPO_MAXIMO", tiempo)
            putExtra("ES_DEFAULT", esConfiguracionDefault)
        }

        startActivity(intent)
    }
}