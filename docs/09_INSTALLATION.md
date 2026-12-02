# 09. Installation complète : vrai projet Firebase, notifications, version signée

> Pour lancer l'application sans rien configurer (émulateur Firebase local et comptes de démonstration), voir le [README](../README.md).
> Tout ce qui suit reste gratuit : plan Firebase Spark, Cloudflare Workers Free.

## Passer au vrai projet Firebase (à faire par vous, gratuit)

1. https://console.firebase.google.com → « Ajouter un projet » → **rester sur le plan Spark** (ne jamais passer en Blaze).
2. Ajouter une application Android, package **`com.safework.app`**, télécharger `google-services.json` dans `app/` (il est ignoré par Git).
3. **Authentication** → activer « E-mail/Mot de passe ». **Firestore** → créer la base (mode production, région `eur3`).
4. Publier les règles : `cd tests-regles; npx firebase login; npx firebase deploy --only firestore:rules --project <id-du-projet>`.
5. **Firebase AI Logic** → « Commencer » → fournisseur **Gemini Developer API** (niveau gratuit). C'est ce qui active les vraies suggestions de l'IA.
6. Recompiler : avec `google-services.json`, l'app utilise le vrai projet (l'émulateur n'est plus utilisé).

## Notifications push (Cloudflare Worker, gratuit)

1. Compte gratuit sur https://dash.cloudflare.com/sign-up (sans carte).
2. Console Firebase → Paramètres du projet → Comptes de service → « Générer une nouvelle clé privée » (fichier JSON, **à ne jamais mettre dans Git**).
3. Dans `worker/` :

```powershell
npx wrangler login
```
```powershell
npx wrangler kv namespace create CACHE
```

   Coller l'identifiant obtenu et l'id du projet Firebase dans `wrangler.toml`, puis :

```powershell
npx wrangler secret put FIREBASE_SERVICE_ACCOUNT
```
```powershell
npm run deployer
```

4. Mettre l'adresse du Worker dans `gradle.properties` : `safework.workerUrl=https://safework-notifications.<vous>.workers.dev`, puis recompiler.

Sans Worker, les notifications in-app (cloche, écran Notifications) fonctionnent quand même.

## Release (APK signé)

La clé de signature se crée **vous-mêmes** (elle ne doit jamais être dans Git) :

```powershell
keytool -genkeypair -v -keystore safework-release.jks -keyalg RSA -keysize 2048 -validity 10000 -alias safework
```

Ensuite : `keystore.properties` (ignoré par Git) + `signingConfigs` dans `app/build.gradle.kts`, puis `.\gradlew assembleRelease`.
