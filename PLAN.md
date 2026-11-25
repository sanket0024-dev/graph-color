# City Color — Launch Plan

Source-of-truth checklist for building and shipping City Color to Google Play.
Check items off as they're completed. Last updated: 2026-11-02 (added a "find conflicts" button; versionCode/versionName bumped for the Play Console re-upload).

- Repo: `~/Code/graph-color` (directory name and GitHub remote kept as-is — `git@github.com:sanket0024-dev/graph-color.git` — only the game's name/branding changed; no code exists yet so there was nothing to actually rename in-repo)
- Package: `com.primeacis.citycolor` (follows the `com.primeacis.<game>` pattern used by pipe-rush/Nodeline Rush and knight-circuit; unlike pipe-rush's rename, this one happened before scaffold work started so the package id itself reflects the new name too, no leftover mismatch)
- Skill this project follows: `android-puzzle-game` (`~/.claude/skills/android-puzzle-game/`, source at `~/Code/claude-skills/android-puzzle-game.md`)
- **"City Color" is the chosen name, but not yet trademark/Play-Store-search cleared** — do that check before store submission (§6), same caveat as before the rename.

**Sequencing decision (2026-09-14):** ship v1 to Play Store solo-only, no multiplayer, and with Unity Ads code in place but inactive (`TEST_MODE = true`) — same pattern as Nodeline Rush. Going live with real ads is entirely a §7 post-launch task, gated on the app actually clearing review.

**Rules decision (2026-09-14):** the color palette is always exactly the level's true chromatic number — no slack, ever (earlier draft had allowed "K at or just above" the minimum; that's now settled as always exactly the minimum). Every level tracks **moves** (taps) and **time** to solve, with **best moves** and **best time** persisted separately per level — this is now a v1 requirement, not just a convention borrowed from the skill doc. A "minimize colors used" scoring mode no longer makes sense as a future mode since the palette is always already minimal by construction; removed from backlog. A timed/move-limited mode remains a possible §7b idea, distinct from move/time *tracking*, which is v1.

**Content revision (2026-09-15), at user's request:** two changes after the first on-device build. (1) **All levels unlocked from the start** — the sequential lock/unlock system (§4 originally) was removed entirely, not just disabled; `Levels.isUnlocked()` and `HighScoreManager.hasCompleted()` are deleted, and the 🔒 UI in `LevelSelectScreen` is gone. (2) **Expanded from 18 to 50 levels**, adding a new **Expert** chapter beyond Hard: Easy 6 (5–10 districts), Medium 8 (11–18), Hard 18 (19–36), Expert 18 (37–54) — district count now runs in one continuous line from level 1 to level 50 (`regionCount = id + 4`) rather than resetting per chapter. Verified safe before committing to it: the generator handles up to 60 districts in well under a second per the extended `CityMapGeneratorTest` sweep, and all 50 levels pass both that JUnit suite and an independent Python re-validation (`simulate.py`) — every level from Medium onward lands at the Four-Color-Theorem-capped K=4, confirming district count (not color count) is what actually makes Expert brutal.

**Bug fix (2026-09-15), found via on-device testing:** "moves" was counting every individual tap, so cycling one untouched district through 4-5 colors before settling on one counted as 4-5 moves instead of 1. Fixed the actual definition: a move is now counted once per switch of attention to a *different* district, not once per tap — repeatedly tapping the same district you haven't left yet (deciding on its color) is one move; tapping it again later, after touching a different district in between, is a new move. Fixed in `CityColorGameState.kt` (both `tapRegion` and `applyHint` route through a shared `recordTouch`), mirrored in `simulate.py`'s `GameState`, and covered by a new `CityColorGameStateTest.kt` (6 cases) plus an updated `simulate.py` fuzz check.

**Feature (2026-09-24), at user's request — move numbers + undo:** every colored district now shows a number, and a new ↶ button undoes. Design decided in conversation before building. (1) **Numbering:** a district's number is its 1-based position in touch order (oldest -> newest by last touch), so the numbers are *always exactly 1..N with no gaps*. Touching an already-numbered district moves it to the end and everything after it shifts down — e.g. with 10 colored, recoloring the one numbered 1 makes it 10 and the old 2..10 become 1..9. This is deliberately *not* the same as the HUD "Moves" counter (which keeps counting up); the user chose renumbering over leaving gaps. Cycling one district several times in a row keeps a single number. (2) **Undo:** uncolors the highest-numbered district (the most recently touched), repeatedly, peeling colors off in reverse; it does *not* restore the district's previous color. Undo never changes the moves counter (moves spent stay spent, like knight-circuit's total-moves), so it can't be used to game "fewest moves"; after an undo the next tap on any district counts as a new move. Disabled once the level is won. (3) **Display:** number drawn at the district's centroid, text sized to the district (capped, and skipped when too small to read), black/white chosen by fill luminance; a Settings toggle "Show move numbers" (on by default) turns it off. (4) **Header layout:** with a third button the level title no longer fit centered, so the header is now back | title (truncates with ellipsis) | undo, reset, hint. Implemented in `CityColorGameState.kt` (`touchOrder`, `labels()`, `undo()`), mirrored in `simulate.py`, covered by 9 new cases in `CityColorGameStateTest.kt` (including the recolor-the-first-block scenario) plus new numbering/undo fuzz checks in `simulate.py`.

**Feature (2026-11-02), at user's request — find-conflicts button.** With many districts colored it's hard to spot by eye which two adjacent ones clash, so a new 🔎 button in the game header highlights them: every currently-conflicting district blinks (alternating white fill + thick red border, 4 times over ~2s) and then returns to normal. If there's nothing to find, a "No conflicts" chip flashes next to the HUD stat chips instead. `CityColorGameState.conflictingRegions()` returns the set of colored districts sharing a color with an already-colored neighbor — uncolored districts are never included even if their neighbors clash with each other. The blink itself is a `LaunchedEffect` keyed on an incrementing trigger counter, so mashing the button mid-blink restarts cleanly rather than stacking animations. Disabled once the level is won (there are never conflicts on a won board — `conflictingRegions()` is empty by construction then, same as `checkWin()`). Mirrored in `simulate.py` (`GameState.conflicting_regions()`) with a dedicated `self_check_conflicting_regions()` function, since this isn't part of the per-level fuzz loop — it's a direct port of 6 new `CityColorGameStateTest.kt` cases onto one small synthetic graph, not something that needs checking against all 50 real levels.

**Revision (2026-09-26) — Unity Ads wired up with real IDs, at user's request.** Supersedes the "ads inactive for v1" sequencing decision above *for the code*: `UnityAdsManager` now has the real Game ID `800380904` and placement `BP_Interstitial_Android` (the prefixed ID — this game does not have the classic `Interstitial_Android`, which was what the old placeholder guessed), the SDK is upgraded 4.12.5 -> 4.20.1, and every init/load/show event is logged (and Toasted in debug builds, so a failure says why). Following the updated `integrate-unity-ads` skill: **test mode is derived, not hand-flipped** (`TEST_MODE = BuildConfig.DEBUG` — debug/sideloaded builds get test ads, release builds get real ads), and a **build-time switch** exists: `adsEnabled` in `gradle.properties` (default `true`), override per build with `-PadsEnabled=false`, baked into `BuildConfig.ADS_ENABLED` (verified both ways by reading the generated `BuildConfig.java`). The switch only removes Unity's code paths — the SDK is still in the APK. **Not yet verified: that an ad actually loads and plays** — that needs a device; watch the `Ads:` toasts (`initialized` -> `ad loaded`), then tap Home on the win screen. **Consequences for §6/§7a if the next Play upload ships this build:** the merged manifest contains `AD_ID` (confirmed), so the Advertising ID declaration must be **Yes** (not the "No" written in §6), as must Ads declaration and Data safety, and `privacy-policy-citycolor.html` (currently the live "no ads" version) needs an Advertising section — but per the skill, don't push that until the ads build is actually being uploaded.

---

## 1. Research & setup — ✅ done

- [x] Reviewed `~/Code/Ideas/puzzle-game-ideas.md` — source idea was only a one-line entry ("Map Coloring | Graph coloring | Niche," NP-Hard/Constraint category), no prior detailed rules existed
- [x] Designed the core ruleset from scratch in conversation (documented below, not yet written into a separate design doc):
  - Map-region visual (irregular blob-shaped regions tiling the screen, sharing borders) — not an abstract dots-and-edges graph. Chosen deliberately for a friendlier, more "real puzzle" feel over the mathier abstract-graph look, even though it's the harder engineering path.
  - Under the hood: each region = a graph node, each shared border = a graph edge — standard planar graph coloring.
  - Each level gives a **fixed palette of exactly K colors, where K is always the level's true chromatic number** — no slack, the palette is never more than the minimum required. Player must color every region so no two bordering regions share a color.
  - Input: tap a region to cycle through the K colors in order.
  - Difficulty scales via region/border count and graph structure (since K is always minimal by construction, difficulty can't be tuned via extra color slack — it comes entirely from how many regions/borders there are and how constrained the graph is)
  - Each level tracks **moves** (taps) and **time elapsed** to solve; **best moves** and **best time** are persisted per level and shown in the UI, separately from each other
- [x] Renamed the game from working title "Graph Color" to **City Color** — decided before any scaffold code was written, so package id/branding are consistent from the start (no pipe-rush-style leftover mismatch)
- [x] Reviewed `android-puzzle-game` skill conventions (stack, project structure, theme/ads/high-score patterns, release checklist)
- [x] Reviewed knight-circuit's actual source files directly (not just its PLAN.md) as the scaffold template — it's solo-only like City Color (no `RoomManager`/`LobbyScreen` to strip out, unlike pipe-rush), and confirmed the `keystore.properties` relative-path convention (`storeFile=../<name>-release.jks`, relative to `androidApp/`, resolves correctly via Gradle's `file()`) by checking where knight-circuit's actual `.jks` lives on disk, not just trusting its PLAN.md's prose
- [x] Skipped a separate throw-away geometry prototype and went straight to the real implementation, de-risked differently: wrote the Voronoi generator as plain-Kotlin/JVM-testable code (no Android dependency), then validated it immediately with a JUnit regression test across region counts 3–20 *before* touching any UI code (see §4) — this caught the only real design flaw early (see §4's note on `simulate.py`'s fuzz methodology)

---

## 2. Project scaffold — 🟡 in progress

- [x] `androidApp` Gradle module — Kotlin/Compose, versions matched to knight-circuit's `libs.versions.toml` (AGP 8.13.2, Kotlin 2.0.21, Compose BOM 2024.09.00, `compileSdk`/`targetSdk` 36, `minSdk` 24)
- [x] Package layout per skill: `ads/`, `data/`, `theme/`, `game/`, `ui/` under `com.primeacis.citycolor`
- [x] Theme system — `GameTheme` data class + `AppThemes.kt`, 3 themes (Classic, Neon, Light), provided via `CompositionLocal`. Extended beyond the skill's base pattern with a `regionPalette: List<Color>` (4 entries per theme) — the actual district fill colors, indexed by the 0-based color id the game cycles through; 4 is always enough since districts come from a planar map (Four Color Theorem)
- [x] `HighScoreManager` + `ThemeManager` (SharedPreferences) — `HighScoreManager` stores **best moves** and **best time** per level key, independently
- [x] Navigation — Home / Level Select / Settings / Game routes (string routes, solo-only, `game/{levelId}` takes an int arg instead of pipe-rush/knight-circuit's multi-part route)
- [x] Splash screen — reuses the shared Primeacis logo, copied from knight-circuit's copy of it (byte-identical across the Primeacis apps)
- [x] Debug APK **builds** cleanly — `./gradlew :androidApp:assembleDebug` succeeds (`JAVA_HOME` set to Android Studio's bundled JDK 21, since system Java here is JDK 8, matching pipe-rush's build notes). **Not verified on-device** — no emulator or physical device was connected in this environment, so "installs cleanly" and any actual play-testing is still outstanding (see §4's playtest item)

---

## 3. Ads (Unity Ads) — 🟡 wired up, not yet verified on a device

Originally in-but-inactive for v1; superseded by the 2026-09-26 revision at the top — the code now has real IDs. Still needs an on-device check that an ad loads and plays (see below).

- [x] `ads/UnityAdsManager.kt` — interstitial format, same singleton pattern as knight-circuit, shown on win-overlay Home tap
- [x] `UnityAdsManager.init(activity)` called in `MainActivity.onCreate`
- [x] Real Game ID `800380904` and placement `BP_Interstitial_Android`; `TEST_MODE = BuildConfig.DEBUG` (was a placeholder ID with a hand-set `TEST_MODE = true`)
- [x] Unity Ads SDK 4.12.5 -> 4.20.1; `adsEnabled` build switch + `buildConfig = true`; lifecycle logging/Toasts in debug builds
- [ ] **Verify on a device** that `initialized` -> `ad loaded` toasts appear and an ad actually plays when tapping Home on the win screen (loading is not the same as showing). Deprecation warnings on the legacy show/load calls are expected and harmless for now.
- [x] ProGuard: `-keep class com.unity3d.ads.** { *; }`
- [x] Win overlay's Home button calls `UnityAdsManager.showInterstitial` before navigating home — checked this is actually wired (pipe-rush's first pass left it unconnected) by reading the call site directly in `GameScreen.kt`, not just assuming

---

## 4. Core features & content — 🟡 in progress

This is where City Color's engineering differs most from pipe-rush/knight-circuit — the map-region visual requires real geometry, not just a grid or graph layout.

- [x] **Region geometry generator** (`game/CityMapGenerator.kt`) — Voronoi diagram via pairwise half-plane clipping (Sutherland-Hodgman), seeded from a jittered grid (not pure random points — guarantees minimum site separation, avoids degenerate slivers), plus 2 Lloyd-relaxation passes for rounder shapes. Deviated from the original plan in one way: I'd sketched tracking each clipped edge's "owner site" during clipping to derive adjacency directly; actually implemented it more simply — clip every region fully first (no ownership bookkeeping), then detect adjacency afterward by matching shared edge endpoints between every pair of regions' final polygons. This works because both regions clip against the *complete* site set, so a real shared Voronoi border comes out byte-identical (within float tolerance) from both sides — simpler code, same correctness, and it's what's actually implemented.
- [x] **Adjacency graph extraction** — folded into the generator above (`adjacencyFromSharedEdges`), not a separate module
- [x] **Chromatic number solver** (`game/ChromaticSolver.kt`) — backtracking with degree-descending vertex order; also gained a `findColoringExtending` variant not in the original plan, needed so the hint system (below) never contradicts a district the player already placed correctly
- [x] **Level generator** — simpler than planned: a `Level` stores only `(regionCount, seed)` (`game/Level.kt`); the map *and* its color count K are derived at load time via `CityMapGenerator.generate()` + `ChromaticSolver.chromaticNumber()`, always. Nothing about a level is ever hand-baked or could drift out of sync — same seed always reproduces the exact same map and the exact same tight-minimum K.
- [x] `simulate.py` — took a different shape than "mirror the Kotlin logic in Python end-to-end": the *geometry* (Voronoi/Lloyd) stays Kotlin-only (re-implementing computational geometry twice wasn't worth it), while a JUnit test (`CityMapGeneratorTest.kt`) regenerates every shipped level and exports its adjacency graph + claimed K to `levels_export.json`, which `simulate.py` then independently re-validates with a from-scratch Python backtracking solver. **Caught a real bug in the test itself, not the game:** the first version of `simulate.py`'s fuzz check tried to reach a win via pure uniformly-random taps, which is statistically hopeless for an 18-region/4-color graph (13 of 18 levels "failed" this way on the first run). Fixed by having the fuzz check apply a known-valid solution via the actual tap-cycle rule in randomized region order, and assert the win/move-count bookkeeping comes out exactly right — that's the property that actually needed fuzzing. All 50 levels (after the chapter expansion — see the 2026-09-15 content revision) pass both the Kotlin JUnit suite and `python3 simulate.py`, though the Python run now takes noticeably longer on the larger Expert graphs — proving *no* (k-1)-coloring exists is the expensive direction of backtracking search, and pure Python is much slower than the JVM at it.
- [x] Core game state (`game/CityColorGameState.kt`) — adjacency, tap-to-cycle color assignment (`(color + 1) % k`, starting from uncolored), win condition, move counter (counts distinct districts touched, not raw taps — see the 2026-09-15 bug fix above), plus `hint()`/`applyHint()`
- [x] `GameScreen` — `Canvas`-rendered filled polygons per district, ray-casting point-in-polygon hit testing for tap input, HUD stat chips (colors / moves / time). Uses the same plain-Kotlin-state-plus-Compose-observable-mirror pattern as knight-circuit's `TourState`/`GameScreen` specifically to avoid the recomposition bug pipe-rush hit first.
- [x] Win overlay — moves, time, best-of-each with "New best!" callouts; Play Again / Next Level (hidden on the last level) / Home; Home triggers the Unity Ads interstitial
- [x] Level select screen — chapter grouping (Easy/Medium/Hard/Expert by district count), best-moves/best-time shown per row. **No lock/unlock** — see the 2026-09-15 content revision at the top; every level is playable from the start, by design.
- [x] Level pack — **50 levels, 4 chapters** (Easy 6 × 5–10 districts, Medium 8 × 11–18, Hard 18 × 19–36, Expert 18 × 37–54), all independently verified via both the JUnit suite and `simulate.py`. Chromatic numbers land at K=4 for essentially everything Medium-and-up (Four Color Theorem caps it there regardless of district count) — confirms district count, not color count, is what actually drives difficulty, all the way up through Expert's 54-district levels.
- [x] Haptic feedback — fires on every tap (which includes the winning tap itself, so there's no separate "on win" trigger needed)
- [x] Sound effects via `ToneGenerator` (`ui/SoundManager.kt`) — `playTap()`/`playWin()`, no bundled audio
- [x] Hint system (`CityColorGameState.hint()`/`applyHint()`) — tries to *extend* the player's current colors first (so a hint never contradicts a district already placed correctly), only falls back to pointing at a from-scratch mismatch if the player's boxed themselves into an unextendable state; auto-applies like pipe-rush's hint, unlimited/free for v1
- [x] Find-conflicts button (🔎) — see the 2026-11-02 feature note at the top. Blinks every currently-clashing district 4 times; "No conflicts" chip if there's nothing to find
- [x] Reset and undo affordances — an in-round ↺ button resets the whole board (same path as "Play Again"), and a ↶ button undoes (see the 2026-09-24 feature note at the top: uncolors the highest-numbered district each press). Earlier this line said per-move undo was a deliberate scope cut; that's superseded — undo was added at the user's request.
- [x] **Real app icon** — replaced the knight-circuit placeholder with user-supplied artwork (originally `citycolor.jpeg` at repo root, 1024×1024; moved to `art/icon/citycolor.jpeg` — no sibling project keeps original source art in-repo, so this is a new small convention: keep pre-conversion art out of the source tree but still available for reuse, e.g. a future Play Store feature graphic), converted to PNG and installed as both `ic_launcher.png` and `ic_launcher_round.png` in `mipmap-xhdpi`. The source art already has its own rounded-square/background baked in (not a transparent adaptive-icon foreground layer), so it renders as-is rather than being masked by the OS — matches how the other Primeacis apps' launcher icons work (no adaptive icon XML in this project either).
- [x] Splash — shared Primeacis logo, intentional (not a placeholder)
- [ ] **Full on-device playtest pass** — not done. No emulator or physical device was connected in this environment; `./gradlew :androidApp:assembleDebug` and `bundleRelease` both succeed and R8/minify pass cleanly, but nobody has actually tapped through the app on a screen yet. Do this before submitting to Play Console.

---

## 5. Release engineering — ✅ done

- [x] Generated release keystore — `citycolor-release.jks` at repo root (confirmed gitignored — `git status` shows it untracked/ignored, not staged), alias `citycolor`, RSA 2048, 10,000-day validity, fresh random 32-char password, never reused from another Primeacis app's keystore
- [x] `keystore.properties` filled in locally (gitignored) — `storeFile=../citycolor-release.jks`, confirmed this resolves correctly the same way knight-circuit's does (checked where knight-circuit's actual `.jks` lives on disk, not just its properties file's prose)
- [x] `versionCode` / `versionName` — started at `1` / `1.0.0`; bumped to `2` / `1.1.0` (2026-09-28) after Play Console rejected a re-upload of versionCode 1 ("already been used") — `versionName` bumped too since real content had shipped since the original 1.0.0 (50-level pack, move numbers/undo, working ads), matching knight-circuit's convention for a real update rather than a same-version re-upload
- [x] Signed AAB — `./gradlew :androidApp:bundleRelease` succeeded (R8/minify + resource shrink both pass), output at `androidApp/build/outputs/bundle/release/androidApp-release.aab` (~9.1 MB as of the 50-level pack, up from ~8.1 MB at 18 levels — rebuilt 2026-09-15 to include the level expansion, unlock-all change, and the move-counting fix; this is what actually gets uploaded to Play Console). Keystore verified with `keytool -list`: single `citycolor` entry, fingerprint `63:8B:06:D8:6D:C6:90:FA:FF:7E:E0:C3:D8:51:AE:75:9B:E7:FB:88:3E:07:FC:67:46:16:57:BC:57:EF:CD:12` (SHA-256)
- [x] Also built a signed release **APK** (`./gradlew :androidApp:assembleRelease`, output at `androidApp/build/outputs/apk/release/androidApp-release.apk`, ~6.8 MB) — an AAB can't be installed directly without `bundletool`, so this is the one actually useful for sideloading onto a device to test
- [x] Wrote `privacy-policy-citycolor.html` in `~/Code/primeacis.github.io`, following pipe-rush's no-ads-yet template (matches v1 shipping with Unity Ads inactive)
- [x] Committed + pushed to `primeacis.github.io` (commit `5e9a360`) — live at `https://primeacis.github.io/privacy-policy-citycolor.html`. Updated again in commit `416fd12` (2026-09-28) with the Advertising section once ads actually went into the code — see the 2026-09-26 revision note at the top and §6/§7a below.

---

## 6. Manual steps — Google Play Console (you) — ⬜ pending

- [ ] Do a lightweight trademark/Play-Store-search check on **"City Color"** before creating the listing (no prior art review done yet, unlike Knight's Tour's cleared candidate list)
- [ ] Create the app listing in Play Console
- [ ] Store listing — title, short/long description, screenshots, feature graphic, icon
- [ ] Content rating questionnaire
- [ ] Target audience and content — **13+**, "No" to appeals-to-children (matches pipe-rush's choice, and matches the privacy policy's Children section — confirm before submitting)
- [ ] App content → Ads declaration — **Yes** (changed from the original "No for v1" plan — ads were wired up with real IDs before first submission, see the 2026-09-26 revision note above, so there's no separate "go live later" step; §7a below is superseded)
- [ ] Data safety form — declare the identifiers Unity Ads collects (approximate location, device/personal identifiers including Advertising ID, purchase history, app activity, diagnostics — see the privacy policy's Advertising section for the exact list)
- [ ] Advertising ID declaration — **Yes** (`AD_ID` is confirmed present in the merged manifest)
- [ ] Pricing & distribution — free, target countries
- [ ] Privacy policy URL added
- [ ] Signed AAB uploaded
- [ ] Submitted for review

---

## 7. Post-launch

Nothing here blocks the v1 launch.

### 7a. Go live with Unity Ads — ✅ superseded, folded into pre-launch (§3/§6)

Originally written assuming City Color would ship v1 without ads and add them in a follow-up update, the way pipe-rush/knight-circuit did. That didn't happen — ads were wired up with real IDs before the first Play submission (2026-09-26), so there's no separate "already live, now flip it on" step. Everything below is either done or moved to where it actually belongs pre-launch.

- [x] **[Unity Dashboard, you]** Create a new Unity project entry for City Color, enable Monetization → Platforms → Android, confirm the placement — done, since you provided the real Game ID (`800380904`) and placement (`BP_Interstitial_Android`)
- [x] Replace `GAME_ID` placeholder in `UnityAdsManager.kt` — done. `TEST_MODE` is not hand-flipped at all anymore (`= BuildConfig.DEBUG`, see the revision note) — release builds get real ads automatically
- [ ] Verify ad actually shows on a real device — still open, see §3
- [x] Update `privacy-policy-citycolor.html` with an Advertising section — done, commit `416fd12`, live
- [ ] ~~Play Console flip~~ — moved to §6 directly, since this is the first submission, not a later update

### 7b. Future / nice-to-have (not scheduled)

- [ ] Timed / move-limited mode on top of the base fixed-palette challenge (distinct from v1's move/time *tracking* — this would be a hard limit/challenge mode, not just a stat)
- [ ] Abstract-graph visual as an alternate/unlockable theme, reusing the same adjacency/coloring engine (the geometry was always the harder half — the graph-coloring core is theme-agnostic)
- [ ] Additional map themes (e.g. different region-density presets, color palettes)
- [ ] Firebase multiplayer (deferred from v1 scope on purpose, same as pipe-rush)
- [ ] Analytics integration
