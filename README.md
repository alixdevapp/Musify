# Musify

Lecteur de musique pour Android, pour un usage familial.

Musify est une version modifiée de [Spotishit](https://github.com/obeliskbots/spotishit) 2.3.0, faite à partir du
31 décembre 2026, sous licence [AGPL-3.0](LICENSE). Les auteurs et les changements sont cités dans
[NOTICE.md](NOTICE.md) et [licenses](licenses).

## Installer

L'APK est dans la [dernière version publiée](https://github.com/alixdevapp/Musify/releases/latest). L'application
prévient ensuite des nouvelles versions à chaque démarrage et les installe.

## Compiler

Il faut le JDK 21 et le SDK Android (`platforms;android-36`, `build-tools;36.0.0`).

```bash
cd android
./gradlew :app:phone        # téléphone, écrit dans out-share/
./gradlew testLocal         # tests
```

La clé de signature `tools/signing/musify-update.keystore` n'est pas dans le dépôt. Sans elle, l'APK est signé avec
une clé de test et ne peut pas mettre à jour une version déjà installée.

## Publier une version

1. Augmenter le numéro dans `android/app/src/main/assets/musify-release` et `versionCode` dans
   `android/app/build.gradle.kts`.
2. Compiler l'APK, puis lancer depuis `android/` :
   `python tools/release/update_feed.py ../out-share/musify-phone-arm64.apk`
3. Publier l'APK et `out-share/update.json` dans une version GitHub dont l'étiquette est `v` suivi du numéro.

## Reprendre une nouvelle version du projet d'origine

Fusionner la nouvelle version, puis lancer depuis `android/` :

```bash
python tools/brand/rename_app.py   # remplace le nom, sauf dans les mentions légales et ce qu'utilisent les extensions
python tools/brand/make_icons.py   # redessine les icônes
```

Ces parties ont été retirées exprès et ne doivent pas revenir avec une fusion :

- l'envoi de la liste des extensions installées (`ExtensionCharts.kt`, adresse `/api/extensions/inventory`) et son
  réglage « Count my extensions in Top charts » ; la lecture du classement reste ;
- `StreamSession.java` et `Mp4Cenc.java`, qui prévoyaient d'envoyer un identifiant du téléphone à `k.audiokit.cn` ;
- `GithubNudge.java` et `SupportCard.kt`, les cartes qui invitent à suivre le projet d'origine ;
- `docs/plugins`, `docs/assets` et les guides de contribution du projet d'origine.

Pour vérifier : `git grep -nE 'audiokit|extensions/inventory|noteInstalled|GithubNudge' -- android modules` ne doit
rien trouver.
