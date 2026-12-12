# Scala Run

[Русский](#русский) · [English](#english)

## Русский

[Технологии](#технологии) · [Как устроена тренировка](#как-устроена-тренировка) · [Серверный API](#серверный-api) · [Локальный запуск](#локальный-запуск) · [Конфигурация](#конфигурация) · [Навигация по коду](#навигация-по-коду)

Scala Run — Android-приложение для бега в одиночку и в компании. Запишите маршрут, попробуйте обогнать себя на следующей тренировке или организуйте совместный забег и следите за участниками на карте.

- **Запись маршрута.** На экране тренировки видны дистанция, время и темп. Запись можно приостановить и продолжить.
- **Режим «Призрак».** Выберите прошлую пробежку. Приложение сравнит, сколько метров вы пробежали за одно и то же время тогда и сейчас, и покажет отрыв или отставание.
- **Совместные забеги.** Создайте встречу, пригласите друзей или присоединитесь к группе. Во время забега участники обмениваются координатами, а после финиша можно посмотреть результаты.
- **Прогресс.** В истории сохраняются отдельные тренировки. Статистика показывает число пробежек, общее время, километраж за неделю и месяц. За выполнение целей открываются достижения.
- **Профиль.** Можно менять фотографию, выбирать язык и тему, искать друзей и отвечать на приглашения.

### Технологии

| Технологии | Задача в проекте |
|---|---|
| Kotlin 2.0.21 · Gradle 8.9 · Kotlin DSL | Общий проект с модулями `:app` и `:backend`. Android Gradle Plugin 8.7.0 собирает клиент. |
| Jetpack Compose · Material 3 · Navigation Compose | Экраны, оформление и переходы между профилем, картой и итогами пробежки. |
| ViewModel · Coroutines · Flow · StateFlow | ViewModel обрабатывает события и публикует состояние экрана для Compose. |
| Hilt · KSP | Внедрение зависимостей и генерация кода для Hilt и Room. |
| Google Play Services Location · Yandex MapKit 4.8.1-lite | Получение координат через Fused Location Provider и отображение маршрута на карте. |
| Room 2.6.1 · Preferences DataStore | Room хранит пробежки, треки и достижения. DataStore сохраняет тему, язык и просмотренные приглашения. |
| Retrofit 2.11 · Gson · OkHttp 4.12 | REST-запросы, преобразование JSON и WebSocket-соединения. |
| Coil · WorkManager | Coil загружает аватары. В SyncWorker описана повторная отправка тренировок при наличии сети. |
| Ktor 2.3.12 · Netty · kotlinx.serialization | HTTP-сервер, маршрутизация, JSON и WebSocket для групповых сессий. |
| JWT · JavaMail | Проверка токенов доступа и отправка кодов восстановления пароля по SMTP. |
| PostgreSQL 15 · Exposed 0.50.1 · JDBC | Таблицы пользователей, пробежек, встреч и приглашений. При запуске сервер создаёт недостающие таблицы и столбцы. |
| Docker Compose · pgAdmin · Railway | Compose описывает БД, pgAdmin и сервер. Railway использует Dockerfile из модуля backend. |

### Как устроена тренировка

1. **Старт.** `LocationTrackingService` работает как foreground-сервис Android. Через `LocationTrackingManager` координаты попадают в `ActiveRunViewModel`, где приложение отбрасывает неточные точки и рассчитывает дистанцию и темп.
2. **На дистанции.** В режиме «Призрак» приложение сопоставляет текущую дистанцию с сохранённым треком. В групповом забеге сервер объединяет подключения по идентификатору встречи и рассылает обновлённый список участников.
3. **Финиш.** Клиент сохраняет тренировку в Room со статусом `PENDING`, затем отправляет её на сервер. Отдельно сохраняется трек для следующего забега с «Призраком» и обновляются достижения.

### Серверный API

| Маршрут | Назначение |
|---|---|
| `GET /` | Проверка доступности сервера. |
| `POST /api/auth/register` · `POST /api/auth/login` | Регистрация и вход. |
| `GET /api/runs` · `POST /api/runs` | Получение истории и сохранение пробежки. |
| `GET /api/friends/search` · `POST /api/friends/request` | Поиск пользователей и отправка заявки в друзья. |
| `GET /api/meetings` · `POST /api/meetings` | Список встреч и создание встречи. |
| `POST /api/meetings/{id}/join` · `GET /api/meetings/{id}/results` | Присоединение к забегу и просмотр результатов. |
| `WS /ws/run-session/{meetingId}` | Передача координат и получение обновлений группы. |

Для защищённых запросов передавайте JWT в заголовке `Authorization: Bearer <token>`. После входа сохраните токен в переменной `TOKEN` и запросите историю пробежек.

```sh
curl -H "Authorization: Bearer $TOKEN" http://localhost:8080/api/runs
```

### Локальный запуск

Понадобятся JDK 17, Docker с Compose и Android Studio с Android SDK 35. Команды для macOS и Linux выполняйте из корня проекта после клонирования.

```sh
git clone https://github.com/kolenight/scala-run.git
cd scala-run
docker compose up -d postgres
```

**1. Запустите сервер.** Дождитесь готовности PostgreSQL на порту `5433`. Команда ниже запускает только серверный модуль и отключает отправку писем.

```sh
CI=true EMAIL_ENABLED=false sh gradlew :backend:run
```

Откройте [localhost:8080](http://localhost:8080/). Если сервер запущен, вы увидите `RunSocial Backend API Running`.

**2. Настройте Android-клиент.** Откройте корень проекта в Android Studio. По умолчанию клиент обращается к Railway. Чтобы отправлять REST-запросы из эмулятора на локальный сервер, задайте `BASE_URL` в [NetworkModule.kt](app/src/main/java/com/runsocial/app/di/NetworkModule.kt).

```kotlin
private const val BASE_URL = "http://10.0.2.2:8080/"
```

Для совместных пробежек также измените адрес WebSocket в [RunningSessionSocket.kt](app/src/main/java/com/runsocial/app/data/remote/websocket/RunningSessionSocket.kt) на `ws://10.0.2.2:8080/ws/run-session/$meetingId`.

**3. Запустите приложение.** Укажите свой ключ Яндекс MapKit в обоих определениях `MAPKIT_API_KEY` в [app/build.gradle.kts](app/build.gradle.kts). Синхронизируйте проект с Gradle и запустите модуль `app` на эмуляторе с Android 8.0 (API 26) или новее. Для записи маршрута разрешите доступ к геолокации.

### Конфигурация

При сборке Gradle использует [шаблон сервера](backend/application.example.conf), если в `backend/src/main/resources/` нет локального `application.conf`. Если файл уже есть, настройки берутся из него. Проверьте, какие переменные он читает.

- `PORT` задаёт порт Ktor. По умолчанию это `8080`.
- `DB_URL`, `DB_USER`, `DB_PASSWORD` задают подключение к PostgreSQL. Для сервера на компьютере адрес БД — `jdbc:postgresql://localhost:5433/runsocial`, внутри Compose — `jdbc:postgresql://postgres:5432/runsocial`.
- Для отправки писем задайте `EMAIL_ENABLED=true`, `SMTP_USERNAME` и `SMTP_PASSWORD`. Хост, порт и адрес отправителя можно изменить через `SMTP_HOST`, `SMTP_PORT` и `EMAIL_FROM_ADDRESS`. При запуске через Gradle передайте переменные в окружение процесса.

> **Перед развёртыванием** проверьте выпуск и проверку JWT. В текущей реализации одной переменной `JWT_SECRET` недостаточно. Для локальных тестов используйте вымышленные данные. При отключённой почте содержимое писем попадает в журнал сервера.

### Навигация по коду

- **Android** — [экраны и ViewModel](app/src/main/java/com/runsocial/app/presentation/screens/), [модели и интерфейсы](app/src/main/java/com/runsocial/app/domain/), [репозитории](app/src/main/java/com/runsocial/app/data/repository/), [сервисы](app/src/main/java/com/runsocial/app/service/).
- **Сервер** — [маршруты](backend/src/main/kotlin/com/runsocial/backend/routes/), [доступ к данным](backend/src/main/kotlin/com/runsocial/backend/data/dao/), [управление участниками](backend/src/main/kotlin/com/runsocial/backend/websocket/RunSessionManager.kt).
- **Сборка** — [версии зависимостей](gradle/libs.versions.toml), [модули Gradle](settings.gradle.kts), [Docker Compose](docker-compose.yml), [Railway](railway.json).

---

## English

[Technology stack](#technology-stack) · [How a run works](#how-a-run-works) · [Server API](#server-api) · [Run locally](#run-locally) · [Configuration](#configuration) · [Code guide](#code-guide)

Scala Run is an Android app for solo and group runs. Record a route, race your previous effort, or organize a group run and follow participants on the map.

- **Route tracking.** See distance, elapsed time, and pace during a run. Pause and resume when needed.
- **Ghost mode.** Pick a previous run. The app compares the distance covered at the same elapsed time in both runs and shows how many meters you are ahead or behind.
- **Group runs.** Create a meeting, invite friends, or join a group. Participants share their positions during the run and can review results after finishing.
- **Progress.** Browse individual runs, check total time and run count, compare weekly and monthly mileage, and unlock achievements.
- **Profile.** Change your photo, language, and theme, find friends, and respond to invitations.

### Technology stack

| Technology | Role in the project |
|---|---|
| Kotlin 2.0.21 · Gradle 8.9 · Kotlin DSL | One build with `:app` and `:backend` modules. Android Gradle Plugin 8.7.0 builds the client. |
| Jetpack Compose · Material 3 · Navigation Compose | Screens, theming, and navigation between the profile, map, and run summary. |
| ViewModel · Coroutines · Flow · StateFlow | ViewModels handle events and expose screen state to Compose. |
| Hilt · KSP | Dependency injection and code generation for Hilt and Room. |
| Google Play Services Location · Yandex MapKit 4.8.1-lite | Location updates from the Fused Location Provider and route rendering on the map. |
| Room 2.6.1 · Preferences DataStore | Room stores runs, ghost tracks, and achievements. DataStore remembers theme, language, and seen invitations. |
| Retrofit 2.11 · Gson · OkHttp 4.12 | REST calls, JSON conversion, and WebSocket connections. |
| Coil · WorkManager | Coil loads avatars. SyncWorker defines retries for pending runs when a network is available. |
| Ktor 2.3.12 · Netty · kotlinx.serialization | HTTP server, routing, JSON, and WebSockets for group sessions. |
| JWT · JavaMail | Access token verification and password recovery emails via SMTP. |
| PostgreSQL 15 · Exposed 0.50.1 · JDBC | User, run, meeting, and invitation tables. The server creates missing tables and columns on startup. |
| Docker Compose · pgAdmin · Railway | Compose defines the database, pgAdmin, and server. Railway references the backend Dockerfile. |

### How a run works

1. **Start.** Android runs `LocationTrackingService` as a foreground service. `LocationTrackingManager` passes coordinates to `ActiveRunViewModel`, which filters inaccurate points and calculates distance and pace.
2. **During the run.** Ghost mode compares the current distance with a saved track. In a group run, the server groups connections by meeting ID and broadcasts the updated participant list.
3. **Finish.** The client writes the run to Room with a `PENDING` status before sending it to the server. It also saves a track for future ghost runs and updates achievements.

### Server API

| Endpoint | Purpose |
|---|---|
| `GET /` | Check whether the server is running. |
| `POST /api/auth/register` · `POST /api/auth/login` | Create an account and sign in. |
| `GET /api/runs` · `POST /api/runs` | Read run history and save a run. |
| `GET /api/friends/search` · `POST /api/friends/request` | Find users and send friend requests. |
| `GET /api/meetings` · `POST /api/meetings` | List meetings and create a meeting. |
| `POST /api/meetings/{id}/join` · `GET /api/meetings/{id}/results` | Join a run and retrieve results. |
| `WS /ws/run-session/{meetingId}` | Send coordinates and receive group updates. |

Use the `Authorization: Bearer <token>` header for protected requests. To fetch run history after signing in, set `TOKEN` to your access token and run the following command.

```sh
curl -H "Authorization: Bearer $TOKEN" http://localhost:8080/api/runs
```

### Run locally

Install JDK 17, Docker with Compose, and Android Studio with Android SDK 35. Use a macOS or Linux shell. After cloning, run all commands from the repository root.

```sh
git clone https://github.com/kolenight/scala-run.git
cd scala-run
docker compose up -d postgres
```

**1. Start the server.** Wait for PostgreSQL to accept connections on port `5433`. The following command runs only the backend module and disables outgoing email.

```sh
CI=true EMAIL_ENABLED=false sh gradlew :backend:run
```

Open [localhost:8080](http://localhost:8080/). A running server responds with `RunSocial Backend API Running`.

**2. Configure the Android client.** Open the project root in Android Studio. The client points to Railway by default. To send REST requests from the Android emulator to your local server, set `BASE_URL` in [NetworkModule.kt](app/src/main/java/com/runsocial/app/di/NetworkModule.kt).

```kotlin
private const val BASE_URL = "http://10.0.2.2:8080/"
```

For group runs, also change the WebSocket URL in [RunningSessionSocket.kt](app/src/main/java/com/runsocial/app/data/remote/websocket/RunningSessionSocket.kt) to `ws://10.0.2.2:8080/ws/run-session/$meetingId`.

**3. Run the app.** Set both `MAPKIT_API_KEY` entries in [app/build.gradle.kts](app/build.gradle.kts) to your own Yandex MapKit key. Sync the project with Gradle and run the `app` module on an emulator with Android 8.0 (API 26) or later. Grant location access to record your route.

### Configuration

Gradle uses the [server template](backend/application.example.conf) when there is no local `application.conf` in `backend/src/main/resources/`. An existing local file takes precedence. Check which environment variables it reads.

- `PORT` sets the Ktor port and defaults to `8080`.
- `DB_URL`, `DB_USER`, and `DB_PASSWORD` configure PostgreSQL. Use `jdbc:postgresql://localhost:5433/runsocial` from the host or `jdbc:postgresql://postgres:5432/runsocial` inside Compose.
- To send email, set `EMAIL_ENABLED=true`, `SMTP_USERNAME`, and `SMTP_PASSWORD`. Override the mail host, port, and sender with `SMTP_HOST`, `SMTP_PORT`, and `EMAIL_FROM_ADDRESS`. When running through Gradle, pass these variables to the process environment.

> **Before deployment**, review JWT issuance and verification. Setting `JWT_SECRET` alone is insufficient in the current implementation. Use fictional data for local tests. With email disabled, the server logs message contents.

### Code guide

- **Android** — [screens and ViewModels](app/src/main/java/com/runsocial/app/presentation/screens/), [models and interfaces](app/src/main/java/com/runsocial/app/domain/), [repositories](app/src/main/java/com/runsocial/app/data/repository/), [services](app/src/main/java/com/runsocial/app/service/).
- **Server** — [routes](backend/src/main/kotlin/com/runsocial/backend/routes/), [data access](backend/src/main/kotlin/com/runsocial/backend/data/dao/), [participant management](backend/src/main/kotlin/com/runsocial/backend/websocket/RunSessionManager.kt).
- **Build** — [dependency versions](gradle/libs.versions.toml), [Gradle modules](settings.gradle.kts), [Docker Compose](docker-compose.yml), [Railway](railway.json).
