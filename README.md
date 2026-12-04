# Game Booster

Free Fire খেলোয়াড়ের জন্য একটি legitimate, non-root Android টুল।

## ফিচার

- RAM স্ট্যাটাস ও বুস্ট (killBackgroundProcesses)
- বুস্ট করে Free Fire চালু
- সেন্সিটিভিটি সাজেশন (স্ক্রিন সাইজ, রিফ্রেশ রেট, gyroscope দেখে)
- Aim ট্রেনার (নিজস্ব Activity + custom View, ১০ রাউন্ড)
- প্রোফাইল সেভ / লোড / ডিলিট (SharedPreferences + JSON)
- Ping চেকার (পাবলিক সার্ভার 1.1.1.1:443)
- FF Lock সহায়তা: Screen Pinning গাইড + ঐচ্ছিক নোটিফিকেশন ব্লক (DND)

## গুরুত্বপূর্ণ সীমাবদ্ধতা (সত্য কথা)

- সেন্সিটিভিটি সাজেশন আনুমানিক। এটা শুধু শুরুর পয়েন্ট, FF Settings-এ নিজে বসাতে হবে।
- Ping চেক পাবলিক সার্ভারে TCP connection সময় মাপে; এটি ICMP ping বা Free Fire সার্ভারের সঠিক পিং নয়। ব্যর্থ connection-এর হারকে loss বলা হয়েছে।
- RAM বুস্টের প্রভাব সীমিত। Android নিজেই মেমরি ম্যানেজ করে এবং অ্যাপ আবার চালু হতে পারে। বিশেষত Android 14 বা নতুন সংস্করণে targetSdk 34-এর অ্যাপ অন্য অ্যাপের ব্যাকগ্রাউন্ড প্রসেস বন্ধ করতে পারে না; দৃশ্যমান প্যাকেজেও অনুরোধ কার্যকর হবে এমন নিশ্চয়তা নেই। RAM-এর পরিবর্তন অন্যান্য কারণেও হতে পারে।
- Screen Pinning হাতে করতে হয়। Android কোনো অ্যাপকে অন্য অ্যাপ (Free Fire) জোর করে লক করতে দেয় না।
- Aim ট্রেনার অ্যাপের নিজস্ব স্কেলে মাপে, আসল Free Fire ইঞ্জিনে নয়।

## যা এই অ্যাপ করে না (চিট নয়)

Auto-aim, aim assist, overlay, macro, গেম মেমরি পড়া/বদলানো, root, AccessibilityService,
Free Fire-এর ফাইল/ডেটায় হাত দেওয়া — এর কোনোটাই করা হয় না। এগুলো চিট এবং অ্যাকাউন্ট ব্যান
ও Play Store রিজেক্টের কারণ।

## টেক স্ট্যাক

- Kotlin 1.9.24, AGP 8.5.2, Gradle 8.7, JDK 17
- compileSdk 34, targetSdk 34, minSdk 26
- AndroidX, Material Components, ViewBinding বন্ধ (findViewById)
- MaterialCardView (আলাদা cardview dependency নেই)
- package/namespace: com.gamebooster.app
- UI ভাষা: বাংলা, ডার্ক থিম, অ্যাকসেন্ট #00E676

## ফাইল ট্রি

```
GameBooster/
├── settings.gradle.kts
├── build.gradle.kts
├── gradle.properties
├── .gitignore
├── README.md
├── UPLOAD_GUIDE_BN.md
├── .github/workflows/build.yml
└── app/
    ├── build.gradle.kts
    ├── proguard-rules.pro
    └── src/main/
        ├── AndroidManifest.xml
        ├── java/com/gamebooster/app/
        │   ├── MainActivity.kt
        │   ├── SensitivityProfile.kt
        │   ├── ProfileStore.kt
        │   ├── PingChecker.kt
        │   ├── AimTrainerActivity.kt
        │   └── AimTrainerView.kt
        └── res/
            ├── values/
            │   ├── strings.xml
            │   ├── colors.xml
            │   └── themes.xml
            ├── layout/
            │   ├── activity_main.xml
            │   ├── activity_aim_trainer.xml
            │   ├── dialog_profile_list.xml
            │   ├── dialog_profile_detail.xml
            │   └── item_profile.xml
            ├── drawable/
            │   └── ic_launcher_foreground.xml
            └── mipmap-anydpi-v26/
                ├── ic_launcher.xml
                └── ic_launcher_round.xml
```

## GitHub Actions দিয়ে APK বানানো

এই প্রজেক্টে `gradlew` ও wrapper jar নেই। GitHub Actions-এ `gradle/actions/setup-gradle`
দিয়ে Gradle 8.7 ব্যবহার করে `gradle assembleDebug` চালানো হয়, তাই wrapper ছাড়াও চলে।

বিস্তারিত ধাপের জন্য `UPLOAD_GUIDE_BN.md` দেখো।

## নোট

আসল বিল্ড/রান এখানে করা হয়নি। GitHub Actions-এর ফলাফলই আসল টেস্ট।
বিল্ড ফেইল করলে Actions-এর এরর লগ পেস্ট করলে ঠিক করে দেওয়া হবে।

- DND-র ALARMS মোড কলসহ বেশিরভাগ বাধা নীরব করতে পারে; কাজ শেষে বন্ধ করে আগের ফিল্টার ফিরিয়ে দিন। সিস্টেমে বাইরে থেকে DND বদলালে অবস্থা ভিন্ন হতে পারে।
- লক্ষ্য ডিভাইসের screen DPI ও refresh rate-এর তথ্য ভুল বা পরিবর্তনশীল হতে পারে; gyroscope না থাকলেও প্রস্তাবিত মান তথ্য হিসেবে দেখানো হয়।
