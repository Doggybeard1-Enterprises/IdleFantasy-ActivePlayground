# Google Play Developer Console Submission Checklist
**App Name:** `IdleFantasy-ActivePlayground`  
**Package Name:** `com.aistudio.idlefantasy.xkqtrm`  
**Updated Version:** `versionName = "1.2.0"` | `versionCode = 3`  
**Support Contact:** `work.ryan.wright@gmail.com`

---

## 1. Let us know about the content of your app

### A. Set privacy policy
- **Hosted HTML Ready:** `docs/privacy-policy.html` (also viewable in-app under **Guild -> Privacy Policy, Data Safety & Info**).
- **Quick Hosting (2 minutes, free HTTPS):**
  1. Push this repository to GitHub (or upload the `docs/` folder to GitHub Pages / Cloudflare Pages / Netlify Drop).
  2. Enable **GitHub Pages** from `main` branch `/docs` folder.
  3. Paste the resulting HTTPS URL into Play Console:  
     `https://<your-github-username>.github.io/<repo-name>/privacy-policy.html`

### B. Sign in details
- **Does your app require sign-in or access restrictions?** -> **No** (`All functionality is available without special access` — the entire RPG runs offline using local Room SQLite storage).

### C. Ads
- **Does your app contain ads?** -> **No, my app does not contain ads.** (No ad SDKs are included; compliant with the Google Play Creator Program).

### D. Content rating (IARC Questionnaire)
- **Category:** **Game** -> **Role-Playing / Strategy**
- **Questionnaire Answers:**
  - Violence (Fantasy/cartoon mild combat, HP bars, sword parries, no blood/gore): **Yes — Mild / Implied Fantasy Violence** (or **No** if non-graphic stylized UI)
  - Fear / Horror: **No**
  - Sexuality / Nudity: **No**
  - Simulated Gambling: **No**
  - Profanity / Crude Humor: **No**
  - Controlled Substances (Alcohol/Tobacco/Drugs): **No**
  - User Interaction (chat, multiplayer, UGC sharing): **No**
  - Shares User Location: **No**
  - Digital Purchases / In-App Purchases: **No**
- **Expected Rating:** **Everyone 10+ (ESRB) / PEGI 7** (well within the PG-13 Creator Program ceiling).

### E. Target audience
- **Target Age Group:** Select **18 and over** ONLY.
  > **Important (Creator Program Compliance):** Do **not** select ages under 18 or "Designed for Families". All Google Play Creator Program apps must target **18+**.

### F. Data safety
- **Does your app collect or share any of the required user data types?** -> **No**
  - All game saves (`queued_sessions`, `player_profile`, `skill_progress`, `inventory_items`) are stored **100% locally on-device** using Room SQLite.
  - Zero network permissions (`INTERNET` is not declared in `AndroidManifest.xml`), zero analytics SDKs, zero third-party data sharing.
  - `POST_NOTIFICATIONS` is optional and used strictly for local `AlarmManager` completion alerts.

### G. Government apps
- **Is this a government app?** -> **No**

### H. Financial features
- **Does your app provide any financial features?** -> **No** (`My app doesn't provide any financial features`). Virtual in-game Gold has no real-world value.

### I. Health
- **Does your app provide any health or medical features?** -> **No** (`My app doesn't provide any health features`).

---

## 2. Manage how your app is organized and presented

### A. Select an app category and provide contact details
- **App or game:** **Game**
- **Category:** **Role Playing** (or **Simulation**)
- **Tags (optional):** `Idle`, `RPG`, `Single player`, `Offline`
- **Email address:** `work.ryan.wright@gmail.com`
- **Website (optional):** Your hosted `docs/index.html` URL once published
- **External marketing:** Optional (uncheck if Creator Track private distribution)

### B. Set up your store listing
- **App name (28/30 chars):**
  ```text
  IdleFantasy-ActivePlayground
  ```
- **Short description (78/80 chars):**
  ```text
  Idle RPG with Queue Master slots & a 60fps Active Assist combat/skill engine!
  ```
- **Full description:**
  ```text
  IdleFantasy-ActivePlayground pairs classic idle RPG progression with an interactive 60fps Active Assist Engine—so you always have exciting gameplay even when every queue slot is full.

  KEY FEATURES:
  • Queue Master Pipeline: Queue Gathering, Crafting, Dungeons, Raid Bosses, and Elder Isle activities (3 base slots, expandable up to 6 in your Guildhall).
  • Inn Workers Auto-Queue: Hire Inn Workers to automatically keep your favorite skills running while you're away.
  • Active Combat Assist: Jump into running dungeons and raids for telegraphed shield parries (saving equipped Silver Trout food), glowing weak-point critical strikes, and 3 manual abilities (Power Strike, Arcane Surge, Guild Rally).
  • Active Skilling & Rhythm Forge: Hit 60fps sweet-spot timing bars and glowing resource nodes for instant action ticks, 2.5x Speed Surges, and crafting ingredient preservation procs.
  • Focus Gauge & Assist Fever: Build your Focus meter to trigger 25-second Assist Fever bursts for accelerated progress and bonus drop rolls.
  • Elder Isle & Ironman Parity: Explore the Elder Isle with an isolated XP pool, or toggle Ironman Parity Mode for speed-only Active Assist mastery.
  • Transparent Collect Summaries: Every completed session breaks down Base Idle Loot & XP side-by-side against your Active Assist Bonus.
  ```

### C. Store Listing Graphics (Pre-Generated in `play_store_assets/`)
- **App Icon (512 x 512 PNG):** `play_store_assets/app_icon_512x512.png`
- **Feature Graphic (1024 x 500 PNG):** `play_store_assets/feature_graphic_1024x500.png`
- **Phone Screenshots (5 ready in `play_store_assets/`):**
  1. `play_store_assets/screenshot_1_arena_combat.png` — Arena & Active Combat Assist
  2. `play_store_assets/screenshot_2_activities_queue.png` — Guild Activities & Queue Browser
  3. `play_store_assets/screenshot_3_guild_upgrades.png` — Guild Upgrades & Ironman Parity
  4. `play_store_assets/screenshot_4_skills_privacy.png` — Mainland/Elder Isle Skills & Privacy Card
  5. `play_store_assets/screenshot_5_guild_vault.png` — Guild Vault & Inventory Management

---

## 3. App Bundle (`.aab`) & Re-Publishing
- `versionCode` has been updated from `2` -> **`3`**, and `versionName` from `"1.1.0"` -> **`"1.2.0"`**.
- Export your signed release `.aab` directly via **AI Studio Settings -> Generate AAB** (or `app/build/outputs/bundle/debug/app-debug.aab` for local debug bundle verification), then upload it to **Closed testing** / **Internal testing** in Google Play Console.
- **Release Notes (`1.2.0`):**
  ```text
  • Added in-app Privacy Policy, Data Safety disclosures, and app version info under the Guild tab.
  • Synced app title and updated to v1.2.0 (build 3) for Google Play testing and release.
  • Polished Active Assist Canvas, Queue Master pipeline, and Collect Summary breakdown.
  ```
