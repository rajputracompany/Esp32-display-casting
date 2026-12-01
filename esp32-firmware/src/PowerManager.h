#pragma once
#include <Arduino.h>
#include <Adafruit_SSD1306.h>
#include "esp_sleep.h"

/**
 * ESP32 MiniCast — Power & Battery Management (18650 Li-Ion / USB)
 *
 * NOTE ON ESP32-WROOM-32 BLUETOOTH CLASSIC SPP STABILITY:
 * Enabling BT modem sleep (`esp_bt_sleep_enable`) on DevKit V1 boards that lack an
 * external 32.768 kHz crystal frequently causes RFCOMM sniff-window drops and
 * unexpected "Bluetooth link lost" errors on Android. Keeping the CPU at 160 MHz
 * and powering down only the SSD1306 panel (`SSD1306_DISPLAYOFF`) during
 * LOW_POWER_SLEEP keeps the Bluetooth Classic SPP link rock-solid while cutting
 * OLED current draw to near zero.
 */

class PowerManager {
public:
  static constexpr uint8_t BATTERY_ADC_PIN = 34; // Optional 100k/100k divider from VBAT
  static constexpr uint8_t WAKE_TOUCH_GPIO = 4;  // Capacitive touch T0 wake pin

  void begin(Adafruit_SSD1306* display) {
    _display = display;
    // 160 MHz gives ample headroom for 400 kHz I2C OLED + BT Classic SPP without drops
    setCpuFrequencyMhz(160);
    analogReadResolution(12);
    _isSleeping = false;
  }

  void enterLowPowerSleep() {
    _isSleeping = true;
    if (_display) {
      setOledContrast(0);
      _display->ssd1306_command(SSD1306_DISPLAYOFF);
    }
  }

  void wakeFromSleep(uint8_t targetContrast) {
    _isSleeping = false;
    if (_display) {
      _display->ssd1306_command(SSD1306_DISPLAYON);
      setOledContrast(targetContrast);
    }
  }

  void setOledContrast(uint8_t contrast) {
    if (!_display) return;
    _display->ssd1306_command(SSD1306_SETCONTRAST);
    _display->ssd1306_command(contrast);
  }

  bool isSleeping() const { return _isSleeping; }

  void readBattery(uint8_t& outPercent, uint16_t& outMillivolts) {
    uint32_t mv = analogReadMilliVolts(BATTERY_ADC_PIN) * 2; // 100k/100k divider
    if (mv < 2500 || mv > 4500) {
      outMillivolts = 4150;
      outPercent = 100;
      return;
    }
    outMillivolts = static_cast<uint16_t>(mv);
    if (mv >= 4200) outPercent = 100;
    else if (mv <= 3200) outPercent = 0;
    else {
      outPercent = static_cast<uint8_t>(((mv - 3200) * 100UL) / 1000UL);
    }
  }

private:
  Adafruit_SSD1306* _display = nullptr;
  bool _isSleeping = false;
};
