# Install StillFrame Lite on a Fire TV Stick

**Downloader code `1408837`** · [Download Lite](https://github.com/Shifty-labs/stillframe-tv/releases/latest/download/stillframe-lite.apk) · [Check the code destination](https://aftv.news/1408837+)

## Check your model

Open **Settings → My Fire TV → About**. Choose **Lite** for a first-generation Fire TV Stick 4K running Fire OS 6. It runs Android 7.1, the minimum for Lite. Full requires Android 8 or newer. Fire OS 5 is too old, and Vega OS devices cannot install this Android APK.

The Lite test build ran on a first-generation Fire TV Stick 4K with Fire OS 6.7.1.1. Other models and software versions may behave differently. See [Amazon’s device list](https://developer.amazon.com/docs/fire-tv/fire-os-overview).

## Install using just the Fire TV remote

1. On Amazon Home, open **Find → Search** and search for **Downloader by AFTVnews**. Install it from the Amazon Appstore.
2. Open **Settings → My Fire TV → Developer Options**. If the menu is hidden, open **About**, highlight your Fire TV model and press **Select** seven times. Press **Back** once.
3. Under **Install unknown apps**, allow **Downloader**. Older versions have a single **Apps from Unknown Sources** switch. Enable it for the installation only. Leave ADB debugging off for this method.
4. Open **Downloader → Home**, enter **`1408837`** and select **Go**. Wait for the GitHub download. Ignore adverts and check that the file is **stillframe-lite.apk**.
5. Choose **Install** or **Update**, then **Open**. If prompted for permission, complete step 3 and reopen the APK from **Downloader → Files**.
6. Turn the installation permission back off. Test app launching and remote navigation. In StillFrame, **Settings → Fire TV Settings** opens the Fire TV settings grid on the tested model.

Already using the Android 7.1 test build? Open **StillFrame → Settings → Software updates → Check now**. If Fire OS blocks the installer, repeat the Downloader steps above. Keep Lite installed to preserve your settings.

## Optional Home button setup

Installing Lite leaves Amazon Home in place. You can open Lite from **Your Apps & Channels**. To open Lite with the Fire TV Home button, the following optional setup uses a third-party beta, a computer and a one-time ADB connection. It was tested with the Fire TV mobile app on Fire OS 6.7.1.1. Firmware updates can affect this behaviour.

1. Review [Home on Fire’s setup and permissions](https://github.com/toolicious/home-on-fire#installation). The tested [v1.5.2-dev02 beta](https://github.com/toolicious/home-on-fire/releases/tag/v1.5.2-dev02) supports Fire OS 6. The older stable 1.5.2 does not. Download **home-on-fire.apk** from the beta release to your computer.
2. Follow [Amazon’s ADB setup guide](https://developer.amazon.com/docs/fire-tv/connecting-adb-to-device) on a trusted network. Enable **ADB Debugging**, then look up the Stick’s IP under **My Fire TV → About → Network**.
3. From the download folder, replace `FIRE_TV_IP` below with that address. Approve the connection on the Fire TV only if it is from your computer. The last command allows the helper to appear over other apps. Only grant this if you trust the helper.

```sh
adb connect FIRE_TV_IP:5555
adb -s FIRE_TV_IP:5555 install -r home-on-fire.apk
adb -s FIRE_TV_IP:5555 shell appops set io.github.toolicious.homeonfire SYSTEM_ALERT_WINDOW allow
```

4. In **Home on Fire → Choose target app**, select **StillFrame Lite**. Turn on **Background service** and **Replace Home button**. Enable **Launch on boot** if you want Lite to open after a restart.
5. Turn off **ADB Debugging**. Press Home once on the Fire TV remote or Fire TV mobile app to open Lite. With double-press escape enabled, press Home twice to return to Amazon Home.

**If Home changes the TV input**, use the Fire TV remote or mobile app. A television’s own remote may open its built-in launcher even when the arrows control the Stick over HDMI.

**To undo the change**, turn off **Launch on boot**, **Replace Home button** and **Background service** in Home on Fire. Uninstall the helper if you no longer need it. Keep Amazon Home installed.
