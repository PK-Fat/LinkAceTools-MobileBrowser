<img src="media/icon.png" width="96" alt="LinkAce Tools: Mobile Browser icon">

# LinkAce Tools: Mobile Browser

*A production of The Ministry of Digital Affairs*

An Android companion for [LinkAce](https://www.linkace.org), the self-hosted bookmark manager. It's the phone-side sibling of the LinkAce Tools Firefox extensions ([Sidebar Browser](https://github.com/PK-Fat/LinkAceTools-SidebarBrowser) and Bookmark Button).

## What it does (v0.1.0)

- **Save to LinkAce from anywhere.** Share a link from any app, or select text containing a link, and pick **Save to LinkAce**. A small popup opens over the app you're in.
- **Predictive Lists and Tags.** Start typing and your existing lists and tags are suggested. Pick one or type a new name and press comma or Done. LinkAce creates new lists and tags for you.
- **Works offline.** If LinkAce can't be reached, the link is queued and saved automatically once you're back online.
- **Browse your Lists and Tags.** Tap one to open it in LinkAce.

## Setup

1. Install the APK (see Releases, or add this repo to [Obtainium](https://github.com/ImranR98/Obtainium)).
2. Open **LinkAce Tools**, then tap the gear icon.
3. Enter your LinkAce address (e.g. `https://links.example.com`) and an API token from LinkAce's user settings.
4. Tap **Test connection**, then **Save**.

## Building

You don't need Android Studio. GitHub Actions builds the app:

- **Every push to `main`** builds a debug APK. Open the run under the **Actions** tab and download `LinkAceTools-MobileBrowser-debug` at the bottom. Debug builds install as a separate app ("…debug"), next to the release version.
- **Every `v*.*.*` tag** builds a signed release APK and publishes it as a GitHub Release.

To build locally instead, open the folder in Android Studio, or run `./gradlew assembleDebug` with the Android SDK installed.

## Releases

Releases are signed with your own key, which lives in the repo secrets and never in the repo itself. Every update must be signed with the **same** key, or Android (and Obtainium) will refuse to update.

One-time setup (none of these commands run indefinitely; `keytool` asks a few questions, then exits):

```sh
nix-shell -p jdk17 --run 'keytool -genkeypair -v -keystore linkace-mobile-release.jks -alias linkace-mobile -keyalg RSA -keysize 4096 -validity 36500'
base64 -w0 linkace-mobile-release.jks > keystore.b64
gh secret set SIGNING_KEYSTORE_BASE64 < keystore.b64
gh secret set SIGNING_STORE_PASSWORD
gh secret set SIGNING_KEY_ALIAS --body linkace-mobile
gh secret set SIGNING_KEY_PASSWORD
rm keystore.b64
```

**Back up `linkace-mobile-release.jks` and its password somewhere safe.** If you lose them, you can never ship another update to existing installs.

To release, bump `versionCode` and `versionName` in `app/build.gradle.kts`, commit, then:

```sh
git tag v0.1.0
git push origin v0.1.0
```

## Credits

Inspired by [Hyperlinks Knapsack](https://gitlab.com/ananasowe/hyperlinks-knapsack) by ananasowe, which proved how handy share-to-LinkAce is on Android.

The Android robot in the app icon is reproduced or modified from work created and shared by Google and used according to terms described in the [Creative Commons 3.0 Attribution License](https://creativecommons.org/licenses/by/3.0/).

## License

MIT — see [LICENSE](LICENSE).
