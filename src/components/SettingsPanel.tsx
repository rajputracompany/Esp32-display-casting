import React from 'react';
import { EXPRESSION_META } from '../engine/oledEngine';
import { EyeExpression, MiniCastSettings } from '../types/minicast';

interface SettingsPanelProps {
  settings: MiniCastSettings;
  showPixelGrid: boolean;
  onTogglePixelGrid: () => void;
  onRequestStatus: () => void;
  onSyncAll: () => void;
  onUpdateSettings: (patch: Partial<MiniCastSettings>) => void;
}

export const SettingsPanel: React.FC<SettingsPanelProps> = ({
  settings,
  showPixelGrid,
  onTogglePixelGrid,
  onRequestStatus,
  onSyncAll,
  onUpdateSettings,
}) => {
  return (
    <div className="space-y-4">
      {/* Theme Toggle & Status/Sync Triggers */}
      <div className="rounded-[28px] border border-[#D0D0D0] bg-white p-6 dark:border-[#262626] dark:bg-[#0A0A0A] space-y-5">
        <div>
          <p className="font-mono text-[10px] uppercase tracking-[0.14em] text-[#6E6E6E] dark:text-[#8C8C8C]">
            SYSTEM
          </p>
          <h2 className="mt-1 font-dot text-lg text-[#0A0A0A] dark:text-white">
            SETTINGS
          </h2>
        </div>

        {/* Dark / Light Theme Pill Toggle */}
        <div className="flex items-center justify-between gap-4 border-b border-[#D0D0D0] pb-4 dark:border-[#262626]">
          <div>
            <span className="block text-sm font-medium text-[#0A0A0A] dark:text-white">
              Theme
            </span>
            <span className="font-mono text-[11px] uppercase tracking-[0.1em] text-[#6E6E6E] dark:text-[#8C8C8C]">
              {settings.isDarkTheme ? 'DARK #000000' : 'LIGHT #F2F2F2'}
            </span>
          </div>

          <button
            type="button"
            role="switch"
            aria-checked={settings.isDarkTheme}
            onClick={() => onUpdateSettings({ isDarkTheme: !settings.isDarkTheme })}
            className="flex min-h-[40px] items-center gap-1 rounded-full border border-[#D0D0D0] bg-[#F2F2F2] p-1 dark:border-[#262626] dark:bg-black"
          >
            <span
              className={`rounded-full px-3.5 py-1.5 font-mono text-[11px] uppercase tracking-[0.1em] transition-colors duration-150 ${
                settings.isDarkTheme ? 'bg-[#D71921] text-white' : 'text-[#6E6E6E]'
              }`}
            >
              Dark
            </span>
            <span
              className={`rounded-full px-3.5 py-1.5 font-mono text-[11px] uppercase tracking-[0.1em] transition-colors duration-150 ${
                !settings.isDarkTheme ? 'bg-[#0A0A0A] text-white' : 'text-[#8C8C8C]'
              }`}
            >
              Light
            </span>
          </button>
        </div>

        {/* Status & Sync Buttons */}
        <div className="grid grid-cols-1 gap-2.5 sm:grid-cols-2">
          <button
            type="button"
            onClick={onRequestStatus}
            className="min-h-[48px] rounded-full border border-[#D0D0D0] px-5 font-mono text-xs uppercase tracking-[0.14em] text-[#0A0A0A] transition-colors duration-150 hover:border-[#0A0A0A] dark:border-[#262626] dark:text-white dark:hover:border-white"
          >
            Status
          </button>
          <button
            type="button"
            onClick={onSyncAll}
            className="min-h-[48px] rounded-full bg-[#D71921] px-5 font-mono text-xs uppercase tracking-[0.14em] text-white transition-opacity duration-150 hover:opacity-90"
          >
            Sync
          </button>
        </div>
      </div>

      {/* Hardware Configuration */}
      <div className="rounded-[28px] border border-[#D0D0D0] bg-white p-6 dark:border-[#262626] dark:bg-[#0A0A0A] space-y-5">
        <div className="grid grid-cols-1 gap-4 sm:grid-cols-2">
          <div>
            <label
              htmlFor="device-name-input"
              className="block font-mono text-[10px] uppercase tracking-[0.14em] text-[#6E6E6E] dark:text-[#8C8C8C]"
            >
              DEVICE
            </label>
            <input
              id="device-name-input"
              type="text"
              value={settings.deviceName}
              onChange={(e) => onUpdateSettings({ deviceName: e.target.value })}
              className="mt-1.5 w-full rounded-[18px] border border-[#D0D0D0] bg-[#F2F2F2] px-4 py-2.5 font-mono text-sm text-[#0A0A0A] focus:border-[#0A0A0A] focus:outline-none dark:border-[#262626] dark:bg-black dark:text-white dark:focus:border-white"
            />
          </div>

          <div>
            <label
              htmlFor="default-expr-select"
              className="block font-mono text-[10px] uppercase tracking-[0.14em] text-[#6E6E6E] dark:text-[#8C8C8C]"
            >
              DEFAULT EYE
            </label>
            <select
              id="default-expr-select"
              value={settings.defaultExpression}
              onChange={(e) => onUpdateSettings({ defaultExpression: e.target.value as EyeExpression })}
              className="mt-1.5 w-full rounded-[18px] border border-[#D0D0D0] bg-[#F2F2F2] px-4 py-2.5 font-mono text-sm text-[#0A0A0A] focus:border-[#0A0A0A] focus:outline-none dark:border-[#262626] dark:bg-black dark:text-white dark:focus:border-white"
            >
              {EXPRESSION_META.map((e) => (
                <option key={e.id} value={e.id}>
                  {e.label}
                </option>
              ))}
            </select>
          </div>
        </div>

        <div className="space-y-3 border-t border-[#D0D0D0] pt-4 dark:border-[#262626]">
          <label className="flex cursor-pointer items-center justify-between gap-4">
            <span className="text-sm text-[#0A0A0A] dark:text-white">Wake Animation</span>
            <input
              type="checkbox"
              checked={settings.wakeAnimEnabled}
              onChange={(e) => onUpdateSettings({ wakeAnimEnabled: e.target.checked })}
              className="h-4 w-4"
            />
          </label>
          <label className="flex cursor-pointer items-center justify-between gap-4">
            <span className="text-sm text-[#0A0A0A] dark:text-white">Packet Telemetry</span>
            <input
              type="checkbox"
              checked={settings.isAdvancedMode}
              onChange={(e) => onUpdateSettings({ isAdvancedMode: e.target.checked })}
              className="h-4 w-4"
            />
          </label>
          <label className="flex cursor-pointer items-center justify-between gap-4">
            <span className="text-sm text-[#0A0A0A] dark:text-white">OLED Pixel Grid</span>
            <input
              type="checkbox"
              checked={showPixelGrid}
              onChange={onTogglePixelGrid}
              className="h-4 w-4"
            />
          </label>
        </div>

        <div className="grid grid-cols-1 gap-4 border-t border-[#D0D0D0] pt-4 dark:border-[#262626] sm:grid-cols-2">
          <div>
            <div className="flex justify-between font-mono text-[11px] uppercase tracking-[0.1em]">
              <span className="text-[#6E6E6E] dark:text-[#8C8C8C]">Sleep Timer</span>
              <span className="tabular-nums text-[#0A0A0A] dark:text-white">{settings.sleepTimeoutSec}s</span>
            </div>
            <input
              type="range"
              min={10}
              max={180}
              step={5}
              value={settings.sleepTimeoutSec}
              onChange={(e) => onUpdateSettings({ sleepTimeoutSec: Number(e.target.value) })}
              className="mt-2 w-full"
            />
          </div>

          <div>
            <div className="flex justify-between font-mono text-[11px] uppercase tracking-[0.1em]">
              <span className="text-[#6E6E6E] dark:text-[#8C8C8C]">Custom Timer</span>
              <span className="tabular-nums text-[#0A0A0A] dark:text-white">{settings.customDisplayTimeoutSec}s</span>
            </div>
            <input
              type="range"
              min={5}
              max={60}
              step={5}
              value={settings.customDisplayTimeoutSec}
              onChange={(e) => onUpdateSettings({ customDisplayTimeoutSec: Number(e.target.value) })}
              className="mt-2 w-full"
            />
          </div>

          <div>
            <div className="flex justify-between font-mono text-[11px] uppercase tracking-[0.1em]">
              <span className="text-[#6E6E6E] dark:text-[#8C8C8C]">Contrast</span>
              <span className="tabular-nums text-[#0A0A0A] dark:text-white">{settings.oledContrast}</span>
            </div>
            <input
              type="range"
              min={20}
              max={255}
              value={settings.oledContrast}
              onChange={(e) => onUpdateSettings({ oledContrast: Number(e.target.value) })}
              className="mt-2 w-full"
            />
          </div>

          <div>
            <div className="flex justify-between font-mono text-[11px] uppercase tracking-[0.1em]">
              <span className="text-[#6E6E6E] dark:text-[#8C8C8C]">Scroll Speed</span>
              <span className="tabular-nums text-[#0A0A0A] dark:text-white">{settings.scrollSpeed}</span>
            </div>
            <input
              type="range"
              min={1}
              max={10}
              value={settings.scrollSpeed}
              onChange={(e) => onUpdateSettings({ scrollSpeed: Number(e.target.value) })}
              className="mt-2 w-full"
            />
          </div>
        </div>
      </div>
    </div>
  );
};
