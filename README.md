# PawsMap – Community Stray Animal Map
ICT602 Mobile Technology – Group Assignment 2026 · Group **RCS2515B**

Android app (Java) + PHP/MySQL server. Users see stray-animal reports on a Google Map and add their own at their current GPS location. Categories: **Needs Help**, **Feeding Spot**, **Up for Adoption**.

## Structure
| Folder | Contents |
|---|---|
| `app/` | Android source (package `com.pawsmap.app`) |
| `server/` | PHP API, report listing page, `schema.sql` |

## Secrets – never commit these
| Secret | Where it lives | In git? |
|---|---|---|
| Google Maps API key | `local.properties` → `MAPS_API_KEY=...` | No (gitignored) |
| DB password | `server/config.php` (copy of `config.sample.php`) | No (gitignored) |

## Android setup
1. Open the project root in Android Studio (or copy `app/` files into a new *Empty Views Activity* project, package `com.pawsmap.app`).
2. Add to `local.properties`: `MAPS_API_KEY=your_key`
3. In `app/build.gradle(.kts)` → `android { defaultConfig { ... } }` add:
```kotlin
val props = java.util.Properties()
val lp = rootProject.file("local.properties")
if (lp.exists()) lp.inputStream().use { props.load(it) }
manifestPlaceholders["MAPS_API_KEY"] = props.getProperty("MAPS_API_KEY", "")
```
   and dependencies:
```kotlin
implementation("com.google.android.gms:play-services-maps:19.2.0")
implementation("com.google.android.gms:play-services-location:21.3.0")
implementation("com.google.android.material:material:1.12.0")
```
4. Set the server address in `res/values/server_config.xml` (or in-app: ⋮ menu → Server address).
5. Fill in names/numbers in `strings.xml` (About page) and your GitHub URL (`app_url`).

Emulator: ⋯ → Location → set a point (e.g. Arau, Perlis) so reports have GPS.

## Server setup
1. Create a MySQL database, run `server/schema.sql` (optional: `seed_sample.sql`, delete before demo).
2. Copy `server/config.sample.php` → `server/config.php`, fill in DB details.
3. Upload `server/` to the host. Open `/index.php` to see all reports.

### Hosting warning
Free hosts based on iFastNet (InfinityFree, Byet, TinkerHost) show a JavaScript "security check" to non-browser clients, so the app's API calls get HTML instead of JSON. Options: XAMPP on a laptop + `cloudflared tunnel --url http://localhost:80`; a paid host; or Docker on Render with an external MySQL.

## API
| Endpoint | Method | Purpose |
|---|---|---|
| `/api/get_reports.php` | GET | `?category=&limit=` → `{success,count,reports[]}` |
| `/api/add_report.php` | POST (form) | `username, category, description, latitude, longitude, location_name, device_info` → `201 {success,id}` or `400 {errors}` |

Input is validated and sanitised (whitelisted category, length/range checks, `strip_tags`, prepared statements, escaped output). User-Agent and server time are recorded automatically.

## Team
| Member | Student no. | Role |
|---|---|---|
| Yusrin Rafiq bin Yuslizan | 2025243804 | TBD |
| | | |
| | | |

© 2026 PawsMap developers (Group RCS2515B).
