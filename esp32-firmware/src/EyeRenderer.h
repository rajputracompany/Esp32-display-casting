#pragma once
#include <Arduino.h>
#include <Adafruit_SSD1306.h>

/**
 * ESP32 MiniCast / ライダ — Dual Robotic Eye Animation Engine (128x64 SSD1306)
 *
 * Renders coordinated left & right robotic eyes with independent expressions,
 * blink/wake/sleep sequences, and responsive speed scaling.
 */

enum class EyeExpression : uint8_t {
  NEUTRAL = 0,
  HAPPY,
  EXCITED,
  CURIOUS,
  SLEEPY,
  SURPRISED,
  SAD,
  ANGRY,
  LOVE
};

struct EyeParams {
  float width;        // Per-eye width in px (30..50)
  float height;       // Per-eye height in px (28..52)
  float cornerRadius; // Rounded rect corner radius
  float topLid;       // 0.0 (open) .. 1.0 (closed from top)
  float bottomLid;    // 0.0 (open) .. 1.0 (closed from bottom)
  float upperSlant;   // -1.0 (angry inward) .. +1.0 (sad outward)
  float pupilX;       // Normalized gaze X (-1.0 left .. +1.0 right)
  float pupilY;       // Normalized gaze Y (-1.0 up .. +1.0 down)
  float pupilRadius;  // Inner dark pupil radius in px
  float bounceY;      // Vertical expression offset in px
  float rightEyeScale;// Scale multiplier for right eye (1.0 symmetric, >1.0 curious quirk)
  bool irisRing;      // Extra concentric iris highlight ring (distinguishes CURIOUS on monochrome OLED)
};

class EyeRenderer {
public:
  void begin(Adafruit_SSD1306* display);

  void setExpression(EyeExpression expr);
  EyeExpression getExpression() const { return _targetExpr; }
  const char* expressionName() const;
  static bool parseExpression(const String& name, EyeExpression& out);

  void setSpeed(uint8_t speed1to10);
  uint8_t getSpeed() const { return _speed1to10; }
  void setIdleEnabled(bool enabled);
  bool isIdleEnabled() const { return _idleEnabled; }
  void setLook(float gazeX, float gazeY, uint32_t holdMs = 3500);
  void triggerBlink();
  void triggerWakeSequence();
  void triggerSleepSequence();
  void cancelSleepAndWakeFlags();
  void setTalking(bool talking) { _isTalking = talking; }
  bool isTalking() const { return _isTalking; }

  // Advances interpolation, blinking, and natural saccades, then draws both eyes to OLED
  void update(uint32_t nowMs);
  void render(uint32_t nowMs);

  bool isSleepCloseComplete() const { return _sleepAnimDone; }
  bool isWakeOpenComplete() const { return _wakeAnimDone; }

private:
  Adafruit_SSD1306* _display = nullptr;

  EyeExpression _targetExpr = EyeExpression::NEUTRAL;
  EyeParams _current{};
  EyeParams _target{};

  // Gaze & saccade state
  float _gazeX = 0.0f;
  float _gazeY = 0.0f;
  float _targetGazeX = 0.0f;
  float _targetGazeY = 0.0f;
  uint32_t _nextSaccadeMs = 0;
  uint32_t _manualGazeUntilMs = 0;

  // Blink state
  bool _blinking = false;
  uint32_t _blinkStartMs = 0;
  uint32_t _blinkDurationMs = 190;
  uint32_t _nextBlinkMs = 2400;
  uint8_t _doubleBlinkRemaining = 0;

  // Wake / Sleep transitions
  bool _inWakeAnim = false;
  bool _wakeAnimDone = false;
  uint32_t _wakeStartMs = 0;
  uint32_t _wakeDurationMs = 1100;

  bool _inSleepAnim = false;
  bool _sleepAnimDone = false;
  uint32_t _sleepStartMs = 0;
  uint32_t _sleepDurationMs = 1000;

  bool _idleEnabled = true;
  bool _isTalking = false;
  uint8_t _speed1to10 = 6;
  float _lerpRate = 0.16f;
  uint32_t _lastFrameMs = 0;

  void drawSingleEye(int16_t cx, int16_t cy, int16_t w, int16_t h, int16_t r,
                     bool isRightEye, float blinkAmount);
  static EyeParams presetFor(EyeExpression expr);
  static float lerpf(float a, float b, float t) { return a + (b - a) * t; }
};
