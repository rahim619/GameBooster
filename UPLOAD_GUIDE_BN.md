# GitHub দিয়ে APK তৈরি ও ডাউনলোড

১. GitHub.com-এ একটি অ্যাকাউন্ট খুলে লগইন করুন। New repository চাপুন, নাম দিন `GameBooster`, তারপর Create repository চাপুন। Public বা Private যেকোনোটি বেছে নিতে পারেন।

২. সম্পূর্ণ প্রজেক্ট ZIP ডাউনলোড করে ফোন বা কম্পিউটারে extract করুন। রিপোজিটরিতে Add file → Upload files চাপুন। `GameBooster` ফোল্ডারের *ভেতরের* ফাইল ও ফোল্ডারগুলো আপলোড করুন; যাতে `settings.gradle.kts`, `app` এবং `.github` রিপোজিটরির মূল স্তরে থাকে। লুকানো `.github` এবং `.gitignore` যেন বাদ না পড়ে। ব্রাউজারে ফোল্ডার আপলোড না হলে GitHub Desktop বা কম্পিউটার ব্যবহার করুন। Commit changes চাপুন।

৩. `.github/workflows/build.yml` ঠিকমতো পৌঁছেছে কি না Code ট্যাবে দেখুন। ডট-ফোল্ডার দেখা না গেলে GitHub-এর Add file → Create new file ব্যবহার করে ঠিক ওই পাথ লিখে ZIP থেকে build.yml-এর সম্পূর্ণ লেখা পেস্ট করে Commit করুন। `.gitignore`-ও চাইলে একইভাবে তৈরি করুন।

৪. রিপোজিটরির Actions ট্যাবে যান। প্রয়োজনে Actions সক্রিয় করুন। `Build APK` workflow এবং সর্বশেষ run খুলুন। তালিকায় run না থাকলে `Build APK` → Run workflow → Run workflow চাপুন।

৫. সবুজ টিক আসলে run-এর নিচে Artifacts অংশে `app-debug` চাপুন। ZIP ডাউনলোড হবে; extract করলে `app-debug.apk` পাবেন। GitHub-এ লগইন থাকা লাগতে পারে; artifact মেয়াদ শেষ হলে workflow আবার চালান।

৬. APK Android 8.0 বা নতুন ফোনে স্থানান্তর করে খুলুন। ফোন অনুমতি চাইলে নির্দিষ্ট file manager/browser-এর জন্য অজানা উৎস থেকে ইনস্টল অনুমতি দিন। এটি debug APK; Play Store থেকে প্রকাশিত বা স্বাধীনভাবে যাচাই করা অ্যাপ নয়। পুরোনো ভিন্ন signing key দিয়ে বানানো একই package-এর অ্যাপ থাকলে আপডেট নাও হতে পারে; আনইনস্টল করলে তার ডেটা হারাবে।

৭. লাল ক্রস হলে run খুলে ব্যর্থ ধাপ, বিশেষ করে `Build Debug APK`-এর error log খুলে কপি করুন এবং সহায়তার জন্য পাঠান। APK artifact সফল build না হলে পাওয়া যাবে না।
