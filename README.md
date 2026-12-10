# SH SMS AutoPay Gateway

Telegram Bot Auto-Deposit SMS Reader App (Strictly **bKash** & **NAGAD** only).

## Features
- Strict Sender ID lock: Only reads incoming payment SMS from `bKash` and `NAGAD`. Blocks all phone numbers (`017...`, `018...`, `+880...`, etc.).
- Real-time `BroadcastReceiver` + 15-second background inbox sync service.
- Automatic GitHub Actions APK build (`Actions` -> `Build SMS AutoPay APK` -> `Artifacts`).
