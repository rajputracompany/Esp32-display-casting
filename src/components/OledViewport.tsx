import React, { useEffect, useRef } from 'react';
import {
  BuiltinAnimation,
  ConnectionStatus,
  CustomDisplayMode,
  DeviceState,
  EyeExpression,
  MiniCastSettings,
  TextAlignment,
} from '../types/minicast';
import {
  drawCustomOledMode,
  drawMonochromeEyeFrame,
  EyeParams,
  OLED_HEIGHT,
  OLED_WIDTH,
  presetForExpression,
} from '../engine/oledEngine';
import { DotGrid5x5 } from './NothingPrimitives';

interface OledViewportProps {
  connectionStatus: ConnectionStatus;
  deviceState: DeviceState;
  displayMode: CustomDisplayMode;
  expression: EyeExpression;
  isIdleEnabled: boolean;
  manualGazeX: number | null;
  manualGazeUntil: number;
  blinkTriggerCount: number;
  wakeTriggerCount: number;
  sleepTriggerCount: number;
  customText: string;
  textAlign: TextAlignment;
  bitmapBytes: Uint8Array | null;
  builtinAnim: BuiltinAnimation;
  settings: MiniCastSettings;
  showPixelGrid: boolean;
  onTapOled: () => void;
}

export const OledViewport: React.FC<OledViewportProps> = ({
  connectionStatus,
  deviceState,
  displayMode,
  expression,
  isIdleEnabled,
  manualGazeX,
  manualGazeUntil,
  blinkTriggerCount,
  wakeTriggerCount,
  sleepTriggerCount,
  customText,
  textAlign,
  bitmapBytes,
  builtinAnim,
  settings,
  showPixelGrid,
  onTapOled,
}) => {
  const canvasRef = useRef<HTMLCanvasElement | null>(null);

  const stateRef = useRef<{
    current: EyeParams;
    gazeX: number;
    gazeY: number;
    targetGazeX: number;
    targetGazeY: number;
    nextSaccadeMs: number;
    nextBlinkMs: number;
    doubleBlink: number;
    blinking: boolean;
    blinkStartMs: number;
    scrollOffset: number;
    animPhase: number;
    sleepStartMs: number | null;
  }>({
    current: { ...presetForExpression('NEUTRAL'), topLid: 1.0 },
    gazeX: 0,
    gazeY: 0,
    targetGazeX: 0,
    targetGazeY: 0,
    nextSaccadeMs: 1200,
    nextBlinkMs: 2200,
    doubleBlink: 0,
    blinking: false,
    blinkStartMs: 0,
    scrollOffset: 0,
    animPhase: 0,
    sleepStartMs: null,
  });

  useEffect(() => {
    if (blinkTriggerCount > 0) {
      stateRef.current.blinking = true;
      stateRef.current.blinkStartMs = performance.now();
    }
  }, [blinkTriggerCount]);

  useEffect(() => {
    if (wakeTriggerCount > 0) {
      stateRef.current.current.topLid = 1.0;
      stateRef.current.sleepStartMs = null;
    }
  }, [wakeTriggerCount]);

  useEffect(() => {
    if (sleepTriggerCount > 0) {
      stateRef.current.sleepStartMs = performance.now();
    }
  }, [sleepTriggerCount]);

  useEffect(() => {
    let rafId = 0;
    let lastTime = performance.now();

    const renderLoop = (now: number) => {
      const dt = Math.min(50, Math.max(8, now - lastTime));
      lastTime = now;

      const canvas = canvasRef.current;
      if (canvas) {
        const ctx = canvas.getContext('2d');
        if (ctx) {
          const st = stateRef.current;
          const target = { ...presetForExpression(expression) };

          if (deviceState === 'SLEEP_ANIMATION') {
            if (!st.sleepStartMs) st.sleepStartMs = now;
            const p = Math.min(1, (now - st.sleepStartMs) / 1100);
            target.topLid = 0.55 + 0.45 * p;
            target.bottomLid = 0.15 + 0.25 * p;
          } else {
            st.sleepStartMs = null;
          }

          if ((deviceState === 'IDLE_EYE' || deviceState === 'WAKE_ANIMATION') && isIdleEnabled) {
            if (now >= st.nextBlinkMs && !st.blinking) {
              st.blinking = true;
              st.blinkStartMs = now;
              if (st.doubleBlink === 0 && Math.random() < 0.22) {
                st.doubleBlink = 1;
                st.nextBlinkMs = now + 280;
              } else {
                st.doubleBlink = 0;
                st.nextBlinkMs = now + 2200 + Math.random() * 3800;
              }
            }

            if (now >= st.nextSaccadeMs && now >= manualGazeUntil) {
              const r = Math.random();
              if (r < 0.35) {
                st.targetGazeX = 0;
                st.targetGazeY = 0;
              } else {
                st.targetGazeX = Math.random() * 1.7 - 0.85;
                st.targetGazeY = Math.random() * 0.9 - 0.45;
              }
              st.nextSaccadeMs = now + 900 + Math.random() * 2300;
            }
          }

          const lerpRate = (0.06 + settings.animationSpeed * 0.022) * (dt / 16.67);
          const a = Math.min(0.65, Math.max(0.04, lerpRate));
          const lerp = (x: number, y: number) => x + (y - x) * a;

          st.current.width = lerp(st.current.width, target.width);
          st.current.height = lerp(st.current.height, target.height);
          st.current.cornerRadius = lerp(st.current.cornerRadius, target.cornerRadius);
          st.current.topLid = lerp(st.current.topLid, target.topLid);
          st.current.bottomLid = lerp(st.current.bottomLid, target.bottomLid);
          st.current.upperSlant = lerp(st.current.upperSlant, target.upperSlant);
          st.current.pupilRadius = lerp(st.current.pupilRadius, target.pupilRadius);
          st.current.bounceY = lerp(st.current.bounceY, target.bounceY);
          st.current.rightEyeScale = lerp(st.current.rightEyeScale ?? 1, target.rightEyeScale);
          st.current.irisRing = target.irisRing;

          const hasManualGaze = manualGazeX !== null && now < manualGazeUntil;
          const gxTarget = hasManualGaze ? manualGazeX : st.targetGazeX + target.pupilX * 0.4;
          const gyTarget = hasManualGaze ? 0 : st.targetGazeY + target.pupilY * 0.4;
          st.gazeX = st.gazeX + (Math.max(-1, Math.min(1, gxTarget)) - st.gazeX) * Math.min(0.75, a * 1.4);
          st.gazeY = st.gazeY + (Math.max(-1, Math.min(1, gyTarget)) - st.gazeY) * Math.min(0.75, a * 1.4);

          let blinkAmount = 0;
          if (st.blinking) {
            const elapsed = now - st.blinkStartMs;
            if (elapsed >= 190) {
              st.blinking = false;
            } else {
              blinkAmount = elapsed < 95 ? elapsed / 95 : 1 - (elapsed - 95) / 95;
            }
          }

          if (deviceState === 'CUSTOM_DISPLAY' && displayMode !== 'EYE') {
            st.scrollOffset += settings.scrollSpeed * 0.85 * (dt / 16.67);
            st.animPhase += 0.08 * (settings.animationSpeed / 5) * (dt / 16.67);
            drawCustomOledMode(ctx, displayMode, {
              text: customText,
              align: textAlign,
              scrollOffset: st.scrollOffset,
              bitmapBytes,
              builtinAnim,
              animPhase: st.animPhase,
              contrast: settings.oledContrast,
            });
          } else {
            drawMonochromeEyeFrame(
              ctx,
              st.current,
              expression,
              st.gazeX,
              st.gazeY,
              blinkAmount,
              now,
              settings.oledContrast,
              deviceState === 'LOW_POWER_SLEEP'
            );
          }
        }
      }

      rafId = requestAnimationFrame(renderLoop);
    };

    rafId = requestAnimationFrame(renderLoop);
    return () => cancelAnimationFrame(rafId);
  }, [
    expression,
    isIdleEnabled,
    deviceState,
    displayMode,
    manualGazeX,
    manualGazeUntil,
    customText,
    textAlign,
    bitmapBytes,
    builtinAnim,
    settings.animationSpeed,
    settings.oledContrast,
    settings.scrollSpeed,
  ]);

  return (
    <section
      aria-label="Live 128 by 64 OLED hardware viewport"
      className="rounded-[28px] border border-[#D0D0D0] bg-white p-5 dark:border-[#262626] dark:bg-[#0A0A0A]"
    >
      <div className="mb-4 flex items-center justify-between gap-3">
        <div>
          <p className="font-mono text-[10px] uppercase tracking-[0.14em] text-[#6E6E6E] dark:text-[#8C8C8C]">
            OLED 128×64
          </p>
          <p className="mt-0.5 font-mono text-xs text-[#0A0A0A] dark:text-white tabular-nums">
            {deviceState}
          </p>
        </div>

        <DotGrid5x5 status={connectionStatus} size={28} />
      </div>

      {/* Physical pure black SSD1306 viewport */}
      <button
        type="button"
        onClick={onTapOled}
        title="Tap display to blink or wake MiniCast"
        className="group relative block w-full overflow-hidden rounded-[22px] border border-[#D0D0D0] bg-black p-3 text-left transition-colors duration-200 hover:border-[#0A0A0A] dark:border-[#262626] dark:hover:border-white focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-[#D71921]"
      >
        <div className="relative aspect-[2/1] w-full overflow-hidden rounded-[14px] bg-black">
          <canvas
            ref={canvasRef}
            width={OLED_WIDTH}
            height={OLED_HEIGHT}
            className="h-full w-full"
            style={{ imageRendering: 'pixelated' }}
          />
          {showPixelGrid && (
            <div
              aria-hidden="true"
              className="pointer-events-none absolute inset-0 opacity-20"
              style={{
                backgroundImage:
                  'linear-gradient(to right, rgba(255,255,255,0.22) 1px, transparent 1px), linear-gradient(to bottom, rgba(255,255,255,0.22) 1px, transparent 1px)',
                backgroundSize: 'calc(100% / 128) calc(100% / 64)',
              }}
            />
          )}
          {deviceState === 'LOW_POWER_SLEEP' && (
            <div className="absolute inset-0 flex items-center justify-center bg-black/70">
              <span className="font-mono text-[11px] uppercase tracking-[0.14em] text-[#8C8C8C]">
                OLED SLEEP · TAP TO WAKE
              </span>
            </div>
          )}
        </div>
      </button>

      <div className="mt-4 flex items-center justify-between gap-2 font-mono text-[11px] uppercase tracking-[0.12em] text-[#6E6E6E] dark:text-[#8C8C8C] tabular-nums">
        <span>
          {connectionStatus === 'CONNECTED'
            ? settings.deviceName
            : connectionStatus === 'PAIRING'
              ? 'PAIRING...'
              : 'SIMULATOR'}
        </span>
        <span className="text-[#0A0A0A] dark:text-white">
          {displayMode === 'EYE' ? expression : displayMode}
        </span>
      </div>
    </section>
  );
};
