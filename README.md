<p align="center">
  <img src="2645.png" width="128" alt="Quadro VPN" />
</p>

<h1 align="center">Quadro VPN</h1>

<p align="center">
  Современный Android VPN-клиент на базе <strong>Xray-core v26.11.9</strong> (Kotlin + Jetpack Compose)
</p>

<p align="center">
  <a href="https://github.com/topalovv925-cell/QuadroVPN/releases/latest">
    <img src="https://img.shields.io/badge/Скачать%20APK-Последний%20релиз-D4AF37?style=for-the-badge&logo=android&logoColor=black" alt="Скачать Quadro VPN APK" />
  </a>
</p>

---

## Скачать и установить

1. Перейдите на страницу **[последнего релиза](https://github.com/topalovv925-cell/QuadroVPN/releases/latest)** (аккаунт GitHub не требуется).
2. Скачайте подходящий APK-файл:
   - **`QuadroVPN-arm64-v8a.apk`** — рекомендуемый облегчённый вариант для большинства современных Android-смартфонов.
   - **`QuadroVPN-universal.apk`** — универсальная сборка для любых устройств и архитектур.
3. Установите APK на телефон (при необходимости разрешите установку из неизвестных источников) и импортируйте подписку URL, ссылку конфигурации или JSON.

## Возможности

- **Ядро Xray-core v26.11.9 (`AndroidLibXrayLite`):** нативный `tun`-режим без сторонних прослоек.
- **Протоколы:** `VLESS` (TCP / WS / gRPC / HTTPUpgrade / XHTTP + **REALITY** / TLS), `Hysteria2` (+ Salamander), `VMess`, `Trojan`, `Shadowsocks`.
- **Quadro Ping:** быстрая построчная проверка задержки с живым обновлением `ms` и реальным UDP/QUIC-пингом для Hysteria2.
- **Гибкая маршрутизация и прокси:** раздельное туннелирование по приложениям (Per-App Proxy), профили маршрутизации, настройка DNS и MTU, локальный SOCKS5/HTTP-прокси.
- **Персонализация:** тёмная тема **Obsidian Gold**, 8 сменных иконок приложения, 10 языков интерфейса, резервное копирование и экспорт/импорт по QR-коду, подробные логи туннеля.

## Автоматический выпуск новых версий

Сборка и публикация APK настроены через **GitHub Actions** (`.github/workflows/build-apk.yml`). Чтобы выпустить новую версию, создайте тег вида `v1.0.1` — GitHub автоматически соберёт `arm64-v8a`, `armeabi-v7a` и `universal` APK и прикрепит их к новому релизу в разделе **Releases**.
