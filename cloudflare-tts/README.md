# JARVIS Azure TTS proxy

The Azure Speech key stays in Cloudflare Worker secrets. Never put
`AZURE_SPEECH_KEY` in Android code, Gradle BuildConfig, or the APK.

## Deploy

Install Wrangler and authenticate with Cloudflare, then run:

```sh
cd cloudflare-tts
npx wrangler secret put AZURE_SPEECH_KEY
npx wrangler secret put AZURE_SPEECH_REGION
npx wrangler deploy
```

For `AZURE_SPEECH_REGION`, enter the region shown on your Azure Speech
resource (for example, `eastus`). The Speech resource must have Turkish voices enabled.

The deployment prints a URL similar to
`https://jarvis-azure-tts.<your-account>.workers.dev`.

## Configure Android

Add this to the project's local, untracked `local.properties` file:

```properties
AZURE_TTS_PROXY_URL=https://jarvis-azure-tts.<your-account>.workers.dev
```

For GitHub Actions, create a repository variable named
`AZURE_TTS_PROXY_URL` and pass it into the Gradle build environment.
This URL is public; the Azure subscription key remains in Worker secrets.

## Voices

- Blue JARVIS: Turkish male Aydın Neural HD 2.1, serious style.
- Red ULTRON: Turkish male Ahmet Neural, slower/lower prosody.

These are licensed synthetic alternatives, not copies of film actors. If the
Worker is unavailable, the app falls back to the phone's installed TTS voice.
Cloud speech requires an internet connection.
