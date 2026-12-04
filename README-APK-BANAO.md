# Liquid Glass Dialer — APK kaise banayein (sabse asaan tareeke)

Ye poora Android project hai — **Kotlin + Jetpack Compose** me likha hua.
Isi folder ko kholo, APK bann jayega. Code me ye sab hai:

- ColorOS 17 jaisa look: liquid glass, aurora wallpaper, bade gol keys, hara call button
- Settings me style switch: **ColorOS 17 / OriginOS 7 / OriginOS 6** (Dialer aur Call UI alag-alag)
- **Button Stretch effect:** key dabane par halka stretch (chaudaai +, unchaai −), chhodte hi spring se wapas — bilkul subtle
- **Floating Hover effect:** buttons halke se upar uthte hain, soft liquid-glass glow ke saath
- Light / Dark / Auto theme, floating glass bottom bar with iOS-style sliding pill
- Haptic feedback (vibration), Recents, Contacts (add + favourite), Incoming Call Demo
- **Saari Permissions:** call karna, contacts, call log, mic, camera, photos,
  notifications, background (battery + foreground service) — app khulte hi
  ek saath mangi jaati hain, aur Settings me har permission ki haalat
  (mili / nahi mili) dikhti hai, wahi se dobara bhi de sakte ho
- **T9 Smart Dial / T9 Calling (NAYA):** Asli T9 wala keypad — har key par
  digit ke saath akshar bhi dikhte hain (2=ABC, 3=DEF, 4=GHI, 5=JKL, 6=MNO,
  7=PQRS, 8=TUV, 9=WXYZ, 0=+). Naam type karne ki zaroorat nahi: naam ke
  aksharon wale digits dabate hi matching contacts keypad ke upar aa jaate
  hain. **Example: Rahul ke liye 7-2 (Ra) dabate hi Rahul aa jayega,**
  poora 72485 dabane par bhi wahi milega. Surname se bhi khoj sakte ho
  (Sharma ke liye 74). Saath me number ke hisse se bhi match hota hai.
  Matched akshar naam me **green + bold highlight** hote hain, favourite
  contacts upar aate hain. Suggestion par **tap = number bhar jayega**,
  uske **call icon par tap = seedha call**, aur naam-match ho to bade hare
  Call button se bhi usi top contact ko call lagegi. **0 ko der tak dabao
  to '+'** aata hai (international number ke liye). Settings me
  "T9 Smart Dial" ON/OFF ka toggle bhi hai (default ON).
- **Har contact ki apni Profile Photo:** Contacts me kisi contact ki photo
  (ya camera wale button) par tap karo → **Gallery se chuno** ya **Camera se
  kheecho** → wahi photo Contacts, Recents aur Call screen par bade gol
  avatar me dikhegi. Photo app ke andar copy hokar save hoti hai, isliye
  app band karke kholne par bhi bani rehti hai. Photo hatana ho to usi
  menu me "Photo hata do" hai.

---

## Permissions ki poori list (AndroidManifest.xml me)

| Kaam | Permission |
|---|---|
| Asli call lagana | `CALL_PHONE`, `READ_PHONE_STATE`, `READ_PHONE_NUMBERS`, `ANSWER_PHONE_CALLS`, `MANAGE_OWN_CALLS` |
| Call audio | `RECORD_AUDIO` (mic), `MODIFY_AUDIO_SETTINGS`, `BLUETOOTH_CONNECT` |
| Contacts | `READ_CONTACTS`, `WRITE_CONTACTS`, `GET_ACCOUNTS` |
| Call history | `READ_CALL_LOG`, `WRITE_CALL_LOG` |
| Contact profile photo | `READ_MEDIA_IMAGES` (Android 13+), `READ_MEDIA_VISUAL_USER_SELECTED` (Android 14+), `READ_EXTERNAL_STORAGE` (Android 12 tak), `CAMERA` |
| Background me chalna | `FOREGROUND_SERVICE`, `FOREGROUND_SERVICE_PHONE_CALL`, `FOREGROUND_SERVICE_MICROPHONE`, `RECEIVE_BOOT_COMPLETED`, `WAKE_LOCK`, `REQUEST_IGNORE_BATTERY_OPTIMIZATIONS`, `SYSTEM_ALERT_WINDOW`, `USE_FULL_SCREEN_INTENT`, `SCHEDULE_EXACT_ALARM` |
| Baaki | `POST_NOTIFICATIONS` (Android 13+), `VIBRATE`, `INTERNET`, `ACCESS_NETWORK_STATE` |

> Dhyaan do: **Battery** aur **Overlay** permissions popup se nahi milti —
> Android inke liye Settings page kholta hai. App ki Settings me inke
> liye alag button diye hain ("Background ke liye Battery Permission do",
> "Overlay Permission do"). Call ke dauraan `CallService` foreground
> service chalti hai, taaki app background me mara na jaye aur
> notification bar me "Call chal rahi hai" dikhta rahe.

---

## Technique 1 — BINA PC ke, sirf phone se (sabse asaan, FREE) ⭐

Project me `.github/workflows/build-apk.yml` pehle se laga hai. GitHub tumhare liye
online APK bana dega — PC ki zaroorat hi nahi.

1. Phone ke browser me **github.com** par free account banao (agar pehle se hai to login karo)
2. **New repository** banao, naam rakho: `LiquidGlassDialer` → Create
3. Repository me **Add file → Upload files** par jao
4. Is ZIP ko pehle extract karo, phir `LiquidGlassDialer` folder ke **andar ki saari
   files/folders** select karke upload karo (dhyaan: `app`, `gradle`, `.github`,
   `build.gradle.kts`, `settings.gradle.kts` — sab aana chahiye)
5. **Commit changes** dabao
6. Upar **Actions** tab kholo → build chalegi (5–10 minute lag sakte hain) → green tick aayega
7. Us build ko kholo → neeche **Artifacts** me `LiquidGlassDialer-APK` milega → download karo
8. ZIP milega, uske andar `app-debug.apk` hai — use install karo
   (install par "unknown app" puche to Settings me jaake browser/Files ko
   *Install unknown apps* ki permission de do)

> Dobara APK chahiye? Actions tab → workflow → **Run workflow** dabate hi naya APK ban jayega.

## Technique 2 — PC / Laptop se Android Studio (official tareeka)

1. PC me **Android Studio** install karo (developer.android.com/studio — free)
2. Android Studio kholo → **Open** → is `LiquidGlassDialer` folder ko select karo
3. Thodi der wait karo — Gradle sync hoga (internet chahiye, pehli baar thoda time lagega)
4. Upar menu: **Build → Build App Bundle(s) / APK(s) → Build APK(s)**
5. APK yahan milega: `app/build/outputs/apk/debug/app-debug.apk`
6. APK ko phone me bhejo (USB / WhatsApp / Google Drive) aur install kar lo
7. Seedha phone par test karna ho to USB se phone jodo aur ▶ Run dabao

## Technique 3 — Sirf phone par coding app se

1. Play Store se **AndroidIDE** (free) install karo
2. Is project folder ko phone me extract karke AndroidIDE me Open Project karo
3. Gradle sync ke baad **Build → Assemble Debug** — APK phone me hi ban jayega

---

## Dhyaan do

- Ye **debug APK** hai — apne phone par install karke use karne ke liye bilkul theek hai.
- Play Store par daalna ho to release signing chahiye hogi — woh alag step hai.
- Call button dabane par: `CALL_PHONE` permission mili ho to seedha asli
  call lagti hai (`ACTION_CALL`) aur saath me app ki stylish Call UI +
  background `CallService` chalti hai. Permission na mili ho to system
  dialer khul jata hai (`ACTION_DIAL`).
- Koi file badalni ho to `app/src/main/java/com/kanhaiya/liquidglassdialer/` me saara code hai:
  `KeypadScreen.kt` (keypad), `CallScreen.kt` (call UI), `Effects.kt` (stretch),
  `LiquidEffects.kt` (floating hover + glass), `Theme.kt` (teeno styles ke rang),
  `Permissions.kt` (saari permissions + asli contacts/call-log padhna),
  `CallService.kt` (background foreground service),
  `ContactPhotos.kt` + `ContactAvatar.kt` (har contact ki custom profile photo),
  `T9.kt` (T9 Smart Dial — naam ko T9 digits me badalna, ranking aur search).
