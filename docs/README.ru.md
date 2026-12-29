<div align="center">

# PadFont

[한국어](../README.md) | [English](README.en.md) | [简体中文](README.zh.md) | [繁體中文](README.zh.md) | [日本語](README.ja.md) | **Русский** | [ไทย](README.th.md)

<p align="center">
  <img src="icon.png" width="108" alt="Иконка PadFont" style="border-radius:24px;">
</p>

Выберите файл TTF или OTF и проверьте образец текста на OPPO Pad Mini. Шрифт можно применить к корейским или латинским буквам либо к обоим алфавитам. Нужен временный root. Полная перезагрузка вернёт штатный шрифт.

> **v1.3.2** — **параллельная запись статуса `font.sh` (`status.tmp.$$`) · очистка при сбое промежуточного чанка · сворачиваемые заметки к релизу в карточке обновления + сводка отпечатка ключа подписи · точный список хостов загрузки (`objects`/`release-assets.githubusercontent.com`) · проверка реального GitHub 302 Location** — загрузочный хук и приложение могут запускать `font.sh` одновременно, поэтому каждый запуск пишет статус через временный файл с PID (`status.tmp.$$`), не перезаписывая и не переименовывая чужой `status.tmp`. При сбое промежуточного чанка `writeFileChunked` сразу удаляет частичный файл (включая `*.new`), а очистка удаляет и оставшиеся `status.tmp.*`. Карточка обновления показывает длинные заметки к релизу в свёрнутом виде (6 строк) с кнопкой `[Показать полные заметки к релизу]`/`[Свернуть заметки к релизу]` (состояние хранится в `update_notes_open`) и выводит отпечаток ключа подписи установленного приложения и ожидающего APK как первые 8…последние 6 hex (`408e290b…fd239d`). Список хостов загрузки активов сведён к точному совпадению `objects.githubusercontent.com` и `release-assets.githubusercontent.com`; предел `DOWNLOAD_URL_MAX = 2048` пропускает реальный подписанный `Location` GitHub 302. Добавлены регрессионный тест однопроходного `Lang.format` (аргументы не переразворачиваются) и запись времени сбоя, `last_ok=false` и причины при неожиданном исключении проверки (`recordCheckFailure`). Подробнее: [CHANGELOG.md](../CHANGELOG.md) · [заметки к релизу v1.3.2](releases/v1.3.2.md).

> При несовпадении подписей верните штатный шрифт и выполните мягкую перезагрузку до удаления приложения. При удалении данные стираются. После установки снова выдайте разрешение в KernelSU.

## Что подготовить (только официальные ссылки)

| Что | Назначение | Скачать |
|---|---|---|
| **Shizuku** | Подключение Shark-en (отладка по Wi-Fi / ADB с ПК) | [Play Маркет](https://play.google.com/store/apps/details?id=moe.shizuku.privileged.api) · [GitHub, последняя](https://github.com/RikkaApps/Shizuku/releases/latest) |
| **KernelSU v3.3.1** (закреплена) | Управление правами `su`. **Не обновлять до v3.3.2+** | [релиз v3.3.1](https://github.com/tiann/KernelSU/releases/tag/v3.3.1) |
| **Shark-en v2.6.1 (закреплена)** | Временный root (`One-click root`) — **закреплена v2.6.1** (на 2.6.10 установка на планшете застревает) | [GitHub v2.6.1](https://github.com/kpgc10kai/Shark-en/releases/tag/v2.6.1) |
| **PadFont** (это приложение) | Смена системного шрифта | [последний релиз на GitHub](https://github.com/WaraGe/PadFont/releases/latest) |
| **PadCTS** (необязательно · парное приложение) | Circle to Search · Gemini | [GitHub, последняя](https://github.com/WaraGe/PadCTS/releases/latest) |
| **Google Platform Tools (ADB)** | Нужны для установки с Windows (скрипт скачает сам) | [официальный zip](https://dl.google.com/android/repository/platform-tools-latest-windows.zip) |
| Для справки: оригинал на DCInside | Гайд по временному root для OPD2515 ColorOS 17.0.1.201 CN | [dcinside andtabcus #26504](https://gall.dcinside.com/mgallery/board/view/?id=andtabcus&no=26504) |

> **Zygisk Next · Vector · Ember НЕ нужны.** Достаточно временного root (`Shark-en` + `KernelSU`).

## Ручная установка — пошаговая инструкция (для новичков)

То же самое есть во вкладке **«Руководство» (`GUIDE`)** внутри приложения на 6 языках.

<div align="left">

1. **Меню разработчика · отладка по USB (или Wi-Fi)** — Настройки → О устройстве → нажмите `Номер сборки` 7 раз → Для разработчиков → включите **Отладку по USB**. Подключите планшет к ПК кабелем или включите отладку по Wi-Fi в той же сети. (Нужно для установки с ПК.)
2. **Установите Shizuku · KernelSU v3.3.1 · Shark-en v2.6.1** — скачайте по ссылкам из таблицы выше или используйте установку в один клик с ПК. Если на экране планшета появится предупреждение безопасности ColorOS (неизвестный источник) или проверка слайдером, пройдите её прямо на экране. Используйте KernelSU **только v3.3.1**, Shark-en — **v2.6.1** (закреплённая версия).
3. **Запустите Shizuku + Shark-en [One-click root]** — запустите Shizuku через отладку по Wi-Fi (или ADB с ПК) до `authorized`. В Shark-en убедитесь, что Shizuku подключён (`authorized`), выберите `Root manager` → **KernelSU** и нажмите **[One-click root]** → `DONE` в логе означает успех. Если не вышло, не нажимайте подряд в той же загрузке — перезагрузите и попробуйте ещё раз один раз.
4. **Разрешите PadFont в KernelSU** — KernelSU Manager → вкладка **[Суперпользователь]** → разрешить PadFont. Вернитесь в PadFont, нажмите **[Проверить снова]** вверху и убедитесь, что «Временный root (su)» стал «Подключено».
5. **Выберите и примените шрифт в PadFont** — в карточке `FONT` выберите `.ttf`/`.otf` → область применения (`Корейский + английский` / `Только корейский` / `Только английский`) → **[Применить шрифт]**.
6. **Мягкая перезагрузка** — нажмите **[Мягкая перезагрузка]**; через 10–20 секунд шрифт применится ко всей системе. **Обычную перезагрузку не использовать!**

</div>

> Оригинал: [OPPO Pad Mini · Circle to Search — dcinside andtabcus #26504](https://gall.dcinside.com/mgallery/board/view/?id=andtabcus&no=26504) (OPD2515 · ColorOS 17.0.1.201 CN. Оригинал для Ember/CTS включает установку Zygisk Next · Vector · Ember — **PadFont они не нужны**.)

## Меры предосторожности · Частые вопросы

<div align="left">

- **В. Можно обновить KernelSU до последней версии?** — Нет. Версия v3.3.2 и новее может не совпасть с LKM ядра и сломать мягкую перезагрузку. Оставайтесь на **v3.3.1**.
- **В. Я случайно сделал полную перезагрузку.** — Временный root через Shark-en → разрешить PadFont в KernelSU → **[Применить сохранённый шрифт снова]** → **[Мягкая перезагрузка]**. Приложения и настройки сохраняются.
- **В. Шрифт выглядит странно или не применяется.** — **[Восстановить стандартный]** → **[Мягкая перезагрузка]** сразу всё вернут. Шрифт без корейских глифов дал бы `□□□`, поэтому приложение предупреждает и блокирует кнопку.
- **В. Shark-en [One-click root] не срабатывает.** — Не нажимайте подряд в той же загрузке: перезагрузите и попробуйте ещё раз один раз. Проверьте, что Shizuku снова `authorized`.
- **В. Почему текст в Google Play, Chrome или Gmail не изменился?** — Эти приложения используют собственные загружаемые шрифты (`FontsProvider`) в обход системного. Это нормально.
- **В. Ничего, если Ember уже установлен?** — Да. PadFont пишет только в `/data/adb/padfont/`, отдельно от Ember (`/data/adb/oppopilot/`). Применять оба одновременно не нужно.
- **В. PadFont также меняет Breeno, помощника по умолчанию или настройки safecenter?** — **Нет.** PadFont меняет только системные шрифты. Он никогда не отключает Breeno, не меняет помощника по умолчанию и не правит `safecenter_system_optimization` (это задача PadCTS).
- **В. По нажатию кнопки подготовки внутри приложения ничего не скачивается?** — Кнопки подготовки лишь открывают официальную страницу в браузере (или копируют ссылку). `INTERNET` используется только для **обновления в приложении** на вкладке «Настройки» (проверка официального релиза GitHub + загрузка APK), и загруженный APK передаётся установщику только при совпадении **SHA-256**.

</div>

<details>
<summary>Настройка · Windows</summary>

### Windows PowerShell (рекомендуется)

<div align="left">

```powershell
irm https://raw.githubusercontent.com/WaraGe/PadFont/main/tools/setup-windows.ps1 | iex
```

</div>

### Командная строка (CMD)

<div align="left">

```cmd
powershell -NoProfile -Command "irm https://raw.githubusercontent.com/WaraGe/PadFont/main/tools/setup-windows.ps1 | iex"
```

</div>

Откройте PowerShell (или CMD), вставьте строку и нажмите Enter. Скрипт:

<div align="left">

1. **Находит релизы** — KernelSU **v3.3.1** (закреплена), Shizuku (последняя), Shark-en **v2.6.1** (фиксированный тег), PadFont (последняя, включая пре-релизы), плюс PadCTS с `-InstallPadCTS`.
2. **Готовит ADB** — если `adb` нет, скачивает официальные Platform Tools от Google в `%LOCALAPPDATA%\PadTools\platform-tools`.
3. **Ждёт устройство и устанавливает** — ждёт авторизованное устройство с отладкой по USB (`adb devices`, подсказывает про окно `unauthorized`) и ставит APK через `adb install -r`.
4. **Открывает Google Play при необходимости** — если APK Shizuku установить не удалось и на планшете есть Google Play (`com.android.vending`), открывает на планшете страницу Shizuku в Play командой `am start -a android.intent.action.VIEW -d market://details?id=moe.shizuku.privileged.api -p com.android.vending`. С `-UsePlayStore` этот способ используется сразу вместо загрузки с GitHub.
5. **Итоговая таблица** — проверяет установленные пакеты и выводит таблицу `PASS / FAIL / SKIP / UNKNOWN` (adb · устройство · KernelSU v3.3.1 · Shizuku · Shark-en v2.6.1 · PadFont · PadCTS) и счётчики `PASS n / FAIL n / SKIP n / UNKNOWN n`.
6. **Следующие шаги** — три шага, которые нужно нажать на самом планшете.

</div>

### Язык вывода (`-Lang`)

Все сообщения, предупреждения, ошибки, строки таблицы и статусы выводятся на **6 языках (ko · en · zh · ja · ru · th)**. Без `-Lang` скрипт определяет язык интерфейса ПК (`Get-UICulture`); любой другой язык заменяется на English.

<div align="left">

```powershell
# Принудительно русский (другие: -Lang ko | en | zh | ja | th, по умолчанию: -Lang auto)
iex "& { $(irm https://raw.githubusercontent.com/WaraGe/PadFont/main/tools/setup-windows.ps1) } -Lang ru"
```

</div>

### Параметры

Параметры передаются так: `iex "& { $(irm <адрес скрипта>) } -Параметр"`.
Пример: `iex "& { $(irm https://raw.githubusercontent.com/WaraGe/PadFont/main/tools/setup-windows.ps1) } -DryRun -Lang ru"`

| Параметр | Описание |
|---|---|
| `-Lang auto\|ko\|en\|zh\|ja\|ru\|th` | Язык вывода (по умолчанию `auto` = язык интерфейса ПК, иначе `en`) |
| `-InstallPadCTS` | Установить также парное приложение PadCTS |
| `-SkipKernelSU` / `-SkipShizuku` / `-SkipShark` | Пропустить установку этого приложения (в таблице `SKIP`) |
| `-IncludeShark` | Явно включить Shark-en (включён по умолчанию) |
| `-UsePlayStore` | Не ставить APK Shizuku, а открыть страницу Google Play на планшете |
| `-DryRun` | Только показать, какой релиз/файл будет установлен; ничего не скачивается |

### Что всё равно нужно нажать на планшете

Из-за требований безопасности Android эти действия выполняются на самом планшете; скрипт автоматизирует только установку приложений.

<div align="left">

1. Окно разрешения отладки по USB → **Разрешить**
2. Запустить **Shizuku** (отладка по Wi-Fi или ADB с ПК) до состояния `authorized`
3. В **Shark-en**: `Root manager: KernelSU` → **[One-click root]** → дождаться `DONE` (если не вышло — не нажимать подряд, перезагрузить и попробовать ещё раз один раз)
4. Разрешить PadFont в KernelSU **[Суперпользователь]** → в PadFont применить шрифт → **[Мягкая перезагрузка]**

</div>

### Конфликт подписей

`INSTALL_FAILED_UPDATE_INCOMPATIBLE` означает, что уже установлено то же приложение с другой подписью (или более новой версией). Удалите его один раз и запустите снова:

<div align="left">

```powershell
adb uninstall me.weishu.kernelsu         # KernelSU
adb uninstall moe.shizuku.privileged.api # Shizuku
adb uninstall dev.warage.padfont         # PadFont
adb uninstall dev.warage.padcts          # PadCTS (если установлен)
```

</div>

</details>

## Примечания и предостережения

<div align="left">

- **Никакой обычной перезагрузки** — полная перезагрузка сбрасывает временный root и возвращает стандартный шрифт. Одна полная перезагрузка всегда восстанавливает рабочее состояние.
- **Приложения со своими шрифтами** — Google Play, Chrome, Gmail и др. используют `FontsProvider`, поэтому текст внутри них может не измениться.
- **Ограничения шрифтов** — один файл `.ttf` / `.otf` до 48 МБ; коллекции `.ttc` не поддерживаются.
- **SELinux** — работает и в Enforcing (перед монтированием выполняется `chcon` в `system_file`); в Permissive/Disabled выводится предупреждение.
- **Нет конфликта с Ember** — PadFont использует только `/data/adb/padfont/` и `/data/adb/post-fs-data.d/padfont.sh`.
- **Лицензия** — GPL-3.0-only, по мотивам [`wolfdate25/ember`](https://github.com/wolfdate25/ember). См. [THIRD_PARTY_NOTICES.md](../THIRD_PARTY_NOTICES.md).

</div>

## Проверено на реальном устройстве

<div align="left">

- **OPD2515 · ColorOS 17**: успех применения шрифта + мягкой перезагрузки подтверждён (включая исправление EBUSY из v0.2.10) — основание для стабильного релиза v1.0.0.
- **Пока не проверено**: обновление в приложении на реальном устройстве (загрузка, проверка SHA-256, запрос «Установка неизвестных приложений», экран установщика), реальный запуск `tools/setup-windows.ps1` в Windows PowerShell 5.1 / 7 (в среде сборки нет `pwsh`), открытие браузера/копирование из кнопок руководства, ширина и переносы шести языков на устройстве, эмуляторный UI-смоук (локально нет `/dev/kvm`).
- **История изменений**: полная история в [CHANGELOG.md](../CHANGELOG.md), заметки к релизу v1.0.0 в [docs/releases/v1.0.0.md](releases/v1.0.0.md).

</div>

<details>
<summary>Другие ссылки</summary>

[CHANGELOG.md](CHANGELOG.md)

</details>

</div>
