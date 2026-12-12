import os

files = {
    "app/src/main/res/drawable/ic_launcher_bg.xml": """<?xml version="1.0" encoding="utf-8"?>
<vector xmlns:android="http://schemas.android.com/apk/res/android"
    xmlns:aapt="http://schemas.android.com/aapt"
    android:width="108dp"
    android:height="108dp"
    android:viewportWidth="108"
    android:viewportHeight="108">
    <path android:pathData="M0,0h108v108h-108z">
        <aapt:attr name="android:fillColor">
            <gradient
                android:startX="0"
                android:startY="0"
                android:endX="108"
                android:endY="108"
                android:type="linear">
                <item android:offset="0" android:color="#0B1026"/>
                <item android:offset="0.5" android:color="#06080F"/>
                <item android:offset="1" android:color="#180B2E"/>
            </gradient>
        </aapt:attr>
    </path>
    <path
        android:pathData="M54,14 A40,40 0 1,1 53.9,14 Z"
        android:strokeWidth="1.5"
        android:strokeColor="#3300F5D4"
        android:fillColor="#00000000"/>
</vector>
""",
    "app/src/main/res/drawable/ic_launcher_fg.xml": """<?xml version="1.0" encoding="utf-8"?>
<vector xmlns:android="http://schemas.android.com/apk/res/android"
    xmlns:aapt="http://schemas.android.com/aapt"
    android:width="108dp"
    android:height="108dp"
    android:viewportWidth="108"
    android:viewportHeight="108">
    <!-- Outer Cyber Hexagon Ring -->
    <path
        android:pathData="M54,22 L81,38 L81,70 L54,86 L27,70 L27,38 Z"
        android:strokeWidth="2.8"
        android:fillColor="#1400F5D4">
        <aapt:attr name="android:strokeColor">
            <gradient
                android:startX="27"
                android:startY="22"
                android:endX="81"
                android:endY="86"
                android:type="linear">
                <item android:offset="0" android:color="#00F5D4"/>
                <item android:offset="0.5" android:color="#9B5DE5"/>
                <item android:offset="1" android:color="#FF2A6D"/>
            </gradient>
        </aapt:attr>
    </path>
    <!-- Stylized Neon K Monogram -->
    <path
        android:pathData="M41,36 L47,36 L47,52 L63,36 L70,36 L54,53 L71,72 L63,72 L47,55 L47,72 L41,72 Z">
        <aapt:attr name="android:fillColor">
            <gradient
                android:startX="41"
                android:startY="36"
                android:endX="71"
                android:endY="72"
                android:type="linear">
                <item android:offset="0" android:color="#00F5D4"/>
                <item android:offset="1" android:color="#B57BFF"/>
            </gradient>
        </aapt:attr>
    </path>
    <!-- Glowing Core Dot -->
    <path
        android:pathData="M67,54 A3,3 0 1,1 66.9,54 Z"
        android:fillColor="#FF2A6D"/>
</vector>
""",
    "app/src/main/res/mipmap-anydpi-v26/ic_launcher.xml": """<?xml version="1.0" encoding="utf-8"?>
<adaptive-icon xmlns:android="http://schemas.android.com/apk/res/android">
    <background android:drawable="@drawable/ic_launcher_bg"/>
    <foreground android:drawable="@drawable/ic_launcher_fg"/>
</adaptive-icon>
""",
    "app/src/main/res/mipmap-anydpi-v26/ic_launcher_round.xml": """<?xml version="1.0" encoding="utf-8"?>
<adaptive-icon xmlns:android="http://schemas.android.com/apk/res/android">
    <background android:drawable="@drawable/ic_launcher_bg"/>
    <foreground android:drawable="@drawable/ic_launcher_fg"/>
</adaptive-icon>
"""
}

for p, c in files.items():
    with open(p, "w", encoding="utf-8") as f:
        f.write(c.lstrip("\n"))

manifest_path = "app/src/main/AndroidManifest.xml"
with open(manifest_path, "r", encoding="utf-8") as f:
    m = f.read()
if 'android:icon=' not in m:
    m = m.replace('android:label="KaiSelfOS"', 'android:icon="@mipmap/ic_launcher"\n        android:roundIcon="@mipmap/ic_launcher_round"\n        android:label="KaiSelfOS"')
    with open(manifest_path, "w", encoding="utf-8") as f:
        f.write(m)
print("CUSTOM CYBER ICON CREATED!")
