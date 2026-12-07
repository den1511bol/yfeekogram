# Yfeekogram (форк DrKLO/Telegram 13.4.4, GPL-2.0+; не связан с Telegram)

Разработчик: @yfeeeee. Личный клиент для узкого круга, не публикуется.

## Сборка (GitHub Actions)
Секреты репозитория (Settings → Secrets → Actions):
- `TG_API_ID`, `TG_API_HASH` — свои api_id/api_hash;
- `KEYSTORE_B64` (keystore в base64), `KEYSTORE_PASSWORD`, `KEY_ALIAS`, `KEY_PASSWORD` — подпись APK.

Без секретов собирается отладочный APK без своих ключей (вход в аккаунт не работает).
Запуск: Actions → build → Run workflow. APK в артефакте `yfee-telegram-apk`.
Ключи в код не пишутся: `BuildVars.APP_ID/APP_HASH` берутся из `BuildConfig` (env `TG_API_ID`, `TG_API_HASH`).
