#include "NanoEyeRenderer.h"
#include <math.h>
#include <string.h>

void NanoEyeRenderer::begin(Adafruit_SSD1306* display) {
  _display = display;
  _targetExpr = EyeExpression::NEUTRAL;
  _target = presetFor(_targetExpr);
  _current = _target;
  _current.topLid = 1.0f;
  _lastFrameMs = millis();
  _nextBlinkMs = millis() + 2200;
  _nextSaccadeMs = millis() + 1400;
}

EyeParams NanoEyeRenderer::presetFor(EyeExpression expr) {
  switch (expr) {
    case EyeExpression::HAPPY:     return { 76, 42, 18, 0.06f, 0.44f, 0.0f,  0.0f, -0.1f, 8.5f, -2.0f };
    case EyeExpression::EXCITED:   return { 82, 50, 22, 0.00f, 0.28f, 0.0f,  0.0f, -0.15f, 11.5f, -3.0f };
    case EyeExpression::CURIOUS:   return { 70, 44, 16, 0.04f, 0.02f, 0.22f, 0.35f, -0.2f, 9.5f, -1.0f };
    case EyeExpression::SLEEPY:    return { 72, 34, 14, 0.56f, 0.12f, 0.10f, 0.0f, 0.25f, 7.5f, 3.0f };
    case EyeExpression::SURPRISED: return { 86, 54, 25, 0.00f, 0.00f, 0.0f,  0.0f, 0.0f,  6.0f, -2.0f };
    case EyeExpression::SAD:       return { 68, 38, 16, 0.22f, 0.08f, 0.62f, -0.15f, 0.30f, 9.0f, 3.0f };
    case EyeExpression::ANGRY:     return { 74, 38, 12, 0.24f, 0.06f, -0.72f, 0.0f, 0.05f, 7.5f, 1.0f };
    case EyeExpression::NEUTRAL:
    default:                       return { 70, 42, 16, 0.04f, 0.02f, 0.0f,  0.0f, 0.0f,  9.5f, 0.0f };
  }
}

void NanoEyeRenderer::setExpression(EyeExpression expr) {
  _targetExpr = expr;
  _target = presetFor(expr);
  _inSleepAnim = false;
  _sleepAnimDone = false;
}

const __FlashStringHelper* NanoEyeRenderer::expressionFlash() const {
  switch (_targetExpr) {
    case EyeExpression::HAPPY:     return F("HAPPY");
    case EyeExpression::EXCITED:   return F("EXCITED");
    case EyeExpression::CURIOUS:   return F("CURIOUS");
    case EyeExpression::SLEEPY:    return F("SLEEPY");
    case EyeExpression::SURPRISED: return F("SURPRISED");
    case EyeExpression::SAD:       return F("SAD");
    case EyeExpression::ANGRY:     return F("ANGRY");
    default:                       return F("NEUTRAL");
  }
}

bool NanoEyeRenderer::parseExpression(const char* name, EyeExpression& out) {
  if (strcasecmp(name, "NEUTRAL") == 0)   { out = EyeExpression::NEUTRAL;   return true; }
  if (strcasecmp(name, "HAPPY") == 0)     { out = EyeExpression::HAPPY;     return true; }
  if (strcasecmp(name, "EXCITED") == 0)   { out = EyeExpression::EXCITED;   return true; }
  if (strcasecmp(name, "CURIOUS") == 0)   { out = EyeExpression::CURIOUS;   return true; }
  if (strcasecmp(name, "SLEEPY") == 0)    { out = EyeExpression::SLEEPY;    return true; }
  if (strcasecmp(name, "SURPRISED") == 0) { out = EyeExpression::SURPRISED; return true; }
  if (strcasecmp(name, "SAD") == 0)       { out = EyeExpression::SAD;       return true; }
  if (strcasecmp(name, "ANGRY") == 0)     { out = EyeExpression::ANGRY;     return true; }
  return false;
}

void NanoEyeRenderer::setSpeed(uint8_t speed1to10) {
  uint8_t clamped = constrain(speed1to10, 1, 10);
  _lerpRate = 0.07f + (clamped * 0.022f);
}

void NanoEyeRenderer::setLook(float gazeX, float gazeY, uint16_t holdMs) {
  _targetGazeX = constrain(gazeX, -1.0f, 1.0f);
  _targetGazeY = constrain(gazeY, -1.0f, 1.0f);
  _manualGazeUntilMs = millis() + holdMs;
}

void NanoEyeRenderer::triggerBlink() {
  if (!_blinking && !_inSleepAnim) {
    _blinking = true;
    _blinkStartMs = millis();
  }
}

void NanoEyeRenderer::triggerWakeSequence() {
  _inWakeAnim = true;
  _wakeAnimDone = false;
  _inSleepAnim = false;
  _sleepAnimDone = false;
  _wakeStartMs = millis();
  _current.topLid = 1.0f;
  setExpression(EyeExpression::HAPPY);
}

void NanoEyeRenderer::triggerSleepSequence() {
  _inSleepAnim = true;
  _sleepAnimDone = false;
  _inWakeAnim = false;
  _sleepStartMs = millis();
  setExpression(EyeExpression::SLEEPY);
}

void NanoEyeRenderer::update(uint32_t nowMs) {
  float dtScale = constrain((nowMs - _lastFrameMs) / 25.0f, 0.3f, 2.5f);
  _lastFrameMs = nowMs;
  float alpha = constrain(_lerpRate * dtScale, 0.05f, 0.65f);

  if (_inWakeAnim && (nowMs - _wakeStartMs > 1300)) {
    _inWakeAnim = false;
    _wakeAnimDone = true;
  }

  if (_inSleepAnim) {
    float p = constrain((nowMs - _sleepStartMs) / 1100.0f, 0.0f, 1.0f);
    _target.topLid = 0.55f + 0.45f * p;
    _target.bottomLid = 0.15f + 0.25f * p;
    if (p >= 1.0f) _sleepAnimDone = true;
  }

  if (_idleEnabled && !_inSleepAnim) {
    if (nowMs >= _nextBlinkMs && !_blinking) {
      triggerBlink();
      if (_doubleBlinkRemaining == 0 && random(0, 100) < 22) {
        _doubleBlinkRemaining = 1;
        _nextBlinkMs = nowMs + 280;
      } else {
        _doubleBlinkRemaining = 0;
        _nextBlinkMs = nowMs + random(2200, 6000);
      }
    }

    if (nowMs >= _nextSaccadeMs && nowMs >= _manualGazeUntilMs) {
      if (random(0, 100) < 35) {
        _targetGazeX = 0.0f;
        _targetGazeY = 0.0f;
      } else {
        _targetGazeX = random(-85, 86) / 100.0f;
        _targetGazeY = random(-45, 46) / 100.0f;
      }
      _nextSaccadeMs = nowMs + random(900, 3200);
    }
  }

  _current.width        = lerpf(_current.width, _target.width, alpha);
  _current.height       = lerpf(_current.height, _target.height, alpha);
  _current.cornerRadius = lerpf(_current.cornerRadius, _target.cornerRadius, alpha);
  _current.topLid       = lerpf(_current.topLid, _target.topLid, alpha);
  _current.bottomLid    = lerpf(_current.bottomLid, _target.bottomLid, alpha);
  _current.upperSlant   = lerpf(_current.upperSlant, _target.upperSlant, alpha);
  _current.pupilRadius  = lerpf(_current.pupilRadius, _target.pupilRadius, alpha);
  _current.bounceY      = lerpf(_current.bounceY, _target.bounceY, alpha);

  float gxTarget = (nowMs < _manualGazeUntilMs) ? _targetGazeX : (_targetGazeX + _target.pupilX * 0.4f);
  float gyTarget = (nowMs < _manualGazeUntilMs) ? _targetGazeY : (_targetGazeY + _target.pupilY * 0.4f);
  _gazeX = lerpf(_gazeX, constrain(gxTarget, -1.0f, 1.0f), alpha * 1.4f);
  _gazeY = lerpf(_gazeY, constrain(gyTarget, -1.0f, 1.0f), alpha * 1.4f);

  render();
}

void NanoEyeRenderer::render() {
  if (!_display) return;
  _display->clearDisplay();

  float blinkAmount = 0.0f;
  if (_blinking) {
    uint32_t elapsed = millis() - _blinkStartMs;
    if (elapsed >= 190) {
      _blinking = false;
    } else {
      blinkAmount = (elapsed < 95) ? (elapsed / 95.0f) : (1.0f - (elapsed - 95) / 95.0f);
    }
  }

  float breathe = sin(millis() * 0.0022f);
  int16_t cx = 64 + static_cast<int16_t>(_gazeX * 7.0f);
  int16_t cy = 32 + static_cast<int16_t>(_current.bounceY + breathe + _gazeY * 3.5f);
  int16_t w = static_cast<int16_t>(_current.width);
  int16_t h = static_cast<int16_t>(_current.height);
  int16_t r = constrain(static_cast<int16_t>(_current.cornerRadius), 2, min(w, h) / 2);
  int16_t x0 = cx - w / 2;
  int16_t y0 = cy - h / 2;

  _display->fillRoundRect(x0, y0, w, h, r, SSD1306_WHITE);

  int16_t px = cx + static_cast<int16_t>(_gazeX * (w * 0.18f));
  int16_t py = cy + static_cast<int16_t>(_gazeY * (h * 0.16f));
  int16_t pr = static_cast<int16_t>(_current.pupilRadius);
  if (pr >= 3) {
    _display->fillCircle(px, py, pr, SSD1306_BLACK);
    _display->fillCircle(px - pr / 3, py - pr / 3, max(1, pr / 3), SSD1306_WHITE);
  }

  float effTop = constrain(_current.topLid + blinkAmount * (1.0f - _current.topLid), 0.0f, 1.0f);
  float effBot = constrain(_current.bottomLid + blinkAmount * 0.15f, 0.0f, 1.0f);
  int16_t topCut = static_cast<int16_t>(h * effTop);
  int16_t botCut = static_cast<int16_t>(h * effBot);

  if (topCut > 0) _display->fillRect(x0 - 2, y0 - 4, w + 4, topCut + 4, SSD1306_BLACK);
  if (botCut > 0) _display->fillRect(x0 - 2, y0 + h - botCut, w + 4, botCut + 4, SSD1306_BLACK);

  if (fabs(_current.upperSlant) > 0.05f) {
    int16_t slantDrop = static_cast<int16_t>(_current.upperSlant * 13.0f);
    int16_t topLineY = y0 + topCut;
    if (slantDrop < 0) {
      int16_t dip = -slantDrop;
      _display->fillTriangle(x0, topLineY - 2, cx, topLineY + dip, x0 + w, topLineY - 2, SSD1306_BLACK);
    } else {
      _display->fillTriangle(x0, topLineY - 2, x0, topLineY + slantDrop, cx, topLineY - 2, SSD1306_BLACK);
      _display->fillTriangle(x0 + w, topLineY - 2, x0 + w, topLineY + slantDrop, cx, topLineY - 2, SSD1306_BLACK);
    }
  }

  if (_targetExpr == EyeExpression::HAPPY && !_blinking && effTop < 0.3f) {
    _display->fillCircle(cx, y0 + h + 6, w / 2 - 4, SSD1306_BLACK);
  }

  if (effTop + effBot >= 0.94f) {
    _display->drawFastHLine(x0 + 8, cy, w - 16, SSD1306_WHITE);
    _display->drawFastHLine(x0 + 10, cy + 1, w - 20, SSD1306_WHITE);
  }

  _display->display();
}
