# GitTally

GitTally is an Android app that tracks the download counts of every public repository of the GitHub accounts you follow.

- Add a GitHub username to track all its public repositories.
- See total downloads, total stars, repository count and tracked accounts on the Overview tab.
- Search, sort and filter repositories on the Repos tab.
- Open a repository to see its releases, each asset and its download count.
- Add an optional GitHub personal access token in Settings to raise the GitHub API limit from 60 to 5,000 requests per hour.

## UI and reuse from BonkiGram

The UI/UX is reused from [SwitchToWork/BonkiGram](https://github.com/SwitchToWork/BonkiGram) (GPL-3.0):

- `Color.kt` is BonkiGram's generated Material 3 Expressive color scheme table (BonkiGram theme, `#2563EB` seed).
- `google_sans_flex.ttf` is BonkiGram's font asset.
- `BonkiGramSpacing.kt` and `BonkiGramSizes.kt` are BonkiGram's spacing and layout size tokens.
- The type scale, shape scale, category colors, cards, header, floating pill navigation bar, rows, chips, switches and empty states follow BonkiGram's design system and components.

Mockups: [docs/mockup.png](docs/mockup.png). Individual screens are in `docs/s-*.png`.

## Build

```shell
./gradlew :app:assembleDebug
```

The debug APK is at `app/build/outputs/apk/debug/app-debug.apk`.

The GitHub Actions workflow `.github/workflows/android.yml` builds the debug APK on pushes to `feat/gittally-app`, uploads it as an artifact and commits it to `apk/gittally-debug.apk` on the same branch.

## Data

Data comes from the public GitHub REST API (`api.github.com`). Downloads are the sum of `download_count` over every release asset of a repository. The token, tracked logins and settings stay on the phone in SharedPreferences.

## License

GPL-3.0, because it reuses BonkiGram's GPL-3.0 code and assets. See `LICENSE`.
