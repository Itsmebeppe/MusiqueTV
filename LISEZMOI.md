# Musique TV (version 0.1)

Application de musique gratuite et légale pour Android TV.

## Ce qu'elle fait
- **Radios** : des milliers de radios internet (annuaire Radio Browser). Par défaut : les radios françaises les plus écoutées.
- **Jamendo** : musique libre (Creative Commons). Il faut une clé gratuite (voir plus bas).
- **Internet Archive** : albums libres de la collection « netlabels ». Clique sur un album pour voir ses morceaux.
- **Mes fichiers** : la musique déjà sur la TV ou sur une clé USB.
- Recherche dans chaque source, barre de lecture en bas, touches Lecture/Pause de la télécommande.

## Obtenir le fichier APK
**Option A (sans rien installer)** : mettre ce dossier sur GitHub. Le fichier `.github/workflows/build-apk.yml`
fabrique l'APK tout seul. Il se télécharge dans l'onglet *Actions* > dernier passage > *Artifacts*.

**Option B** : installer Android Studio (gratuit), *File > Open* ce dossier, puis *Build > Build APK(s)*.

## Installer l'APK sur la TV
1. Sur la TV : *Paramètres > Préférences de l'appareil > À propos*, appuyer 7 fois sur *Build* pour activer le mode développeur.
2. Le plus simple : installer l'appli **Downloader** (Play Store de la TV), autoriser les « sources inconnues »
   pour elle, puis y coller le lien de téléchargement de l'APK.
3. Autre façon : mettre l'APK sur une clé USB et l'ouvrir avec un gestionnaire de fichiers sur la TV.

## Clé Jamendo (facultatif)
1. Créer un compte sur https://devportal.jamendo.com et créer une application : on obtient un *Client ID*.
2. Option B : ajouter la ligne `JAMENDO_CLIENT_ID=ton_id` dans le fichier `local.properties`.
   Option A : dans GitHub, *Settings > Secrets and variables > Actions*, créer un secret `JAMENDO_CLIENT_ID`.

## Pas encore fait (prochaines étapes)
- La musique s'arrête quand on quitte l'appli (lecture en arrière-plan à ajouter).
- Spotify (officiel, compte Premium nécessaire) : à ajouter dans une version suivante.
- Favoris, historique.
