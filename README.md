# Montana VPN 0.2.0

Android-проект на Kotlin + Jetpack Compose с интеграцией WireGuard GoBackend.

## Реализовано
- Экран Montana VPN.
- Импорт WireGuard `.conf` через системный выбор файла.
- Разбор конфигурации библиотекой WireGuard.
- Запрос системного разрешения Android на VPN.
- Запуск и остановка WireGuard-туннеля через GoBackend.
- Отображение ошибок и состояния туннеля.

## Важно о бесплатных серверах
Приложение не содержит выдуманных серверов или ключей. Для подключения нужен действующий WireGuard `.conf` от провайдера, который разрешает бесплатное использование. Конфигурация содержит приватный ключ — не отправляйте её посторонним. Этот MVP пока не имеет собственного каталога серверов.

## Сборка APK
1. Откройте проект в Android Studio.
2. Установите Android SDK 35 и JDK 17.
3. Дождитесь Gradle Sync.
4. Выберите **Build → Build APK(s)**.
5. APK появится в `app/build/outputs/apk/debug/`.

## Технологии
- Kotlin
- Jetpack Compose
- WireGuard Android Tunnel library
- Android VpnService permission flow

Проверка Gradle-сборки требует Android SDK и сети для загрузки зависимостей.
