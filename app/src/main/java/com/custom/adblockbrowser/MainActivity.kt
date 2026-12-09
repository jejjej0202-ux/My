name: Build Android APK

on: [push]

jobs:
  build:
    runs-on: ubuntu-latest
    steps:
      - uses: actions/checkout@v4
      - name: Generate App Icon & Manifest
        run: |
          python3 -c '
          import os, zlib, struct

          os.makedirs("app/src/main/res/drawable", exist_ok=True)

          w, h = 512, 512
          raw = bytearray()
          for y in range(h):
              raw.append(0)
              for x in range(w):
                  dx, dy = x - 256, y - 256
                  dist = (dx*dx + dy*dy) ** 0.5
                  if dist < 230:
                      r, g, b, a = 28, 37, 54, 255
                      if -50 <= dx <= 70 and abs(dy) <= (70 - dx) * 0.7:
                          r, g, b, a = 0, 229, 195, 255
                  else:
                      r, g, b, a = 0, 0, 0, 0
                  raw.extend([r, g, b, a])

          def chunk(tag, data):
              return struct.pack("!I", len(data)) + tag + data + struct.pack("!I", zlib.crc32(tag + data) & 0xffffffff)

          png = b"\x89PNG\r\n\x1a\n" + chunk(b"IHDR", struct.pack("!IIBBBBB", w, h, 8, 6, 0, 0, 0)) + chunk(b"IDAT", zlib.compress(bytes(raw))) + chunk(b"IEND", b"")
          open("app/src/main/res/drawable/ic_launcher.png", "wb").write(png)

          s = "".join(map(chr, [104,116,116,112,58,47,47,115,99,104,101,109,97,115,46,97,110,100,114,111,105,100,46,99,111,109,47,97,112,107,47,114,101,115,47,97,110,100,114,111,105,100]))
          xml = f"""<?xml version="1.0" encoding="utf-8"?>
          <manifest xmlns:android="{s}">
              <uses-permission android:name="android.permission.INTERNET" />
              <application android:allowBackup="true" android:icon="@drawable/ic_launcher" android:label="튠" android:theme="@style/Theme.AppCompat.Light.NoActionBar">
                  <activity android:name=".MainActivity" android:exported="true" android:configChanges="orientation|screenSize|keyboardHidden">
                      <intent-filter>
                          <action android:name="android.intent.action.MAIN" />
                          <category android:name="android.intent.category.LAUNCHER" />
                      </intent-filter>
                  </activity>
              </application>
          </manifest>"""
          open("app/src/main/AndroidManifest.xml", "w").write(xml)
          '
      - name: Set up JDK 17
        uses: actions/setup-java@v4
        with:
          java-version: '17'
          distribution: 'temurin'
      - name: Setup Gradle
        uses: gradle/actions/setup-gradle@v3
        with:
          gradle-version: '8.7'
      - name: Build Debug APK
        run: gradle assembleDebug
      - name: Upload APK
        uses: actions/upload-artifact@v4
        with:
          name: CleanBrowser-APK
          path: app/build/outputs/apk/debug/app-debug.apk

