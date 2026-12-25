# আপলোড করা অ্যাপগুলোর তালিকা (Telegram_2.zip)

মোট ২৯টি প্রজেক্ট। প্রতিটার ধরন ও নিরাপত্তা-পর্যালোচনার অবস্থা নিচে।

| # | প্রজেক্ট | ধরন | শিরোনাম | পর্যালোচনা |
|---|---|---|---|---|
| 1 | NovaAgent | Android + web | Nova Agent | এখনই ঠিক আছে |
| 2 | TS-AI-Autointelli-Dashboard | web app for store (ZIP) | TS Autointelli Dashboard | আগে পর্যালোচনা |
| 3 | TS-AI-Command | web app for store (ZIP) | TS Command | আগে পর্যালোচনা |
| 4 | TS-AI-Command-Room | web app for store (ZIP) | TS Command Room | আগে পর্যালোচনা |
| 5 | TS-AI-Control-Dashboard | web app for store (ZIP) | TS Control Dashboard | আগে পর্যালোচনা |
| 6 | TS-AI-Core | web app for store (ZIP) | TS Core | আগে পর্যালোচনা |
| 7 | TS-AI-Core-v42 | web app for store (ZIP) | TS Core v42 | আগে পর্যালোচনা |
| 8 | TS-AI-Design-Gallery | web app for store (ZIP) | TS Design Gallery | আগে পর্যালোচনা |
| 9 | TS-AI-Green-Chat | web app for store (ZIP) | TS Green Chat | আগে পর্যালোচনা |
| 10 | TS-AI-Holo | web app for store (ZIP) | TS Holo | আগে পর্যালোচনা |
| 11 | TS-AI-Lumi | web app for store (ZIP) | TS Lumi | আগে পর্যালোচনা |
| 12 | TS-AI-Mobile | web app for store (ZIP) | TS Mobile | আগে পর্যালোচনা |
| 13 | TS-AI-Neon-Voice | web app for store (ZIP) | TS Neon Voice | আগে পর্যালোচনা |
| 14 | TS-AI-OS-HUD (1) | web app for store (ZIP) | TS OS HUD | আগে পর্যালোচনা |
| 15 | TS-AI-Olive-Alex | web app for store (ZIP) | TS Olive Alex | আগে পর্যালোচনা |
| 16 | TS-AI-Operations-Room | web app for store (ZIP) | TS Operations Room | আগে পর্যালোচনা |
| 17 | TS-AI-Robot-Bridge | web app for store (ZIP) | TS Robot Bridge | আগে পর্যালোচনা |
| 18 | TS-AI-Robot-Desk | web app for store (ZIP) | TS Robot Desk | আগে পর্যালোচনা |
| 19 | TS-AI-Voice-Dashboard | web app for store (ZIP) | TS Voice Dashboard | আগে পর্যালোচনা |
| 20 | TS-Earn-Grow-FINAL | web app for store (ZIP) | TS Earn &amp; Grow | এখনই ঠিক আছে |
| 21 | TS-Subtitle-Maker-COMPLETE | web app for store (ZIP) | TS Subtitle Maker | এখনই ঠিক আছে |
| 22 | TS-Web-Studio-COMPLETE | web app for store (ZIP) | TS Web Studio | এখনই ঠিক আছে |
| 23 | TSAgentAndroid | Android + web | TS Agent Mobile | এখনই ঠিক আছে |
| 24 | TSAgentDesktop | web app for store (ZIP) | TS Agent PC | এখনই ঠিক আছে |
| 25 | TSControlRoom | Android + web | TS Control Room | এখনই ঠিক আছে |
| 26 | ts-clipboard-pro | native Android (build with CI) | - | আগে পর্যালোচনা |
| 27 | ts-expense | native Android (build with CI) | - | এখনই ঠিক আছে |
| 28 | ts-qr-studio | native Android (build with CI) | - | এখনই ঠিক আছে |
| 29 | ts-scan-pro | native Android (build with CI) | - | এখনই ঠিক আছে |

## কী করা হবে
1. **ওয়েব অ্যাপ (২২টি):** আপনার অ্যাপ স্টোরে ZIP হিসেবে আপলোড (মালিকের অ্যাডমিন প্যানেল)। TS-AI-* ডেশবোর্ডগুলো প্রায় একই কাঠামোর; সেরাটা বেছে বাকিগুলো আলাদা নাম দিয়ে রাখার সিদ্ধান্ত আপনার।
2. **নেটিভ Android (৪টি):** ts-expense, ts-qr-studio, ts-scan-pro, ts-clipboard-pro। এগুলো GitHub Actions দিয়ে APK বানাতে হবে (প্রতিটায় build workflow আছে)। ts-clipboard-pro-তে Accessibility সার্ভিস আছে, তাই আগে পর্যালোচনা।
3. **Android + ওয়েব (৩টি):** NovaAgent, TSAgentAndroid, TSControlRoom। APK বিল্ড ও ওয়েব অংশ দুটোই।
4. **ডেস্কটপ (১টি):** TSAgentDesktop, অ্যাপ স্টোরে নয়, আলাদা ডাউনলোড হিসেবে।

## যেগুলো আগে পর্যালোচনা দরকার (১৯টি)
- TS-AI-* ডেশবোর্ডগুলোর `scripts/inject-android.py` Accessibility সার্ভিস ও SYSTEM_ALERT_WINDOW (ওভারলে) অনুমতি যোগ করে। এগুলো স্ক্রিন নিয়ন্ত্রণের অনুমতি, তাই ব্যবহারকারীকে স্পষ্ট বলতে ও অনুমতি চাইতে হবে।
- ts-clipboard-pro-তে Accessibility সার্ভিস।

## নিরাপত্তা পরীক্ষার ফল
- কোনো হার্ডকোড করা API কী, টোকেন বা প্রাইভেট কী পাওয়া যায়নি।
- পাইথন ফাইলে shell বা eval/exec কল নেই (শুধু ইনস্টলার স্ক্রিপ্ট আছে)।

## পরের ধাপ (আপনার সিদ্ধান্ত লাগবে)
- কোন ওয়েব অ্যাপগুলো স্টোরে যাবে, কোনগুলো বন্ধ থাকবে।
- কোন Android অ্যাপগুলো APK হিসেবে বানানো হবে (CI চালানোর অনুমতি ও সাইনিং কী)।
- Accessibility/ওভারলে অনুমতির অ্যাপগুলো কীভাবে ঘোষণা করা হবে।
