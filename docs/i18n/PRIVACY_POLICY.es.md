# Política de Privacidad — SolarArc

**Fecha de entrada en vigor:** 2 de diciembre de 2026 · **ID de paquete:** `io.appfactory.solararc` · **Contacto:** support@appfactory.io

> **Idiomas:** [English](../../PRIVACY_POLICY.md) | **Español** | [Português (Brasil)](PRIVACY_POLICY.pt-BR.md) | [Français](PRIVACY_POLICY.fr.md) | [Deutsch](PRIVACY_POLICY.de.md) | [Italiano](PRIVACY_POLICY.it.md) | [日本語](PRIVACY_POLICY.ja.md) | [한국어](PRIVACY_POLICY.ko.md) | [简体中文](PRIVACY_POLICY.zh-CN.md) | [हिन्दी](PRIVACY_POLICY.hi.md) | [Bahasa Indonesia](PRIVACY_POLICY.id.md) | [Türkçe](PRIVACY_POLICY.tr.md) | [العربية](PRIVACY_POLICY.ar.md)

---

## Resumen
SolarArc está diseñado con una arquitectura estricta de **privacidad primero y funcionamiento sin conexión**. Tus ubicaciones fotográficas, planes de sesión y horarios astronómicos te pertenecen exclusivamente.

## 1. Edición FOSS (F-Droid / IzzyOnDroid / GitHub Releases)
- **Cero acceso a Internet:** La compilación FOSS declara **cero permiso `INTERNET`** en su manifiesto Android.
- **Procesamiento 100 % en el dispositivo:** Todos los cálculos solares y lunares (Jean Meeus y NOAA 1900–2100), rumbos de brújula, fórmulas de sombras y catálogo de ciudades se ejecutan íntegramente en tu teléfono.
- **Cero recopilación de datos:** Cero telemetría, cero analítica y cero rastreadores.

## 2. Edición Google Play
- **Funcionalidad offline intacta:** Todas las calculadoras astronómicas y bases de datos funcionan sin conexión ni cuenta.
- **Sincronización opcional en la nube:** Puedes iniciar sesión opcionalmente con Google o Correo/Contraseña para respaldar tus ubicaciones, planes y alertas de forma cifrada mediante Firebase Auth y Firestore en un entorno aislado. Nunca vendemos ni compartimos tus datos.
- **Control y eliminación de cuenta:** Exporta tus datos a CSV/JSON cuando quieras o elimina tu cuenta y datos en la nube de forma permanente desde **Ajustes -> Cuenta -> Eliminar cuenta**.

## 3. Permisos explicados
- **`ACCESS_FINE_LOCATION` / `ACCESS_COARSE_LOCATION` (Opcional):** Se usa únicamente en el dispositivo para fijar tus coordenadas locales.
- **`CAMERA` (Opcional, Pro):** Se usa exclusivamente para la superposición AR en vivo con CameraX sin grabar ni subir imágenes.
- **`POST_NOTIFICATIONS` (Opcional):** Se usa mediante WorkManager para entregar recordatorios locales de hora dorada, hora azul y salida de la luna.

## 4. Contacto
Para dudas sobre privacidad, abre una incidencia en [GitHub](https://github.com/maansinghsidhu/solar-arc/issues) o escribe a support@appfactory.io.
