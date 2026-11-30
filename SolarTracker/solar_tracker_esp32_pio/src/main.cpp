#include <Arduino.h>
// Solar tracker 1 eje - ESP32 + servo MG995 + 2 modulos LDR (MH-Sensor-Series, salida AO)
// Librería: ESP32Servo (Arduino IDE > Gestor de librerías)
//
// Conexiones:
//   Modulo LDR Este : VCC->3.3V  GND->GND  AO->GPIO34   (DO sin conectar)
//   Modulo LDR Oeste: VCC->3.3V  GND->GND  AO->GPIO35   (DO sin conectar)
//   Servo MG995     : senal->GPIO18, V+ -> fuente 5-6 V >=2 A, GND comun con el ESP32
//
// En estos modulos MAS luz = MENOS voltaje en AO, por eso se invierte la lectura.

#include <ESP32Servo.h>

const int PIN_ESTE  = 34;
const int PIN_OESTE = 35;
const int PIN_SERVO = 18;

// El servo trabaja 20..160 grados = marco a -70..+70 grados (90 = paneles horizontales)
const int ANG_MIN = 20, ANG_MAX = 160, ANG_INICIO = 90;

const int   ZONA_MUERTA   = 60;    // diferencia minima de luz para mover (0-4095)
const int   UMBRAL_NOCHE  = 300;   // si ambos sensores tienen menos luz que esto, es de noche
const float KP            = 0.01;  // grados por unidad de diferencia
const float PASO_MAX      = 2.0;   // grados maximos por ciclo (movimiento suave)
const int   INTERVALO_MS  = 100;
const unsigned long ESPERA_NOCHE_MS = 10UL * 60UL * 1000UL;  // 10 min de oscuridad -> volver al Este

// Si el panel se ALEJA de la luz al calibrar, cambia esto a -1
const int SENTIDO = 1;

Servo servo;
float angulo = ANG_INICIO;
unsigned long tNoche = 0;

// Lee el modulo y devuelve "luz" (0 = oscuro, 4095 = mucha luz)
int leerLuz(int pin) {
  long suma = 0;
  for (int i = 0; i < 16; i++) suma += analogRead(pin);
  return 4095 - (int)(suma / 16);
}

void setup() {
  Serial.begin(115200);
  analogReadResolution(12);
  analogSetAttenuation(ADC_11db);      // rango 0-3.3 V
  servo.setPeriodHertz(50);
  servo.attach(PIN_SERVO, 500, 2400);
  servo.write(ANG_INICIO);
}

void loop() {
  int este  = leerLuz(PIN_ESTE);
  int oeste = leerLuz(PIN_OESTE);
  int diff  = este - oeste;

  if (este < UMBRAL_NOCHE && oeste < UMBRAL_NOCHE) {
    // Noche: despues de un rato oscuro, regresa despacio al Este para el amanecer
    if (tNoche == 0) tNoche = millis();
    if (millis() - tNoche > ESPERA_NOCHE_MS && angulo > ANG_MIN) angulo -= 0.2;
  } else {
    tNoche = 0;
    if (abs(diff) > ZONA_MUERTA) {
      float paso = constrain(diff * KP, -PASO_MAX, PASO_MAX);
      angulo += SENTIDO * paso;
    }
  }

  angulo = constrain(angulo, ANG_MIN, ANG_MAX);
  servo.write((int)angulo);

  Serial.printf("luzE=%4d luzO=%4d diff=%5d ang=%.1f\n", este, oeste, diff, angulo);
  delay(INTERVALO_MS);
}
