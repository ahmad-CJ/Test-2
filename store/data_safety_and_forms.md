# Play Console answers (draft: verify each item against the final build)

## App content
- **Contains ads:** Yes (Google AdMob)
- **Target audience:** 18+ (or 13+). Do NOT choose "children": ads policy for children is much stricter.
- **Advertising ID declaration:** Yes, the app uses the advertising ID for advertising (the ads SDK adds the AD_ID permission).
- **App access:** All functionality available without login.
- **News app / Government / Health / Financial:** No.
- **Content rating questionnaire:** No violence, sexual content, gambling, user-generated content or location sharing. Expected rating: Everyone.

## Data safety form
Your own code does not collect or send personal data: files stay on the device, no account, no analytics.
The Google Mobile Ads SDK does collect data. Use Google's AdMob Play data disclosure guide as the source of truth, and answer for the SDK version you ship. Typical declarations:
- Device or other IDs (advertising ID): collected, shared with Google, purpose: Advertising
- Approximate location (from IP address), app interactions, diagnostics: collected and shared by the ads SDK
- Data encrypted in transit: Yes. Users can request deletion: via device ad-ID reset / Google ad settings.
- Account / contacts / photos / files collected by you: **No** (files opened are processed locally only)

## Required before the first release
1. Privacy policy URL (docs/privacy.html on GitHub Pages) filled with your real name and email
2. Consent (UMP) for EEA / UK users, added to the code
3. Real AdMob app ID and banner unit ID (replace the Google test IDs)
4. Store listing, icon 512x512, feature graphic 1024x500, 2 to 8 REAL phone screenshots
5. Signed AAB built with your upload key
