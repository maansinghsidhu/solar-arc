# SolarArc (`io.appfactory.solararc`)

**Efemérides solares, lunares y de hora dorada 100 % sin conexión, brújula astrolabio en vivo y calculadora de sombras.**

> **Idiomas:** [English](../../README.md) | **Español** | [Português (Brasil)](README.pt-BR.md) | [Français](README.fr.md) | [Deutsch](README.de.md) | [Italiano](README.it.md) | [日本語](README.ja.md) | [한국어](README.ko.md) | [简体中文](README.zh-CN.md) | [हिन्दी](README.hi.md) | [Bahasa Indonesia](README.id.md) | [Türkçe](README.tr.md) | [العربية](README.ar.md)

SolarArc es una utilidad Android de código abierto y funcionamiento sin conexión diseñada para fotógrafos de paisaje, exploradores al aire libre y planificadores solares. Todos los cálculos solares, lunares, geomagnéticos, de sombras y alineación se ejecutan localmente en el dispositivo con **cero anuncios, cero rastreadores y cero registros obligatorios**.

---

## Funciones Principales

### Nivel Gratuito (100 % Sin Conexión, Gratis para Siempre)
- **Efemérides NOAA / Jean Meeus (1900–2100)**: Amanecer, atardecer, mediodía solar, hora dorada, hora azul y crepúsculos civil, náutico y astronómico al instante y sin conexión.
- **Gráfico Orbital Solar de 24 Horas**: Curva interactiva en Canvas con bandas de hora dorada/azul, trayectoria lunar y vibración háptica cada 15 minutos.
- **Brújula Astrolabio 2D**: Esfera de 360° con radios de amanecer/atardecer, arco celeste polar, nivel de burbuja y **declinación geomagnética WMM2025** offline.
- **Efemérides y Fases Lunares**: Disco lunar sombreado geométricamente, porcentaje de iluminación, edad lunar, insignia de superluna y acimuts de salida/puesta.
- **Más de 574 Ciudades Mundiales y Pines Personalizados**: Catálogo offline `world_cities.json`, pines manuales por coordenadas y GPS opcional del dispositivo.
- **Superpoderes Nativos de Android**: Widget de inicio **Jetpack Glance** con cuenta regresiva en vivo y **Accesos Directos** (*Hora Dorada Hoy*, *Brújula Solar*, *Calc. Sombras*).
- **Propiedad de Datos**: Exporta curvas diarias a CSV y copias completas a JSON.

### SolarArc Pro (Suite Avanzada de Fotografía y Planificación)
- **Superposición AR CameraX en Vivo**: Proyecta la trayectoria solar de 24h, la luna y marcadores cardinales sobre la cámara en vivo o el cielo estelar simulado.
- **Optimizador de Sombras e Inclinación de Paneles Solares**: Simula vectores exactos de sombra, compara solsticios/equinoccios y calcula la inclinación óptima anual/estacional.
- **Planificador de Alineación Sol/Luna + Exportación `.ICS`**: Busca hasta 366 días fechas de alineación con un rumbo objetivo y exporta eventos de calendario `.ics`.
- **Alertas Personalizadas de Hora Dorada y Luna**: Recordatorios offline con WorkManager y antelación configurable por ubicación.

---

## Arquitectura Dual de Privacidad (`foss` vs `play`)

| Característica | Variante `foss` (F-Droid / IzzyOnDroid / GitHub) | Variante `play` (Google Play) |
|---|---|---|
| Efemérides, Brújula, Ciudades y Herramientas | 100 % Sin Conexión | 100 % Sin Conexión |
| Permiso `INTERNET` | Ninguno (cero acceso de red) | Concedido (para sincronización opcional) |
| Analítica / Rastreadores / Anuncios | Cero | Cero |
| Google Play Services / Firebase | **Cero** (solo perfil local en `src/foss/`) | Inicio de sesión opcional con Google o Correo para copia cifrada en Firestore (con eliminación de cuenta integrada) |

---

## Compilación y Licencia

Requiere **JDK 17** y **Android SDK 35**. Licenciado bajo [Apache License 2.0](../../LICENSE).

```bash
./gradlew spotlessCheck detekt testFossDebugUnitTest
./gradlew assembleFossDebug
```
