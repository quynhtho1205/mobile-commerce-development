# FridgeMate

FridgeMate is an Android app that tells a household what food is in the kitchen, what to use first, what to cook with it, and what to buy. It is the final project for the Mobile Commerce Development course at UEL. The interface is available in Vietnamese (default) and English.

| Today | Pantry | Recipe | Shopping |
|---|---|---|---|
| ![Today](docs/screens/today-en.png) | ![Pantry](docs/screens/pantry-en-dark.png) | ![Recipe](docs/screens/recipe-en.png) | ![Shopping](docs/screens/shop-en-dark.png) |

## What it does

- **Add food** by photographing the fridge (Gemini through Firebase AI Logic), scanning a receipt (on-device text recognition), or typing. Nothing is stored until the user reviews it.
- **Track the pantry.** Each purchase is kept separately and the oldest is used first. Expiry dates are estimated from food type, storage place and purchase date, and always labelled as estimates.
- **Suggest dishes** from 66 built-in recipes (Vietnamese, Korean, Japanese, Thai, Western) using rules: dietary limits first, then food to use soon, then fewest missing ingredients, then preference.
- **Update stock after cooking.** The app asks whether the dish was cooked and never deducts anything on its own.
- **Shop.** Missing ingredients go to a shopping list, prices are compared across four stores, and an order can be placed as a simulation.
- **Remind** once a day about food to use soon, and ask after a meal whether the dish was cooked.
- **Collect news in one place.** The bell on Today lists food to use soon, the question about the last dish, and open trial orders. A red dot marks anything new.
- **Introduce itself** with three short pages on first launch.
- **Adapt** to the user: Vietnamese or English, light, dark or system theme, large system text, and TalkBack labels.
- **Sign in** with email to keep data in Firestore, or try the app without an account using local SQLite.

> Supermarket names are real; locations, delivery fees and prices are sample data. Orders are simulated: there is no payment and no delivery.

## Tech stack

Java 17, XML layouts with ViewBinding, Material 3, Firebase Authentication, Cloud Firestore, Firebase AI Logic, ML Kit Text Recognition, SQLite, WorkManager. Minimum Android 8.0 (API 26), target API 36.

## Run it

1. Open the project in Android Studio 2026.2 or newer and let Gradle sync. Android SDK Platform 37 is required.
2. Pick a phone or emulator and press **Run**. Without Firebase the app runs in local mode; sign-in and fridge recognition are disabled and say so.
3. To enable them, follow the Firebase section below.

Layouts were checked at the size of the OPPO Reno8 T 5G (1080 x 2412), in portrait and landscape. See [the setup guide](docs/huong-dan-cai-dat.md) (Vietnamese).

### Connect Firebase

1. Create a project in the [Firebase console](https://console.firebase.google.com) and add an Android app with package name `vn.edu.uel.fridgemate`.
2. Download `google-services.json` into the `app/` folder. It is git-ignored on purpose.
3. Under **Authentication**, enable the **Email/Password** provider.
4. Create a **Cloud Firestore** database in production mode and publish the rules in [`firestore.rules`](firestore.rules).
5. Under **AI Services > AI Logic**, choose **Get started** and then **Gemini Developer API**. This also turns on App Check for AI Logic.
6. Run the debug build once, tap **Recognise** once so the App Check debug token is created, copy it with the Terminal command in [the setup guide](docs/huong-dan-cai-dat.md), and register it under **App Check > Apps > Manage debug tokens**. Without this step fridge recognition is rejected.

Release builds have no App Check provider yet, so fridge recognition works only in debug builds until Play Integrity is added.

## Tests

```bash
./gradlew testDebugUnitTest
```

108 tests cover the expiry, recipe, stock, price and receipt rules, storage and account switching, notifications, and every screen, including denied permissions, missing Firebase and empty data. One suite opens every screen in both languages, both themes and at text sizes up to 200%, plus landscape, and fails on untranslated text, clipped text, small touch targets or unlabelled buttons. They run on the JVM with Robolectric, and save a screenshot of each screen to `app/build/screens`.

The Firestore rules have their own tests, which run on the Firebase emulator (Node.js 22+ and Java 25+ are required):

```bash
cd firestore-tests && npm install && npm test
```

These do not replace testing on a phone. The camera, live Firebase and Gemini, receipt recognition on real receipts, and notification timing are untested; see [the status list](docs/chua-lam-va-chua-test.md) (Vietnamese).

## Project layout

```
app/src/main/
  assets/            foods, recipes, sample stores and prices (JSON)
  java/.../model     plain data classes
  java/.../logic     expiry, recipe, stock and price rules, language
  java/.../data      Kitchen (app state), SQLite and Firestore storage
  java/.../scan      photos, Gemini and ML Kit
  java/.../notify    WorkManager jobs and notifications
  java/.../ui        activities, fragments and adapters
  res/values         Vietnamese text and light colours
  res/values-en      English text
  res/values-night   dark colours
firestore-tests/     security rule tests for the Firebase emulator
docs/                project documentation, demo script, setup guide, test photos (Vietnamese)
fridgemate-prototype-v2.html   early click-through prototype, for reference only
```

## Credits

Storage times are based on FoodSafety.gov, the University of Nebraska–Lincoln, Clemson University and USDA FoodKeeper; items without a source are marked as estimates. See [the source table](docs/nguon-du-lieu.md) (Vietnamese).

Typeface: [Be Vietnam Pro](https://github.com/bettergui/BeVietnamPro), SIL Open Font License 1.1 ([licence text](app/src/main/assets/be_vietnam_pro_OFL.txt)).
