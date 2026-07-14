package com.diegop.practicamqtt

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Button
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.diegop.practicamqtt.ui.theme.PracticaMQTTTheme
import com.hivemq.client.mqtt.MqttClient
import com.hivemq.client.mqtt.mqtt3.Mqtt3AsyncClient
import java.util.UUID

class MainActivity : ComponentActivity() {

    private lateinit var mqttClient: Mqtt3AsyncClient

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        mqttClient = MqttClient.builder()
            .useMqttVersion3()
            .identifier(UUID.randomUUID().toString())
            .serverHost("58d5026995694740b203abcc81804d68.s1.eu.hivemq.cloud")
            .serverPort(8883)
            .sslWithDefaultConfig()
            .simpleAuth()
            .username("hivemq.webclient.172851654")
            .password("cb*C*J$#1nqWs#OVzUGbeO7Nqu".toByteArray())
            .applySimpleAuth()
            .buildAsync()

        setContent {
            var nivelDeLuz by remember { mutableStateOf("Esperando datos...") }
            // Nueva variable para ver el estado de la red en pantalla
            var estadoConexion by remember { mutableStateOf("Conectando a HiveMQ...") }

            LaunchedEffect(Unit) {
                mqttClient.connect().whenComplete { _, throwable ->
                    if (throwable == null) {
                        estadoConexion = "Conectado al Broker"

                        mqttClient.subscribeWith()
                            .topicFilter("utl/esp32/sensores")
                            .callback { publish ->
                                val payload = String(publish.payloadAsBytes)
                                nivelDeLuz = payload
                            }
                            .send()
                    } else {
                        estadoConexion = "Error de red: ${throwable.message ?: throwable.toString()}"
                    }
                }
            }

            PracticaMQTTTheme {
                Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
                    PantallaMqtt(
                        mqttClient = mqttClient,
                        luzActual = nivelDeLuz,
                        estado = estadoConexion,
                        modifier = Modifier.padding(innerPadding)
                    )
                }
            }
        }
    }
}

@Composable
fun PantallaMqtt(mqttClient: Mqtt3AsyncClient, luzActual: String, estado: String, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier.fillMaxSize().padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(text = "Panel de Control IoT", fontWeight = FontWeight.Bold, fontSize = 24.sp)

        Spacer(modifier = Modifier.height(16.dp))

        Text(text = estado, color = if (estado.contains("(Y)")) Color.DarkGray else Color.Red, textAlign = TextAlign.Center)

        Spacer(modifier = Modifier.height(32.dp))

        Text(text = "Nivel de Luz en la placa:")
        Text(text = luzActual, fontSize = 48.sp, fontWeight = FontWeight.ExtraBold, color = Color.Blue)

        Spacer(modifier = Modifier.height(48.dp))

        Button(
            onClick = { enviarComando(mqttClient, "ENCENDER") },
            modifier = Modifier.fillMaxWidth(0.6f)
        ) {
            Text("Encender LED")
        }

        Spacer(modifier = Modifier.height(16.dp))

        Button(
            onClick = { enviarComando(mqttClient, "APAGAR") },
            modifier = Modifier.fillMaxWidth(0.6f)
        ) {
            Text("Apagar LED")
        }
    }
}

fun enviarComando(mqttClient: Mqtt3AsyncClient, comando: String) {
    mqttClient.publishWith()
        .topic("utl/esp32/comandos")
        .payload(comando.toByteArray())
        .send()
}