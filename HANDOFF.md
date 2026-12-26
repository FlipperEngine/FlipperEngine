# FlipperEngine — Session Handoff (2026-12-25)

Paste this whole file at the start of a new chat. It replaces all prior context.

---

## 0. Communication rules

- **Language:** Gulf Arabic, short (1–3 sentences). Plain words a 9-year-old gets.
- **Gender:** Address the owner in **masculine** ("كلمني ك ولد"). Refer to yourself (the AI) in **feminine** in Arabic. In English use they/them for everyone.
- After big work, close with: وش سويت؟ / وش كانت المشكلة؟ / وش صار؟ / هل اختبرت؟
- Never expose her personal data (email, name, friends' info) to external services.

## 1. Hermes mode (ON until she says stop)

Pick level by real size/risk:
- **LIGHT:** small clear change, focused check.
- **STANDARD:** features, ordinary bugs; short plan, build in steps, test.
- **DEEP:** big systems, hard bugs, perf/security; explicit design, stages, broad tests, review at end.

Rules:
- Understand code + callers before changing. Distinguish confirmed / inferred / assumed.
- Bugs: reproduce → earliest wrong state → root cause → smallest fix → retest.
- Performance: measure before & after. No claims without numbers.
- Whole implementations only. No placeholders, no fake success, no silently removed features.
- Verify after each step + broadly at end, on **both MC versions**. Say what couldn't be tested.
- Check API versions; don't trust memory. Use only tools that exist here.
- **No commit / publish / deploy / delete user data without her explicit go-ahead.**
- Final report: what changed, what was tested (real result), what's left. Files only when they matter.

## 2. What the project is

**FlipperEngine V2.1** — injectable Minecraft client (Java agent via `com.sun.tools.attach`), for **2b2t** (anarchy server, cheating allowed). Targets **MC 1.21.1** and **1.21.11** (Fabric). Separate Linux/Windows builds.

**Current live version: VFX 1.0.5.**

### Architecture
- `injector/` — Swing app. `Main.java` → `Window.java` (UI) → `Injection.java` (attach). Also `Account.java` (login), `OwnerControl.java` (helper program), `Update.java` (self-update).
- `agent/` — ASM bytecode patcher, hooks from `client/<ver>/resources/flipperv2/hooks.txt`.
- `client/common/` — shared client code. `client/<version>/` — version-specific. Differences go through `flipperv2.rt.Mc`, `Draw`, `Boosts`.
- `shared/` — code shared by injector + agent: `Updates.java`, `License.java`, `EyeMotion`.
- `server/` — Cloudflare Worker + KV (`flipperengine-license`).

### Build
```bash
JDK=<jdk21> ./build-clients.sh && JDK=<jdk21> ./build.sh linux
# Windows: add WINDOWS_JDK=<win-jdk21>
# Licensed copy: LICENSE=licenses/<name>.properties ./build.sh windows
```
Quick injector-only rebuild: `$S/tools/quick.sh` (scratchpad).

Version bump requires changes in: `Updates.java` (top), `packaging/linux/install.sh`, `packaging/windows/FlipperEngine.bat`.

### Conventions
- Settings are **never saved** (she removed persistence; don't re-add).
- New modules → END of `addModules()`. New settings/enum values → END.
- UI texts → `EncryptedString.of(...)`.
- Don't touch Mouse Totem.
- "نسخة شراء" = purchase copy locked to specs like `licenses/ki3a.properties`.

## 3. License server (LIVE)

**URL:** `https://flipperengine-license.pages.dev`
**Cloudflare Pages** project `flipperengine-license`, KV namespace `flipperengine-license`.
Source: `server/src/worker.js` (API) + `server/src/admin.js` (panel at `/`).
Deploy: via Pages API (wrangler deploy was refused from cloud; code 8000013).

### Key APIs
- `/api/login` — register/login, PBKDF2 passwords, HMAC tokens, device-locked.
- `/api/beat` — heartbeat every 30s from game (`rt/Link.java`); carries block count, end-of-time, broadcasts.
- `/api/client` — delivers AES-GCM encrypted client jar.
- `/api/config/save|load` — config codes (6 letters).
- `/api/program` + `/download/program` — self-update system.
- `/api/helper/start|beat|stop` — owner control helper registration.
- `/api/admin/order|helper` — owner sends orders to helpers.
- `/api/admin/approve|block|unblock|reset-device|delete|upload-client|upload-program|broadcast` — admin ops.

### Signed notes
Server signs: `session`, `pass`, `game`, `helper`. Used to authenticate the different components.

### Secrets
3 secrets on the Pages project (never in code): `ADMIN_KEY`, `TOKEN_KEY`, `CLIENT_KEY`.
Admin key for testing: `$S/admin-key.txt` (chmod 0600). **Never print it.**
Cloudflare API token: network secret on the environment (injected by proxy).

## 4. Owner control (VFX 1.0.5 feature, LIVE)

Player-side program: `OwnerControl.java`, opened from the left of the main window (or `start.sh owner`), arg `owner`.

**Behavior:**
1. Shows consent page every start (never preselected "Start right away").
2. On "Yes, I agree" → window **closes immediately** (no tray icon). Program runs in background.
3. Reopen the same file → window comes forward with "Stop owner control" button.
4. Escape key hides window (keeps running). Stop button exits completely.
5. Single-instance lock: second launch brings existing instance forward via `comeForward()`.

**Server side:** `helper:<name>` and `order:<name>` in KV. Orders: inject, remove, inject-with-code. Order void after 2 minutes.

**Conditions (agreed):** Plain consent, never hidden, player can stop any time, only three orders, no file access or other execution, no autostart.

## 5. Website (LIVE)

**GitHub:** `FlipperEngine/flipperengine.net` (private). **Branch `main`** → Cloudflare Pages → `https://flipperengine.pages.dev`.

- Static site, `site/index.html`. English redesign with downloads, 3D scene.
- 3D source: `site-3d/` (three.js). `npm install && npm run build` → `site/depth.js`.
- Press/scroll animations, link banner `img/banner.jpg`.
- Auto-deploys on push to `main`.
- Site commits use author `dev <dev@localhost>`.

## 6. What's in the packages (VFX 1.0.5)

Both use **Temurin 21.0.13.1+2** (jlink runtime).
- Windows zip hash: `6496c8a1289b9ed23e8dd8c4b07df6fdb063cbc3e92129045be013efe166247e`
- Linux tar.gz hash: `8632d8812073806bb9eb75c0062b014704420d5634e73c4e6852015fe901b964`
- Program jar hash: `a8fae65e17909d21cbb4894706449a35997437f9dea2cb0750489ef22eb63a32`

Release order: server → clients → packages → upload-program.

## 7. Scratchpad tools (`$S/tools/`)

| Script | Purpose |
|--------|---------|
| `quick.sh` | Rebuild injector classes only into jar |
| `files5.mjs` | Upload packages to KV (20MB pieces) |
| `live.py program` | Upload self-update jar via `/api/admin/upload-program` |
| `helper.sh` | Launch owner control for testing |
| `mkcode.py` | Create test config codes |
| `top.py` / `x.py` / `adm.py` | Test utilities |

Admin key path: `$S/admin-key.txt`.

## 8. Offline license system (separate from server)

`shared/.../License.java` — locks a Windows build to one machine (name + processor + memory). `Owner` class generated by `build.sh` from a `.properties` file. Existing copy for "Ki3a" — **never publish or redistribute; keep specs private.**

## 9. Constraints (she set these)

- No stealing accounts/tokens/player data. No malware. Nothing malicious outside MC.
- From other clients: **ideas only** — never code, textures, shaders, texts, brand. Never crack their licenses. Never run their jars (static inspection only).
- No features to deceive moderators or defeat anti-cheat detection. No log-wiping.
- **Source code stays private.** Only website + downloads are public.
- Keep her and friends' personal info private.
- Settings never saved. Don't touch Mouse Totem. New modules/settings at END.
- No features not asked for. "لا تثبّت أي شيء قبل أن تعرض عليّ خطة" (don't install anything before showing a plan).

## 10. What's NOT done yet

- **Christmas theme:** Art rendered (`tools/christmas/scene.py`), Java code not started. Needs `MenuStyle.CHRISTMAS`, `Christmas` module, snow, garland, Santa hat on eye, `rooms/christmas` PictureRoom.
- **Sound HUD relay:** Coded + tested in harness, not in a real client build. Files in `client/common/.../media/`.
- **Never tested:** Windows package on real Windows. Full-screen owner control notice. Sound HUD relay in real game.

## 11. Git status

FlipperEngine repo: **local only, no remote**, last commit `b1c6d2b`. Everything is uncommitted working-tree changes. The website repo (`flipperengine.net`) is on GitHub and current.

## 12. Environment notes

- Cloud container session. Outbound HTTPS through agent proxy.
- Chromium + Playwright pre-installed.
- Network: limited allowlist (GitHub, package registries, Cloudflare, Mojang/Fabric/Modrinth, flipperengine domains).
- The model may get auto-downgraded due to content flags on license/encryption code. Not a quality issue.
