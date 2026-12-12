# Scala Run

[Русский](#русский) · [English](#english)

## Русский

Scala Run — Android-приложение для самостоятельных и совместных пробежек. Можно записать маршрут по GPS, посмотреть историю тренировок или найти компанию для следующей пробежки.

- **Тренировки.** Отслеживайте маршрут на карте и синхронизируйте записи с сервером.
- **Встречи.** Ищите пробежки поблизости, присоединяйтесь к ним или организуйте свою.
- **Друзья.** Добавляйте друзей и приглашайте их на совместные тренировки.

В модуле [app](app/) находится Android-клиент на Kotlin с Jetpack Compose, Room и Яндекс MapKit. Модуль [backend](backend/) содержит сервер Ktor с REST API, WebSocket и базой данных PostgreSQL.

### Локальный запуск

Понадобятся JDK 17, Docker с Compose и Android Studio с Android SDK 35. Команды для macOS и Linux выполняйте из корня проекта после клонирования.

```sh
git clone https://github.com/kolenight/scala-run.git
cd scala-run
docker compose up -d postgres
```

**1. Запустите сервер.** Дождитесь готовности PostgreSQL на порту `5433`. Команда ниже запускает только серверный модуль и отключает отправку писем.

```sh
CI=true EMAIL_ENABLED=false JWT_SECRET="$(openssl rand -hex 32)" sh gradlew :backend:run
```

Откройте [localhost:8080](http://localhost:8080/). Если сервер запущен, вы увидите `RunSocial Backend API Running`.

**2. Настройте Android-клиент.** Откройте корень проекта в Android Studio. По умолчанию клиент обращается к Railway. Чтобы отправлять REST-запросы из эмулятора на локальный сервер, задайте `BASE_URL` в [NetworkModule.kt](app/src/main/java/com/runsocial/app/di/NetworkModule.kt).

```kotlin
private const val BASE_URL = "http://10.0.2.2:8080/"
```

Для совместных пробежек также измените адрес WebSocket в [RunningSessionSocket.kt](app/src/main/java/com/runsocial/app/data/remote/websocket/RunningSessionSocket.kt) на `ws://10.0.2.2:8080/ws/run-session/$meetingId`.

**3. Запустите приложение.** Укажите свой ключ Яндекс MapKit в обоих определениях `MAPKIT_API_KEY` в [app/build.gradle.kts](app/build.gradle.kts). Синхронизируйте проект с Gradle и запустите модуль `app` на эмуляторе с Android 8.0 (API 26) или новее. Для записи маршрута разрешите доступ к геолокации.

> Для локальных тестов используйте тестовые данные. Перед развёртыванием замените пароли и ключи из конфигурации. Храните серверные секреты вне репозитория.

---

## English

Scala Run is an Android app for solo and group runs. Record a GPS route, review past workouts, or find people to run with nearby.

- **Run tracking.** Follow your route on the map and sync your runs with the server.
- **Group runs.** Browse nearby runs, join one, or organize your own.
- **Friends.** Add friends and invite them to run with you.

The [app](app/) module contains the Kotlin Android client built with Jetpack Compose, Room, and Yandex MapKit. The [backend](backend/) module contains the Ktor server, which uses REST, WebSockets, and PostgreSQL.

### Run locally

Install JDK 17, Docker with Compose, and Android Studio with Android SDK 35. The commands below work in a macOS or Linux shell. Run them from the project root after cloning.

```sh
git clone https://github.com/kolenight/scala-run.git
cd scala-run
docker compose up -d postgres
```

**1. Start the server.** Wait for PostgreSQL to accept connections on port `5433`. The following command runs only the backend module and disables outgoing email.

```sh
CI=true EMAIL_ENABLED=false JWT_SECRET="$(openssl rand -hex 32)" sh gradlew :backend:run
```

Open [localhost:8080](http://localhost:8080/). A running server responds with `RunSocial Backend API Running`.

**2. Configure the Android client.** Open the project root in Android Studio. The client points to Railway by default. To send REST requests from the Android emulator to your local server, set `BASE_URL` in [NetworkModule.kt](app/src/main/java/com/runsocial/app/di/NetworkModule.kt).

```kotlin
private const val BASE_URL = "http://10.0.2.2:8080/"
```

For group runs, also change the WebSocket URL in [RunningSessionSocket.kt](app/src/main/java/com/runsocial/app/data/remote/websocket/RunningSessionSocket.kt) to `ws://10.0.2.2:8080/ws/run-session/$meetingId`.

**3. Run the app.** Set both `MAPKIT_API_KEY` entries in [app/build.gradle.kts](app/build.gradle.kts) to your own Yandex MapKit key. Sync the project with Gradle and run the `app` module on an emulator with Android 8.0 (API 26) or later. Grant location access to record your route.

> Use test data for local development. Replace the configured passwords and keys before deployment. Keep server secrets outside the repository.
