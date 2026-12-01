
La chiave di firma non è nel repository (che è pubblico). Per avere APK che si aggiornano senza disinstallare, aggiungi in
*Settings → Secrets and variables → Actions* i segreti `KEYSTORE_BASE64` (il file `.jks` in base64), `KEYSTORE_PASSWORD`,
`KEY_ALIAS` e `KEY_PASSWORD`. Senza segreti l'APK viene firmato con una chiave di debug diversa a ogni build.
