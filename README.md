# W2T: WhatsApp group na text message Telegram groups ma

WhatsApp group ma text message aave etle te **jem aavyo tem j** (bold/italic sathe) tamara Telegram groups ma jaay.

- ✅ **Text message** jaay che.
- ⏭️ **Photo, video, document, voice, sticker, location** skip thay che.
- 📝 Photo ke video sathe **lakhan (caption)** hoy to fakt te lakhan text tarike jaay che.
- WhatsApp ma **kai pan send nathi thatu**. App fakt phone na notifications vaanche che.
- WhatsApp account sathe koi login, linked device ke token nathi, etle **account block ke hack thavanu jokham nathi**.
- Telegram ma official **Bot API** thi moklay che. Badhi setting fakt tamara phone ma save thay che.

---

## 1. APK banavvi

### Rasto A: Android Studio (computer par)
1. Android Studio install karo (developer.android.com/studio).
2. Aa zip extract karo ane Android Studio ma **File → Open → `W2T` folder** kholo.
3. Pehli vaar Gradle sync thashe (internet joie, 5-10 minute). "Upgrade AGP" puchhe to **na** paadi shako.
4. **Build → Build App Bundle(s) / APK(s) → Build APK(s)**.
5. APK aahi malshe: `app/build/outputs/apk/debug/app-debug.apk`. Te phone ma moklo ane install karo ("Unknown apps" ne allow karvu padshe).

### Rasto B: GitHub (Android Studio na hoy to)
1. GitHub par navi **private** repo banavo ane aa folder upload karo.
2. **Actions** tab ma "Build APK" chalshe (3-5 minute).
3. Te run kholo ane **Artifacts → W2T-apk** download karo. Tema APK che.

---

## 2. Phone ma setup (ek j vaar)

**1. Permission**: ❌ hoy te darek ni bajuma **"Aapo"** dabavo.
- Notification vaanchvani permission → list ma **W2T** ON karo.
- Battery optimization → **Allow** karo (jethi app 24x7 chale).

**2. Telegram Bot**
- Telegram ma **@BotFather** kholo → `/newbot` → je **token** male te app ma paste karo → **Save ane Check**.

**3. Telegram groups**
- Bot ne darek Telegram group ma add karo ane **Admin** banavo.
- 24 kalak ni andar **🔍 Groups shodho** dabavo. Group na dekhay to te Telegram group ma `/start@TamaroBotNuNaam` lakho ane pharithi dabavo.

**4. WhatsApp group → Telegram group**
- WhatsApp group ma message aave etle te group aape-aap ahiya dekhashe (🔄 List refresh karo).
- Darek WhatsApp group niche, kya Telegram groups ma moklvu che te **tick** karo. Switch thi ON/OFF kari shakay.

**5. Options**
- Mokalnar nu naam joie to "Message upar mokalnar nu naam lakhvu" tick karo.
- ✉️ **Test message** dabavi ne check karo ke Telegram ma message aave che.

---

## 3. WhatsApp ma dhyan rakho

- Je groups na message moklva che te **mute na karta**. Mute group nu notification nathi aavtu.
- Aa phone par WhatsApp ma te group **kholi ne na rakhvo**. Group khullo hoy tyare notification nathi aavtu.
- Phone na settings ma WhatsApp na notifications **ON** rakho.

## 4. 24 kalak chalavva mate

- Juno Android phone vapro ane tene **charging ane Wi-Fi** par rakho.
- Battery optimization OFF rakho (upar step 1).
- Xiaomi, Oppo, Vivo, Realme ma: app info → **Autostart ON** karo, ane Recent apps ma W2T ne **lock** karo.
- Phone restart thay to ek vaar W2T kholi lo.

## 5. Biji vaato

- Telegram Bot **token gupt rakho**.
- App chalu thay te pehla na juna message nathi moklata.
- WhatsApp group nu **naam badlay** to navu naam list ma aavshe. Tene pharithi tick karvu padshe.
- Koi gadbad lage to **6. Log** joi lo.
