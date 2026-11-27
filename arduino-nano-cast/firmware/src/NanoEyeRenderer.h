#pragma once
#include <Arduino.h>
#include <Adafruit_SSD1306.h>

enum class EyeExpression : uint8_t {
  NEUTRAL = 0,
  HAPPY,
  EXCITED,
  CURIOUS,
  SLEEPY,
  SURPRISED,
  SAD,
  ANGRY
};

struct EyeParams {
  float width;
  float height;
  float cornerRadius;
  float topLid;
  float bottomLid;
  float upperSlant;
  float pupilX;
  float pupilY;
  float pupilRadius;
  float bounceY;
};

class NanoEyeRenderer {
public:
  void begin(Adafruit_SSD1306* display);
  void setExpression(EyeExpression expr);
  EyeExpression getExpression() const { return _targetExpr; }
  const __FlashStringHelper* expressionFlash() const;
  static bool parseExpression(const char* name, EyeExpression& out);

  void setSpeed(uint8_t speed1to10);
  void setIdleEnabled(bool enabled) { _idleEnabled = enabled; }
  void setLook(float gazeX, float gazeY, uint16_t holdMs = 3500);
  void triggerBlink();
  void triggerWakeSequence();
  void triggerSleepSequence();

  void update(uint32_t nowMs);
  void render();

  bool isSleepCloseComplete() const { return _sleepAnimDone; }
  bool isWakeOpenComplete() const { return _wakeAnimDone; }

private:
  Adafruit_SSD1306* _display = nullptr;
  EyeExpression _targetExpr = EyeExpression::NEUTRAL;
  EyeParams _current{};
  EyeParams _target{};

  float _gazeX = 0.0f;
  float _gazeY = 0.0f;
  float _targetGazeX = 0.0f;
  float _targetGazeY = 0.0f;
  uint32_t _nextSaccadeMs = 0;
  uint32_t _manualGazeUntilMs = 0;

  bool _blinking = false;
  uint32_t _blinkStartMs = 0;
  uint32_t _nextBlinkMs = 2200;
  uint8_t _doubleBlinkRemaining = 0;

  bool _inWakeAnim = false;
  bool _wakeAnimDone = false;
  uint32_t _wakeStartMs = 0;

  bool _inSleepAnim = false;
  bool _sleepAnimDone = false;
  uint32_t _sleepStartMs = 0;

  bool _idleEnabled = true;
  float _lerpRate = 0.18f;
  uint32_t _lastFrameMs = 0;

  static EyeParams presetFor(EyeExpression expr);
  static float lerpf(float a, float b, float t) { return a + (b - a) * t; }
};
