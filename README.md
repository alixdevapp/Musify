# Musify

Lecteur de musique pour Android et Android TV, pour un usage familial.

Musify est une version modifiée de [Spotishit](https://github.com/obeliskbots/spotishit) 2.3.0, faite à partir du
31 décembre 2026. Le nom, le logo, les couleurs et l'identifiant de l'application ont changé. Le code reste sous
licence [AGPL-3.0](LICENSE) ; ses auteurs gardent leurs droits, cités dans [NOTICE.md](NOTICE.md) et
[licenses](licenses). Toute personne qui reçoit l'application peut en demander le code.

La présentation d'origine, avec toutes les fonctions, est dans
[docs/spotishit/README.md](docs/spotishit/README.md).

## Compiler

Il faut le JDK 21 et le SDK Android (`platforms;android-36`, `build-tools;36.0.0`).

```bash
cd android
./gradlew :app:phone        # téléphone, écrit dans out-share/
./gradlew testLocal         # tests
```

La clé de signature `tools/signing/musify-update.keystore` n'est pas dans le dépôt. Sans elle, l'APK est signé avec
une clé de test et ne peut pas mettre à jour une version déjà installée.

## Reprendre une nouvelle version de Spotishit

Fusionner la nouvelle version, puis lancer depuis `android/` :

```bash
python tools/brand/rename_app.py   # remplace le nom, sauf dans les mentions légales et ce qu'utilisent les extensions
python tools/brand/make_icons.py   # redessine les icônes
```
