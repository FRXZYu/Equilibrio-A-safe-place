# Equilibrio

App Android de hábitos y balance de vida: evalúa seis dimensiones (autoestima, ejercicio, descanso, relaciones, hobbies y excelencia), las dibuja en un hexágono interactivo y propone misiones diarias cortas para mejorarlas.

## Stack

- Kotlin + Jetpack Compose + Material 3
- Room para datos locales
- Firebase Auth y Firestore para cuenta y respaldo en la nube
- Widget de pantalla de inicio y recordatorios con WorkManager
- Actualizaciones dentro de la app desde GitHub Releases

## Compilar

Requisitos: JDK 21 y Android SDK 36.

```bash
./gradlew assembleDebug
```

Para compilar en local necesitas `app/google-services.json` de tu proyecto de Firebase (no se versiona).

## Releases

Cada push a `main` compila el APK y lo publica en [Releases](https://github.com/FRXZYu/Equilibrio-A-safe-place/releases). La app consulta el último release y se actualiza desde ahí.

## Estructura

- `app/src/main/java/com/equilibrio/` código de la app
- `app/src/test/` tests unitarios y de UI
- `.github/workflows/` automatización del APK
