# StudyBuddy 📚 (v2)

কম রিলস, বেশি শেখা — রুটিন, ফোকাস মোড (অ্যাপ ব্লক), মোশন অ্যালার্ট, মাসকট নোটিফিকেশন, প্রথমবারের টিউটোরিয়াল।

## GitHub-এ তোলার সবচেয়ে নিরাপদ উপায় (Windows)
1. https://github.com/new এ গিয়ে **খালি** repository বানাও (README/gitignore যোগ করো না)।
2. এই zip **Extract** করো। (ফোল্ডারের ভেতরেই `app`, `gradle`, `gradlew`, `.github` থাকবে — এগুলো সরাসরি root-এ থাকতে হবে।)
3. `push-to-github.bat` ডাবল ক্লিক করো → repository URL পেস্ট করো → Enter।
   (Git install থাকতে হবে: https://git-scm.com)

## ওয়েবসাইটে drag & drop করলে
- Extract করা ফোল্ডারের **ভেতরের সব ফাইল** সিলেক্ট করে drag করো, ফোল্ডারটা নিজে নয়।
- `.github` hidden ফোল্ডার অনেক সময় যায় না। ঠিকমতো না গেলে: repo → Add file → Create new file →
  নাম লেখো `.github/workflows/build-apk.yml` → `build-apk.yml` ফাইলের লেখা পেস্ট করো → Commit।

## APK নামানো
- repo-র **Actions** ট্যাব → "Build StudyBuddy APK" (৪–৮ মিনিট)।
  চালু না হলে: Actions → ওই workflow → **Run workflow**।
- সবুজ টিক এলে run খুলে নিচে **Artifacts → StudyBuddy-APK** নামাও → zip খুলে `app-debug.apk` ফোনে install করো।
- লাল ❌ এলে ওই run খুলে ব্যর্থ ধাপের লগ কপি করে পাঠাও।

## ফোনে প্রথমবার
অ্যাপ খুললেই টিউটোরিয়াল আসবে; শেষ ধাপে Accessibility, Display over other apps, Notifications অনুমতি দাও।
Android 13+ এ Accessibility অন না হলে: Settings → Apps → StudyBuddy → ⋮ → **Allow restricted settings**।
Battery optimization-এ StudyBuddy-কে Unrestricted করলে স্ক্রিন অফেও সেন্সর ভালো চলে।
টিউটোরিয়াল আবার দেখতে: ফোকাস পেজের ওপরে **?** বোতাম।
