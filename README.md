<img src="media/icon.png" width="96" alt="LinkAce Tools: Mobile Browser icon">

# LinkAce Tools: Mobile Browser

*A production of The Ministry of Digital Affairs*

An Android companion for [LinkAce](https://www.linkace.org), the self-hosted bookmark manager. It's the phone-side sibling of the LinkAce Tools Firefox extensions ([Sidebar Browser](https://github.com/PK-Fat/LinkAceTools-SidebarBrowser) and Bookmark Button).

## What it does

**Browse your bookmarks**
- Switch between **Lists** and **Tags**, just like the Sidebar Browser.
- Tap a list or tag to see its links. Each link shows its title and website, and in the Lists tab, its tags.
- Tap a link to open it in your browser.
- **No List** and **No Tag** collect everything that isn't filed anywhere yet.
- Tap the LinkAce logo to open your LinkAce in the browser.

**Save links from anywhere**
- Share a link from any app, or select text containing a link, and pick **Save to LinkAce**. A small popup opens over the app you're in.
- **Predictive Lists and Tags:** start typing and your existing names are suggested. Pick one, or type a new name and press comma or Done. LinkAce creates new lists and tags for you.
- Leave the title blank and LinkAce fetches it from the page.
- **Works offline:** if LinkAce can't be reached, the link is queued and saved automatically once you're back online.

## Install

Get the APK from [Releases](https://github.com/PK-Fat/LinkAceTools-MobileBrowser/releases), or add this repo to [Obtainium](https://github.com/ImranR98/Obtainium) for automatic updates:

```
https://github.com/PK-Fat/LinkAceTools-MobileBrowser
```

## Setup

1. Open **LinkAce Tools: Mobile Browser** and tap the gear icon.
2. Enter your LinkAce address (e.g. `https://links.example.com`) and an API token from LinkAce's user settings.
3. Tap **Test connection**, then **Save**.

Your server address and token are stored only on your phone, and they're excluded from Android's cloud backups.

## Building

You don't need Android Studio. GitHub Actions builds the app:

- **Every push to `main`** builds a debug APK. Open the run under the **Actions** tab and download `LinkAceTools-MobileBrowser-debug` at the bottom. Debug builds install as a separate app next to the release version, so uninstall the debug one when you're done testing.
- **Every `v*.*.*` tag** builds a signed release APK and publishes it as a GitHub Release.

To build locally instead, open the folder in Android Studio, or run `./gradlew assembleDebug` with the Android SDK installed.

## Releases

Releases are signed with a key that lives in the repo's secrets and never in the repo itself. Every update must be signed with the **same** key, or Android (and Obtainium) will refuse to install it over the old version.

One-time setup (none of these commands run indefinitely; `keytool` asks a few questions, then exits):

```sh
nix-shell -p jdk17 --run 'keytool -genkeypair -v -keystore linkace-mobile-release.jks -alias linkace-mobile -keyalg RSA -keysize 4096 -validity 36500'
base64 -w0 linkace-mobile-release.jks | gh secret set SIGNING_KEYSTORE_BASE64
gh secret set SIGNING_STORE_PASSWORD
gh secret set SIGNING_KEY_ALIAS --body linkace-mobile
gh secret set SIGNING_KEY_PASSWORD
```

**Back up `linkace-mobile-release.jks` and its password somewhere safe.** If you lose them, you can never ship another update to existing installs.

To release, bump `versionCode` and `versionName` in `app/build.gradle.kts`, commit and push, then tag with the matching version:

```sh
git tag v0.2.0
git push origin v0.2.0
```

## Credits

Inspired by [Hyperlinks Knapsack](https://gitlab.com/ananasowe/hyperlinks-knapsack) by ananasowe, which proved how handy share-to-LinkAce is on Android.

The Android robot in the app icon is reproduced or modified from work created and shared by Google and used according to terms described in the [Creative Commons 3.0 Attribution License](https://creativecommons.org/licenses/by/3.0/).

## License

MIT — see [LICENSE](LICENSE).
