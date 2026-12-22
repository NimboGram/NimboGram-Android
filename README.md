# NimboGram for Android

[Русский](#русский) | [English](#english) | [Скачать / Download](https://github.com/NimboGram/NimboGram-Android/releases/latest) | [Telegram: @nimbogram](https://t.me/nimbogram)

## Русский

NimboGram: неофициальный клиент Telegram на основе открытого кода. К компании Telegram он не относится. Это тестовая версия, возможны ошибки.

**Скачать: [GitHub Releases](https://github.com/NimboGram/NimboGram-Android/releases/latest) или канал со сборками и новостями [@nimbogram](https://t.me/nimbogram)**

### Функции

* **Нимб над аватаркой:** светится, когда человек в сети, по нему бежит свет, пока тебе печатают, и он вспыхивает на новом сообщении.
* **Небо над чатами:** рассвет, день, закат и ночь по времени суток. В тёмной теме небо всегда звёздное.
* **Свои цвета** нимба и неба, темы NimboGram. Обычный вид Telegram возвращается одной кнопкой.
* **Режим призрака:** не отправляет прочтение сообщений и историй, «в сети» и «печатает». По умолчанию выключен.
* **Удалённые сообщения и история правок** хранятся только на твоём устройстве.
* **Вложения и даты прочтения** тоже можно сохранять, а базу выгрузить в файл и загрузить обратно.
* **Фильтры сообщений** по словам и регулярным выражениям.
* **Подробности о сообщении и профиле:** ID, даты, размер файла, дата-центр.
* **Выбор нескольких чатов** сразу.
* **Меньше лишнего:** можно скрыть предложения Premium и подарков, похожие каналы, истории и часть строк в настройках.
* Работа в фоне: сообщения приходят, даже если приложение смахнули.
* Просмотр чата по удержанию фото в списке.

Всё включается в разделе «Настройки → NimboGram».

### NimboGram Plus

Подписка Plus пока не работает, она появится скоро.

### Как установить

Скачай последний APK из [Releases](https://github.com/NimboGram/NimboGram-Android/releases/latest) или из канала и установи его. Android попросит разрешить установку из этого источника.

### Как работает автообновление

1. NimboGram сам проверяет канал при запуске и дальше раз в несколько часов.
2. Когда выходит новая версия, справа сверху в списке чатов появляется кнопка «Обновить».
3. Нажми её, дождись загрузки и подтверди установку.

Вход в аккаунт и настройки сохраняются. Подписываться на канал для обновлений не обязательно, но новости выходят там: [@nimbogram](https://t.me/nimbogram).

### Поддержать проект

Донат добровольный, все функции работают и без него. USDT в сети **TRC20** (Tron):

```
TJygA9YY5XzWfy514FAmqQRtMUbPWFxjbS
```

Отправляй только в сети TRC20: перевод через другую сеть может потеряться.

## English

NimboGram is an unofficial Telegram client based on open source code. It is not affiliated with Telegram. This is a test version, so expect bugs.

**Download: [GitHub Releases](https://github.com/NimboGram/NimboGram-Android/releases/latest) or the channel with builds and news [@nimbogram](https://t.me/nimbogram)**

### Features

* **Halo over photos:** glows when a person is online, a light runs along it while they type, and it flashes on a new message.
* **Sky over the chats:** dawn, day, sunset and night follow the time of day. In dark themes the sky is always starry.
* **Your own colours** for the halo and the sky, and NimboGram themes. One button brings back the usual Telegram look.
* **Ghost mode:** does not send read marks for messages and stories, “online” and “typing”. Off by default.
* **Deleted messages and edit history** are kept only on your device.
* **Attachments and read dates** can be kept too, and the database can be exported to a file and imported back.
* **Message filters** by words and regular expressions.
* **Message and profile details:** IDs, dates, file size, data center.
* **Selecting several chats** at once.
* **Fewer extras:** hide Premium and gift offers, similar channels, stories and some settings rows.
* Background mode: messages arrive even after the app is swiped away.
* Chat preview when you hold a photo in the list.

Everything is in Settings → NimboGram.

### NimboGram Plus

The Plus subscription does not work yet, it is coming soon.

### How to install

Download the latest APK from [Releases](https://github.com/NimboGram/NimboGram-Android/releases/latest) or from the channel and install it. Android will ask you to allow installs from that source.

### How automatic updates work

1. NimboGram checks the channel at launch and then every few hours.
2. When a new version is out, an “Update” button appears at the top right of the chat list.
3. Tap it, wait for the download and confirm the installation.

Your login and settings stay in place. You do not have to join the channel to get updates, but news is posted there: [@nimbogram](https://t.me/nimbogram).

### Support the project

Donations are voluntary, every feature works without them. USDT on the **TRC20** network (Tron):

```
TJygA9YY5XzWfy514FAmqQRtMUbPWFxjbS
```

Send over TRC20 only: a transfer through another network may be lost.

## License

Based on [the original source](https://github.com/TelegramMessenger/Telegram-Android). GNU GPL v2, see [LICENSE](LICENSE).

## For developers

## Creating your Telegram Application

We welcome all developers to use our API and source code to create applications on our platform.
There are several things we require from **all developers** for the moment.

1. [**Obtain your own api_id**](https://core.telegram.org/api/obtaining_api_id) for your application.
2. Please **do not** use the name Telegram for your app — or make sure your users understand that it is unofficial.
3. Kindly **do not** use our standard logo (white paper plane in a blue circle) as your app's logo.
3. Please study our [**security guidelines**](https://core.telegram.org/mtproto/security_guidelines) and take good care of your users' data and privacy.
4. Please remember to publish **your** code too in order to comply with the licences.

### API, Protocol documentation

Telegram API manuals: https://core.telegram.org/api

MTproto protocol manuals: https://core.telegram.org/mtproto

### Building NimboGram

1. [Get your own api_id](https://core.telegram.org/api/obtaining_api_id). Put `TELEGRAM_API_ID` and `TELEGRAM_API_HASH` in `../telegram-api.properties` next to the repository folder, or in environment variables.
2. Build the `TMessagesProj_AppStandalone` module. It does not need Google Play.
3. Without your own signing key the public test key from Telegram's repository is used. Do not publish such builds.

The original guide follows. Where it differs, use the steps above.

### Compilation Guide

**Note**: In order to support [reproducible builds](https://core.telegram.org/reproducible-builds), this repo contains dummy release.keystore,  google-services.json and filled variables inside BuildVars.java. Before publishing your own APKs please make sure to replace all these files with your own.

You will require Android Studio 2025.1.4, Android NDK 27.2.12479018 and Android SDK 36.

1. Clone the Telegram source code with its submodules:
   ```bash
   git clone --recursive --shallow-submodules https://github.com/DrKLO/Telegram.git Telegram
   ```
   In case you forgot the `--recursive` flag, change to the `Telegram` directory and run:
   ```bash
   git submodule init && git submodule update --init --recursive --depth=1
   ```
2. Copy your release.keystore into TMessagesProj/config
3. Fill out RELEASE_KEY_PASSWORD, RELEASE_KEY_ALIAS, RELEASE_STORE_PASSWORD in gradle.properties to access your  release.keystore
4.  Go to https://console.firebase.google.com/, create two android apps with application IDs org.telegram.messenger and org.telegram.messenger.beta, turn on firebase messaging and download google-services.json, which should be copied to the same folder as TMessagesProj.
5. Open the project in the Studio (note that it should be opened, NOT imported).
6. Fill out values in TMessagesProj/src/main/java/org/telegram/messenger/BuildVars.java – there’s a link for each of the variables showing where and which data to obtain.
7. You are ready to compile Telegram.

### Localization

We moved all translations to https://translations.telegram.org/en/android/. Please use it.
