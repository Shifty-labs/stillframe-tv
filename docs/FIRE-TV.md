# StillFrame on Fire TV

## Choose an edition

| Edition | Wallpapers | Downloader code | GitHub download |
| --- | --- | --- | --- |
| Full | Photos, local video and compatible video providers | [6217418](https://aftv.news/6217418+) | [Full APK](https://github.com/Shifty-labs/stillframe-tv/releases/latest/download/stillframe-full.apk) |
| Lite | Photos and gradients | [1408837](https://aftv.news/1408837+) | [Lite APK](https://github.com/Shifty-labs/stillframe-tv/releases/latest/download/stillframe-lite.apk) |

Check **Settings → My Fire TV → About**. Starting with 0.34.0 both editions support Android 7.1, the Android version behind Fire OS 6. Fire OS 5 and Vega OS are unsupported. See [Amazon’s device list](https://developer.amazon.com/docs/fire-tv/fire-os-overview).

Lite has been tested on a first-generation Fire TV Stick 4K with Fire OS 6.7.1.1. Full has been tested on an Android 7.1 TV emulator. Performance, available file pickers and video formats depend on the device.

## Install using just the Fire TV remote

1. On Amazon Home, open **Find → Search** and search for **Downloader by AFTVnews**. Install it from the Amazon Appstore.
2. Open **Settings → My Fire TV → Developer Options**. If the menu is hidden, open **About**, highlight your Fire TV model and press **Select** seven times. Press **Back** once.
3. Under **Install unknown apps**, allow **Downloader**. Older versions have a single **Apps from Unknown Sources** switch. Enable it for the installation only. Leave ADB debugging off for this method.
4. Open **Downloader → Home**, enter **`6217418`** for Full or **`1408837`** for Lite and select **Go**. Wait for the GitHub download. Ignore adverts and check that the file matches your choice of **stillframe-full.apk** or **stillframe-lite.apk**.
5. Choose **Install** or **Update**, then **Open**. If prompted for permission, complete step 3 and reopen the APK from **Downloader → Files**.
6. Turn the installation permission back off. Test app launching and remote navigation. In StillFrame, **Settings → Fire TV Settings** opens the Fire TV settings grid on the tested model.

To update an existing installation, use **StillFrame → Settings → Software updates → Check now** or install the same edition over your existing copy. Full and Lite can be installed together and keep separate settings.

## Optional Home button setup

You can launch StillFrame from **Your Apps & Channels** without any additional software. To make the Fire TV remote’s Home button open StillFrame, use the optional [Home on Fire](https://github.com/toolicious/home-on-fire#installation) helper. It is a separate third-party app by toolicious. It leaves Amazon Home installed.

### If you already use Home on Fire

Open **Settings → Home button setup → Open Home on Fire**. Under **Choose target app**, select **StillFrame** for Full or **StillFrame Lite** for Lite. A working setup can switch targets without repeating the computer step.

### First installation

1. Open **StillFrame → Settings → Home button setup**. Scan the QR code for the developer’s GitHub instructions. You’ll need a computer with ADB for a one-time permission on Fire OS 6.
2. Choose **Download beta**. StillFrame downloads [v1.5.2-dev02](https://github.com/toolicious/home-on-fire/releases/tag/v1.5.2-dev02) directly from the developer’s GitHub release and checks the file against its expected SHA-256 digest. The older stable 1.5.2 does not support Fire OS 6.
3. Review the prompt and choose **Install**. Confirm in the system installer. If blocked, temporarily enable **Apps from Unknown Sources** or allow your edition of StillFrame under **Install unknown apps**. Return and try again. Turn the permission off afterwards.
4. Follow the instructions below for your Fire OS version. If you prefer to install the helper from your computer, the [developer’s installation guide](https://github.com/toolicious/home-on-fire#installation) covers that route too.

### One-time permission on Fire OS 6

[Set up ADB](https://developer.amazon.com/docs/fire-tv/connecting-adb-to-device) on a trusted network. Enable **ADB Debugging** in **Developer Options**. Find the IP under **My Fire TV → About → Network**. Replace `FIRE_TV_IP` below with that address. Accept the connection prompt only for your own computer.

```sh
adb connect FIRE_TV_IP:5555
```

The next command lets Home on Fire display over other apps. Only grant this permission if you trust the helper.

```sh
adb -s FIRE_TV_IP:5555 shell appops set io.github.toolicious.homeonfire SYSTEM_ALERT_WINDOW allow
adb disconnect FIRE_TV_IP:5555
```

Turn **ADB Debugging** off. Return to **Home button setup → Open Home on Fire**. Choose the target app, turn on **Background service** and **Replace Home button**, and optionally enable **Launch on boot**.

**Fire OS 7 and newer** use different permissions. Follow the [developer’s instructions for your version](https://github.com/toolicious/home-on-fire#installation) and review the requested access before enabling the service.

### Test and undo

Press Home on the Fire TV remote or the Fire TV mobile app. With double-press escape enabled, press Home twice to return to Amazon Home. If your television’s own remote changes the HDMI input, use the Fire TV remote instead.

To undo the change, turn off **Launch on boot**, **Replace Home button** and the service in Home on Fire. Uninstall the helper if you no longer need it. Keep Amazon Home installed.

## Try a video wallpaper in Full

Choose **Settings → Appearance → Wallpaper source → Local video** and select a short H.264 MP4. A compatible file picker is required. If it grants temporary access only, you can save a copy up to 128 MB inside StillFrame. To stop playback, switch the source back to **Photos**. Video providers are separate downloads.
