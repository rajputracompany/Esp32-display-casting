/**
 * Arduino Nano Cast — Zero-Library All-in-One Sketch (ArduinoDroid & Arduino IDE Ready)
 *
 * ZERO external libraries required! Uses ONLY built-in <Wire.h> and <SoftwareSerial.h>.
 * Target: Arduino Nano (ATmega328P) + SSD1306 128x64 I2C OLED + HC-05 / HC-06 Bluetooth
 *
 * Wiring:
 *   OLED SDA -> A4
 *   OLED SCL -> A5
 *   OLED VCC -> 5V (or 3.3V)
 *   OLED GND -> GND
 *   HC-05 TXD -> D10 (Nano SoftwareSerial RX)
 *   HC-05 RXD -> D11 (Nano SoftwareSerial TX via 1k + 2k voltage divider)
 *   HC-05 VCC -> 5V, GND -> GND
 */

#include <Arduino.h>
#include <Wire.h>
#include <SoftwareSerial.h>
#include <avr/pgmspace.h>
#include <avr/sleep.h>
#include <math.h>
#include <string.h>

// ---------------- Pin & OLED Settings ----------------
const uint8_t BT_RX_PIN = 10;       // Connect to HC-05 TXD
const uint8_t BT_TX_PIN = 11;       // Connect to HC-05 RXD (via 1k/2k divider)
const uint8_t OLED_ADDR = 0x3C;     // Change to 0x3D if your OLED uses 0x3D
const uint16_t OLED_W = 128;
const uint16_t OLED_H = 64;
const size_t FRAME_BYTES = 1024;    // 128 * 64 / 8

SoftwareSerial btSerial(BT_RX_PIN, BT_TX_PIN);

// Native SSD1306 page-mode framebuffer (1024 bytes)
uint8_t oledBuf[1024];

// ---------------- Built-in 5x7 ASCII Font (PROGMEM: 0 bytes SRAM) ----------------
const uint8_t FONT5X7[] PROGMEM = {
  0x00,0x00,0x00,0x00,0x00, // ' '
  0x00,0x00,0x5F,0x00,0x00, // '!'
  0x00,0x07,0x00,0x07,0x00, // '"'
  0x14,0x7F,0x14,0x7F,0x14, // '#'
  0x24,0x2A,0x7F,0x2A,0x12, // '$'
  0x23,0x13,0x08,0x64,0x62, // '%'
  0x36,0x49,0x55,0x22,0x50, // '&'
  0x00,0x05,0x03,0x00,0x00, // '\''
  0x00,0x1C,0x22,0x41,0x00, // '('
  0x00,0x41,0x22,0x1C,0x00, // ')'
  0x14,0x08,0x3E,0x08,0x14, // '*'
  0x08,0x08,0x3E,0x08,0x08, // '+'
  0x00,0x50,0x30,0x00,0x00, // ','
  0x08,0x08,0x08,0x08,0x08, // '-'
  0x00,0x60,0x60,0x00,0x00, // '.'
  0x20,0x10,0x08,0x04,0x02, // '/'
  0x3E,0x51,0x49,0x45,0x3E, // '0'
  0x00,0x42,0x7F,0x40,0x00, // '1'
  0x42,0x61,0x51,0x49,0x46, // '2'
  0x21,0x41,0x45,0x4B,0x31, // '3'
  0x18,0x14,0x12,0x7F,0x10, // '4'
  0x27,0x45,0x45,0x45,0x39, // '5'
  0x3C,0x4A,0x49,0x49,0x30, // '6'
  0x01,0x71,0x09,0x05,0x03, // '7'
  0x36,0x49,0x49,0x49,0x36, // '8'
  0x06,0x49,0x49,0x29,0x1E, // '9'
  0x00,0x36,0x36,0x00,0x00, // ':'
  0x00,0x56,0x36,0x00,0x00, // ';'
  0x08,0x14,0x22,0x41,0x00, // '<'
  0x14,0x14,0x14,0x14,0x14, // '='
  0x00,0x41,0x22,0x14,0x08, // '>'
  0x02,0x01,0x51,0x09,0x06, // '?'
  0x32,0x49,0x79,0x41,0x3E, // '@'
  0x7E,0x11,0x11,0x11,0x7E, // 'A'
  0x7F,0x49,0x49,0x49,0x36, // 'B'
  0x3E,0x41,0x41,0x41,0x22, // 'C'
  0x7F,0x41,0x41,0x22,0x1C, // 'D'
  0x7F,0x49,0x49,0x49,0x41, // 'E'
  0x7F,0x09,0x09,0x09,0x01, // 'F'
  0x3E,0x41,0x49,0x49,0x7A, // 'G'
  0x7F,0x08,0x08,0x08,0x7F, // 'H'
  0x00,0x41,0x7F,0x41,0x00, // 'I'
  0x20,0x40,0x41,0x3F,0x01, // 'J'
  0x7F,0x08,0x14,0x22,0x41, // 'K'
  0x7F,0x40,0x40,0x40,0x40, // 'L'
  0x7F,0x02,0x0C,0x02,0x7F, // 'M'
  0x7F,0x04,0x08,0x10,0x7F, // 'N'
  0x3E,0x41,0x41,0x41,0x3E, // 'O'
  0x7F,0x09,0x09,0x09,0x06, // 'P'
  0x3E,0x41,0x51,0x21,0x5E, // 'Q'
  0x7F,0x09,0x19,0x29,0x46, // 'R'
  0x46,0x49,0x49,0x49,0x31, // 'S'
  0x01,0x01,0x7F,0x01,0x01, // 'T'
  0x3F,0x40,0x40,0x40,0x3F, // 'U'
  0x1F,0x20,0x40,0x20,0x1F, // 'V'
  0x3F,0x40,0x38,0x40,0x3F, // 'W'
  0x63,0x14,0x08,0x14,0x63, // 'X'
  0x07,0x08,0x70,0x08,0x07, // 'Y'
  0x61,0x51,0x49,0x45,0x43, // 'Z'
  0x00,0x7F,0x41,0x41,0x00, // '['
  0x02,0x04,0x08,0x10,0x20, // '\'
  0x00,0x41,0x41,0x7F,0x00, // ']'
  0x04,0x02,0x01,0x02,0x04, // '^'
  0x40,0x40,0x40,0x40,0x40, // '_'
  0x00,0x01,0x02,0x04,0x00, // '`'
  0x20,0x54,0x54,0x54,0x78, // 'a'
  0x7F,0x48,0x44,0x44,0x38, // 'b'
  0x38,0x44,0x44,0x44,0x20, // 'c'
  0x38,0x44,0x44,0x48,0x7F, // 'd'
  0x38,0x54,0x54,0x54,0x18, // 'e'
  0x08,0x7E,0x09,0x01,0x02, // 'f'
  0x0C,0x52,0x52,0x52,0x3E, // 'g'
  0x7F,0x08,0x04,0x04,0x78, // 'h'
  0x00,0x44,0x7D,0x40,0x00, // 'i'
  0x20,0x40,0x44,0x3D,0x00, // 'j'
  0x7F,0x10,0x28,0x44,0x00, // 'k'
  0x00,0x41,0x7F,0x40,0x00, // 'l'
  0x7C,0x04,0x18,0x04,0x78, // 'm'
  0x7C,0x08,0x04,0x04,0x78, // 'n'
  0x38,0x44,0x44,0x44,0x38, // 'o'
  0x7C,0x14,0x14,0x14,0x08, // 'p'
  0x08,0x14,0x14,0x18,0x7C, // 'q'
  0x7C,0x08,0x04,0x04,0x08, // 'r'
  0x48,0x54,0x54,0x54,0x20, // 's'
  0x04,0x3F,0x44,0x40,0x20, // 't'
  0x3C,0x40,0x40,0x20,0x7C, // 'u'
  0x1C,0x20,0x40,0x20,0x1C, // 'v'
  0x3C,0x40,0x30,0x40,0x3C, // 'w'
  0x44,0x28,0x10,0x28,0x44, // 'x'
  0x0C,0x50,0x50,0x50,0x3C, // 'y'
  0x44,0x64,0x54,0x4C,0x44, // 'z'
  0x00,0x08,0x36,0x41,0x00, // '{'
  0x00,0x00,0x7F,0x00,0x00, // '|'
  0x00,0x41,0x36,0x08,0x00, // '}'
  0x08,0x04,0x08,0x10,0x08  // '~'
};

// ---------------- State Constants (plain uint8_t for ArduinoDroid safety) ----------------
#define ST_BOOT             0
#define ST_WAKE_ANIMATION   1
#define ST_IDLE_EYE         2
#define ST_CUSTOM_DISPLAY   3
#define ST_SLEEP_ANIMATION  4
#define ST_LOW_POWER_SLEEP  5

#define CM_NONE             0
#define CM_STATIC_TEXT      1
#define CM_SCROLL_TEXT      2
#define CM_BITMAP           3
#define CM_BUILTIN_ANIM     4

#define EXPR_NEUTRAL        0
#define EXPR_HAPPY          1
#define EXPR_EXCITED        2
#define EXPR_CURIOUS        3
#define EXPR_SLEEPY         4
#define EXPR_SURPRISED      5
#define EXPR_SAD            6
#define EXPR_ANGRY          7

// Config & Runtime State
uint32_t sleepTimeoutMs = 45000UL;
uint32_t customDisplayMs = 20000UL;
uint8_t animSpeed = 6;
uint8_t oledContrast = 200;
uint8_t scrollSpeed = 3;
bool wakeAnimEnabled = true;
uint8_t defaultExpr = EXPR_NEUTRAL;

uint8_t deviceState = ST_BOOT;
uint8_t activeCustomMode = CM_NONE;
uint32_t lastActivityMs = 0;
uint32_t stateEnteredMs = 0;

// Eye Animation Parameters
uint8_t targetExpr = EXPR_NEUTRAL;
float curW = 70, curH = 42, curR = 16, curTop = 1.0f, curBot = 0.02f, curSlant = 0, curPupilR = 9.5f, curBounce = 0;
float tgtW = 70, tgtH = 42, tgtR = 16, tgtTop = 0.04f, tgtBot = 0.02f, tgtSlant = 0, tgtPupilR = 9.5f, tgtBounce = 0;
float tgtPX = 0, tgtPY = 0;
float gazeX = 0, gazeY = 0, tgtGazeX = 0, tgtGazeY = 0;
uint32_t nextSaccadeMs = 1400, manualGazeUntilMs = 0;
bool blinking = false, idleEnabled = true;
uint32_t blinkStartMs = 0, nextBlinkMs = 2200;
uint8_t doubleBlinkLeft = 0;
bool inWakeAnim = false, wakeAnimDone = false;
uint32_t wakeStartMs = 0;
bool inSleepAnim = false, sleepAnimDone = false;
uint32_t sleepStartMs = 0;
float lerpRate = 0.18f;
uint32_t lastFrameMs = 0;

// Command & Custom Display Buffers
char cmdLine[164];
uint8_t cmdLen = 0;
char currentText[64] = "NanoCast";
uint8_t textAlign = 1; // 0=LEFT, 1=CENTER, 2=RIGHT
int16_t scrollX = 128;
char activeAnim[16] = "ORB";
float animPhase = 0.0f;

// Streaming Image Verification State (0 extra framebuffer RAM)
bool rxActive = false;
uint32_t rxExpectedCrc = 0;
uint32_t rxRunningCrc = 0xFFFFFFFFUL;
uint8_t rxExpectedChunk = 0;

// ---------------- Direct SSD1306 I2C Driver ----------------
void oledCmd(uint8_t c) {
  Wire.beginTransmission(OLED_ADDR);
  Wire.write(0x00);
  Wire.write(c);
  Wire.endTransmission();
}

void oledSetContrast(uint8_t c) {
  oledCmd(0x81);
  oledCmd(c);
}

bool oledBegin() {
  Wire.begin();
  Wire.setClock(400000);
  Wire.beginTransmission(OLED_ADDR);
  if (Wire.endTransmission() != 0) return false;

  static const uint8_t INIT_SEQ[] PROGMEM = {
    0xAE, 0xD5, 0x80, 0xA8, 0x3F, 0xD3, 0x00, 0x40,
    0x8D, 0x14, 0x20, 0x00, 0xA1, 0xC8, 0xDA, 0x12,
    0x81, 0xCF, 0xD9, 0xF1, 0xDB, 0x40, 0xA4, 0xA6,
    0x2E, 0xAF
  };
  for (uint8_t i = 0; i < sizeof(INIT_SEQ); ++i) {
    oledCmd(pgm_read_byte(&INIT_SEQ[i]));
  }
  memset(oledBuf, 0, sizeof(oledBuf));
  return true;
}

void oledClear() {
  memset(oledBuf, 0, sizeof(oledBuf));
}

void oledDisplay() {
  oledCmd(0x21); oledCmd(0); oledCmd(127); // Column 0..127
  oledCmd(0x22); oledCmd(0); oledCmd(7);   // Page 0..7
  for (uint16_t i = 0; i < FRAME_BYTES; i += 16) {
    Wire.beginTransmission(OLED_ADDR);
    Wire.write(0x40);
    Wire.write(oledBuf + i, 16);
    Wire.endTransmission();
  }
}

void oledPixel(int16_t x, int16_t y, uint8_t color) {
  if (x < 0 || x >= (int16_t)OLED_W || y < 0 || y >= (int16_t)OLED_H) return;
  uint16_t idx = ((uint16_t)y >> 3) * OLED_W + (uint16_t)x;
  uint8_t mask = 1 << (y & 7);
  if (color) oledBuf[idx] |= mask;
  else oledBuf[idx] &= ~mask;
}

void oledHLine(int16_t x, int16_t y, int16_t w, uint8_t color) {
  if (y < 0 || y >= (int16_t)OLED_H || w <= 0) return;
  int16_t xEnd = x + w - 1;
  if (x < 0) x = 0;
  if (xEnd >= (int16_t)OLED_W) xEnd = OLED_W - 1;
  for (int16_t xi = x; xi <= xEnd; ++xi) oledPixel(xi, y, color);
}

void oledFillRect(int16_t x, int16_t y, int16_t w, int16_t h, uint8_t color) {
  for (int16_t yi = y; yi < y + h; ++yi) oledHLine(x, yi, w, color);
}

void oledFillCircle(int16_t cx, int16_t cy, int16_t r, uint8_t color) {
  if (r <= 0) { oledPixel(cx, cy, color); return; }
  int32_t r2 = (int32_t)r * r;
  for (int16_t dy = -r; dy <= r; ++dy) {
    int16_t dx = (int16_t)sqrt((double)(r2 - (int32_t)dy * dy));
    oledHLine(cx - dx, cy + dy, 2 * dx + 1, color);
  }
}

void oledDrawCircle(int16_t cx, int16_t cy, int16_t r, uint8_t color) {
  int16_t x = r, y = 0, err = 1 - r;
  while (x >= y) {
    oledPixel(cx + x, cy + y, color); oledPixel(cx + y, cy + x, color);
    oledPixel(cx - y, cy + x, color); oledPixel(cx - x, cy + y, color);
    oledPixel(cx - x, cy - y, color); oledPixel(cx - y, cy - x, color);
    oledPixel(cx + y, cy - x, color); oledPixel(cx + x, cy - y, color);
    y++;
    if (err < 0) err += 2 * y + 1;
    else { x--; err += 2 * (y - x) + 1; }
  }
}

void oledFillRoundRect(int16_t x, int16_t y, int16_t w, int16_t h, int16_t r, uint8_t color) {
  if (w <= 0 || h <= 0) return;
  if (r < 0) r = 0;
  if (r > w / 2) r = w / 2;
  if (r > h / 2) r = h / 2;
  if (h > 2 * r) oledFillRect(x, y + r, w, h - 2 * r, color);
  int32_t r2 = (int32_t)r * r;
  for (int16_t dy = 0; dy <= r; ++dy) {
    int16_t dx = (int16_t)sqrt((double)(r2 - (int32_t)dy * dy));
    oledHLine(x + r - dx, y + r - dy, w - 2 * r + 2 * dx, color);
    oledHLine(x + r - dx, y + h - 1 - r + dy, w - 2 * r + 2 * dx, color);
  }
}

void oledFillTriangle(int16_t x0, int16_t y0, int16_t x1, int16_t y1, int16_t x2, int16_t y2, uint8_t color) {
  if (y0 > y1) { int16_t t = y0; y0 = y1; y1 = t; t = x0; x0 = x1; x1 = t; }
  if (y1 > y2) { int16_t t = y1; y1 = y2; y2 = t; t = x1; x1 = x2; x2 = t; }
  if (y0 > y1) { int16_t t = y0; y0 = y1; y1 = t; t = x0; x0 = x1; x1 = t; }
  if (y0 == y2) return;
  for (int16_t y = y0; y <= y2; ++y) {
    bool secondHalf = (y > y1) || (y1 == y0);
    int16_t segH = secondHalf ? (y2 - y1) : (y1 - y0);
    if (segH == 0) segH = 1;
    int32_t a = x0 + ((int32_t)(x2 - x0) * (y - y0)) / (y2 - y0);
    int32_t b = secondHalf
      ? (x1 + ((int32_t)(x2 - x1) * (y - y1)) / segH)
      : (x0 + ((int32_t)(x1 - x0) * (y - y0)) / segH);
    if (a > b) { int32_t t = a; a = b; b = t; }
    oledHLine((int16_t)a, y, (int16_t)(b - a + 1), color);
  }
}

void oledDrawChar(int16_t x, int16_t y, char c, uint8_t scale) {
  if (c < 0x20 || c > 0x7E) c = ' ';
  uint16_t offset = (uint16_t)(c - 0x20) * 5;
  for (uint8_t col = 0; col < 5; ++col) {
    uint8_t line = pgm_read_byte(&FONT5X7[offset + col]);
    for (uint8_t row = 0; row < 7; ++row) {
      if (line & (1 << row)) {
        if (scale == 1) oledPixel(x + col, y + row, 1);
        else oledFillRect(x + col * scale, y + row * scale, scale, scale, 1);
      }
    }
  }
}

void oledDrawText(int16_t x, int16_t y, const char* str, uint8_t scale) {
  while (*str) {
    oledDrawChar(x, y, *str++, scale);
    x += 6 * scale;
  }
}

// ---------------- Helpers & Protocol ----------------
float lerpf(float a, float b, float t) { return a + (b - a) * t; }

void loadPreset(uint8_t expr) {
  targetExpr = expr;
  switch (expr) {
    case EXPR_HAPPY:     tgtW=76; tgtH=42; tgtR=18; tgtTop=0.06f; tgtBot=0.44f; tgtSlant= 0.00f; tgtPX= 0.00f; tgtPY=-0.10f; tgtPupilR= 8.5f; tgtBounce=-2.0f; break;
    case EXPR_EXCITED:   tgtW=82; tgtH=50; tgtR=22; tgtTop=0.00f; tgtBot=0.28f; tgtSlant= 0.00f; tgtPX= 0.00f; tgtPY=-0.15f; tgtPupilR=11.5f; tgtBounce=-3.0f; break;
    case EXPR_CURIOUS:   tgtW=70; tgtH=44; tgtR=16; tgtTop=0.04f; tgtBot=0.02f; tgtSlant= 0.22f; tgtPX= 0.35f; tgtPY=-0.20f; tgtPupilR= 9.5f; tgtBounce=-1.0f; break;
    case EXPR_SLEEPY:    tgtW=72; tgtH=34; tgtR=14; tgtTop=0.56f; tgtBot=0.12f; tgtSlant= 0.10f; tgtPX= 0.00f; tgtPY= 0.25f; tgtPupilR= 7.5f; tgtBounce= 3.0f; break;
    case EXPR_SURPRISED: tgtW=86; tgtH=54; tgtR=25; tgtTop=0.00f; tgtBot=0.00f; tgtSlant= 0.00f; tgtPX= 0.00f; tgtPY= 0.00f; tgtPupilR= 6.0f; tgtBounce=-2.0f; break;
    case EXPR_SAD:       tgtW=68; tgtH=38; tgtR=16; tgtTop=0.22f; tgtBot=0.08f; tgtSlant= 0.62f; tgtPX=-0.15f; tgtPY= 0.30f; tgtPupilR= 9.0f; tgtBounce= 3.0f; break;
    case EXPR_ANGRY:     tgtW=74; tgtH=38; tgtR=12; tgtTop=0.24f; tgtBot=0.06f; tgtSlant=-0.72f; tgtPX= 0.00f; tgtPY= 0.05f; tgtPupilR= 7.5f; tgtBounce= 1.0f; break;
    default:             tgtW=70; tgtH=42; tgtR=16; tgtTop=0.04f; tgtBot=0.02f; tgtSlant= 0.00f; tgtPX= 0.00f; tgtPY= 0.00f; tgtPupilR= 9.5f; tgtBounce= 0.0f; break;
  }
  inSleepAnim = false;
  sleepAnimDone = false;
}

bool parseExpression(const char* name, uint8_t& out) {
  if (strcasecmp(name, "NEUTRAL") == 0)   { out = EXPR_NEUTRAL;   return true; }
  if (strcasecmp(name, "HAPPY") == 0)     { out = EXPR_HAPPY;     return true; }
  if (strcasecmp(name, "EXCITED") == 0)   { out = EXPR_EXCITED;   return true; }
  if (strcasecmp(name, "CURIOUS") == 0)   { out = EXPR_CURIOUS;   return true; }
  if (strcasecmp(name, "SLEEPY") == 0)    { out = EXPR_SLEEPY;    return true; }
  if (strcasecmp(name, "SURPRISED") == 0) { out = EXPR_SURPRISED; return true; }
  if (strcasecmp(name, "SAD") == 0)       { out = EXPR_SAD;       return true; }
  if (strcasecmp(name, "ANGRY") == 0)     { out = EXPR_ANGRY;     return true; }
  return false;
}

uint32_t crc32Update(uint32_t crc, const uint8_t* data, size_t len) {
  for (size_t i = 0; i < len; ++i) {
    crc ^= data[i];
    for (uint8_t b = 0; b < 8; ++b) crc = (crc & 1) ? ((crc >> 1) ^ 0xEDB88320UL) : (crc >> 1);
  }
  return crc;
}

uint8_t xorChecksum(const uint8_t* data, size_t len) {
  uint8_t x = 0;
  for (size_t i = 0; i < len; ++i) x ^= data[i];
  return x;
}

int8_t hexNibble(char c) {
  if (c >= '0' && c <= '9') return c - '0';
  if (c >= 'A' && c <= 'F') return c - 'A' + 10;
  if (c >= 'a' && c <= 'f') return c - 'a' + 10;
  return -1;
}

bool decodeHex(const char* hex, uint8_t* out, size_t maxOut, size_t& decodedLen) {
  size_t len = strlen(hex);
  if (len == 0 || (len % 2) != 0) return false;
  size_t bytes = len / 2;
  if (bytes > maxOut) return false;
  for (size_t i = 0; i < bytes; ++i) {
    int8_t hi = hexNibble(hex[i * 2]), lo = hexNibble(hex[i * 2 + 1]);
    if (hi < 0 || lo < 0) return false;
    out[i] = (uint8_t)((hi << 4) | lo);
  }
  decodedLen = bytes;
  return true;
}

void setState(uint8_t next) {
  deviceState = next;
  stateEnteredMs = millis();
  if (next == ST_WAKE_ANIMATION) {
    oledCmd(0xAF); // DISPLAYON
    oledSetContrast(oledContrast);
    activeCustomMode = CM_NONE;
    if (wakeAnimEnabled) {
      inWakeAnim = true; wakeAnimDone = false; inSleepAnim = false; sleepAnimDone = false;
      wakeStartMs = millis(); curTop = 1.0f;
      loadPreset(EXPR_HAPPY);
    } else {
      loadPreset(defaultExpr);
      deviceState = ST_IDLE_EYE;
    }
  } else if (next == ST_IDLE_EYE) {
    activeCustomMode = CM_NONE;
    loadPreset(defaultExpr);
  } else if (next == ST_SLEEP_ANIMATION) {
    activeCustomMode = CM_NONE;
    inSleepAnim = true; sleepAnimDone = false; inWakeAnim = false;
    sleepStartMs = millis();
    loadPreset(EXPR_SLEEPY);
  } else if (next == ST_LOW_POWER_SLEEP) {
    oledSetContrast(0);
    oledCmd(0xAE); // DISPLAYOFF
  }
}

void wakeIfSleeping() {
  lastActivityMs = millis();
  if (deviceState == ST_LOW_POWER_SLEEP || deviceState == ST_SLEEP_ANIMATION) {
    setState(ST_WAKE_ANIMATION);
  }
}

void renderEye(uint32_t nowMs) {
  float dtScale = constrain((nowMs - lastFrameMs) / 25.0f, 0.3f, 2.5f);
  lastFrameMs = nowMs;
  float alpha = constrain(lerpRate * dtScale, 0.05f, 0.65f);

  if (inWakeAnim && (nowMs - wakeStartMs > 1300)) { inWakeAnim = false; wakeAnimDone = true; }
  if (inSleepAnim) {
    float p = constrain((nowMs - sleepStartMs) / 1100.0f, 0.0f, 1.0f);
    tgtTop = 0.55f + 0.45f * p;
    tgtBot = 0.15f + 0.25f * p;
    if (p >= 1.0f) sleepAnimDone = true;
  }

  if (idleEnabled && !inSleepAnim) {
    if (nowMs >= nextBlinkMs && !blinking) {
      blinking = true; blinkStartMs = nowMs;
      if (doubleBlinkLeft == 0 && random(0, 100) < 22) {
        doubleBlinkLeft = 1; nextBlinkMs = nowMs + 280;
      } else {
        doubleBlinkLeft = 0; nextBlinkMs = nowMs + random(2200, 6000);
      }
    }
    if (nowMs >= nextSaccadeMs && nowMs >= manualGazeUntilMs) {
      if (random(0, 100) < 35) { tgtGazeX = 0; tgtGazeY = 0; }
      else { tgtGazeX = random(-85, 86) / 100.0f; tgtGazeY = random(-45, 46) / 100.0f; }
      nextSaccadeMs = nowMs + random(900, 3200);
    }
  }

  curW = lerpf(curW, tgtW, alpha);
  curH = lerpf(curH, tgtH, alpha);
  curR = lerpf(curR, tgtR, alpha);
  curTop = lerpf(curTop, tgtTop, alpha);
  curBot = lerpf(curBot, tgtBot, alpha);
  curSlant = lerpf(curSlant, tgtSlant, alpha);
  curPupilR = lerpf(curPupilR, tgtPupilR, alpha);
  curBounce = lerpf(curBounce, tgtBounce, alpha);

  float gxT = (nowMs < manualGazeUntilMs) ? tgtGazeX : (tgtGazeX + tgtPX * 0.4f);
  float gyT = (nowMs < manualGazeUntilMs) ? tgtGazeY : (tgtGazeY + tgtPY * 0.4f);
  gazeX = lerpf(gazeX, constrain(gxT, -1.0f, 1.0f), alpha * 1.4f);
  gazeY = lerpf(gazeY, constrain(gyT, -1.0f, 1.0f), alpha * 1.4f);

  oledClear();
  float blinkAmt = 0.0f;
  if (blinking) {
    uint32_t el = nowMs - blinkStartMs;
    if (el >= 190) blinking = false;
    else blinkAmt = (el < 95) ? (el / 95.0f) : (1.0f - (el - 95) / 95.0f);
  }

  float breathe = sin(nowMs * 0.0022f);
  int16_t cx = 64 + (int16_t)(gazeX * 7.0f);
  int16_t cy = 32 + (int16_t)(curBounce + breathe + gazeY * 3.5f);
  int16_t w = (int16_t)curW, h = (int16_t)curH;
  int16_t r = constrain((int16_t)curR, 2, min(w, h) / 2);
  int16_t x0 = cx - w / 2, y0 = cy - h / 2;

  oledFillRoundRect(x0, y0, w, h, r, 1);

  int16_t px = cx + (int16_t)(gazeX * (w * 0.18f));
  int16_t py = cy + (int16_t)(gazeY * (h * 0.16f));
  int16_t pr = (int16_t)curPupilR;
  if (pr >= 3) {
    oledFillCircle(px, py, pr, 0);
    oledFillCircle(px - pr / 3, py - pr / 3, max(1, pr / 3), 1);
  }

  float effTop = constrain(curTop + blinkAmt * (1.0f - curTop), 0.0f, 1.0f);
  float effBot = constrain(curBot + blinkAmt * 0.15f, 0.0f, 1.0f);
  int16_t topCut = (int16_t)(h * effTop);
  int16_t botCut = (int16_t)(h * effBot);
  if (topCut > 0) oledFillRect(x0 - 2, y0 - 4, w + 4, topCut + 4, 0);
  if (botCut > 0) oledFillRect(x0 - 2, y0 + h - botCut, w + 4, botCut + 4, 0);

  if (fabs(curSlant) > 0.05f) {
    int16_t slantDrop = (int16_t)(curSlant * 13.0f);
    int16_t topLineY = y0 + topCut;
    if (slantDrop < 0) {
      oledFillTriangle(x0, topLineY - 2, cx, topLineY - slantDrop, x0 + w, topLineY - 2, 0);
    } else {
      oledFillTriangle(x0, topLineY - 2, x0, topLineY + slantDrop, cx, topLineY - 2, 0);
      oledFillTriangle(x0 + w, topLineY - 2, x0 + w, topLineY + slantDrop, cx, topLineY - 2, 0);
    }
  }
  if (targetExpr == EXPR_HAPPY && !blinking && effTop < 0.3f) {
    oledFillCircle(cx, y0 + h + 6, w / 2 - 4, 0);
  }
  if (effTop + effBot >= 0.94f) {
    oledHLine(x0 + 8, cy, w - 16, 1);
    oledHLine(x0 + 10, cy + 1, w - 20, 1);
  }
  oledDisplay();
}

void renderStaticText() {
  oledClear();
  uint8_t len = strlen(currentText);
  uint8_t scale = (len <= 10) ? 2 : 1;
  int16_t tw = len * 6 * scale;
  int16_t x = 4;
  if (textAlign == 1 && tw < 124) x = (128 - tw) / 2;
  else if (textAlign == 2 && tw < 124) x = 124 - tw;
  int16_t y = (64 - 7 * scale) / 2;
  oledDrawText(x, y, currentText, scale);
  oledDisplay();
}

void renderScrollText() {
  oledClear();
  oledDrawText(scrollX, 25, currentText, 2);
  oledDisplay();
  int16_t tw = strlen(currentText) * 12;
  scrollX -= scrollSpeed;
  if (scrollX < -tw - 8) scrollX = 128;
}

void renderBuiltinAnim() {
  oledClear();
  animPhase += 0.09f * (animSpeed / 5.0f);
  if (strcasecmp(activeAnim, "ORB") == 0) {
    int16_t x = 64 + (int16_t)(cos(animPhase) * 44.0f);
    int16_t y = 32 + (int16_t)(sin(animPhase * 1.7f) * 18.0f);
    oledFillCircle(x, y, 8, 1);
    oledDrawCircle(x, y, 13, 1);
  } else if (strcasecmp(activeAnim, "HEARTBEAT") == 0) {
    for (int16_t x = 0; x < 128; ++x) {
      float p = fmod((x * 0.09f) - animPhase * 2.0f, 6.283f);
      if (p < 0) p += 6.283f;
      int16_t y = (p > 2.5f && p < 2.9f) ? 14 : (p >= 2.9f && p < 3.2f) ? 50 : (p >= 3.2f && p < 3.6f) ? 24 : 32;
      oledPixel(x, y, 1);
    }
  } else if (strcasecmp(activeAnim, "AUDIO_BARS") == 0) {
    for (uint8_t i = 0; i < 16; ++i) {
      uint8_t h = 8 + (uint8_t)((sin(animPhase * 2.0f + i * 0.65f) + 1.0f) * 24.0f);
      oledFillRect(i * 8 + 1, 64 - h, 6, h, 1);
    }
  } else {
    for (uint8_t i = 0; i < 24; ++i) {
      oledFillRect((i * 37 + (int16_t)(animPhase * 18.0f * ((i % 3) + 1))) % 128, (i * 19) % 64, 2, 2, 1);
    }
  }
  oledDisplay();
}

void sendStatus() {
  btSerial.print(F("STATUS|STATE="));
  btSerial.print(deviceState == ST_IDLE_EYE ? F("IDLE_EYE") :
                 deviceState == ST_CUSTOM_DISPLAY ? F("CUSTOM_DISPLAY") :
                 deviceState == ST_LOW_POWER_SLEEP ? F("LOW_POWER_SLEEP") : F("ACTIVE"));
  btSerial.print(F("|EXPR="));
  btSerial.print(targetExpr == EXPR_HAPPY ? F("HAPPY") :
                 targetExpr == EXPR_EXCITED ? F("EXCITED") :
                 targetExpr == EXPR_CURIOUS ? F("CURIOUS") :
                 targetExpr == EXPR_SLEEPY ? F("SLEEPY") :
                 targetExpr == EXPR_SURPRISED ? F("SURPRISED") :
                 targetExpr == EXPR_SAD ? F("SAD") :
                 targetExpr == EXPR_ANGRY ? F("ANGRY") : F("NEUTRAL"));
  btSerial.print(F("|MODE=EYE|BATT=100|VOLT=5000|FW=1.2.0|UPTIME="));
  btSerial.println(millis() / 1000UL);
}

void handleCommand(char* line) {
  if (line[0] == '\0') return;
  char* sep = strchr(line, '|');
  char* rest = nullptr;
  if (sep) { *sep = '\0'; rest = sep + 1; }

  if (strcasecmp(line, "PING") == 0) { btSerial.println(F("OK|PONG")); return; }
  if (strcasecmp(line, "STATUS") == 0) { sendStatus(); return; }
  wakeIfSleeping();

  if (strcasecmp(line, "CLEAR") == 0) {
    activeCustomMode = CM_NONE;
    oledClear(); oledDisplay();
    btSerial.println(F("OK|CLEAR"));
    return;
  }
  if (strcasecmp(line, "TEXT") == 0 && rest) {
    char* aSep = strchr(rest, '|');
    if (aSep) {
      *aSep = '\0';
      textAlign = (strcasecmp(rest, "LEFT") == 0) ? 0 : (strcasecmp(rest, "RIGHT") == 0) ? 2 : 1;
      strncpy(currentText, aSep + 1, sizeof(currentText) - 1);
    } else {
      textAlign = 1;
      strncpy(currentText, rest, sizeof(currentText) - 1);
    }
    currentText[sizeof(currentText) - 1] = '\0';
    activeCustomMode = CM_STATIC_TEXT;
    setState(ST_CUSTOM_DISPLAY);
    renderStaticText();
    btSerial.println(F("OK|TEXT"));
    return;
  }
  if (strcasecmp(line, "SCROLL") == 0 && rest) {
    char* sSep = strchr(rest, '|');
    if (sSep) {
      *sSep = '\0';
      int spd = atoi(rest);
      if (spd >= 1 && spd <= 10) scrollSpeed = (uint8_t)spd;
      strncpy(currentText, sSep + 1, sizeof(currentText) - 1);
    } else {
      strncpy(currentText, rest, sizeof(currentText) - 1);
    }
    currentText[sizeof(currentText) - 1] = '\0';
    scrollX = 128;
    activeCustomMode = CM_SCROLL_TEXT;
    setState(ST_CUSTOM_DISPLAY);
    btSerial.println(F("OK|SCROLL"));
    return;
  }
  if (strcasecmp(line, "EYE") == 0 && rest) {
    if (strcasecmp(rest, "BLINK") == 0) { setState(ST_IDLE_EYE); blinking = true; blinkStartMs = millis(); }
    else if (strcasecmp(rest, "SLEEP") == 0) { setState(ST_SLEEP_ANIMATION); }
    else if (strcasecmp(rest, "WAKE") == 0) { setState(ST_WAKE_ANIMATION); }
    else if (strcasecmp(rest, "IDLE") == 0) { idleEnabled = true; setState(ST_IDLE_EYE); }
    else if (strcasecmp(rest, "LOOK_LEFT") == 0) { setState(ST_IDLE_EYE); tgtGazeX = -0.9f; tgtGazeY = 0; manualGazeUntilMs = millis() + 3500; }
    else if (strcasecmp(rest, "LOOK_RIGHT") == 0) { setState(ST_IDLE_EYE); tgtGazeX = 0.9f; tgtGazeY = 0; manualGazeUntilMs = millis() + 3500; }
    else if (strcasecmp(rest, "LOOK_CENTER") == 0) { setState(ST_IDLE_EYE); tgtGazeX = 0; tgtGazeY = 0; manualGazeUntilMs = millis() + 3500; }
    else {
      uint8_t expr = EXPR_NEUTRAL;
      if (parseExpression(rest, expr)) {
        activeCustomMode = CM_NONE; deviceState = ST_IDLE_EYE; stateEnteredMs = millis();
        loadPreset(expr);
      } else { btSerial.println(F("ERR|BAD_EXPR")); return; }
    }
    btSerial.print(F("OK|EYE|")); btSerial.println(rest);
    return;
  }
  if (strcasecmp(line, "ANIM") == 0 && rest) {
    if (strcasecmp(rest, "STOP") == 0) setState(ST_IDLE_EYE);
    else {
      strncpy(activeAnim, rest, sizeof(activeAnim) - 1); activeAnim[sizeof(activeAnim) - 1] = '\0';
      animPhase = 0.0f; activeCustomMode = CM_BUILTIN_ANIM; setState(ST_CUSTOM_DISPLAY);
    }
    btSerial.print(F("OK|ANIM|")); btSerial.println(rest);
    return;
  }
  if (strcasecmp(line, "CFG") == 0 && rest) {
    char* vSep = strchr(rest, '|');
    if (!vSep) { btSerial.println(F("ERR|BAD_CFG")); return; }
    *vSep = '\0';
    const char* val = vSep + 1;
    if (strcasecmp(rest, "SLEEP_MS") == 0) sleepTimeoutMs = max(5000L, atol(val));
    else if (strcasecmp(rest, "DISPLAY_MS") == 0) customDisplayMs = max(3000L, atol(val));
    else if (strcasecmp(rest, "SPEED") == 0) { animSpeed = constrain(atoi(val), 1, 10); lerpRate = 0.07f + animSpeed * 0.022f; }
    else if (strcasecmp(rest, "CONTRAST") == 0) { oledContrast = constrain(atoi(val), 0, 255); oledSetContrast(oledContrast); }
    else if (strcasecmp(rest, "WAKE_ANIM") == 0) wakeAnimEnabled = (strcmp(val, "1") == 0);
    else if (strcasecmp(rest, "DEFAULT_EXPR") == 0) parseExpression(val, defaultExpr);
    btSerial.print(F("OK|CFG|")); btSerial.println(rest);
    return;
  }
  if (strcasecmp(line, "IMG_START") == 0 && rest) {
    char* p1 = strchr(rest, '|');
    char* p2 = p1 ? strchr(p1 + 1, '|') : nullptr;
    char* p3 = p2 ? strchr(p2 + 1, '|') : nullptr;
    char* p4 = p3 ? strchr(p3 + 1, '|') : nullptr;
    if (!p4 || atoi(rest) != 128 || atoi(p1 + 1) != 64 || atoi(p2 + 1) != FRAME_BYTES) {
      btSerial.println(F("ERR|IMG_SIZE")); return;
    }
    rxExpectedCrc = strtoul(p4 + 1, nullptr, 16);
    rxRunningCrc = 0xFFFFFFFFUL;
    rxExpectedChunk = 0;
    rxActive = true;
    oledClear();
    btSerial.println(F("OK|IMG_START"));
    return;
  }
  if (strcasecmp(line, "IMG_DATA") == 0 && rest) {
    if (!rxActive) { btSerial.println(F("NAK|0|NO_SESSION")); return; }
    char* p1 = strchr(rest, '|');
    char* p2 = p1 ? strchr(p1 + 1, '|') : nullptr;
    if (!p2) { btSerial.println(F("NAK|0|MALFORMED")); return; }
    *p1 = '\0'; *p2 = '\0';
    int idx = atoi(rest);
    uint8_t temp[64]; size_t len = 0;
    if (!decodeHex(p1 + 1, temp, sizeof(temp), len) || xorChecksum(temp, len) != strtoul(p2 + 1, nullptr, 16)) {
      btSerial.print(F("NAK|")); btSerial.print(idx); btSerial.println(F("|ERR"));
      return;
    }
    if (idx == rxExpectedChunk) {
      rxRunningCrc = crc32Update(rxRunningCrc, temp, len);
      rxExpectedChunk++;
    }
    // Unpack horizontal 1-bit row-major chunk directly into SSD1306 page buffer
    uint16_t basePos = (uint16_t)idx * 64;
    for (size_t i = 0; i < len; ++i) {
      uint16_t pos = basePos + i;
      uint16_t y = pos >> 4;
      if (y >= OLED_H) break;
      uint16_t xBase = (pos & 0x0F) << 3;
      uint8_t byteVal = temp[i];
      for (uint8_t bit = 0; bit < 8; ++bit) {
        if (byteVal & (0x80 >> bit)) oledPixel(xBase + bit, y, 1);
      }
    }
    btSerial.print(F("ACK|")); btSerial.println(idx);
    return;
  }
  if (strcasecmp(line, "IMG_END") == 0) {
    if (!rxActive) { btSerial.println(F("ERR|IMG_END")); return; }
    rxActive = false;
    if ((rxRunningCrc ^ 0xFFFFFFFFUL) != rxExpectedCrc) { btSerial.println(F("ERR|IMG_CRC")); return; }
    activeCustomMode = CM_BITMAP;
    setState(ST_CUSTOM_DISPLAY);
    oledDisplay();
    btSerial.println(F("OK|IMG_END"));
    return;
  }
  btSerial.println(F("ERR|UNKNOWN_CMD"));
}

void setup() {
  Serial.begin(9600);
  btSerial.begin(9600); // HC-05 / HC-06 default baud rate

  if (!oledBegin()) {
    Serial.println(F("[NanoCast] SSD1306 not found at 0x3C - check A4/A5 wiring"));
    for (;;) delay(1000);
  }

  lastFrameMs = millis();
  lastActivityMs = millis();
  oledSetContrast(oledContrast);
  setState(ST_WAKE_ANIMATION);
  Serial.println(F("[NanoCast] Ready! Pair HC-05 (PIN 1234) and connect."));
}

void loop() {
  uint32_t now = millis();

  while (btSerial.available()) {
    char c = (char)btSerial.read();
    if (c == '\n') {
      cmdLine[cmdLen] = '\0';
      handleCommand(cmdLine);
      cmdLen = 0;
    } else if (c != '\r') {
      if (cmdLen < sizeof(cmdLine) - 1) cmdLine[cmdLen++] = c;
    }
  }

  switch (deviceState) {
    case ST_WAKE_ANIMATION:
      renderEye(now);
      if (wakeAnimDone) setState(ST_IDLE_EYE);
      break;
    case ST_IDLE_EYE:
      renderEye(now);
      if (now - lastActivityMs >= sleepTimeoutMs) setState(ST_SLEEP_ANIMATION);
      break;
    case ST_CUSTOM_DISPLAY:
      if (activeCustomMode == CM_SCROLL_TEXT) renderScrollText();
      else if (activeCustomMode == CM_BUILTIN_ANIM) renderBuiltinAnim();
      if (now - stateEnteredMs >= customDisplayMs) setState(ST_IDLE_EYE);
      break;
    case ST_SLEEP_ANIMATION:
      renderEye(now);
      if (sleepAnimDone) setState(ST_LOW_POWER_SLEEP);
      break;
    case ST_LOW_POWER_SLEEP:
      set_sleep_mode(SLEEP_MODE_IDLE);
      sleep_enable();
      sleep_mode();
      sleep_disable();
      return;
    default:
      setState(ST_IDLE_EYE);
      break;
  }
  delay(25);
}
