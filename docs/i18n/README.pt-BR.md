# SolarArc (`io.appfactory.solararc`)

**Efemérides de sol, lua e hora dourada 100% offline, bússola astrolábio ao vivo e calculadora de sombras.**

> **Idiomas:** [English](../../README.md) | [Español](README.es.md) | **Português (Brasil)** | [Français](README.fr.md) | [Deutsch](README.de.md) | [Italiano](README.it.md) | [日本語](README.ja.md) | [한국어](README.ko.md) | [简体中文](README.zh-CN.md) | [हिन्दी](README.hi.md) | [Bahasa Indonesia](README.id.md) | [Türkçe](README.tr.md) | [العربية](README.ar.md)

O SolarArc é um utilitário Android de código aberto e offline-first projetado para fotógrafos de paisagem, exploradores ao ar livre e planejadores solares. Todos os cálculos solares, lunares, geomagnéticos, de sombras e de alinhamento rodam localmente no dispositivo com **zero anúncios, zero rastreadores e zero barreira de cadastro**.

---

## Recursos Principais

### Nível Gratuito (100% Offline, Gratuito Para Sempre)
- **Efemérides NOAA / Jean Meeus (1900–2100)**: Nascer e pôr do sol, meio-dia solar, hora dourada, hora azul e crepúsculos civil, náutico e astronômico instantaneamente offline.
- **Arco Orbital Solar de 24 Horas**: Curva interativa em Canvas com faixas de hora dourada/azul, trajetória lunar e retorno tátil a cada 15 minutos.
- **Bússola Astrolábio 2D**: Mostrador de 360° com direções de nascer/pôr do sol, arco celeste, nível de bolha e **declinação geomagnética WMM2025** offline.
- **Efemérides e Fases da Lua**: Disco lunar sombreado geometricamente, porcentagem de iluminação, idade lunar, selo de superlua e azimutes de nascer/pôr da lua.
- **574+ Cidades Mundiais e Pinos Personalizados**: Catálogo offline `world_cities.json`, pinos manuais por coordenadas e GPS opcional.
- **Recursos Nativos Android**: Widget **Jetpack Glance** na tela inicial com contagem regressiva e **Atalhos do App** (*Hora Dourada Hoje*, *Bússola Solar*, *Calc. Sombras*).
- **Portabilidade Aberta**: Exporte curvas diárias para CSV e backups completos em JSON.

### SolarArc Pro (Suíte Avançada de Fotografia e Planejamento)
- **Sobreposição AR CameraX ao Vivo**: Projete a trajetória solar de 24h, a lua e marcadores de bússola sobre a câmera ao vivo ou modo céu estrelado.
- **Otimizador de Sombras e Inclinação de Painéis Solares**: Simule vetores exatos de sombra, compare solstícios/equinócios e otimize a inclinação anual e sazonal de painéis solares.
- **Planejador de Alinhamento Sol/Lua + Exportação `.ICS`**: Busque até 366 dias por alinhamentos em azimutes alvo e exporte eventos de calendário `.ics`.
- **Alertas Personalizados**: Lembretes offline via WorkManager com antecedência configurável por local.

---

## Arquitetura Dual de Privacidade (`foss` vs `play`)

| Recurso | Variante `foss` (F-Droid / IzzyOnDroid / GitHub) | Variante `play` (Google Play) |
|---|---|---|
| Efemérides, Bússola, Cidades e Ferramentas | 100% Offline | 100% Offline |
| Permissão `INTERNET` | Nenhuma (zero capacidade de rede) | Concedida (para sincronização opcional) |
| Análises / Rastreadores / Anúncios | Zero | Zero |
| Google Play Services / Firebase | **Zero** (`src/foss/` apenas perfil local) | Login opcional com Google ou E-mail para backup criptografado no Firestore (com exclusão de conta no app) |

---

## Compilação e Licença

Requer **JDK 17** e **Android SDK 35**. Licenciado sob a [Apache License 2.0](../../LICENSE).

```bash
./gradlew spotlessCheck detekt testFossDebugUnitTest
./gradlew assembleFossDebug
```
