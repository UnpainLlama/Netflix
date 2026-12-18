# Screen specification

This document translates the Revision 2 product requirements and the 49-screen reference-set intent into implementable screen behavior. It is the UI worker's primary source of truth.

The reference screenshots establish the visual target. This specification records the known screen hierarchy, interaction rules and content constraints. It is not a claim that every original screenshot has been individually re-inspected in this repository.

## 1. Global UI rules

### Platform and appearance
- Native Android, Kotlin and Jetpack Compose with Material 3.
- Portrait only, dark theme only, predominantly black background.
- Draw edge-to-edge. Apply status-bar and navigation-bar insets to interactive content; background surfaces may draw behind system bars.
- Responsive layouts must use available width constraints. Do not size the UI around a fixed 360 dp device.
- Keep the app's shared top bar, poster card, content row, poster grid, category menu, loading/empty/error states and floating bottom navigation reusable.
- Use stable item keys in lazy lists and grids.
- Use Coil for image loading. Reserve image aspect ratios so content does not jump during loading.
- Preserve tab scroll/state when navigating between Home, Search and My Netflix.

### Content integrity
- TMDB is the only live metadata source.
- Only display metadata actually returned by TMDB. A missing field stays absent; do not invent a year, rating, certification, duration, cast member, creator, genre, trailer or synopsis.
- Hide optional sections when there is no valid content, rather than showing fabricated placeholders.
- Do not add Netflix-exclusive editorial sections or marketing labels that TMDB cannot supply.
- Generic image/avatar placeholders are permitted where profile artwork is not yet available.

### Explicitly excluded UI/content
Do not add:
- Netflix wordmark on movie or TV detail pages.
- Recently Added, New Episode, Watch Now, Leaving Soon, Coming Soon, New Season, Spatial Audio, AD, subtitle icons, progress bars, mute icons or Available for Download labels.
- Continue Watching, Because You Watched, Downloads For You, Trailers Watched, Recently Watched, Behind the Scenes, Discover More or other history/personalization rows unsupported by this app.
- Friends Holiday Episodes, Bite-Sized Holidays, Get Cozy By the Fire, Holiday Break Movie Marathons, Episodes Worth Unwrapping or other editorial Netflix-only collections.
- Clips as a bottom navigation destination.
- Microphone permission or speech-recognition behavior for the search microphone icon.
- In-app video playback, player surfaces, ExoPlayer, DRM or streaming controls.

## 2. Screen inventory and flow

| ID | Screen / surface | Entry / exit |
|---|---|---|
| S01 | Android launch splash | OS launch -> S02 |
| S02 | Profile picker | S01 or profile-sheet switch -> S03 |
| S03 | Selected-profile loading | S02 -> S04; maximum wait 3 seconds |
| S04 | Home | Main bottom navigation; entry from S03 |
| S05 | Shows browse | Home category/chip -> S04 or detail |
| S06 | Movies browse | Home category/chip -> S04 or detail |
| S07 | Holiday Wonderland | Home Holidays chip -> S04 or detail |
| S08 | Movie details | Any media card/search result/recommendation |
| S09 | TV details | Any media card/search result/recommendation |
| S10 | TV season/episode content | TV details season selector |
| S11 | Search empty/recommendations | Main bottom navigation |
| S12 | Search results | Search input, query length >= 2 |
| S13 | My Netflix | Main bottom navigation |
| S14 | Profile action sheet | Profile avatar/control in My Netflix |
| S15 | App Settings | Profile sheet -> App Settings |
| S16 | TMDB credentials/configuration | Settings section |
| S17 | Database information placeholder | Settings section |
| S18 | Category selector overlay | Shows/Movies browse |
| S19 | TV season selector overlay | TV details |

The rows above are screen/surface types, not a replacement for the original screenshot numbering. Where the reference set shows a variant of one of these surfaces, implement it as state/layout within the corresponding feature rather than a duplicate route unless the interaction materially differs.

## 3. S01 — Launch splash

- Use Android SplashScreen API.
- Plain black surface; no logo, wordmark or custom loading animation.
- Transition to the profile picker.
- Keep launch startup independent of TMDB credentials; first-run credential configuration must not prevent showing the profile picker.

## 4. S02 — Profile picker

### Layout
- Dark cinematic background using a trending TMDB TV backdrop image with a dark gradient overlay.
- Heading: “Who's watching?”
- Five profile tiles supplied by the profile repository; do not hardcode personal names.
- An Edit tile/entry is shown as in the reference. Its management action can remain inert until Slice 16.
- Avatar artwork may use neutral placeholders until the profile source supplies avatar artwork.
- Responsive grid: adapt tile width and columns to available width. Do not reserve fixed-width spacer columns that can overflow small screens.

### Behavior
- Selecting a profile calls `ProfileRepository.selectProfile(profileId)`, then navigates to S03.
- Edit is visual-only until profile management is implemented.
- No sign-in or account selection flow.

## 5. S03 — Selected-profile loading

- Black background.
- Selected avatar centered, with a red circular arc/progress treatment around it.
- Do not show a second unrelated progress indicator below the avatar.
- Wait for the Home hero and first content row to become render-ready.
- Hard timeout: 3 seconds maximum, then continue even if the data source has failed or no credentials have been configured.
- On timeout with unavailable data, Home must render its credential-required or retryable error state; it must not stay on the loading surface indefinitely.
- The readiness event must be a real Home/catalog readiness signal, not a fixed animation delay.

## 6. Main application shell — S04–S13

### Top bar
- Red N brand mark, “Netflix” title and downloads/notifications icons.
- Downloads and notifications are visual-only actions for this scope.
- Top bar must respect status-bar insets.
- Do not add extra top-bar destinations that are not shown in the reference.

### Bottom navigation
- Floating rounded translucent pill.
- Exactly three destinations: Home, Search and My Netflix.
- No Clips tab.
- Selected state follows the active navigation destination, including detail pages opened from Search or My Netflix.
- Switching tabs saves and restores that tab's navigation/scroll state.
- Bottom pill must respect navigation-bar insets.

### Profile entry
- The profile control on My Netflix opens S14, not directly S02.
- Profile switching from S14 returns through S02/S03.

## 7. S04 — Home

### Header and chips
- Top bar as defined above.
- Horizontal chips: Holidays, Shows and Movies.
- Grid control is visual-only if shown in the reference.
- Do not display a clipped fourth chip.

### Hero
- Hero content sourced from `/trending/tv/week`.
- Use a rounded poster/hero art card, with backdrop preferred when available and poster as fallback.
- Title and a genre-based tagline; display at most three genres.
- Play and My List are inert in the initial Home hero as specified. Do not claim playback or silently create a watchlist mutation from these controls.
- Hero content must remain data-driven. Do not author a fixed show title, genre or synopsis.

### Rows
- Row definitions belong to `domain/catalog/RowCatalog.kt` and are data-driven.
- Retain screenshot row labels where required, but build row contents from TMDB discover/trending/genre/keyword data.
- Include region/language, vote average plus vote count, popularity/trending, freshness, runtime, era and keyword mappings only where relevant.
- Skip a keyword row if the keyword cannot be resolved or produces no meaningful results.
- Avoid hardcoded franchise/episode selections.
- Load rows when they approach the viewport; do not eagerly fetch every row.

## 8. S05/S06 — Shows and Movies browse

These are two modes of one data-driven browse experience.

### Initial modes
- Shows hero: `/tv/popular`.
- Movies hero: `/trending/movie/week`.
- Share the hero and row/grid components; differ by media type, metadata and category mappings.

### Category interaction
- The category menu opens as a dark popup/overlay with scrim, matching the supplied reference behavior.
- Visible categories, in the product vocabulary:
  - Action
  - Anime
  - Asian
  - Award-Winning
  - British
  - Classics
  - Comedies
  - Crime
  - Documentaries
  - Dramas
  - European
  - Fantasy
  - Holidays
  - Hollywood
  - Horror
  - Independent
  - Kids
  - Reality & Talk
- “Available for Download” is excluded.
- Categories map to TMDB genre IDs, country/origin, language, keyword, certification/rating filters or combinations thereof.
- Do not add categories absent from the visible reference list.
- When a category is selected, update the selected chip and replace the row catalog with a three-column poster grid.
- Keep selected category in screen state and restore it when the user returns to the tab.
- If no valid filter mapping/results exist, show a truthful empty state. Do not return unrelated content to fill the grid.

## 9. S07 — Holidays / Holiday Wonderland

- Static TMDB backdrop image; no background video.
- Title: “Holiday Wonderland”.
- Short descriptive blurb only where supplied/approved by the screen specification. Do not invent TMDB metadata.
- Holiday rows are built from resolved Christmas/holiday TMDB keywords and appropriate discover filters.
- Skip hand-picked episode/franchise rows and all excluded editorial collections listed in section 1.
- Omit a row if no keyword or results can support it.

## 10. S08 — Movie details

### Main content
- Full-width backdrop image; fallback to poster only when no backdrop exists.
- Title, release year, certification if the selected region's TMDB release-date data supplies one, and runtime.
- Do not show a NETFLIX wordmark.
- Play and Download controls are inert; there is no playback/download implementation.
- Overview supports expand/collapse.
- Show first three cast names from movie credits.
- Show director from credits where `crew.job == "Director"`; hide if absent.
- My List writes a local `WatchlistEntity`.
- Rate changes only local pressed/selected UI state; no TMDB rating account call.
- Share opens Android share sheet with the TMDB page URL.
- More Like This uses recommendations, falling back to similar when recommendations are empty.
- Three-column poster grid for More Like This.

### Trailers & More
- Show at most three TMDB YouTube trailer entries.
- Use the TMDB backdrop as thumbnail.
- Tapping opens the YouTube URL externally; do not play video in-app.
- Hide the tab entirely when no valid trailer exists.

## 11. S09/S10 — TV details and episodes

### Main content
- Full-width backdrop; title, year, certification if available for selected region, seasons count.
- Play and Download S1:E1 controls are inert.
- Overview supports expand/collapse.
- First three cast names from aggregate credits.
- Creator from `created_by`; hide if absent.
- My List writes a local `WatchlistEntity`.
- Rate changes local pressed/selected UI state only.
- Share opens Android share sheet with the TMDB page URL.
- Tabs: Episodes and More Like This.
- More Like This uses recommendations first, similar fallback second, and a three-column grid.

### Season selector and episode list
- Season selector overlay uses a dark overlay/popup treatment.
- Exclude season 0 (specials) from the selector.
- Episodes come from `/tv/{series_id}/season/{season_number}`.
- Episode card uses still image, episode title, runtime and overview when supplied.
- Episode Play/Download controls are inert.
- Missing runtime/still/overview must not be replaced with invented data.

## 12. S11/S12 — Search

### Empty query
- Search title, input and clear control.
- Microphone icon is visual-only; request no microphone permission.
- Recommended content uses `/trending/all/day`.
- People are filtered out of the initial recommended media list.
- Results rows use 16:9 backdrops where available and navigate to movie or TV details.

### Active query
- Do not search before two characters are entered.
- Debounce by 300 ms.
- Cancel the previous request when the query changes.
- Use `/search/multi`; filter people out of media result grid.
- Results render in a three-column poster grid.
- Empty, loading and error states must be explicit.
- Search and More Like This are the only product screens that use Paging 3.

## 13. S13 — My Netflix

- Profile header and profile-switch entry.
- Downloads card with static empty-state copy; no local video downloads.
- Add to My List card with a Browse button that navigates to Home.
- Omit Continue Watching, Trailers Watched, Recently Watched, Behind the Scenes and Discover More.
- Watchlist content must come from Room, not hardcoded sample titles.

## 14. S14 — Profile action sheet

Open from the profile control on My Netflix.

Required entries:
- Profile switching
- Manage Profiles
- App Settings
- Account
- Help
- Sign Out

Behavior:
- Profile switching navigates to S02/S03.
- Manage Profiles/Edit remains an inert entry until Slice 16.
- App Settings navigates to S15.
- Account, Help and Sign Out are visual-only/inert. Do not create authentication, account or support services.

## 15. S15–S17 — Settings and database information

### App Settings
- TMDB credential configuration.
- Language.
- Region.
- Image quality: Low, Standard, High.
- Database status and table counts.
- Clear image cache.
- Clear HTTP cache.
- Single-line TMDB attribution footer.

### TMDB configuration
- Support either TMDB v3 API key or v4 Read Access Token.
- Allow testing an unsaved credential.
- Store accepted credential securely using Android Keystore AES-GCM; persist ciphertext and IV in DataStore.
- Never log credential values or Authorization headers.
- Credential form should represent missing/invalid credentials explicitly.
- No credential is bundled in the APK.

### Database placeholder
- Display local database status and counts for the declared entities.
- Clearing image/HTTP cache must not clear Room or watchlist data.
- The app has no cloud database.

## 16. Navigation and state contract

- Launch -> Profile picker -> Profile loading -> Home.
- Home -> Holidays, Shows, Movies -> media details.
- Home/Search/My Netflix -> movie/TV details.
- My Netflix -> Profile action sheet -> Settings -> TMDB configuration/database placeholder.
- Details preserve the originating bottom tab selection.
- Tab switching saves/restores the selected tab's state.
- More Like This navigates to another details destination; Back returns to the previous details page.
- Back from detail returns to the same originating screen and scroll position.
- Category menu and season selector are overlays, not top-level bottom tabs.
- Use typed route functions for dynamic IDs and query arguments. Never assemble routes from unescaped user text.

## 17. Screen acceptance checklist

For every screen, verify:
- Correct route and back behavior.
- Correct selected bottom tab.
- Insets do not cover top/bottom controls.
- Content is sourced through the relevant ViewModel/repository.
- Loading, error, empty and credential-required states are distinct.
- Optional TMDB metadata is hidden when absent.
- Images maintain their aspect ratio and have fallback UI.
- Lazy lists/grids use stable keys.
- No excluded labels, invented content or unsupported actions appear.
- Small-width and larger-width devices do not clip/overflow.
