#pragma once
#include <Arduino.h>

/**
 * Arduino Nano Cast — Shared Bluetooth Classic SPP Protocol (v1.2.0)
 * Memory-optimized for ATmega328P (2 KB SRAM): zero dynamic String allocations.
 */

namespace NanoProtocol {

static constexpr uint16_t OLED_WIDTH = 128;
static constexpr uint16_t OLED_HEIGHT = 64;
static constexpr size_t FRAME_BYTES = (OLED_WIDTH * OLED_HEIGHT) / 8; // 1024 bytes

enum class DeviceState : uint8_t {
  BOOT = 0,
  WAKE_ANIMATION,
  IDLE_EYE,
  CUSTOM_DISPLAY,
  SLEEP_ANIMATION,
  LOW_POWER_SLEEP
};

inline const __FlashStringHelper* stateToFlash(DeviceState s) {
  switch (s) {
    case DeviceState::BOOT:            return F("BOOT");
    case DeviceState::WAKE_ANIMATION:  return F("WAKE_ANIMATION");
    case DeviceState::IDLE_EYE:        return F("IDLE_EYE");
    case DeviceState::CUSTOM_DISPLAY:  return F("CUSTOM_DISPLAY");
    case DeviceState::SLEEP_ANIMATION: return F("SLEEP_ANIMATION");
    case DeviceState::LOW_POWER_SLEEP: return F("LOW_POWER_SLEEP");
    default:                           return F("UNKNOWN");
  }
}

inline uint32_t crc32(const uint8_t* data, size_t length) {
  uint32_t crc = 0xFFFFFFFFUL;
  for (size_t i = 0; i < length; ++i) {
    crc ^= data[i];
    for (uint8_t b = 0; b < 8; ++b) {
      if (crc & 1) crc = (crc >> 1) ^ 0xEDB88320UL;
      else crc >>= 1;
    }
  }
  return crc ^ 0xFFFFFFFFUL;
}

inline uint8_t xorChecksum(const uint8_t* data, size_t length) {
  uint8_t x = 0;
  for (size_t i = 0; i < length; ++i) x ^= data[i];
  return x;
}

inline int8_t hexNibble(char c) {
  if (c >= '0' && c <= '9') return c - '0';
  if (c >= 'A' && c <= 'F') return c - 'A' + 10;
  if (c >= 'a' && c <= 'f') return c - 'a' + 10;
  return -1;
}

inline bool decodeHex(const char* hex, uint8_t* out, size_t maxOut, size_t& decodedLen) {
  size_t len = strlen(hex);
  if (len == 0 || (len % 2) != 0) return false;
  size_t bytes = len / 2;
  if (bytes > maxOut) return false;
  for (size_t i = 0; i < bytes; ++i) {
    int8_t hi = hexNibble(hex[i * 2]);
    int8_t lo = hexNibble(hex[i * 2 + 1]);
    if (hi < 0 || lo < 0) return false;
    out[i] = static_cast<uint8_t>((hi << 4) | lo);
  }
  decodedLen = bytes;
  return true;
}

} // namespace NanoProtocol
