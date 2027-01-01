# Setup and recovery

Download the **Full** or **Lite** APK from [GitHub Releases](https://github.com/Shifty-labs/stillframe-tv/releases/latest). Lite requires Android 7.1 or newer. Full requires Android 8.0 or newer. Do not download the Source code ZIP if you only want to install the app.

**Fire TV Stick owners** · Follow the [Fire TV installation and optional Home button guide](FIRE-TV.md). On Fire OS 6, choose Lite (code `1408837`).

## Install with Downloader

On an NVIDIA SHIELD or another compatible Android TV or Google TV device, you can install StillFrame directly with your remote.

1. Open the Play Store on the TV and search for **Downloader by AFTVnews**. Install and open it. If it is unavailable, use the file manager instructions below.
2. In Downloader’s Home tab, select the address field. Enter **`6217418`** for **Full** (photos and video wallpapers) or **`1408837`** for **Lite** (photos only), then select **Go**. You can check the destination for [Full](https://aftv.news/6217418+) or [Lite](https://aftv.news/1408837+) before downloading.
3. Wait for the redirect to the **Shifty-labs/stillframe-tv** GitHub release. If an advert appears, ignore its download buttons.
4. Open the downloaded APK. If prompted, choose **Settings**, allow **Install unknown apps** for **Downloader**, then return to Downloader and reopen the APK under **Files** if needed.
5. Select **Install**, then **Open**. You can turn off Downloader’s install permission afterwards.
6. Test the remote and launch a favourite app. Installing StillFrame leaves your existing Home app in place. See [Home and recovery](#home-and-recovery) before changing it.

For future updates, open **StillFrame → Settings → Software updates → Check now**. Keep the same edition to retain your settings.

## Install with a file manager

1. Transfer the APK to the TV using a USB drive or your preferred file-transfer app.
2. Open the APK in the TV's file manager. If Android asks, allow **Install unknown apps** for that file manager.
3. Confirm Install, then open StillFrame. You can revoke the file manager's install permission afterwards.
4. Test navigation, app launching and returning Home. Then choose StillFrame as your Home app if the TV offers that setting.

## Install with ADB

Enable developer options and the TV's supported debugging mode. Enable network debugging only on your trusted network and accept the computer authorization on the TV. Some newer devices require Wireless debugging pairing; follow your TV's pairing screen rather than assuming port 5555.

For a TV exposing the traditional ADB port, replace DEVICE_ADDRESS below with its address and use the matching downloaded filename:

```sh
adb connect DEVICE_ADDRESS:5555
adb devices -l
adb -s DEVICE_ADDRESS:5555 install -r stillframe-lite.apk
# Or: adb -s DEVICE_ADDRESS:5555 install -r stillframe-full.apk
```

Always target the intended TV when multiple devices are connected. Disable debugging afterwards if you no longer need it.

## Home and recovery

Test the remote and app launching before selecting StillFrame as Home. Keep the stock launcher installed. Installation does not disable apps, grant widget-host permission, change system animations or alter network settings.

Some firmware prioritizes its stock launcher despite a saved Home preference. Record the original Home component before any device-specific changes. If the Google Android TV launcher was manually disabled on a Shield, the recovery used during development was:

```sh
adb shell pm enable --user 0 com.google.android.tvlauncher
adb shell cmd package set-home-activity --user 0 com.google.android.tvlauncher/.MainActivity
adb shell input keyevent KEYCODE_HOME
```

These package names do not apply to every TV. ADB-based recovery needs working ADB access.

Full and Lite have separate settings. An APK signed with a different key cannot update the existing app in place. Keep a working Home fallback before considering any uninstall, which also removes app settings.
