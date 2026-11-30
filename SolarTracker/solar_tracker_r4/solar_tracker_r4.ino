// SolarTrack - seguidor solar de 1 eje
// Arduino UNO R4 Minima + servo MG996R + 2 modulos LDR (MH-Sensor-Series, salida AO)
// Libreria: Servo (ya viene con el IDE de Arduino, compatible con UNO R4)
//
// Conexiones:
//   Modulo LDR Este : VCC->5V   GND->GND  AO->A0   (DO sin conectar)
//   Modulo LDR Oeste: VCC->5V   GND->GND  AO->A1   (DO sin conectar)
//   Servo MG996R    : senal->D9, V+ -> LM2596 a 6 V, GND comun con el Arduino
//   Pilas 2S (7.4 V): + -> interruptor -> VIN del Arduino y entrada del LM2596
//   Medicion pilas  : + pilas -> 10k -> A2 -> 10k -> GND   (divide entre 2)
//
// En estos modulos MAS luz = MENOS voltaje en AO, por eso se invierte la lectura.

#include <Servo.h>

const int PIN_ESTE  = A0;
const int PIN_OESTE = A1;
const int PIN_BAT   = A2;
const int PIN_SERVO = 9;

const int ADC_MAX = 4095;            // usamos 12 bits (0-4095)

// El servo trabaja 20..160 grados = marco a -70..+70 grados (90 = paneles horizontales)
const int ANG_MIN = 20, ANG_MAX = 160, ANG_INICIO = 90;

const int   ZONA_MUERTA   = 60;      // diferencia minima de luz para mover
const int   UMBRAL_NOCHE  = 300;     // si ambos sensores tienen menos luz que esto, es de noche
const float KP            = 0.01;    // grados por unidad de diferencia
const float PASO_MAX      = 2.0;     // grados maximos por ciclo (movimiento suave)
const int   INTERVALO_MS  = 100;
const unsigned long ESPERA_NOCHE_MS = 10UL * 60UL * 1000UL;  // 10 min oscuro -> volver al Este

const float BAT_DIVISOR  = 2.0;      // divisor 10k / 10k
const float BAT_MINIMA   = 6.4;      // V: debajo de esto el servo deja de moverse (protege las pilas)

// Si el marco se ALEJA de la luz al calibrar, cambia esto a -1
const int SENTIDO = 1;

Servo servo;
float angulo = ANG_INICIO;
unsigned long tNoche = 0;
unsigned long tImpresion = 0;

// Lee el modulo y devuelve "luz" (0 = oscuro, 4095 = mucha luz)
int leerLuz(int pin) {
  long suma = 0;
  for (int i = 0; i < 16; i++) suma += analogRead(pin);
  return ADC_MAX - (int)(suma / 16);
}

float leerBateria() {
  long suma = 0;
  for (int i = 0; i < 16; i++) suma += analogRead(PIN_BAT);
  float vPin = (suma / 16.0) * 5.0 / ADC_MAX;   // referencia de 5 V del UNO R4
  return vPin * BAT_DIVISOR;
}

void setup() {
  Serial.begin(115200);
  analogReadResolution(12);
  servo.attach(PIN_SERVO, 500, 2400);
  servo.write(ANG_INICIO);
}

void loop() {
  int este  = leerLuz(PIN_ESTE);
  int oeste = leerLuz(PIN_OESTE);
  int diff  = este - oeste;
  float vBat = leerBateria();
  bool bateriaBaja = vBat > 1.0 && vBat < BAT_MINIMA;   // > 1 V: ignora si no hay divisor conectado

  if (bateriaBaja) {
    // No mover el servo: es lo que mas consume
  } else if (este < UMBRAL_NOCHE && oeste < UMBRAL_NOCHE) {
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

  if (millis() - tImpresion > 500) {          // imprime 2 veces por segundo
    tImpresion = millis();
    Serial.print("luzE=");   Serial.print(este);
    Serial.print(" luzO=");  Serial.print(oeste);
    Serial.print(" diff=");  Serial.print(diff);
    Serial.print(" ang=");   Serial.print(angulo, 1);
    Serial.print(" bat=");   Serial.print(vBat, 2);
    Serial.println(bateriaBaja ? " V  BATERIA BAJA" : " V");
  }
  delay(INTERVALO_MS);
}
