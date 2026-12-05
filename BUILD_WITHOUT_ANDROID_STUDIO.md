# Build the APK without Android Studio (GitHub Actions)

1. Create a free account at github.com and make a new repository (name: oppo-glass-ui, Private is fine).
2. Unzip this project on your computer. In the repository click "Add file" -> "Upload files"
   and drag ALL the contents of the folder (including the hidden `.github` folder).
   If `.github` does not upload, use "Add file" -> "Create new file", type
   `.github/workflows/build-apk.yml` as the name and paste the contents of that file.
3. Commit. Open the "Actions" tab: "Build debug APK" starts by itself (about 5-8 minutes).
   You can also run it manually with the "Run workflow" button.
4. When it turns green, open the run and download the artifact "oppo-glass-ui-debug-apk" (a zip with app-debug.apk).
5. Send/copy app-debug.apk to the phone and install it (allow "Install unknown apps" for your file manager or browser).
6. If it turns red: open the failed step, copy the error text and send it to Claude.
