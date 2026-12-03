import React from 'react';
import { EXPRESSION_META } from '../engine/oledEngine';
import { EyeExpression, MiniCastSettings } from '../types/minicast';
import { ExpressionLineGlyph } from './NothingPrimitives';

interface EyeControlPanelProps {
  selectedExpression: EyeExpression;
  gazeDirection: 'LEFT' | 'CENTER' | 'RIGHT';
  isSleeping: boolean;
  isIdleEnabled: boolean;
  settings: MiniCastSettings;
  onSelectExpression: (expr: EyeExpression) => void;
  onBlink: () => void;
  onLook: (dir: 'LEFT' | 'CENTER' | 'RIGHT') => void;
  onWake: () => void;
  onSleep: () => void;
  onToggleIdle: () => void;
  onUpdateSettings: (patch: Partial<MiniCastSettings>) => void;
}

export const EyeControlPanel: React.FC<EyeControlPanelProps> = ({
  selectedExpression,
  gazeDirection,
  isSleeping,
  isIdleEnabled,
  settings,
  onSelectExpression,
  onBlink,
  onLook,
  onWake,
  onSleep,
  onToggleIdle,
  onUpdateSettings,
}) => {
  return (
    <div className="space-y-4">
      {/* Gaze & Action Controls */}
      <div className="rounded-[28px] border border-[#D0D0D0] bg-white p-5 dark:border-[#262626] dark:bg-[#0A0A0A] space-y-4">
        <div className="flex items-center justify-between">
          <div>
            <p className="font-mono text-[10px] uppercase tracking-[0.14em] text-[#6E6E6E] dark:text-[#8C8C8C]">
              EYE ENGINE
            </p>
            <h2 className="mt-1 font-dot text-lg text-[#0A0A0A] dark:text-white">
              GAZE & ACTIONS
            </h2>
          </div>

          <span className="font-mono text-[10px] uppercase tracking-[0.14em] text-[#6E6E6E] dark:text-[#8C8C8C]">
            {isSleeping ? 'SLEEPING' : selectedExpression}
          </span>
        </div>

        {/* Look Left / Center / Right */}
        <div className="grid grid-cols-3 gap-2.5">
          {(['LEFT', 'CENTER', 'RIGHT'] as const).map((dir) => {
            const active = gazeDirection === dir;
            return (
              <button
                key={dir}
                type="button"
                onClick={() => onLook(dir)}
                className={`min-h-[44px] rounded-full border font-mono text-[11px] uppercase tracking-[0.12em] transition-colors duration-150 ${
                  active
                    ? 'border-[#0A0A0A] bg-[#0A0A0A] text-white dark:border-white dark:bg-white dark:text-black'
                    : 'border-[#D0D0D0] text-[#0A0A0A] hover:border-[#0A0A0A] dark:border-[#262626] dark:text-white dark:hover:border-white'
                }`}
              >
                {dir}
              </button>
            );
          })}
        </div>

        {/* Blink / Wake / Sleep / Idle */}
        <div className="grid grid-cols-2 gap-2.5 sm:grid-cols-4">
          <button
            type="button"
            onClick={onBlink}
            className="min-h-[44px] rounded-full border border-[#D0D0D0] px-3 font-mono text-[11px] uppercase tracking-[0.12em] text-[#0A0A0A] transition-colors duration-150 hover:border-[#0A0A0A] dark:border-[#262626] dark:text-white dark:hover:border-white"
          >
            Blink
          </button>
          <button
            type="button"
            onClick={onWake}
            className="min-h-[44px] rounded-full border border-[#D0D0D0] px-3 font-mono text-[11px] uppercase tracking-[0.12em] text-[#0A0A0A] transition-colors duration-150 hover:border-[#0A0A0A] dark:border-[#262626] dark:text-white dark:hover:border-white"
          >
            Wake
          </button>
          <button
            type="button"
            onClick={onSleep}
            className="min-h-[44px] rounded-full border border-[#D0D0D0] px-3 font-mono text-[11px] uppercase tracking-[0.12em] text-[#0A0A0A] transition-colors duration-150 hover:border-[#0A0A0A] dark:border-[#262626] dark:text-white dark:hover:border-white"
          >
            Sleep
          </button>
          <button
            type="button"
            onClick={onToggleIdle}
            className={`min-h-[44px] rounded-full border px-3 font-mono text-[11px] uppercase tracking-[0.12em] transition-colors duration-150 ${
              isIdleEnabled
                ? 'border-[#D71921] text-[#D71921]'
                : 'border-[#D0D0D0] text-[#6E6E6E] dark:border-[#262626] dark:text-[#8C8C8C]'
            }`}
          >
            {isIdleEnabled ? 'Idle On' : 'Idle Off'}
          </button>
        </div>
      </div>

      {/* All 8 Circular Outlined Eye Expressions */}
      <div className="rounded-[28px] border border-[#D0D0D0] bg-white p-5 dark:border-[#262626] dark:bg-[#0A0A0A] space-y-4">
        <div>
          <p className="font-mono text-[10px] uppercase tracking-[0.14em] text-[#6E6E6E] dark:text-[#8C8C8C]">
            EXPRESSIONS
          </p>
          <h3 className="mt-1 font-dot text-base text-[#0A0A0A] dark:text-white">
            PRESETS
          </h3>
        </div>

        <div className="grid grid-cols-2 gap-3 sm:grid-cols-4">
          {EXPRESSION_META.map((item) => {
            const active = !isSleeping && selectedExpression === item.id;
            return (
              <button
                key={item.id}
                type="button"
                onClick={() => onSelectExpression(item.id)}
                className={`flex aspect-square flex-col items-center justify-center gap-2 rounded-full border p-3 transition-colors duration-150 ${
                  active
                    ? 'border-[#0A0A0A] bg-[#0A0A0A] text-white dark:border-white dark:bg-white dark:text-black'
                    : 'border-[#D0D0D0] bg-transparent text-[#0A0A0A] hover:border-[#0A0A0A] dark:border-[#262626] dark:text-white dark:hover:border-white'
                }`}
              >
                <ExpressionLineGlyph expr={item.id} />
                <span className="font-mono text-[10px] uppercase tracking-[0.12em] leading-tight">
                  {item.label}
                </span>
              </button>
            );
          })}
        </div>

        <div className="border-t border-[#D0D0D0] pt-4 dark:border-[#262626]">
          <div className="flex justify-between font-mono text-[11px] uppercase tracking-[0.1em]">
            <label htmlFor="eye-anim-speed" className="text-[#6E6E6E] dark:text-[#8C8C8C]">
              Speed
            </label>
            <span className="tabular-nums text-[#0A0A0A] dark:text-white">
              {settings.animationSpeed}/10
            </span>
          </div>
          <input
            id="eye-anim-speed"
            type="range"
            min={1}
            max={10}
            value={settings.animationSpeed}
            onChange={(e) => onUpdateSettings({ animationSpeed: Number(e.target.value) })}
            className="mt-2 w-full"
          />
        </div>
      </div>
    </div>
  );
};
