#include "EyeRenderer.h"
#include <math.h>

void EyeRenderer::begin(Adafruit_SSD1306* display) {
  _display = display;
  _targetExpr = EyeExpression::NEUTRAL;
  _target = presetFor(_targetExpr);
  _current = _target;
  _current.topLid = 1.0f; // Start closed for boot wake-up
  _lastFrameMs = millis();
  _nextBlinkMs = millis() + 2000;
  _nextSaccadeMs = millis() + 1200;
  setSpeed(_speed1to10);
}

EyeParams EyeRenderer::presetFor(EyeExpression expr) {
  // Parametric twin-eye presets (per-eye dimensions on 128x64 OLED)
  switch (expr) {
    case EyeExpression::HAPPY:
      return { 40, 38, 13, 0.04f, 0.44f, 0.00f,  0.00f, -0.10f, 6.0f, -2.0f, 1.00f, false };
    case EyeExpression::EXCITED:
      return { 44, 44, 15, 0.00f, 0.24f, 0.00f,  0.00f, -0.12f, 8.0f, -2.5f, 1.00f, false };
    case EyeExpression::CURIOUS:
      // Distinct from NEUTRAL: right eye opens wider, tilted attentive brow, side-upward glance & iris ring
      return { 36, 38, 12, 0.08f, 0.02f, 0.16f,  0.45f, -0.22f, 6.5f, -1.0f, 1.16f, true };
    case EyeExpression::SLEEPY:
      return { 40, 32, 11, 0.56f, 0.12f, 0.10f,  0.00f,  0.25f, 5.5f,  2.5f, 1.00f, false };
    case EyeExpression::SURPRISED:
      return { 46, 48, 18, 0.00f, 0.00f, 0.00f,  0.00f,  0.00f, 4.5f, -1.5f, 1.00f, false };
    case EyeExpression::SAD:
      return { 38, 36, 12, 0.20f, 0.08f, 0.65f, -0.15f,  0.30f, 6.5f,  2.5f, 1.00f, false };
    case EyeExpression::ANGRY:
      return { 40, 36, 10, 0.22f, 0.06f,-0.75f,  0.00f,  0.05f, 5.5f,  1.0f, 1.00f, false };
    case EyeExpression::LOVE:
      return { 40, 38, 16, 0.02f, 0.18f, 0.00f,  0.00f, -0.05f, 7.5f, -1.5f, 1.00f, true };
    case EyeExpression::NEUTRAL:
    default:
      // Classic calm symmetric robotic eyes
      return { 38, 38, 12, 0.04f, 0.02f, 0.00f,  0.00f,  0.00f, 7.0f,  0.0f, 1.00f, false };
  }
}

void EyeRenderer::setExpression(EyeExpression expr) {
  _targetExpr = expr;
  _target = presetFor(expr);
  _inSleepAnim = false;
  _sleepAnimDone = false;
  _inWakeAnim = false;
  _wakeAnimDone = false;
}

const char* EyeRenderer::expressionName() const {
  switch (_targetExpr) {
    case EyeExpression::HAPPY:     return "HAPPY";
    case EyeExpression::EXCITED:   return "EXCITED";
    case EyeExpression::CURIOUS:   return "CURIOUS";
    case EyeExpression::SLEEPY:    return "SLEEPY";
    case EyeExpression::SURPRISED: return "SURPRISED";
    case EyeExpression::SAD:       return "SAD";
    case EyeExpression::ANGRY:     return "ANGRY";
    case EyeExpression::LOVE:      return "LOVE";
    case EyeExpression::NEUTRAL:
    default:                       return "NEUTRAL";
  }
}

bool EyeRenderer::parseExpression(const String& name, EyeExpression& out) {
  String u = name;
  u.toUpperCase();
  u.trim();
  if (u == "NEUTRAL")   { out = EyeExpression::NEUTRAL;   return true; }
  if (u == "HAPPY")     { out = EyeExpression::HAPPY;     return true; }
  if (u == "EXCITED")   { out = EyeExpression::EXCITED;   return true; }
  if (u == "CURIOUS")   { out = EyeExpression::CURIOUS;   return true; }
  if (u == "SLEEPY")    { out = EyeExpression::SLEEPY;    return true; }
  if (u == "SURPRISED") { out = EyeExpression::SURPRISED; return true; }
  if (u == "SAD")       { out = EyeExpression::SAD;       return true; }
  if (u == "ANGRY")     { out = EyeExpression::ANGRY;     return true; }
  if (u == "LOVE")      { out = EyeExpression::LOVE;      return true; }
  return false;
}

void EyeRenderer::setSpeed(uint8_t speed1to10) {
  _speed1to10 = static_cast<uint8_t>(constrain(static_cast<int>(speed1to10), 1, 10));
  // Smooth interpolation rate per 16.7ms step: speed 1 = slow (0.045), speed 10 = snappy (0.36)
  _lerpRate = 0.01f + (_speed1to10 * 0.035f);
  // Blink, wake, and sleep durations scale inversely with speed setting
  _blinkDurationMs = static_cast<uint32_t>(constrain(340 - static_cast<int>(_speed1to10) * 22, 110, 340));
  _wakeDurationMs = static_cast<uint32_t>(constrain(1700 - static_cast<int>(_speed1to10) * 90, 750, 1650));
  _sleepDurationMs = static_cast<uint32_t>(constrain(1600 - static_cast<int>(_speed1to10) * 80, 750, 1550));
}

void EyeRenderer::setIdleEnabled(bool enabled) {
  _idleEnabled = enabled;
  if (enabled) {
    uint32_t now = millis();
    _nextBlinkMs = now + 900;
    _nextSaccadeMs = now + 600;
  }
}

void EyeRenderer::setLook(float gazeX, float gazeY, uint32_t holdMs) {
  _targetGazeX = constrain(gazeX, -1.0f, 1.0f);
  _targetGazeY = constrain(gazeY, -1.0f, 1.0f);
  _manualGazeUntilMs = millis() + holdMs;
}

void EyeRenderer::cancelSleepAndWakeFlags() {
  _inWakeAnim = false;
  _wakeAnimDone = false;
  _inSleepAnim = false;
  _sleepAnimDone = false;
}

void EyeRenderer::triggerBlink() {
  _inSleepAnim = false;
  _sleepAnimDone = false;
  _inWakeAnim = false;
  // Reset blink timer cleanly so repeated taps always trigger a visible blink
  _blinking = true;
  _blinkStartMs = millis();
}

void EyeRenderer::triggerWakeSequence() {
  _inWakeAnim = true;
  _wakeAnimDone = false;
  _inSleepAnim = false;
  _sleepAnimDone = false;
  _blinking = false;
  _wakeStartMs = millis();
  _current.topLid = 1.0f;
  _current.bottomLid = 0.25f;
  _targetExpr = EyeExpression::HAPPY;
  _target = presetFor(EyeExpression::HAPPY);
}

void EyeRenderer::triggerSleepSequence() {
  _inSleepAnim = true;
  _sleepAnimDone = false;
  _inWakeAnim = false;
  _wakeAnimDone = false;
  _blinking = false;
  _sleepStartMs = millis();
  _targetExpr = EyeExpression::SLEEPY;
  _target = presetFor(EyeExpression::SLEEPY);
}

void EyeRenderer::update(uint32_t nowMs) {
  float dtScale = constrain((nowMs - _lastFrameMs) / 16.67f, 0.25f, 2.5f);
  _lastFrameMs = nowMs;
  float alpha = constrain(_lerpRate * dtScale, 0.03f, 0.68f);

  // Wake sequence: open lids cheerfully, then signal completion
  if (_inWakeAnim) {
    uint32_t elapsed = nowMs - _wakeStartMs;
    if (elapsed >= _wakeDurationMs) {
      _inWakeAnim = false;
      _wakeAnimDone = true;
    }
  }

  // Sleep sequence: smoothly droop and seal eyelids
  if (_inSleepAnim) {
    uint32_t elapsed = nowMs - _sleepStartMs;
    float p = constrain(static_cast<float>(elapsed) / static_cast<float>(_sleepDurationMs), 0.0f, 1.0f);
    _target.topLid = 0.50f + 0.50f * p;
    _target.bottomLid = 0.14f + 0.26f * p;
    if (p >= 1.0f) {
      _inSleepAnim = false;
      _sleepAnimDone = true;
    }
  }

  // Natural non-repetitive idle saccades & blinks (scaled by speed)
  if (_idleEnabled && !_inSleepAnim && !_sleepAnimDone) {
    if (nowMs >= _nextBlinkMs && !_blinking) {
      _blinking = true;
      _blinkStartMs = nowMs;
      uint32_t minGap = static_cast<uint32_t>(constrain(3200 - _speed1to10 * 180, 1200, 3200));
      uint32_t maxGap = minGap + 3000;
      if (_doubleBlinkRemaining == 0 && random(0, 100) < 22) {
        _doubleBlinkRemaining = 1;
        _nextBlinkMs = nowMs + _blinkDurationMs + 110;
      } else {
        _doubleBlinkRemaining = 0;
        _nextBlinkMs = nowMs + random(minGap, maxGap);
      }
    }

    if (nowMs >= _nextSaccadeMs && nowMs >= _manualGazeUntilMs) {
      float r = random(0, 100) / 100.0f;
      if (r < 0.35f) {
        _targetGazeX = 0.0f;
        _targetGazeY = 0.0f;
      } else {
        _targetGazeX = random(-85, 86) / 100.0f;
        _targetGazeY = random(-45, 46) / 100.0f;
      }
      uint32_t minSac = static_cast<uint32_t>(constrain(1800 - _speed1to10 * 110, 600, 1800));
      _nextSaccadeMs = nowMs + random(minSac, minSac + 1800);
    }
  }

  // Smoothly interpolate all geometric parameters
  _current.width         = lerpf(_current.width, _target.width, alpha);
  _current.height        = lerpf(_current.height, _target.height, alpha);
  _current.cornerRadius  = lerpf(_current.cornerRadius, _target.cornerRadius, alpha);
  _current.topLid        = lerpf(_current.topLid, _target.topLid, alpha);
  _current.bottomLid     = lerpf(_current.bottomLid, _target.bottomLid, alpha);
  _current.upperSlant    = lerpf(_current.upperSlant, _target.upperSlant, alpha);
  _current.pupilRadius   = lerpf(_current.pupilRadius, _target.pupilRadius, alpha);
  _current.bounceY       = lerpf(_current.bounceY, _target.bounceY, alpha);
  _current.rightEyeScale = lerpf(_current.rightEyeScale, _target.rightEyeScale, alpha);
  _current.irisRing      = _target.irisRing;

  float gxTarget = (nowMs < _manualGazeUntilMs) ? _targetGazeX : (_targetGazeX + _target.pupilX * 0.45f);
  float gyTarget = (nowMs < _manualGazeUntilMs) ? _targetGazeY : (_targetGazeY + _target.pupilY * 0.45f);
  float gazeAlpha = constrain(alpha * 1.4f, 0.04f, 0.78f);
  _gazeX = lerpf(_gazeX, constrain(gxTarget, -1.0f, 1.0f), gazeAlpha);
  _gazeY = lerpf(_gazeY, constrain(gyTarget, -1.0f, 1.0f), gazeAlpha);

  render(nowMs);
}

void EyeRenderer::drawSingleEye(int16_t cx, int16_t cy, int16_t w, int16_t h, int16_t r,
                                bool isRightEye, float blinkAmount) {
  int16_t x0 = cx - w / 2;
  int16_t y0 = cy - h / 2;

  // 1. Sclera rounded rectangle
  _display->fillRoundRect(x0, y0, w, h, r, SSD1306_WHITE);

  // 2. Pupil + optional Curious iris ring + specular highlight
  int16_t px = cx + static_cast<int16_t>(_gazeX * (w * 0.20f));
  int16_t py = cy + static_cast<int16_t>(_gazeY * (h * 0.16f));
  int16_t pr = static_cast<int16_t>(_current.pupilRadius);

  if (_current.irisRing && pr >= 3) {
    // Distinct curious outer iris ring around pupil
    _display->drawCircle(px, py, pr + 3, SSD1306_BLACK);
  }
  if (pr >= 2) {
    _display->fillCircle(px, py, pr, SSD1306_BLACK);
    _display->fillCircle(px - pr / 3, py - pr / 3, max<int16_t>(1, pr / 3), SSD1306_WHITE);
  }

  // 3. Top and bottom eyelids (combining expression lids + blink)
  float effTop = constrain(_current.topLid + blinkAmount * (1.0f - _current.topLid), 0.0f, 1.0f);
  float effBot = constrain(_current.bottomLid + blinkAmount * 0.15f, 0.0f, 1.0f);

  int16_t topCut = static_cast<int16_t>(h * effTop);
  int16_t botCut = static_cast<int16_t>(h * effBot);

  if (topCut > 0) {
    _display->fillRect(x0 - 2, y0 - 4, w + 4, topCut + 4, SSD1306_BLACK);
  }
  if (botCut > 0) {
    _display->fillRect(x0 - 2, y0 + h - botCut, w + 4, botCut + 4, SSD1306_BLACK);
  }

  // 4. Symmetric twin-eye angled brow slant (Angry inward toward nose, Sad outward)
  if (fabsf(_current.upperSlant) > 0.05f) {
    int16_t slantDrop = static_cast<int16_t>(_current.upperSlant * 10.0f);
    int16_t topLineY = y0 + topCut;
    if (slantDrop < 0) {
      // Angry: inner corner (facing center of face) dips lower than outer corner
      int16_t dip = -slantDrop;
      if (isRightEye) {
        _display->fillTriangle(x0 - 1, topLineY - 2, x0 - 1, topLineY + dip, x0 + w + 1, topLineY - 2, SSD1306_BLACK);
      } else {
        _display->fillTriangle(x0 - 1, topLineY - 2, x0 + w + 1, topLineY + dip, x0 + w + 1, topLineY - 2, SSD1306_BLACK);
      }
    } else {
      // Sad / Curious: outer corner droops downward (or subtle curious tilt on left eye)
      if (!isRightEye) {
        _display->fillTriangle(x0 - 1, topLineY - 2, x0 - 1, topLineY + slantDrop, x0 + w + 1, topLineY - 2, SSD1306_BLACK);
      } else if (_targetExpr != EyeExpression::CURIOUS) {
        _display->fillTriangle(x0 - 1, topLineY - 2, x0 + w + 1, topLineY + slantDrop, x0 + w + 1, topLineY - 2, SSD1306_BLACK);
      }
    }
  }

  // 5. Happy curved cheek arch accent
  if (_targetExpr == EyeExpression::HAPPY && !_blinking && effTop < 0.35f) {
    _display->fillCircle(cx, y0 + h + 4, max<int16_t>(4, w / 2 - 2), SSD1306_BLACK);
  }

  // 6. Crisp horizontal lash line when nearly closed
  if (effTop + effBot >= 0.94f) {
    _display->drawFastHLine(x0 + 4, cy, w - 8, SSD1306_WHITE);
    _display->drawFastHLine(x0 + 6, cy + 1, w - 12, SSD1306_WHITE);
  }
}

void EyeRenderer::render(uint32_t nowMs) {
  if (!_display) return;
  _display->clearDisplay();

  // Active blink closure
  float blinkAmount = 0.0f;
  if (_blinking) {
    uint32_t elapsed = nowMs - _blinkStartMs;
    if (elapsed >= _blinkDurationMs) {
      _blinking = false;
    } else {
      float half = _blinkDurationMs * 0.5f;
      blinkAmount = (elapsed < half)
        ? (elapsed / half)
        : (1.0f - (elapsed - half) / half);
    }
  }

  // Breathing micro-motion scaled subtly with speed
  float breatheFreq = 0.0014f + (_speed1to10 * 0.00022f);
  float breathe = sinf(nowMs * breatheFreq) * 1.1f;

  // Dual eye horizontal centers on 128px wide OLED
  int16_t gazeShiftX = static_cast<int16_t>(_gazeX * 5.0f);
  int16_t baseY = 32 + static_cast<int16_t>(_current.bounceY + breathe + _gazeY * 3.5f);

  int16_t wL = static_cast<int16_t>(_current.width);
  int16_t hL = static_cast<int16_t>(_current.height);
  int16_t rL = static_cast<int16_t>(constrain(static_cast<int>(_current.cornerRadius), 2, static_cast<int>(min<int16_t>(wL, hL) / 2)));

  float rScale = constrain(_current.rightEyeScale, 0.85f, 1.25f);
  int16_t wR = static_cast<int16_t>(_current.width * rScale);
  int16_t hR = static_cast<int16_t>(_current.height * rScale);
  int16_t rR = static_cast<int16_t>(constrain(static_cast<int>(_current.cornerRadius * rScale), 2, static_cast<int>(min<int16_t>(wR, hR) / 2)));

  int16_t cxL = 36 + gazeShiftX;
  int16_t cxR = 92 + gazeShiftX;

  drawSingleEye(cxL, baseY, wL, hL, rL, false, blinkAmount);
  drawSingleEye(cxR, baseY, wR, hR, rR, true, blinkAmount);

  if (_isTalking && !_inSleepAnim && !_sleepAnimDone) {
    int16_t mh = 3 + static_cast<int16_t>((sinf(nowMs * 0.025f) + 1.0f) * 3.5f);
    _display->fillRoundRect(48, 56 - mh / 2, 32, mh, max<int16_t>(1, mh / 2), SSD1306_WHITE);
  }

  _display->display();
}
