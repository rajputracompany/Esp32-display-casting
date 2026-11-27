/**
 * Arduino Nano Cast Firmware v1.2.0
 * Hardware: Arduino Nano (ATmega328P, 16 MHz, 2 KB SRAM)
 * Display:  SSD1306 128x64 I2C OLED (SDA = A4, SCL = A5, addr 0x3C)
 * Radio:    HC-05 / HC-06 Bluetooth Classic SPP via SoftwareSerial (RX = D10, TX = D11)
 *
 * SRAM Optimization:
 * - Zero dynamic String allocations.
 * - Image chunks stream directly into Adafruit_SSD1306's internal 1024-byte display buffer!
 */

#include <Arduino.h>
#include <Wire.h>
#include <SoftwareSerial.h>
#include <Adafruit_GFX.h>
#include <Adafruit_SSD1306.h>
#include <avr/sleep.h>

#include "NanoProtocol.h"
#include "NanoEyeRenderer.h"

static constexpr uint8_t BT_RX_PIN = 10; // Connect to HC-05 TX
static constexpr uint8_t BT_TX_PIN = 11; // Connect to HC-05 RX (via 1k/2k voltage divider)
static constexpr uint8_t OLED_I2C_ADDR = 0x3C;

SoftwareSerial btSerial(BT_RX_PIN, BT_TX_PIN);
Adafruit_SSD1306 display(NanoProtocol::OLED_WIDTH, NanoProtocol::OLED_HEIGHT, &Wire, -1);
NanoEyeRenderer eyeRenderer;

enum class CustomMode : uint8_t {
  NONE = 0,
  STATIC_TEXT,
  SCROLL_TEXT,
  BITMAP,
  BUILTIN_ANIM
};

struct NanoConfig {
  uint32_t sleepTimeoutMs = 45000UL;
  uint32_t customDisplayMs = 20000UL;
  uint8_t animSpeed = 6;
  uint8_t oledContrast = 200;
  uint8_t scrollSpeed = 3;
  bool wakeAnimEnabled = true;
  EyeExpression defaultExpr = EyeExpression::NEUTRAL;
} cfg;

NanoProtocol::DeviceState deviceState = NanoProtocol::DeviceState::BOOT;
CustomMode activeCustomMode = CustomMode::NONE;
uint32_t lastActivityMs = 0;
uint32_t stateEnteredMs = 0;

// Fixed C-string buffers (zero heap fragmentation)
char cmdLine[164];
uint8_t cmdLen = 0;

char currentText[64] = "NanoCast";
uint8_t textAlign = 1; // 0=LEFT, 1=CENTER, 2=RIGHT
int16_t scrollX = 128;

char activeAnim[16] = "ORB";
float animPhase = 0.0f;

// Direct-to-OLED-buffer bitmap streaming state (uses 0 extra framebuffer RAM)
bool rxActive = false;
uint32_t rxExpectedCrc = 0;

void setOledContrast(uint8_t c) {
  display.ssd1306_command(SSD1306_SETCONTRAST);
  display.ssd1306_command(c);
}

void setState(NanoProtocol::DeviceState next) {
  deviceState = next;
  stateEnteredMs = millis();

  if (next == NanoProtocol::DeviceState::WAKE_ANIMATION) {
    display.ssd1306_command(SSD1306_DISPLAYON);
    setOledContrast(cfg.oledContrast);
    activeCustomMode = CustomMode::NONE;
    if (cfg.wakeAnimEnabled) {
      eyeRenderer.triggerWakeSequence();
    } else {
      eyeRenderer.setExpression(cfg.defaultExpr);
      deviceState = NanoProtocol::DeviceState::IDLE_EYE;
    }
  } else if (next == NanoProtocol::DeviceState::IDLE_EYE) {
    activeCustomMode = CustomMode::NONE;
    eyeRenderer.setExpression(cfg.defaultExpr);
  } else if (next == NanoProtocol::DeviceState::SLEEP_ANIMATION) {
    activeCustomMode = CustomMode::NONE;
    eyeRenderer.triggerSleepSequence();
  } else if (next == NanoProtocol::DeviceState::LOW_POWER_SLEEP) {
    setOledContrast(0);
    display.ssd1306_command(SSD1306_DISPLAYOFF);
  }
}

void wakeIfSleeping() {
  lastActivityMs = millis();
  if (deviceState == NanoProtocol::DeviceState::LOW_POWER_SLEEP ||
      deviceState == NanoProtocol::DeviceState::SLEEP_ANIMATION) {
    setState(NanoProtocol::DeviceState::WAKE_ANIMATION);
  }
}

void sendStatus() {
  btSerial.print(F("STATUS|STATE="));
  btSerial.print(NanoProtocol::stateToFlash(deviceState));
  btSerial.print(F("|EXPR="));
  btSerial.print(eyeRenderer.expressionFlash());
  btSerial.print(F("|MODE="));
  if (activeCustomMode == CustomMode::STATIC_TEXT) btSerial.print(F("TEXT"));
  else if (activeCustomMode == CustomMode::SCROLL_TEXT) btSerial.print(F("SCROLL"));
  else if (activeCustomMode == CustomMode::BITMAP) btSerial.print(F("IMAGE"));
  else if (activeCustomMode == CustomMode::BUILTIN_ANIM) btSerial.print(F("ANIM"));
  else btSerial.print(F("EYE"));
  btSerial.print(F("|BATT=100|VOLT=5000|FW=1.2.0|UPTIME="));
  btSerial.println(millis() / 1000UL);
}

void renderStaticText() {
  display.clearDisplay();
  display.setTextColor(SSD1306_WHITE);
  display.setTextWrap(true);
  display.setTextSize(strlen(currentText) <= 16 ? 2 : 1);

  int16_t x1, y1;
  uint16_t tw, th;
  display.getTextBounds(currentText, 0, 0, &x1, &y1, &tw, &th);
  int16_t x = 4;
  if (textAlign == 1 && tw < 124) x = (128 - static_cast<int16_t>(tw)) / 2;
  else if (textAlign == 2 && tw < 124) x = 124 - static_cast<int16_t>(tw);
  int16_t y = max(4, (64 - static_cast<int16_t>(th)) / 2);

  display.setCursor(x, y);
  display.print(currentText);
  display.display();
}

void renderScrollText() {
  display.clearDisplay();
  display.setTextColor(SSD1306_WHITE);
  display.setTextWrap(false);
  display.setTextSize(2);

  int16_t x1, y1;
  uint16_t tw, th;
  display.getTextBounds(currentText, 0, 0, &x1, &y1, &tw, &th);
  display.setCursor(scrollX, 24);
  display.print(currentText);
  display.display();

  scrollX -= cfg.scrollSpeed;
  if (scrollX < -static_cast<int16_t>(tw) - 8) scrollX = 128;
}

void renderBuiltinAnim() {
  display.clearDisplay();
  animPhase += 0.09f * (cfg.animSpeed / 5.0f);

  if (strcasecmp(activeAnim, "ORB") == 0) {
    int16_t x = 64 + static_cast<int16_t>(cos(animPhase) * 44.0f);
    int16_t y = 32 + static_cast<int16_t>(sin(animPhase * 1.7f) * 18.0f);
    display.fillCircle(x, y, 8, SSD1306_WHITE);
    display.drawCircle(x, y, 13, SSD1306_WHITE);
  } else if (strcasecmp(activeAnim, "HEARTBEAT") == 0) {
    for (int16_t x = 0; x < 128; ++x) {
      float p = fmod((x * 0.09f) - animPhase * 2.0f, 6.283f);
      if (p < 0) p += 6.283f;
      int16_t y = 32;
      if (p > 2.5f && p < 2.9f) y = 14;
      else if (p >= 2.9f && p < 3.2f) y = 50;
      else if (p >= 3.2f && p < 3.6f) y = 24;
      display.drawPixel(x, y, SSD1306_WHITE);
    }
  } else if (strcasecmp(activeAnim, "AUDIO_BARS") == 0) {
    for (uint8_t i = 0; i < 16; ++i) {
      uint8_t h = 8 + static_cast<uint8_t>((sin(animPhase * 2.0f + i * 0.65f) + 1.0f) * 24.0f);
      display.fillRect(i * 8 + 1, 64 - h, 6, h, SSD1306_WHITE);
    }
  } else {
    for (uint8_t i = 0; i < 24; ++i) {
      int16_t sx = (i * 37 + static_cast<int16_t>(animPhase * 18.0f * ((i % 3) + 1))) % 128;
      int16_t sy = (i * 19) % 64;
      display.fillRect(sx, sy, 2, 2, SSD1306_WHITE);
    }
  }
  display.display();
}

void handleCommand(char* line) {
  if (line[0] == '\0') return;

  char* sep = strchr(line, '|');
  char* rest = nullptr;
  if (sep) {
    *sep = '\0';
    rest = sep + 1;
  }

  if (strcasecmp(line, "PING") == 0) {
    btSerial.println(F("OK|PONG"));
    return;
  }
  if (strcasecmp(line, "STATUS") == 0) {
    sendStatus();
    return;
  }

  wakeIfSleeping();

  if (strcasecmp(line, "CLEAR") == 0) {
    activeCustomMode = CustomMode::NONE;
    display.clearDisplay();
    display.display();
    btSerial.println(F("OK|CLEAR"));
    return;
  }

  if (strcasecmp(line, "TEXT") == 0 && rest) {
    char* aSep = strchr(rest, '|');
    if (aSep) {
      *aSep = '\0';
      if (strcasecmp(rest, "LEFT") == 0) textAlign = 0;
      else if (strcasecmp(rest, "RIGHT") == 0) textAlign = 2;
      else textAlign = 1;
      strncpy(currentText, aSep + 1, sizeof(currentText) - 1);
    } else {
      textAlign = 1;
      strncpy(currentText, rest, sizeof(currentText) - 1);
    }
    currentText[sizeof(currentText) - 1] = '\0';
    activeCustomMode = CustomMode::STATIC_TEXT;
    setState(NanoProtocol::DeviceState::CUSTOM_DISPLAY);
    renderStaticText();
    btSerial.println(F("OK|TEXT"));
    return;
  }

  if (strcasecmp(line, "SCROLL") == 0 && rest) {
    char* sSep = strchr(rest, '|');
    if (sSep) {
      *sSep = '\0';
      int spd = atoi(rest);
      if (spd >= 1 && spd <= 10) cfg.scrollSpeed = static_cast<uint8_t>(spd);
      strncpy(currentText, sSep + 1, sizeof(currentText) - 1);
    } else {
      strncpy(currentText, rest, sizeof(currentText) - 1);
    }
    currentText[sizeof(currentText) - 1] = '\0';
    scrollX = 128;
    activeCustomMode = CustomMode::SCROLL_TEXT;
    setState(NanoProtocol::DeviceState::CUSTOM_DISPLAY);
    btSerial.println(F("OK|SCROLL"));
    return;
  }

  if (strcasecmp(line, "EYE") == 0 && rest) {
    if (strcasecmp(rest, "BLINK") == 0) {
      setState(NanoProtocol::DeviceState::IDLE_EYE);
      eyeRenderer.triggerBlink();
    } else if (strcasecmp(rest, "SLEEP") == 0) {
      setState(NanoProtocol::DeviceState::SLEEP_ANIMATION);
    } else if (strcasecmp(rest, "WAKE") == 0) {
      setState(NanoProtocol::DeviceState::WAKE_ANIMATION);
    } else if (strcasecmp(rest, "IDLE") == 0) {
      eyeRenderer.setIdleEnabled(true);
      setState(NanoProtocol::DeviceState::IDLE_EYE);
    } else if (strcasecmp(rest, "LOOK_LEFT") == 0) {
      setState(NanoProtocol::DeviceState::IDLE_EYE);
      eyeRenderer.setLook(-0.9f, 0.0f);
    } else if (strcasecmp(rest, "LOOK_RIGHT") == 0) {
      setState(NanoProtocol::DeviceState::IDLE_EYE);
      eyeRenderer.setLook(0.9f, 0.0f);
    } else if (strcasecmp(rest, "LOOK_CENTER") == 0) {
      setState(NanoProtocol::DeviceState::IDLE_EYE);
      eyeRenderer.setLook(0.0f, 0.0f);
    } else {
      EyeExpression expr;
      if (NanoEyeRenderer::parseExpression(rest, expr)) {
        activeCustomMode = CustomMode::NONE;
        deviceState = NanoProtocol::DeviceState::IDLE_EYE;
        stateEnteredMs = millis();
        eyeRenderer.setExpression(expr);
      } else {
        btSerial.println(F("ERR|BAD_EXPR"));
        return;
      }
    }
    btSerial.print(F("OK|EYE|"));
    btSerial.println(rest);
    return;
  }

  if (strcasecmp(line, "ANIM") == 0 && rest) {
    if (strcasecmp(rest, "STOP") == 0) {
      setState(NanoProtocol::DeviceState::IDLE_EYE);
    } else {
      strncpy(activeAnim, rest, sizeof(activeAnim) - 1);
      activeAnim[sizeof(activeAnim) - 1] = '\0';
      animPhase = 0.0f;
      activeCustomMode = CustomMode::BUILTIN_ANIM;
      setState(NanoProtocol::DeviceState::CUSTOM_DISPLAY);
    }
    btSerial.print(F("OK|ANIM|"));
    btSerial.println(rest);
    return;
  }

  if (strcasecmp(line, "CFG") == 0 && rest) {
    char* vSep = strchr(rest, '|');
    if (!vSep) { btSerial.println(F("ERR|BAD_CFG")); return; }
    *vSep = '\0';
    const char* val = vSep + 1;
    if (strcasecmp(rest, "SLEEP_MS") == 0) cfg.sleepTimeoutMs = max(5000L, atol(val));
    else if (strcasecmp(rest, "DISPLAY_MS") == 0) cfg.customDisplayMs = max(3000L, atol(val));
    else if (strcasecmp(rest, "SPEED") == 0) {
      cfg.animSpeed = constrain(atoi(val), 1, 10);
      eyeRenderer.setSpeed(cfg.animSpeed);
    } else if (strcasecmp(rest, "CONTRAST") == 0) {
      cfg.oledContrast = constrain(atoi(val), 0, 255);
      setOledContrast(cfg.oledContrast);
    } else if (strcasecmp(rest, "WAKE_ANIM") == 0) {
      cfg.wakeAnimEnabled = (strcmp(val, "1") == 0);
    } else if (strcasecmp(rest, "DEFAULT_EXPR") == 0) {
      NanoEyeRenderer::parseExpression(val, cfg.defaultExpr);
    }
    btSerial.print(F("OK|CFG|"));
    btSerial.println(rest);
    return;
  }

  // IMG_START|128|64|1024|64|<crc32Hex>
  if (strcasecmp(line, "IMG_START") == 0 && rest) {
    char* p1 = strchr(rest, '|');
    char* p2 = p1 ? strchr(p1 + 1, '|') : nullptr;
    char* p3 = p2 ? strchr(p2 + 1, '|') : nullptr;
    char* p4 = p3 ? strchr(p3 + 1, '|') : nullptr;
    if (!p4) { btSerial.println(F("ERR|IMG_META")); return; }
    int w = atoi(rest);
    int h = atoi(p1 + 1);
    int total = atoi(p2 + 1);
    if (w != 128 || h != 64 || total != NanoProtocol::FRAME_BYTES) {
      btSerial.println(F("ERR|IMG_SIZE"));
      return;
    }
    rxExpectedCrc = strtoul(p4 + 1, nullptr, 16);
    rxActive = true;
    memset(display.getBuffer(), 0, NanoProtocol::FRAME_BYTES);
    btSerial.println(F("OK|IMG_START"));
    return;
  }

  // IMG_DATA|<chunkIndex>|<hexPayload>|<xorHex>
  if (strcasecmp(line, "IMG_DATA") == 0 && rest) {
    if (!rxActive) { btSerial.println(F("NAK|0|NO_SESSION")); return; }
    char* p1 = strchr(rest, '|');
    char* p2 = p1 ? strchr(p1 + 1, '|') : nullptr;
    if (!p2) { btSerial.println(F("NAK|0|MALFORMED")); return; }
    *p1 = '\0';
    *p2 = '\0';
    int chunkIndex = atoi(rest);
    const char* hexPayload = p1 + 1;
    uint8_t expectedXor = static_cast<uint8_t>(strtoul(p2 + 1, nullptr, 16));

    uint8_t temp[64];
    size_t decodedLen = 0;
    if (!NanoProtocol::decodeHex(hexPayload, temp, sizeof(temp), decodedLen)) {
      btSerial.print(F("NAK|")); btSerial.print(chunkIndex); btSerial.println(F("|HEX_ERR"));
      return;
    }
    if (NanoProtocol::xorChecksum(temp, decodedLen) != expectedXor) {
      btSerial.print(F("NAK|")); btSerial.print(chunkIndex); btSerial.println(F("|XOR_ERR"));
      return;
    }
    size_t offset = static_cast<size_t>(chunkIndex) * 64;
    if (offset + decodedLen > NanoProtocol::FRAME_BYTES) {
      btSerial.print(F("NAK|")); btSerial.print(chunkIndex); btSerial.println(F("|BOUNDS"));
      return;
    }
    // Stream directly into SSD1306 framebuffer
    memcpy(display.getBuffer() + offset, temp, decodedLen);
    btSerial.print(F("ACK|"));
    btSerial.println(chunkIndex);
    return;
  }

  if (strcasecmp(line, "IMG_END") == 0) {
    if (!rxActive) { btSerial.println(F("ERR|IMG_END")); return; }
    rxActive = false;
    uint32_t actualCrc = NanoProtocol::crc32(display.getBuffer(), NanoProtocol::FRAME_BYTES);
    if (actualCrc != rxExpectedCrc) {
      btSerial.println(F("ERR|IMG_CRC"));
      return;
    }
    activeCustomMode = CustomMode::BITMAP;
    setState(NanoProtocol::DeviceState::CUSTOM_DISPLAY);
    display.display();
    btSerial.println(F("OK|IMG_END"));
    return;
  }

  btSerial.println(F("ERR|UNKNOWN_CMD"));
}

void setup() {
  Serial.begin(9600);
  btSerial.begin(9600); // Default HC-05/HC-06 SPP baud rate

  if (!display.begin(SSD1306_SWITCHCAPVCC, OLED_I2C_ADDR)) {
    Serial.println(F("[NanoCast] SSD1306 init failed"));
    for (;;) delay(1000);
  }

  setOledContrast(cfg.oledContrast);
  eyeRenderer.begin(&display);
  eyeRenderer.setSpeed(cfg.animSpeed);

  lastActivityMs = millis();
  setState(NanoProtocol::DeviceState::WAKE_ANIMATION);
}

void loop() {
  uint32_t now = millis();

  while (btSerial.available()) {
    char c = static_cast<char>(btSerial.read());
    if (c == '\n') {
      cmdLine[cmdLen] = '\0';
      handleCommand(cmdLine);
      cmdLen = 0;
    } else if (c != '\r') {
      if (cmdLen < sizeof(cmdLine) - 1) cmdLine[cmdLen++] = c;
    }
  }

  switch (deviceState) {
    case NanoProtocol::DeviceState::WAKE_ANIMATION:
      eyeRenderer.update(now);
      if (eyeRenderer.isWakeOpenComplete()) setState(NanoProtocol::DeviceState::IDLE_EYE);
      break;

    case NanoProtocol::DeviceState::IDLE_EYE:
      eyeRenderer.update(now);
      if (now - lastActivityMs >= cfg.sleepTimeoutMs) {
        setState(NanoProtocol::DeviceState::SLEEP_ANIMATION);
      }
      break;

    case NanoProtocol::DeviceState::CUSTOM_DISPLAY:
      if (activeCustomMode == CustomMode::SCROLL_TEXT) renderScrollText();
      else if (activeCustomMode == CustomMode::BUILTIN_ANIM) renderBuiltinAnim();
      if (now - stateEnteredMs >= cfg.customDisplayMs) {
        setState(NanoProtocol::DeviceState::IDLE_EYE);
      }
      break;

    case NanoProtocol::DeviceState::SLEEP_ANIMATION:
      eyeRenderer.update(now);
      if (eyeRenderer.isSleepCloseComplete()) setState(NanoProtocol::DeviceState::LOW_POWER_SLEEP);
      break;

    case NanoProtocol::DeviceState::LOW_POWER_SLEEP:
      // Idle CPU sleep while keeping SoftwareSerial pin-change & Timer0 alive
      set_sleep_mode(SLEEP_MODE_IDLE);
      sleep_enable();
      sleep_mode();
      sleep_disable();
      return;

    default:
      setState(NanoProtocol::DeviceState::IDLE_EYE);
      break;
  }

  delay(25);
}
