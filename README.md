# StudyBuddy 📚

কম রিলস, বেশি শেখা — রুটিন, ফোকাস মোড (অ্যাপ ব্লক), মোশন অ্যালার্ট ও মাসকট নোটিফিকেশন।

## APK বানানোর নিয়ম (GitHub দিয়ে)
1. GitHub-এ নতুন repository খোলো (যেমন `StudyBuddy`)।
2. এই zip-এর **ভেতরের সব ফাইল** (`app/`, `.github/`, `build.gradle.kts` ...) repository-র root-এ upload করো।
   - `.github` ফোল্ডারটা অবশ্যই যেন upload হয় (hidden ফোল্ডার)।
3. repository-র **Actions** ট্যাবে যাও → "Build StudyBuddy APK" চলবে (৩–৬ মিনিট)।
   চালু না হলে: Actions → Build StudyBuddy APK → **Run workflow**।
4. কাজ শেষ হলে ওই run-এর নিচে **Artifacts → StudyBuddy-APK** ডাউনলোড করো → zip খুলে `app-debug.apk` ফোনে install করো।

## ফোনে প্রথমবার সেটআপ
- অ্যাপ খুলে **ফোকাস** ট্যাবের "একটু সেটআপ বাকি" কার্ড থেকে তিনটা অনুমতি দাও:
  1. **Accessibility** → StudyBuddy অন করো (এটাই অ্যাপ ব্লক করে)।
     Android 13+ এ অন করা না গেলে: Settings → Apps → StudyBuddy → ⋮ → **Allow restricted settings**।
  2. **Display over other apps** (মাসকট পপ-আপ)।
  3. **Notifications**।
- ফোনের battery optimization-এ StudyBuddy-কে "Unrestricted" দিলে স্ক্রিন অফ থাকলেও সেন্সর ভালো চলে।

## কী কী আছে
- **ফোকাস**: ১৫/২৫/৪৫/৬০ মিনিটের সেশন, বা রুটিন অনুযায়ী অটো ফোকাস।
- **রুটিন**: নাম, শুরু–শেষ সময়, বার সেট করো; সময় হলে মাসকট নোটিফিকেশন।
- **ব্লক**: Instagram, Facebook, TikTok, X, YouTube ডিফল্টে অন; WhatsApp, কল, SMS ব্লক হয় না। নিজে বদলাতে পারবে।
- **মোশন অ্যালার্ট**: ফোকাসের সময় ফোন নড়লে বা স্ক্রিন অন হলে ভাইব্রেশন + সাউন্ড। সংবেদনশীলতা স্লাইডার।
- **সাউন্ড**: ডিফল্ট / ফোনের রিংটোন / নিজের অডিও আপলোড / অ্যাপে রেকর্ড।
- **মাসকট**: ৪টা এক্সপ্রেশন, প্রতিটার নিজস্ব ডায়ালগ।
