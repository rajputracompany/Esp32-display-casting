# Arduino Nano Cast — Robotic Eye & Bluetooth OLED Display

Complete firmware, wiring guide, and Android Jetpack Compose controller for **Arduino Nano (ATmega328P)** + **HC-05 / HC-06 Bluetooth Classic SPP** + **128 × 64 SSD1306 I2C OLED**.

## 1. Hardware Wiring (Arduino Nano ATmega328P)

| Component | Pin | Arduino Nano Pin | Notes |
|---|---|---|---|
| SSD1306 OLED | `VCC` | `5V` (or `3V3`) | Check module regulator |
| SSD1306 OLED | `GND` | `GND` | Common ground |
| SSD1306 OLED | `SDA` | `A4` | Hardware I2C SDA |
| SSD1306 OLED | `SCL` | `A5` | Hardware I2C SCL |
| HC-05 / HC-06 | `VCC` | `5V` | Bluetooth Classic SPP |
| HC-05 / HC-06 | `GND` | `GND` | Common ground |
| HC-05 / HC-06 | `TXD` | `D10` | SoftwareSerial RX |
| HC-05 / HC-06 | `RXD` | `D11` (via 1kΩ + 2kΩ divider) | Steps 5V TX down to 3.3V |

## 2. Flashing Arduino Nano Firmware
- **ArduinoDroid (Android) / Zero-Library Arduino IDE (Recommended):** Open `firmware/ArduinoDroid_Nano_Cast/ArduinoDroid_Nano_Cast.ino`. Uses **zero external libraries** (`Wire.h` + `SoftwareSerial.h` only — no `Adafruit_GFX.h` or `Adafruit_SSD1306.h` needed). Select **Arduino Nano (ATmega328P)** and upload.
- **PlatformIO:** `cd firmware && pio run -t upload`
- **Arduino IDE (Adafruit libs):** Open `firmware/src/Arduino_Nano_Cast.ino`, install `Adafruit SSD1306` + `Adafruit GFX Library`, select **Arduino Nano** (`ATmega328P`), and click **Upload**.

## 3. Building the Android APK
1. Open `android-app/` in Android Studio or run via GitHub Actions (`.github/workflows/build-apk.yml`).
2. Pair your phone with **`HC-05`** or **`HC-06`** (default PIN: `1234` or `0000`).
3. Open **Arduino Nano Cast**, tap **Scan Paired Bluetooth Devices**, and connect.
