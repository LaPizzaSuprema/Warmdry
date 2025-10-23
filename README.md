# Warmdry 🔥

**Calienta tu dispositivo Android para secar agua.**

## Descripción

Warmdry es una aplicación Android que aprovecha el calor generado por el hardware del dispositivo (CPU, GPU, pantalla, vibración) para ayudar a evaporar agua en caso de que el dispositivo se haya mojado.

## Features

- **Modo Simple**: Configuración preset óptima con un solo botón
- **Modo Experto**: Control granular de CPU, GPU, brillo y vibración
- **Monitoreo de seguridad**: Límites de temperatura, batería y tiempo
- **UI moderna**: Jetpack Compose + Material 3
- **Indicadores en tiempo real**: Temperatura, batería, timer

## Métodos de calentamiento

1. **Pantalla**: Brillo al 100%
2. **CPU**: Threads intensivos con cálculos matemáticos
3. **GPU**: Rendering continuo con OpenGL ES
4. **Vibración**: Motor de vibración continua

## Límites de seguridad

- Temperatura máxima: 48°C (configurable en modo experto)
- Tiempo máximo: 15 minutos
- Batería mínima: 20%
- Auto-apagado si se exceden los límites

## Tech Stack

- Kotlin 2.1.0
- Jetpack Compose
- Material 3
- Coroutines
- DataStore
- OpenGL ES

## Build

```bash
./gradlew assembleDebug
```

## Instalación

```bash
adb install app/build/outputs/apk/debug/app-debug.apk
```

## ⚠️ Advertencia

Esta app puede:
- Causar sobrecalentamiento del dispositivo
- Reducir la vida útil de la batería
- Dañar componentes si se usa excesivamente

**Úsala bajo tu propio riesgo.**

## Autor

Steve - Ciudad de México 🇲🇽

## Licencia

MIT
