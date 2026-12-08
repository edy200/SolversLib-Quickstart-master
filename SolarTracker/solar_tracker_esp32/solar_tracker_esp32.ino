// SolarTrack - seguidor solar de 1 eje, version de BAJO CONSUMO
// ESP32 DevKit V1 + servo MG996R + 1 modulo LDR (MH-Sensor-Series, salida AO)
//
// Como ahorra energia:
//   - El ESP32 duerme (deep sleep) y despierta cada 5 min de dia y cada 15 min de noche.
//   - El servo solo recibe senal mientras se mueve; el resto del tiempo esta suelto
//     (los engranes y el marco balanceado sostienen la posicion) y casi no gasta.
//
// Como sigue al sol con UN solo sensor (barrido):
//   El sensor va en el marco y ve hacia donde ven los paneles. Al despertar el marco recorre
//   +-30 grados de 5 en 5, mide la luz en cada posicion y se queda donde hubo mas luz.
//   La primera vez (y despues de cada noche) recorre todo el rango (ANG_MIN a ANG_MAX).
//   Si la luz sigue cerca de la que tenia cuando se acomodo (+-TOLERANCIA_PCT), no barre.
//   Si donde esta hay menos de LUZ_MINIMA, recorre todo el rango buscando la luz; se para
//   cuando la encuentra. Si no la encuentra, vuelve a buscar en la siguiente revision.
//   Ponle al LDR un tubito negro de ~2 cm (popote o termofit) para que solo vea la luz de frente.
//
// Conexiones:
//   Modulo LDR      : VCC->3.3V  GND->GND  AO->GPIO35   (DO sin conectar)
//   Servo MG996R    : senal->GPIO25, V+ -> regulador a 6 V, GND comun con el ESP32
//   Pilas (divisor) : VIN (7.4 V) -> 100k -> GPIO33 -> 47k -> GND   (max 2.7 V en el pin)
//   LED azul de la placa (GPIO2): al despertar parpadea 1-4 veces = nivel de las pilas
//
// En estos modulos MAS luz = MENOS voltaje en AO, por eso se invierte la lectura.

#include <Arduino.h>
#include "esp_sleep.h"
#include "driver/gpio.h"

const int PIN_LUZ   = 35;                    // AO del modulo LDR (34-39 solo sirven de entrada)
const int PIN_SERVO = 25;                    // senal del servo (NO usar 34-39: no pueden dar salida)
const int PIN_BAT   = 33;
const int PIN_LED   = 2;                    // LED azul de la DevKit

// ANG_INICIO = paneles horizontales (tu offset). El marco se mueve RANGO grados hacia cada lado.
const int ANG_INICIO = 90;
const int RANGO      = 50;                  // 50 grados por lado: de 40 a 140
const int ANG_MIN = ANG_INICIO - RANGO, ANG_MAX = ANG_INICIO + RANGO;
const int ANG_ESTE = ANG_MIN;               // a donde regresa en la noche para esperar el amanecer
                                            // (si en tu montaje el Este queda del otro lado, pon ANG_MAX)

const int MARGEN       = 40;                // cuanta luz de mas vale la pena para moverse (evita el ruido)
const int UMBRAL_NOCHE = 300;               // con menos luz que esto, es de noche
const int LUZ_MINIMA   = 2500;              // luz minima para seguir (un poco arriba de la luz del cuarto)

const int PASO_GRADOS  = 5;                 // cada cuantos grados mide durante el barrido
const int ESPERA_MS    = 200;               // espera en cada posicion antes de medir
const int VENTANA      = 15;                // barrido normal: +-15 grados alrededor de donde esta
const int TOLERANCIA_PCT = 15;              // si la luz sube o baja menos de 15 % de la guardada, no se mueve

const uint32_t REVISAR_DIA_S   = 5 * 60;    // de dia busca la luz cada 5 min (el sol avanza ~1.25 grados)
const uint32_t REVISAR_NOCHE_S = 15 * 60;   // de noche revisa cada 15 min
const int REVISIONES_OSCURAS   = 2;         // 2 revisiones oscuras seguidas (10 min) = ya es de noche

// Pilas 2S (dos 18650 en serie)
const float R_ARRIBA = 100000.0, R_ABAJO = 47000.0;  // divisor
const float BAT_CAL     = 1.00;             // ajuste: voltaje del multimetro / voltaje que imprime
const float BAT_NO_MOVER = 6.8;             // V: debajo de esto el servo no se mueve (protege pilas)
const uint32_t REVISAR_BAT_BAJA_S = 10 * 60; // con pilas bajas revisa cada 10 min
const bool PARPADEAR_LED = true;

// true = no duerme y revisa cada 2 s (para calibrar viendo el Monitor Serie)
const bool MODO_PRUEBA = true;

// false = el servo se queda FIRME sosteniendo el marco (sin tic ni caidas). El ESP32 no se duerme,
//         asi que gasta mas (~50 mA).
// true  = suelta el servo y duerme el ESP32 para ahorrar. Solo si el marco esta BALANCEADO
//         (se queda en su lugar sin que el servo lo sostenga).
const bool SOLTAR_SERVO = false;
bool servoActivo = false;

// Estas variables sobreviven al deep sleep (memoria RTC)
RTC_DATA_ATTR int angulo = -1;              // -1 = primer arranque
RTC_DATA_ATTR int revisionesOscuras = 0;
RTC_DATA_ATTR bool enEste = false;
RTC_DATA_ATTR bool barridoCompleto = true;  // true = la proxima vez recorre todo el rango
RTC_DATA_ATTR int luzGuardada = 0;          // luz (en reposo) de la ultima vez que se acomodo

// ---------- servo (pulso generado con LEDC, sin libreria) ----------
const int PWM_FREQ = 50, PWM_BITS = 14;     // 50 Hz, periodo 20 ms, 16384 pasos
const int PULSO_MIN_US = 500, PULSO_MAX_US = 2400;

uint32_t dutyDe(int ang) {
  uint32_t us = PULSO_MIN_US + (uint32_t)ang * (PULSO_MAX_US - PULSO_MIN_US) / 180;
  return us * (1UL << PWM_BITS) / 20000UL;
}

void servoEncender() {
  if (servoActivo) return;
  gpio_hold_dis((gpio_num_t)PIN_SERVO);
  ledcAttach(PIN_SERVO, PWM_FREQ, PWM_BITS);
  ledcWrite(PIN_SERVO, dutyDe(angulo));     // primer pulso ya en el angulo guardado: no brinca
  servoActivo = true;
}

void servoMover(int nuevo) {
  angulo = constrain(nuevo, ANG_MIN, ANG_MAX);
  ledcWrite(PIN_SERVO, dutyDe(angulo));
}

void servoSoltar() {
  if (!SOLTAR_SERVO) return;                // se queda firme sosteniendo el marco
  delay(300);                               // deja que llegue antes de quitarle la senal
  servoActivo = false;
  ledcDetach(PIN_SERVO);
  pinMode(PIN_SERVO, OUTPUT);
  digitalWrite(PIN_SERVO, LOW);             // linea en bajo = sin pulsos = servo suelto
}

// ---------- sensores ----------
// Devuelve "luz" (0 = oscuro, 4095 = mucha luz)
int leerLuz() {
  long suma = 0;
  for (int i = 0; i < 64; i++) {            // 64 lecturas en ~64 ms: promedia el parpadeo de focos
    suma += analogRead(PIN_LUZ);
    delay(1);
  }
  return 4095 - (int)(suma / 64);
}

// Mueve el servo despacio hasta 'destino' (sin medir)
void irA(int destino) {
  destino = constrain(destino, ANG_MIN, ANG_MAX);
  while (angulo != destino) {
    servoMover(angulo + (destino > angulo ? 1 : -1));
    delay(12);
  }
}

// Recorre de 'desde' a 'hasta' de PASO_GRADOS en PASO_GRADOS midiendo la luz.
// Empieza por la orilla mas cercana. Regresa el angulo con mas luz y su lectura en mejorLuz.
int barrer(int desde, int hasta, int &mejorLuz) {
  desde = constrain(desde, ANG_MIN, ANG_MAX);
  hasta = constrain(hasta, ANG_MIN, ANG_MAX);
  if (abs(angulo - hasta) < abs(angulo - desde)) { int t = desde; desde = hasta; hasta = t; }
  int paso = (hasta > desde) ? PASO_GRADOS : -PASO_GRADOS;
  int mejorAng = desde;
  mejorLuz = -1;
  for (int a = desde; (paso > 0) ? a <= hasta : a >= hasta; a += paso) {
    irA(a);
    delay(ESPERA_MS);
    if (SOLTAR_SERVO) {                     // mide sin pulsos, igual que en reposo (servo suelto)
      ledcWrite(PIN_SERVO, 0);
      delay(80);
    }
    int l = leerLuz();
    Serial.printf("  %3d grados -> luz %d\n", a, l);
    if (l > mejorLuz) { mejorLuz = l; mejorAng = a; }
  }
  return mejorAng;
}

// ---------- pilas ----------
float leerBateria() {
  uint32_t suma = 0;
  for (int i = 0; i < 16; i++) suma += analogReadMilliVolts(PIN_BAT);
  float vPin = suma / 16.0 / 1000.0;
  return vPin * (R_ARRIBA + R_ABAJO) / R_ABAJO * BAT_CAL;
}

// Porcentaje aproximado de 2 pilas 18650 en serie, en reposo
int porcentaje(float v) {
  const float volts[] = {6.4, 7.0, 7.2, 7.4, 7.6, 7.8, 8.0, 8.4};
  const int   pct[]   = {0,   10,  20,  35,  50,  65,  80,  100};
  if (v <= volts[0]) return 0;
  for (int i = 1; i < 8; i++)
    if (v <= volts[i])
      return pct[i - 1] + (pct[i] - pct[i - 1]) * (v - volts[i - 1]) / (volts[i] - volts[i - 1]);
  return 100;
}

void parpadear(int veces) {
  pinMode(PIN_LED, OUTPUT);
  for (int i = 0; i < veces; i++) {
    digitalWrite(PIN_LED, HIGH); delay(40);
    digitalWrite(PIN_LED, LOW);  delay(180);
  }
}

// ---------- logica ----------
// Hace una revision y regresa cuantos segundos dormir
uint32_t revisar() {
  float vBat = leerBateria();
  bool hayDivisor = vBat > 4.0;             // menos de 4 V = divisor sin conectar (2 pilas nunca bajan tanto)
  int pct = porcentaje(vBat);
  bool bateriaBaja = hayDivisor && vBat < BAT_NO_MOVER;

  int luz = leerLuz();
  Serial.printf("luz=%d ang=%d  pilas=%.2f V (%d%%)%s\n", luz, angulo, vBat, pct, bateriaBaja ? " BAJAS" : "");

  if (PARPADEAR_LED && hayDivisor) parpadear(pct > 75 ? 4 : pct > 50 ? 3 : pct > 25 ? 2 : 1);

  if (bateriaBaja) return REVISAR_BAT_BAJA_S;   // no mueve el servo: deja que el panel cargue

  if (luz < UMBRAL_NOCHE) {
    revisionesOscuras++;
    if (!enEste && revisionesOscuras >= REVISIONES_OSCURAS) {
      Serial.println("Noche: regresando al Este");
      servoEncender();
      while (angulo != ANG_ESTE) {
        servoMover(angulo + (ANG_ESTE > angulo ? 1 : -1));
        delay(60);
      }
      servoSoltar();
      enEste = true;
      barridoCompleto = true;               // en la manana busca en todo el rango
    }
    return enEste ? REVISAR_NOCHE_S : REVISAR_DIA_S;
  }

  revisionesOscuras = 0;
  enEste = false;

  // Poca luz donde esta: hay que buscarla en todo el rango
  if (luz < LUZ_MINIMA) {
    Serial.printf("Poca luz (%d < %d): buscando...\n", luz, LUZ_MINIMA);
    barridoCompleto = true;
  }

  // Si la luz sigue en rango (ni subio ni bajo mas de TOLERANCIA_PCT), no se mueve
  if (!barridoCompleto && luzGuardada >= LUZ_MINIMA &&
      luz >= luzGuardada * (100 - TOLERANCIA_PCT) / 100 &&
      luz <= luzGuardada * (100 + TOLERANCIA_PCT) / 100) {
    Serial.printf("Luz en rango (%d, guardada %d): no se mueve\n", luz, luzGuardada);
    return REVISAR_DIA_S;
  }

  // Barrido: mide la luz en varias posiciones y se queda en la mejor
  int angAntes = angulo;
  int mejorLuz;
  servoEncender();
  int mejorAng;
  if (barridoCompleto) {
    Serial.println("Barrido completo");
    mejorAng = barrer(ANG_MIN, ANG_MAX, mejorLuz);
    barridoCompleto = false;
  } else {
    int desde = max(ANG_MIN, angAntes - VENTANA), hasta = min(ANG_MAX, angAntes + VENTANA);
    mejorAng = barrer(desde, hasta, mejorLuz);
    // si lo mejor quedo en la orilla de la ventana, la luz esta mas lejos: la proxima vez barre todo
    if ((mejorAng == desde && desde > ANG_MIN) || (mejorAng == hasta && hasta < ANG_MAX)) barridoCompleto = true;
  }
  if (mejorLuz < LUZ_MINIMA) {
    // no encontro luz suficiente en ningun lado: se queda donde estaba y sigue buscando la proxima vez
    irA(angAntes);
    servoSoltar();
    barridoCompleto = true;
    Serial.printf("No encontro luz (max %d): sigue buscando\n", mejorLuz);
    return REVISAR_DIA_S;
  }
  if (mejorLuz < luz + MARGEN && abs(mejorAng - angAntes) <= VENTANA) mejorAng = angAntes;  // no vale la pena moverse
  irA(mejorAng);
  servoSoltar();
  delay(100);
  luzGuardada = leerLuz();                  // se mide en reposo, igual que en cada revision
  Serial.printf("Encontro la luz: se queda en %d grados (luz guardada=%d)\n", angulo, luzGuardada);
  return REVISAR_DIA_S;
}

void dormir(uint32_t segundos) {
  Serial.printf("Durmiendo %lu s\n", (unsigned long)segundos);
  Serial.flush();
  gpio_hold_en((gpio_num_t)PIN_SERVO);      // mantiene la senal del servo en bajo mientras duerme
  gpio_deep_sleep_hold_en();
  esp_sleep_enable_timer_wakeup((uint64_t)segundos * 1000000ULL);
  esp_deep_sleep_start();
}

void setup() {
  Serial.begin(115200);
  analogReadResolution(12);

  if (angulo < 0) {                         // primer arranque: ir al centro
    angulo = ANG_INICIO;
    servoEncender();
    delay(800);
    servoSoltar();
    Serial.println("Primer arranque: servo en ANG_INICIO");
  }

  if (!SOLTAR_SERVO) servoEncender();       // firme desde el arranque
}

void loop() {
  uint32_t segundos = revisar();
  if (MODO_PRUEBA) delay(2000);             // prueba: revisa cada 2 s
  else if (!SOLTAR_SERVO) delay(segundos * 1000UL);   // despierto, sosteniendo el servo
  else dormir(segundos);                    // ahorro: duerme y al despertar empieza en setup()
}
