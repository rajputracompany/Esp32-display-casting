import React, { useCallback, useEffect, useRef, useState } from 'react';
import { Code2, Eye, Home, Image as ImageIcon, Settings } from 'lucide-react';
import { BluetoothModal } from './components/BluetoothModal';
import { DeliverablesExplorer } from './components/DeliverablesExplorer';
import { DisplayStudioPanel } from './components/DisplayStudioPanel';
import { EyeControlPanel } from './components/EyeControlPanel';
import { DotGrid5x5 } from './components/NothingPrimitives';
import { OledViewport } from './components/OledViewport';
import { SettingsPanel } from './components/SettingsPanel';
import { bytesToHex, crc32Hex, xorChecksumHex } from './engine/oledEngine';
import {
  BuiltinAnimation,
  ConnectionStatus,
  CustomDisplayMode,
  DeviceState,
  EyeExpression,
  MiniCastSettings,
  NavTab,
  PacketLogEntry,
  TextAlignment,
} from './types/minicast';

const DEFAULT_SETTINGS: MiniCastSettings = {
  deviceName: 'ESP32-MiniCast',
  isDarkTheme: true,
  isAdvancedMode: false,
  sleepTimeoutSec: 45,
  customDisplayTimeoutSec: 20,
  wakeAnimEnabled: true,
  defaultExpression: 'NEUTRAL',
  animationSpeed: 6,
  oledContrast: 200,
  scrollSpeed: 3,
};

export default function App() {
  const [activeTab, setActiveTab] = useState<NavTab>('overview');
  const [settings, setSettings] = useState<MiniCastSettings>(DEFAULT_SETTINGS);

  useEffect(() => {
    document.documentElement.classList.toggle('dark', settings.isDarkTheme);
  }, [settings.isDarkTheme]);

  // Bluetooth SPP state
  const [connectionStatus, setConnectionStatus] = useState<ConnectionStatus>('DISCONNECTED');
  const [isBtModalOpen, setIsBtModalOpen] = useState(false);

  // ESP32 State Machine & Battery Telemetry (STATUS|STATE=...|EXPR=...|MODE=...|BATT=...|VOLT=...|FW=...|UPTIME=...)
  const [deviceState, setDeviceState] = useState<DeviceState>('IDLE_EYE');
  const [displayMode, setDisplayMode] = useState<CustomDisplayMode>('EYE');
  const [expression, setExpression] = useState<EyeExpression>('NEUTRAL');
  const [gazeDirection, setGazeDirection] = useState<'LEFT' | 'CENTER' | 'RIGHT'>('CENTER');
  const [isIdleEnabled, setIsIdleEnabled] = useState(true);
  const [batteryPercent, setBatteryPercent] = useState<number>(87);
  const [manualGazeX, setManualGazeX] = useState<number | null>(null);
  const [manualGazeUntil, setManualGazeUntil] = useState(0);

  const [blinkCount, setBlinkCount] = useState(0);
  const [wakeCount, setWakeCount] = useState(0);
  const [sleepCount, setSleepCount] = useState(0);

  // Custom display payloads
  const [customText, setCustomText] = useState('MINICAST READY');
  const [textAlign, setTextAlign] = useState<TextAlignment>('CENTER');
  const [bitmapBytes, setBitmapBytes] = useState<Uint8Array | null>(null);
  const [builtinAnim, setBuiltinAnim] = useState<BuiltinAnimation>('ORB');
  const [transferProgress, setTransferProgress] = useState<number | null>(null);
  const [showPixelGrid, setShowPixelGrid] = useState(false);

  // SPP Packet Log (Developer Telemetry)
  const [packetLog, setPacketLog] = useState<PacketLogEntry[]>([]);
  const packetIdRef = useRef(1);
  const lastActivityRef = useRef<number>(Date.now());
  const customEnteredRef = useRef<number>(0);

  const logPacket = useCallback((direction: 'TX' | 'RX', payload: string) => {
    const timestamp = new Date().toLocaleTimeString('en-US', { hour12: false });
    setPacketLog((prev) =>
      [{ id: packetIdRef.current++, timestamp, direction, payload }, ...prev].slice(0, 36)
    );
  }, []);

  const markActivity = useCallback(() => {
    lastActivityRef.current = Date.now();
  }, []);

  const emitSimulatedStatus = useCallback(
    (nextState: DeviceState, nextExpr: EyeExpression, nextMode: CustomDisplayMode) => {
      logPacket(
        'RX',
        `STATUS|STATE=${nextState}|EXPR=${nextExpr}|MODE=${nextMode}|BATT=${batteryPercent}|VOLT=4040|FW=1.2.0`
      );
    },
    [batteryPercent, logPacket]
  );

  const wakeIfNeeded = useCallback(() => {
    markActivity();
    if (deviceState === 'LOW_POWER_SLEEP' || deviceState === 'SLEEP_ANIMATION') {
      setWakeCount((c) => c + 1);
      setDeviceState('WAKE_ANIMATION');
      setTimeout(() => {
        setDeviceState((curr) => (curr === 'WAKE_ANIMATION' ? 'IDLE_EYE' : curr));
        setExpression((currExpr) => (currExpr === 'SLEEPY' ? settings.defaultExpression : currExpr));
      }, 900);
    }
  }, [deviceState, markActivity, settings.defaultExpression]);

  useEffect(() => {
    const timer = window.setInterval(() => {
      const now = Date.now();
      if (deviceState === 'CUSTOM_DISPLAY') {
        if (now - customEnteredRef.current >= settings.customDisplayTimeoutSec * 1000) {
          setDisplayMode('EYE');
          setDeviceState('IDLE_EYE');
          setExpression(settings.defaultExpression);
          emitSimulatedStatus('IDLE_EYE', settings.defaultExpression, 'EYE');
        }
      } else if (deviceState === 'IDLE_EYE' && isIdleEnabled) {
        if (now - lastActivityRef.current >= settings.sleepTimeoutSec * 1000) {
          setSleepCount((c) => c + 1);
          setDeviceState('SLEEP_ANIMATION');
          setExpression('SLEEPY');
          setTimeout(() => {
            setDeviceState((curr) => (curr === 'SLEEP_ANIMATION' ? 'LOW_POWER_SLEEP' : curr));
            emitSimulatedStatus('LOW_POWER_SLEEP', 'SLEEPY', 'EYE');
          }, 1100);
        }
      }
    }, 1000);
    return () => window.clearInterval(timer);
  }, [
    deviceState,
    isIdleEnabled,
    settings.customDisplayTimeoutSec,
    settings.sleepTimeoutSec,
    settings.defaultExpression,
    emitSimulatedStatus,
  ]);

  const handleConnectDevice = (name: string) => {
    setConnectionStatus('PAIRING');
    setSettings((s) => ({ ...s, deviceName: name }));
    logPacket('TX', `CONNECT|${name}`);
    setTimeout(() => {
      setConnectionStatus('CONNECTED');
      setBatteryPercent(88);
      logPacket('TX', 'STATUS');
      emitSimulatedStatus(deviceState, expression, displayMode);
    }, 550);
  };

  const handleDisconnect = () => {
    setConnectionStatus('DISCONNECTED');
    logPacket('TX', 'DISCONNECT');
  };

  const handleRequestStatus = () => {
    logPacket('TX', 'STATUS');
    emitSimulatedStatus(deviceState, expression, displayMode);
  };

  const handleSyncAll = () => {
    logPacket('TX', `CFG|SLEEP_MS|${settings.sleepTimeoutSec * 1000}`);
    logPacket('TX', `CFG|DISPLAY_MS|${settings.customDisplayTimeoutSec * 1000}`);
    logPacket('TX', `CFG|SPEED|${settings.animationSpeed}`);
    logPacket('TX', `CFG|CONTRAST|${settings.oledContrast}`);
    logPacket('TX', `CFG|DEFAULT_EXPR|${settings.defaultExpression}`);
    logPacket('RX', 'OK|CFG|SYNC');
  };

  const handleSelectExpression = useCallback(
    (expr: EyeExpression) => {
      wakeIfNeeded();
      setDisplayMode('EYE');
      setDeviceState('IDLE_EYE');
      setExpression(expr);
      const cmd = `EYE|${expr}`;
      logPacket('TX', cmd);
      logPacket('RX', `OK|${cmd}`);
    },
    [logPacket, wakeIfNeeded]
  );

  const handleBlink = () => {
    wakeIfNeeded();
    setDisplayMode('EYE');
    setDeviceState('IDLE_EYE');
    setBlinkCount((c) => c + 1);
    logPacket('TX', 'EYE|BLINK');
    logPacket('RX', 'OK|EYE|BLINK');
  };

  const handleLook = (dir: 'LEFT' | 'CENTER' | 'RIGHT') => {
    wakeIfNeeded();
    setDisplayMode('EYE');
    setDeviceState('IDLE_EYE');
    setGazeDirection(dir);
    const val = dir === 'LEFT' ? -0.9 : dir === 'RIGHT' ? 0.9 : 0;
    setManualGazeX(val);
    setManualGazeUntil(performance.now() + 3500);
    const cmd = `EYE|LOOK_${dir}`;
    logPacket('TX', cmd);
    logPacket('RX', `OK|${cmd}`);
  };

  const handleWake = () => {
    markActivity();
    setDisplayMode('EYE');
    setWakeCount((c) => c + 1);
    setDeviceState('WAKE_ANIMATION');
    setExpression('HAPPY');
    logPacket('TX', 'EYE|WAKE');
    logPacket('RX', 'OK|EYE|WAKE');
    setTimeout(() => {
      setDeviceState((curr) => (curr === 'WAKE_ANIMATION' ? 'IDLE_EYE' : curr));
      setExpression((currExpr) => (currExpr === 'HAPPY' ? settings.defaultExpression : currExpr));
    }, 950);
  };

  const handleSleep = () => {
    setDisplayMode('EYE');
    setSleepCount((c) => c + 1);
    setDeviceState('SLEEP_ANIMATION');
    setExpression('SLEEPY');
    logPacket('TX', 'EYE|SLEEP');
    logPacket('RX', 'OK|EYE|SLEEP');
    setTimeout(() => {
      setDeviceState((curr) => (curr === 'SLEEP_ANIMATION' ? 'LOW_POWER_SLEEP' : curr));
    }, 1050);
  };

  const handleSendStaticText = (text: string, align: TextAlignment) => {
    wakeIfNeeded();
    const clean = text.replace(/\|/g, ' ').trim() || 'MINICAST';
    setCustomText(clean);
    setTextAlign(align);
    setDisplayMode('TEXT');
    setDeviceState('CUSTOM_DISPLAY');
    customEnteredRef.current = Date.now();
    logPacket('TX', `TEXT|${align}|${clean}`);
    logPacket('RX', 'OK|TEXT');
  };

  const handleSendScrollText = (text: string) => {
    wakeIfNeeded();
    const clean = text.replace(/\|/g, ' ').trim() || 'MINICAST';
    setCustomText(clean);
    setDisplayMode('SCROLL');
    setDeviceState('CUSTOM_DISPLAY');
    customEnteredRef.current = Date.now();
    logPacket('TX', `SCROLL|${settings.scrollSpeed}|${clean}`);
    logPacket('RX', 'OK|SCROLL');
  };

  const handleClearScreen = () => {
    markActivity();
    setDisplayMode('EYE');
    setDeviceState('IDLE_EYE');
    logPacket('TX', 'CLEAR');
    logPacket('RX', 'OK|CLEAR');
  };

  const handleStartAnim = (anim: BuiltinAnimation) => {
    wakeIfNeeded();
    setBuiltinAnim(anim);
    setDisplayMode('ANIM');
    setDeviceState('CUSTOM_DISPLAY');
    customEnteredRef.current = Date.now();
    logPacket('TX', `ANIM|${anim}`);
    logPacket('RX', `OK|ANIM|${anim}`);
  };

  const handleStopAnim = () => {
    markActivity();
    setDisplayMode('EYE');
    setDeviceState('IDLE_EYE');
    logPacket('TX', 'ANIM|STOP');
    logPacket('RX', 'OK|ANIM|STOP');
  };

  const handleTransmitBitmap = async (bytes: Uint8Array, label: string) => {
    wakeIfNeeded();
    const crc = crc32Hex(bytes);
    logPacket('TX', `IMG_START|128|64|1024|64|${crc} (${label})`);
    logPacket('RX', 'OK|IMG_START');

    const totalChunks = 16;
    for (let i = 0; i < totalChunks; i++) {
      const chunk = bytes.slice(i * 64, i * 64 + 64);
      const hexPreview = bytesToHex(chunk.slice(0, 6)) + '...';
      const xor = xorChecksumHex(chunk);
      if (i === 0 || i === totalChunks - 1) {
        logPacket('TX', `IMG_DATA|${i}|${hexPreview}|${xor}`);
        logPacket('RX', `ACK|${i}`);
      }
      setTransferProgress((i + 1) / totalChunks);
      await new Promise((r) => setTimeout(r, 24));
    }

    logPacket('TX', `IMG_END|${crc}`);
    logPacket('RX', 'OK|IMG_END');
    setBitmapBytes(bytes);
    setDisplayMode('IMAGE');
    setDeviceState('CUSTOM_DISPLAY');
    customEnteredRef.current = Date.now();
    setTransferProgress(null);
  };

  const handleUpdateSettings = (patch: Partial<MiniCastSettings>) => {
    setSettings((prev) => {
      const next = { ...prev, ...patch };
      if (patch.animationSpeed !== undefined) logPacket('TX', `CFG|SPEED|${patch.animationSpeed}`);
      if (patch.sleepTimeoutSec !== undefined) logPacket('TX', `CFG|SLEEP_MS|${patch.sleepTimeoutSec * 1000}`);
      if (patch.customDisplayTimeoutSec !== undefined) logPacket('TX', `CFG|DISPLAY_MS|${patch.customDisplayTimeoutSec * 1000}`);
      if (patch.oledContrast !== undefined) logPacket('TX', `CFG|CONTRAST|${patch.oledContrast}`);
      if (patch.scrollSpeed !== undefined) logPacket('TX', `CFG|SCROLL_SPEED|${patch.scrollSpeed}`);
      if (patch.wakeAnimEnabled !== undefined) logPacket('TX', `CFG|WAKE_ANIM|${patch.wakeAnimEnabled ? 1 : 0}`);
      if (patch.defaultExpression !== undefined) logPacket('TX', `CFG|DEFAULT_EXPR|${patch.defaultExpression}`);
      return next;
    });
  };

  const navItems: Array<{ id: NavTab; label: string; icon: React.ComponentType<{ className?: string }> }> = [
    { id: 'overview', label: 'Home', icon: Home },
    { id: 'eye', label: 'Eyes', icon: Eye },
    { id: 'studio', label: 'Studio', icon: ImageIcon },
    { id: 'settings', label: 'Settings', icon: Settings },
    { id: 'code', label: 'Code', icon: Code2 },
  ];

  const isAwake = deviceState !== 'LOW_POWER_SLEEP' && deviceState !== 'SLEEP_ANIMATION';

  return (
    <div className="min-h-screen bg-[#F2F2F2] text-[#0A0A0A] transition-colors duration-200 dark:bg-black dark:text-white pb-24 md:pb-12">
      {/* Top Bar Contract */}
      <header className="sticky top-0 z-30 border-b border-[#D0D0D0] bg-[#F2F2F2] dark:border-[#262626] dark:bg-black">
        <div className="mx-auto flex max-w-6xl items-center justify-between gap-8 px-5 py-3.5">
          <button
            type="button"
            onClick={() => setActiveTab('overview')}
            className="font-dot text-lg tracking-wider text-[#0A0A0A] dark:text-white whitespace-nowrap shrink-0"
          >
            MINICAST
          </button>

          <nav aria-label="Primary navigation" className="hidden md:flex items-center gap-6">
            {navItems.map((item) => {
              const active = activeTab === item.id;
              return (
                <button
                  key={item.id}
                  type="button"
                  onClick={() => setActiveTab(item.id)}
                  className={`border-b py-1 font-mono text-xs uppercase tracking-[0.14em] transition-colors duration-150 whitespace-nowrap shrink-0 ${
                    active
                      ? 'border-[#D71921] text-[#0A0A0A] dark:text-white'
                      : 'border-transparent text-[#6E6E6E] hover:text-[#0A0A0A] dark:text-[#8C8C8C] dark:hover:text-white'
                  }`}
                >
                  {item.label}
                </button>
              );
            })}
          </nav>

          <button
            type="button"
            onClick={() => setIsBtModalOpen(true)}
            className={`min-h-[40px] rounded-full px-4 font-mono text-xs uppercase tracking-[0.12em] transition-colors duration-150 whitespace-nowrap shrink-0 ${
              connectionStatus === 'CONNECTED'
                ? 'border border-[#D0D0D0] bg-white text-[#0A0A0A] dark:border-[#262626] dark:bg-[#0A0A0A] dark:text-white'
                : 'bg-[#D71921] text-white hover:opacity-90'
            }`}
          >
            {connectionStatus === 'CONNECTED' ? settings.deviceName : 'Connect'}
          </button>
        </div>
      </header>

      {/* Main Content Grid */}
      <main className="mx-auto max-w-6xl px-5 pt-6">
        {activeTab !== 'code' ? (
          <div className="grid grid-cols-1 items-start gap-5 lg:grid-cols-12">
            {/* Persistent Live Hardware OLED Monitor */}
            <div className="space-y-4 lg:sticky lg:top-20 lg:col-span-5">
              <OledViewport
                connectionStatus={connectionStatus}
                deviceState={deviceState}
                displayMode={displayMode}
                expression={expression}
                isIdleEnabled={isIdleEnabled}
                manualGazeX={manualGazeX}
                manualGazeUntil={manualGazeUntil}
                blinkTriggerCount={blinkCount}
                wakeTriggerCount={wakeCount}
                sleepTriggerCount={sleepCount}
                customText={customText}
                textAlign={textAlign}
                bitmapBytes={bitmapBytes}
                builtinAnim={builtinAnim}
                settings={settings}
                showPixelGrid={showPixelGrid}
                onTapOled={() => {
                  if (!isAwake) handleWake();
                  else handleBlink();
                }}
              />

              {settings.isAdvancedMode && (
                <div className="rounded-[28px] border border-[#D0D0D0] bg-white p-5 dark:border-[#262626] dark:bg-[#0A0A0A]">
                  <div className="mb-2.5 flex items-center justify-between">
                    <span className="font-mono text-[10px] uppercase tracking-[0.14em] text-[#6E6E6E] dark:text-[#8C8C8C]">
                      SPP LOG
                    </span>
                    <button
                      type="button"
                      onClick={() => setPacketLog([])}
                      className="font-mono text-[10px] uppercase tracking-[0.12em] text-[#6E6E6E] hover:text-[#0A0A0A] dark:text-[#8C8C8C] dark:hover:text-white"
                    >
                      Clear
                    </button>
                  </div>
                  <div className="max-h-40 overflow-y-auto rounded-[18px] border border-[#D0D0D0] bg-[#F2F2F2] p-3 font-mono text-[11px] tabular-nums dark:border-[#262626] dark:bg-black">
                    {packetLog.length === 0 ? (
                      <p className="text-[#6E6E6E] dark:text-[#8C8C8C]">NO FRAMES</p>
                    ) : (
                      packetLog.map((entry) => (
                        <div key={entry.id} className="truncate py-0.5">
                          <span className="text-[#6E6E6E] dark:text-[#8C8C8C]">{entry.timestamp}</span>{' '}
                          <span className={entry.direction === 'TX' ? 'text-[#D71921]' : 'text-[#0A0A0A] dark:text-white'}>
                            {entry.direction}
                          </span>{' '}
                          <span className="text-[#0A0A0A] dark:text-white">{entry.payload}</span>
                        </div>
                      ))
                    )}
                  </div>
                </div>
              )}
            </div>

            {/* Active Screen Column */}
            <div className="lg:col-span-7">
              {activeTab === 'overview' && (
                <div className="space-y-4">
                  {/* Staggered Nothing Widget Grid matching HomeScreen.kt */}
                  <div className="grid grid-cols-1 gap-4 sm:grid-cols-12">
                    {/* Widget 1: Battery & Active Mode */}
                    <div className="flex flex-col justify-between rounded-[28px] border border-[#D0D0D0] bg-white p-6 dark:border-[#262626] dark:bg-[#0A0A0A] sm:col-span-7">
                      <div className="flex items-center justify-between">
                        <span className="font-mono text-[10px] uppercase tracking-[0.14em] text-[#6E6E6E] dark:text-[#8C8C8C]">
                          BATTERY
                        </span>
                        <span className="font-mono text-[10px] uppercase tracking-[0.14em] text-[#6E6E6E] dark:text-[#8C8C8C]">
                          {displayMode}
                        </span>
                      </div>

                      <div className="my-5">
                        <div className="font-dot text-5xl tracking-tight text-[#0A0A0A] dark:text-white tabular-nums sm:text-6xl">
                          {connectionStatus === 'CONNECTED' ? `${batteryPercent}%` : '--%'}
                        </div>
                      </div>

                      <div className="flex items-center justify-between border-t border-[#D0D0D0] pt-3 dark:border-[#262626]">
                        <span className="font-mono text-[10px] uppercase tracking-[0.14em] text-[#6E6E6E] dark:text-[#8C8C8C]">
                          {expression}
                        </span>
                        <button
                          type="button"
                          onClick={handleRequestStatus}
                          className="font-mono text-[11px] uppercase tracking-[0.12em] text-[#D71921] hover:underline underline-offset-4"
                        >
                          STATUS
                        </button>
                      </div>
                    </div>

                    {/* Widget 2: 5x5 Dot-Grid Status & Circular Connect Button */}
                    <div className="flex flex-col items-center justify-between gap-5 rounded-[28px] border border-[#D0D0D0] bg-white p-6 dark:border-[#262626] dark:bg-[#0A0A0A] sm:col-span-5">
                      <div className="flex w-full items-center justify-between">
                        <span className="font-mono text-[10px] uppercase tracking-[0.14em] text-[#6E6E6E] dark:text-[#8C8C8C]">
                          LINK
                        </span>
                        <DotGrid5x5 status={connectionStatus} size={28} />
                      </div>

                      <button
                        type="button"
                        onClick={() => setIsBtModalOpen(true)}
                        className={`flex h-28 w-28 items-center justify-center rounded-full border font-mono text-xs uppercase tracking-[0.14em] transition-colors duration-200 ${
                          connectionStatus === 'CONNECTED'
                            ? 'border-[#0A0A0A] bg-transparent text-[#0A0A0A] hover:bg-[#0A0A0A] hover:text-white dark:border-white dark:text-white dark:hover:bg-white dark:hover:text-black'
                            : 'border-[#D71921] bg-[#D71921] text-white hover:opacity-90'
                        }`}
                      >
                        {connectionStatus === 'CONNECTED' ? 'LINKED' : 'CONNECT'}
                      </button>

                      <span className="font-mono text-[10px] uppercase tracking-[0.14em] text-[#6E6E6E] dark:text-[#8C8C8C]">
                        {connectionStatus === 'CONNECTED' ? settings.deviceName : 'SPP OFFLINE'}
                      </span>
                    </div>
                  </div>

                  {/* Quick Actions Row matching HomeScreen.kt (BLINK, HAPPY, WAKE, SLEEP) */}
                  <div className="grid grid-cols-2 gap-3 sm:grid-cols-4">
                    {(
                      [
                        { label: 'Blink', action: handleBlink },
                        { label: 'Happy', action: () => handleSelectExpression('HAPPY') },
                        { label: 'Wake', action: handleWake },
                        { label: 'Sleep', action: handleSleep },
                      ] as const
                    ).map((item) => (
                      <button
                        key={item.label}
                        type="button"
                        onClick={item.action}
                        className="min-h-[52px] rounded-full border border-[#D0D0D0] bg-white px-4 font-mono text-xs uppercase tracking-[0.12em] text-[#0A0A0A] transition-colors duration-150 hover:border-[#0A0A0A] dark:border-[#262626] dark:bg-[#0A0A0A] dark:text-white dark:hover:border-white"
                      >
                        {item.label}
                      </button>
                    ))}
                  </div>

                  {/* Navigation Shortcuts */}
                  <div className="grid grid-cols-2 gap-4 sm:grid-cols-4">
                    <button
                      type="button"
                      onClick={() => setActiveTab('eye')}
                      className="flex min-h-[88px] flex-col justify-between rounded-[28px] border border-[#D0D0D0] bg-white p-5 text-left transition-colors duration-150 hover:border-[#0A0A0A] dark:border-[#262626] dark:bg-[#0A0A0A] dark:hover:border-white"
                    >
                      <span className="font-mono text-[10px] uppercase tracking-[0.14em] text-[#6E6E6E] dark:text-[#8C8C8C]">
                        01
                      </span>
                      <span className="font-dot text-base text-[#0A0A0A] dark:text-white">EYES</span>
                    </button>

                    <button
                      type="button"
                      onClick={() => setActiveTab('studio')}
                      className="flex min-h-[88px] flex-col justify-between rounded-[28px] border border-[#D0D0D0] bg-white p-5 text-left transition-colors duration-150 hover:border-[#0A0A0A] dark:border-[#262626] dark:bg-[#0A0A0A] dark:hover:border-white"
                    >
                      <span className="font-mono text-[10px] uppercase tracking-[0.14em] text-[#6E6E6E] dark:text-[#8C8C8C]">
                        02
                      </span>
                      <span className="font-dot text-base text-[#0A0A0A] dark:text-white">STUDIO</span>
                    </button>

                    <button
                      type="button"
                      onClick={() => setActiveTab('settings')}
                      className="flex min-h-[88px] flex-col justify-between rounded-[28px] border border-[#D0D0D0] bg-white p-5 text-left transition-colors duration-150 hover:border-[#0A0A0A] dark:border-[#262626] dark:bg-[#0A0A0A] dark:hover:border-white"
                    >
                      <span className="font-mono text-[10px] uppercase tracking-[0.14em] text-[#6E6E6E] dark:text-[#8C8C8C]">
                        03
                      </span>
                      <span className="font-dot text-base text-[#0A0A0A] dark:text-white">SET</span>
                    </button>

                    <button
                      type="button"
                      onClick={() => setActiveTab('code')}
                      className="flex min-h-[88px] flex-col justify-between rounded-[28px] border border-[#D0D0D0] bg-white p-5 text-left transition-colors duration-150 hover:border-[#0A0A0A] dark:border-[#262626] dark:bg-[#0A0A0A] dark:hover:border-white"
                    >
                      <span className="font-mono text-[10px] uppercase tracking-[0.14em] text-[#6E6E6E] dark:text-[#8C8C8C]">
                        04
                      </span>
                      <span className="font-dot text-base text-[#0A0A0A] dark:text-white">APK</span>
                    </button>
                  </div>
                </div>
              )}

              {activeTab === 'eye' && (
                <EyeControlPanel
                  selectedExpression={expression}
                  gazeDirection={gazeDirection}
                  isSleeping={!isAwake}
                  isIdleEnabled={isIdleEnabled}
                  settings={settings}
                  onSelectExpression={handleSelectExpression}
                  onBlink={handleBlink}
                  onLook={handleLook}
                  onWake={handleWake}
                  onSleep={handleSleep}
                  onToggleIdle={() => {
                    const next = !isIdleEnabled;
                    setIsIdleEnabled(next);
                    logPacket('TX', next ? 'EYE|IDLE' : 'CFG|IDLE|0');
                  }}
                  onUpdateSettings={handleUpdateSettings}
                />
              )}

              {activeTab === 'studio' && (
                <DisplayStudioPanel
                  settings={settings}
                  transferProgress={transferProgress}
                  onSendStaticText={handleSendStaticText}
                  onSendScrollText={handleSendScrollText}
                  onTransmitBitmap={handleTransmitBitmap}
                  onStartAnim={handleStartAnim}
                  onStopAnim={handleStopAnim}
                  onClearScreen={handleClearScreen}
                />
              )}

              {activeTab === 'settings' && (
                <SettingsPanel
                  settings={settings}
                  showPixelGrid={showPixelGrid}
                  onTogglePixelGrid={() => setShowPixelGrid((v) => !v)}
                  onRequestStatus={handleRequestStatus}
                  onSyncAll={handleSyncAll}
                  onUpdateSettings={handleUpdateSettings}
                />
              )}
            </div>
          </div>
        ) : (
          <DeliverablesExplorer />
        )}
      </main>

      {/* Mobile Bottom Navigation matching MiniCastNav.kt */}
      <nav
        aria-label="Mobile navigation"
        className="fixed bottom-0 left-0 right-0 z-40 grid h-16 grid-cols-5 border-t border-[#D0D0D0] bg-[#F2F2F2] dark:border-[#262626] dark:bg-black md:hidden"
      >
        {navItems.map((item) => {
          const Icon = item.icon;
          const active = activeTab === item.id;
          return (
            <button
              key={item.id}
              type="button"
              onClick={() => setActiveTab(item.id)}
              className={`flex flex-col items-center justify-center gap-1 font-mono text-[10px] uppercase tracking-[0.08em] ${
                active ? 'text-[#D71921]' : 'text-[#6E6E6E] dark:text-[#8C8C8C]'
              }`}
            >
              <Icon className="h-4 w-4" />
              <span>{item.label}</span>
            </button>
          );
        })}
      </nav>

      <BluetoothModal
        isOpen={isBtModalOpen}
        connectionStatus={connectionStatus}
        connectedDeviceName={settings.deviceName}
        onClose={() => setIsBtModalOpen(false)}
        onConnectDevice={handleConnectDevice}
        onDisconnect={handleDisconnect}
      />
    </div>
  );
}
