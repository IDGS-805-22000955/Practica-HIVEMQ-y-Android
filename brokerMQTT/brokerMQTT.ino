#include <WiFi.h>
#include <WiFiClientSecure.h>
#include <PubSubClient.h>

const int ledPin = 26; 
const int ldrPin = 36; 

const char* ssid = "";
const char* password = "";

const char* mqtt_server = "";
const int mqtt_port = 8883; 
const char* mqtt_user = "";
const char* mqtt_password = "";

WiFiClientSecure espClient;
PubSubClient client(espClient);

unsigned long ultimoMensaje = 0;

void setup_wifi() {
  delay(10);
  Serial.println();
  Serial.print("Conectando a la red Wi-Fi: ");
  Serial.println(ssid);
  WiFi.begin(ssid, password);
  while (WiFi.status() != WL_CONNECTED) {
    delay(500);
    Serial.print(".");
  }
  Serial.println("\n¡Wi-Fi conectado!");
}

void callback(char* topic, byte* payload, unsigned int length) {
  String mensaje;
  for (int i = 0; i < length; i++) {
    mensaje += (char)payload[i];
  }
  
  if (mensaje == "ENCENDER") {
    digitalWrite(ledPin, HIGH);
  } else if (mensaje == "APAGAR") {
    digitalWrite(ledPin, LOW);
  }
}

void reconnect() {
  while (!client.connected()) {
    Serial.print("Conectando a HiveMQ...");
    if (client.connect("ESP32_Device", mqtt_user, mqtt_password)) {
      Serial.println("¡Conectado!");
      client.subscribe("utl/esp32/comandos");
    } else {
      delay(5000);
    }
  }
}

void setup() {
  Serial.begin(115200);
  pinMode(ledPin, OUTPUT);
  digitalWrite(ledPin, LOW); 
  
  setup_wifi();
  espClient.setInsecure(); 
  client.setServer(mqtt_server, mqtt_port);
  client.setCallback(callback);
}

void loop() {
  if (!client.connected()) {
    reconnect();
  }
  client.loop(); 

  // Leer y enviar datos del sensor cada 2000 milisegundos (2 segundos)
  unsigned long ahora = millis();
  if (ahora - ultimoMensaje > 2000) {
    ultimoMensaje = ahora;
    
    int nivelLuz = analogRead(ldrPin); // Lee el valor de 0 a 4095
    String luzString = String(nivelLuz);
    
    // Publica el valor al broker
    client.publish("utl/esp32/sensores", luzString.c_str());
    Serial.print("Nivel de luz enviado: ");
    Serial.println(luzString);
  }
}