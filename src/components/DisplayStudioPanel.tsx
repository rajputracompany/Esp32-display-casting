import React, { useEffect, useRef, useState } from 'react';
import { Eraser, Pencil, Trash2, Upload } from 'lucide-react';
import {
  BUILTIN_ANIMS,
  bytesToHex,
  convertImageDataTo1Bit,
  crc32Hex,
  hexToBytes,
  OLED_HEIGHT,
  OLED_WIDTH,
  packGridToBitmap,
  unpackBitmapToGrid,
} from '../engine/oledEngine';
import {
  BuiltinAnimation,
  MiniCastSettings,
  SavedArtwork,
  TextAlignment,
} from '../types/minicast';
import { DotGridLoader } from './NothingPrimitives';

type StudioMode = 'text' | 'image' | 'pixel' | 'anim';

interface DisplayStudioPanelProps {
  settings: MiniCastSettings;
  transferProgress: number | null;
  onSendStaticText: (text: string, align: TextAlignment) => void;
  onSendScrollText: (text: string) => void;
  onTransmitBitmap: (bytes: Uint8Array, label: string) => Promise<void>;
  onStartAnim: (anim: BuiltinAnimation) => void;
  onStopAnim: () => void;
  onClearScreen: () => void;
}

const ARTWORK_STORAGE_KEY = 'minicast_saved_pixel_art_v1';

function createPresetGrid(kind: 'robot' | 'heart' | 'dot'): Uint8Array {
  const g = new Uint8Array(OLED_WIDTH * OLED_HEIGHT);
  const setPx = (x: number, y: number) => {
    if (x >= 0 && x < OLED_WIDTH && y >= 0 && y < OLED_HEIGHT) g[y * OLED_WIDTH + x] = 1;
  };
  if (kind === 'robot') {
    for (let x = 32; x < 96; x++) {
      setPx(x, 12);
      setPx(x, 52);
    }
    for (let y = 12; y <= 52; y++) {
      setPx(32, y);
      setPx(95, y);
    }
    for (let y = 24; y <= 34; y++) {
      for (let x = 44; x <= 54; x++) setPx(x, y);
      for (let x = 74; x <= 84; x++) setPx(x, y);
    }
    for (let x = 48; x <= 80; x += 2) setPx(x, 43);
  } else if (kind === 'heart') {
    for (let y = 0; y < OLED_HEIGHT; y++) {
      for (let x = 0; x < OLED_WIDTH; x++) {
        const nx = (x - 64) / 18;
        const ny = -(y - 34) / 16;
        const eq = Math.pow(nx * nx + ny * ny - 1, 3) - nx * nx * ny * ny * ny;
        if (eq <= 0) setPx(x, y);
      }
    }
  } else {
    for (let row = 0; row < 5; row++) {
      for (let col = 0; col < 5; col++) {
        const cx = 44 + col * 10;
        const cy = 12 + row * 10;
        for (let dy = -2; dy <= 2; dy++) {
          for (let dx = -2; dx <= 2; dx++) {
            if (dx * dx + dy * dy <= 5) setPx(cx + dx, cy + dy);
          }
        }
      }
    }
  }
  return g;
}

export const DisplayStudioPanel: React.FC<DisplayStudioPanelProps> = ({
  settings,
  transferProgress,
  onSendStaticText,
  onSendScrollText,
  onTransmitBitmap,
  onStartAnim,
  onStopAnim,
  onClearScreen,
}) => {
  const [mode, setMode] = useState<StudioMode>('text');

  // Text Studio state
  const [message, setMessage] = useState('MINICAST READY');
  const [align, setAlign] = useState<TextAlignment>('CENTER');
  const [scrollMode, setScrollMode] = useState(false);

  // 1-bit Image Converter state
  const [sourceImgUrl, setSourceImgUrl] = useState<string | null>(null);
  const [threshold, setThreshold] = useState(128);
  const [contrast, setContrast] = useState(1.15);
  const [invertImg, setInvertImg] = useState(false);
  const [ditherImg, setDitherImg] = useState(true);
  const [convertedBytes, setConvertedBytes] = useState<Uint8Array | null>(null);
  const imgPreviewRef = useRef<HTMLCanvasElement | null>(null);

  // Pixel Art Editor state
  const [pixelGrid, setPixelGrid] = useState<Uint8Array>(() => createPresetGrid('robot'));
  const [pixelTool, setPixelTool] = useState<'draw' | 'erase'>('draw');
  const [isDrawing, setIsDrawing] = useState(false);
  const [artworkName, setArtworkName] = useState('BOT 01');
  const [savedArtworks, setSavedArtworks] = useState<SavedArtwork[]>(() => {
    try {
      const raw = localStorage.getItem(ARTWORK_STORAGE_KEY);
      return raw ? (JSON.parse(raw) as SavedArtwork[]) : [];
    } catch {
      return [];
    }
  });
  const pixelCanvasRef = useRef<HTMLCanvasElement | null>(null);

  useEffect(() => {
    if (!sourceImgUrl) return;
    const img = new Image();
    img.onload = () => {
      const offscreen = document.createElement('canvas');
      offscreen.width = OLED_WIDTH;
      offscreen.height = OLED_HEIGHT;
      const octx = offscreen.getContext('2d');
      if (!octx) return;

      octx.fillStyle = '#000000';
      octx.fillRect(0, 0, OLED_WIDTH, OLED_HEIGHT);
      const scale = Math.min(OLED_WIDTH / img.width, OLED_HEIGHT / img.height);
      const dw = Math.round(img.width * scale);
      const dh = Math.round(img.height * scale);
      octx.drawImage(img, Math.round((OLED_WIDTH - dw) / 2), Math.round((OLED_HEIGHT - dh) / 2), dw, dh);

      const imageData = octx.getImageData(0, 0, OLED_WIDTH, OLED_HEIGHT);
      const packed = convertImageDataTo1Bit(imageData.data, threshold, contrast, invertImg, ditherImg);
      setConvertedBytes(packed);

      const pCanvas = imgPreviewRef.current;
      if (pCanvas) {
        const pctx = pCanvas.getContext('2d');
        if (pctx) {
          pctx.fillStyle = '#000000';
          pctx.fillRect(0, 0, OLED_WIDTH, OLED_HEIGHT);
          pctx.fillStyle = '#FFFFFF';
          const grid = unpackBitmapToGrid(packed);
          for (let y = 0; y < OLED_HEIGHT; y++) {
            for (let x = 0; x < OLED_WIDTH; x++) {
              if (grid[y * OLED_WIDTH + x]) pctx.fillRect(x, y, 1, 1);
            }
          }
        }
      }
    };
    img.src = sourceImgUrl;
  }, [sourceImgUrl, threshold, contrast, invertImg, ditherImg]);

  useEffect(() => {
    const c = pixelCanvasRef.current;
    if (!c) return;
    const ctx = c.getContext('2d');
    if (!ctx) return;
    ctx.fillStyle = '#000000';
    ctx.fillRect(0, 0, OLED_WIDTH, OLED_HEIGHT);
    ctx.fillStyle = '#FFFFFF';
    for (let y = 0; y < OLED_HEIGHT; y++) {
      for (let x = 0; x < OLED_WIDTH; x++) {
        if (pixelGrid[y * OLED_WIDTH + x]) ctx.fillRect(x, y, 1, 1);
      }
    }
  }, [pixelGrid, mode]);

  const paintAtEvent = (e: React.PointerEvent<HTMLCanvasElement>) => {
    const canvas = pixelCanvasRef.current;
    if (!canvas) return;
    const rect = canvas.getBoundingClientRect();
    const x = Math.max(0, Math.min(OLED_WIDTH - 1, Math.floor(((e.clientX - rect.left) / rect.width) * OLED_WIDTH)));
    const y = Math.max(0, Math.min(OLED_HEIGHT - 1, Math.floor(((e.clientY - rect.top) / rect.height) * OLED_HEIGHT)));
    setPixelGrid((prev) => {
      const val = pixelTool === 'draw' ? 1 : 0;
      if (prev[y * OLED_WIDTH + x] === val) return prev;
      const next = new Uint8Array(prev);
      next[y * OLED_WIDTH + x] = val;
      return next;
    });
  };

  const handleSaveArtwork = () => {
    const packed = packGridToBitmap(pixelGrid);
    const item: SavedArtwork = {
      id: `${Date.now()}`,
      name: artworkName.trim() || 'UNTITLED',
      createdAt: new Date().toLocaleTimeString(),
      bitmapHex: bytesToHex(packed),
    };
    const next = [item, ...savedArtworks].slice(0, 6);
    setSavedArtworks(next);
    try {
      localStorage.setItem(ARTWORK_STORAGE_KEY, JSON.stringify(next));
    } catch {
      // Ignore quota errors
    }
  };

  const handleDeleteArtwork = (id: string) => {
    const next = savedArtworks.filter((a) => a.id !== id);
    setSavedArtworks(next);
    try {
      localStorage.setItem(ARTWORK_STORAGE_KEY, JSON.stringify(next));
    } catch {
      // Ignore quota errors
    }
  };

  return (
    <div className="space-y-4">
      {/* 4-Tab Monochrome Pill Switcher (TEXT / IMAGE / PIXEL / ANIM) */}
      <div className="grid grid-cols-4 gap-1 rounded-full border border-[#D0D0D0] bg-white p-1 dark:border-[#262626] dark:bg-[#0A0A0A]">
        {(
          [
            { id: 'text', label: 'Text' },
            { id: 'image', label: 'Image' },
            { id: 'pixel', label: 'Pixel' },
            { id: 'anim', label: 'Anim' },
          ] as const
        ).map((item) => (
          <button
            key={item.id}
            type="button"
            onClick={() => setMode(item.id)}
            className={`min-h-[42px] rounded-full font-mono text-[11px] uppercase tracking-[0.12em] transition-colors duration-150 ${
              mode === item.id
                ? 'bg-[#0A0A0A] text-white dark:bg-white dark:text-black'
                : 'text-[#6E6E6E] hover:text-[#0A0A0A] dark:text-[#8C8C8C] dark:hover:text-white'
            }`}
          >
            {item.label}
          </button>
        ))}
      </div>

      {/* TEXT STUDIO */}
      {mode === 'text' && (
        <div className="rounded-[28px] border border-[#D0D0D0] bg-white p-6 dark:border-[#262626] dark:bg-[#0A0A0A] space-y-5">
          <div className="flex items-center justify-between">
            <div>
              <p className="font-mono text-[10px] uppercase tracking-[0.14em] text-[#6E6E6E] dark:text-[#8C8C8C]">
                OLED TEXT
              </p>
              <h2 className="mt-1 font-dot text-lg text-[#0A0A0A] dark:text-white">
                TEXT CAST
              </h2>
            </div>

            <button
              type="button"
              onClick={onClearScreen}
              className="min-h-[40px] rounded-full border border-[#D0D0D0] px-4 font-mono text-[11px] uppercase tracking-[0.12em] text-[#6E6E6E] transition-colors duration-150 hover:border-[#0A0A0A] hover:text-[#0A0A0A] dark:border-[#262626] dark:text-[#8C8C8C] dark:hover:border-white dark:hover:text-white"
            >
              Clear
            </button>
          </div>

          <textarea
            value={message}
            onChange={(e) => setMessage(e.target.value)}
            rows={3}
            maxLength={120}
            placeholder="TYPE MESSAGE"
            className="w-full rounded-[22px] border border-[#D0D0D0] bg-[#F2F2F2] p-4 font-mono text-sm text-[#0A0A0A] placeholder:text-[#6E6E6E] focus:border-[#0A0A0A] focus:outline-none dark:border-[#262626] dark:bg-black dark:text-white dark:placeholder:text-[#8C8C8C] dark:focus:border-white"
          />

          <div className="grid grid-cols-3 gap-2">
            {(['LEFT', 'CENTER', 'RIGHT'] as const).map((entry) => {
              const active = align === entry && !scrollMode;
              return (
                <button
                  key={entry}
                  type="button"
                  onClick={() => setAlign(entry)}
                  className={`min-h-[40px] rounded-full border font-mono text-[11px] uppercase tracking-[0.12em] transition-colors duration-150 ${
                    active
                      ? 'border-[#0A0A0A] bg-[#0A0A0A] text-white dark:border-white dark:bg-white dark:text-black'
                      : 'border-[#D0D0D0] text-[#6E6E6E] hover:text-[#0A0A0A] dark:border-[#262626] dark:text-[#8C8C8C] dark:hover:text-white'
                  }`}
                >
                  {entry}
                </button>
              );
            })}
          </div>

          <div className="flex items-center justify-between gap-4 border-t border-[#D0D0D0] pt-4 dark:border-[#262626]">
            <span className="font-mono text-xs uppercase tracking-[0.12em] text-[#0A0A0A] dark:text-white">
              Scroll Mode
            </span>
            <input
              type="checkbox"
              checked={scrollMode}
              onChange={(e) => setScrollMode(e.target.checked)}
              className="h-4 w-4"
            />
          </div>

          <button
            type="button"
            onClick={() => {
              if (scrollMode) onSendScrollText(message);
              else onSendStaticText(message, align);
            }}
            className="min-h-[48px] w-full rounded-full bg-[#D71921] px-5 font-mono text-xs uppercase tracking-[0.14em] text-white transition-opacity duration-150 hover:opacity-90"
          >
            {scrollMode ? 'Scroll' : 'Send'}
          </button>
        </div>
      )}

      {/* 1-BIT IMAGE CONVERTER */}
      {mode === 'image' && (
        <div className="rounded-[28px] border border-[#D0D0D0] bg-white p-5 dark:border-[#262626] dark:bg-[#0A0A0A] space-y-4">
          <div className="flex flex-wrap items-center justify-between gap-3">
            <div>
              <p className="font-mono text-[10px] uppercase tracking-[0.14em] text-[#6E6E6E] dark:text-[#8C8C8C]">
                128 × 64 MONOCHROME
              </p>
              <h2 className="mt-1 font-dot text-lg text-[#0A0A0A] dark:text-white">
                IMAGE CAST
              </h2>
            </div>

            <label className="flex min-h-[44px] cursor-pointer items-center gap-2 rounded-full border border-[#0A0A0A] px-4 font-mono text-xs uppercase tracking-[0.12em] text-[#0A0A0A] transition-colors duration-150 hover:bg-[#0A0A0A] hover:text-white dark:border-white dark:text-white dark:hover:bg-white dark:hover:text-black whitespace-nowrap">
              <Upload className="h-3.5 w-3.5" />
              Upload
              <input
                type="file"
                accept="image/*"
                className="sr-only"
                onChange={(e) => {
                  const file = e.target.files?.[0];
                  if (file) {
                    const reader = new FileReader();
                    reader.onload = () => setSourceImgUrl(String(reader.result));
                    reader.readAsDataURL(file);
                  }
                }}
              />
            </label>
          </div>

          {sourceImgUrl ? (
            <>
              <div className="aspect-[2/1] w-full overflow-hidden rounded-[20px] border border-[#D0D0D0] bg-black p-2 dark:border-[#262626]">
                <canvas
                  ref={imgPreviewRef}
                  width={OLED_WIDTH}
                  height={OLED_HEIGHT}
                  className="h-full w-full"
                  style={{ imageRendering: 'pixelated' }}
                />
              </div>

              <div className="grid grid-cols-1 gap-4 sm:grid-cols-2">
                <div>
                  <div className="flex justify-between font-mono text-[11px] uppercase tracking-[0.1em]">
                    <span className="text-[#6E6E6E] dark:text-[#8C8C8C]">Threshold</span>
                    <span className="tabular-nums text-[#0A0A0A] dark:text-white">{threshold}</span>
                  </div>
                  <input
                    type="range"
                    min={24}
                    max={232}
                    value={threshold}
                    onChange={(e) => setThreshold(Number(e.target.value))}
                    className="mt-2 w-full"
                  />
                </div>
                <div>
                  <div className="flex justify-between font-mono text-[11px] uppercase tracking-[0.1em]">
                    <span className="text-[#6E6E6E] dark:text-[#8C8C8C]">Contrast</span>
                    <span className="tabular-nums text-[#0A0A0A] dark:text-white">{contrast.toFixed(2)}×</span>
                  </div>
                  <input
                    type="range"
                    min={0.5}
                    max={2.4}
                    step={0.05}
                    value={contrast}
                    onChange={(e) => setContrast(Number(e.target.value))}
                    className="mt-2 w-full"
                  />
                </div>
              </div>

              <div className="flex flex-wrap items-center gap-4 font-mono text-[11px] uppercase tracking-[0.1em] text-[#6E6E6E] dark:text-[#8C8C8C]">
                <label className="flex cursor-pointer items-center gap-2">
                  <input
                    type="checkbox"
                    checked={ditherImg}
                    onChange={(e) => setDitherImg(e.target.checked)}
                  />
                  Dither
                </label>
                <label className="flex cursor-pointer items-center gap-2">
                  <input
                    type="checkbox"
                    checked={invertImg}
                    onChange={(e) => setInvertImg(e.target.checked)}
                  />
                  Invert
                </label>
                {settings.isAdvancedMode && convertedBytes && (
                  <span className="tabular-nums">CRC {crc32Hex(convertedBytes)}</span>
                )}
              </div>

              {transferProgress !== null && (
                <div className="space-y-1">
                  <div className="h-1.5 w-full overflow-hidden rounded-full bg-[#D0D0D0] dark:bg-[#262626]">
                    <div
                      className="h-full bg-[#D71921] transition-all duration-100"
                      style={{ width: `${Math.round(transferProgress * 100)}%` }}
                    />
                  </div>
                  <p className="font-mono text-[11px] uppercase tracking-[0.12em] text-[#6E6E6E] dark:text-[#8C8C8C] tabular-nums">
                    TX {Math.round(transferProgress * 100)}%
                  </p>
                </div>
              )}

              <div className="flex flex-wrap gap-2.5">
                <button
                  type="button"
                  disabled={!convertedBytes || transferProgress !== null}
                  onClick={() => convertedBytes && onTransmitBitmap(convertedBytes, '1-Bit Image')}
                  className="min-h-[48px] flex-1 rounded-full bg-[#D71921] px-5 font-mono text-xs uppercase tracking-[0.14em] text-white transition-opacity duration-150 hover:opacity-90 disabled:opacity-40"
                >
                  Cast Image
                </button>
                <button
                  type="button"
                  onClick={onClearScreen}
                  className="min-h-[48px] rounded-full border border-[#D0D0D0] px-5 font-mono text-xs uppercase tracking-[0.14em] text-[#6E6E6E] transition-colors duration-150 hover:border-[#0A0A0A] hover:text-[#0A0A0A] dark:border-[#262626] dark:text-[#8C8C8C] dark:hover:border-white dark:hover:text-white"
                >
                  Clear
                </button>
              </div>
            </>
          ) : (
            <div className="flex flex-col items-center gap-3 rounded-[20px] border border-dashed border-[#D0D0D0] bg-[#F2F2F2] px-6 py-10 text-center dark:border-[#262626] dark:bg-black">
              <DotGridLoader size={30} />
              <p className="font-mono text-xs uppercase tracking-[0.14em] text-[#0A0A0A] dark:text-white">
                NO IMAGE
              </p>
              <p className="text-xs text-[#6E6E6E] dark:text-[#8C8C8C]">
                Pick a PNG or JPG to dither to 1-bit 128×64 OLED.
              </p>
            </div>
          )}
        </div>
      )}

      {/* PIXEL ART EDITOR */}
      {mode === 'pixel' && (
        <div className="rounded-[28px] border border-[#D0D0D0] bg-white p-5 dark:border-[#262626] dark:bg-[#0A0A0A] space-y-4">
          <div className="flex flex-wrap items-center justify-between gap-2">
            <div>
              <p className="font-mono text-[10px] uppercase tracking-[0.14em] text-[#6E6E6E] dark:text-[#8C8C8C]">
                128 × 64 CANVAS
              </p>
              <h2 className="mt-1 font-dot text-lg text-[#0A0A0A] dark:text-white">
                PIXEL ART
              </h2>
            </div>

            <div className="flex items-center gap-1.5">
              {(['robot', 'heart', 'dot'] as const).map((preset) => (
                <button
                  key={preset}
                  type="button"
                  onClick={() => setPixelGrid(createPresetGrid(preset))}
                  className="min-h-[36px] rounded-full border border-[#D0D0D0] px-3 font-mono text-[10px] uppercase tracking-[0.12em] text-[#0A0A0A] transition-colors duration-150 hover:border-[#0A0A0A] dark:border-[#262626] dark:text-white dark:hover:border-white"
                >
                  {preset}
                </button>
              ))}
            </div>
          </div>

          <div className="aspect-[2/1] w-full overflow-hidden rounded-[20px] border border-[#D0D0D0] bg-black p-2 dark:border-[#262626]">
            <canvas
              ref={pixelCanvasRef}
              width={OLED_WIDTH}
              height={OLED_HEIGHT}
              onPointerDown={(e) => {
                setIsDrawing(true);
                paintAtEvent(e);
              }}
              onPointerMove={(e) => {
                if (isDrawing) paintAtEvent(e);
              }}
              onPointerUp={() => setIsDrawing(false)}
              onPointerLeave={() => setIsDrawing(false)}
              className="h-full w-full cursor-crosshair touch-none"
              style={{ imageRendering: 'pixelated' }}
            />
          </div>

          <div className="flex flex-wrap gap-2">
            <button
              type="button"
              onClick={() => setPixelTool('draw')}
              className={`flex min-h-[42px] items-center gap-1.5 rounded-full border px-4 font-mono text-[11px] uppercase tracking-[0.12em] transition-colors duration-150 ${
                pixelTool === 'draw'
                  ? 'border-[#0A0A0A] bg-[#0A0A0A] text-white dark:border-white dark:bg-white dark:text-black'
                  : 'border-[#D0D0D0] text-[#0A0A0A] dark:border-[#262626] dark:text-white'
              }`}
            >
              <Pencil className="h-3.5 w-3.5" />
              Draw
            </button>
            <button
              type="button"
              onClick={() => setPixelTool('erase')}
              className={`flex min-h-[42px] items-center gap-1.5 rounded-full border px-4 font-mono text-[11px] uppercase tracking-[0.12em] transition-colors duration-150 ${
                pixelTool === 'erase'
                  ? 'border-[#0A0A0A] bg-[#0A0A0A] text-white dark:border-white dark:bg-white dark:text-black'
                  : 'border-[#D0D0D0] text-[#0A0A0A] dark:border-[#262626] dark:text-white'
              }`}
            >
              <Eraser className="h-3.5 w-3.5" />
              Erase
            </button>
            <button
              type="button"
              onClick={() => setPixelGrid((prev) => prev.map((v) => (v ? 0 : 1)))}
              className="min-h-[42px] rounded-full border border-[#D0D0D0] px-4 font-mono text-[11px] uppercase tracking-[0.12em] text-[#0A0A0A] transition-colors duration-150 hover:border-[#0A0A0A] dark:border-[#262626] dark:text-white dark:hover:border-white"
            >
              Invert
            </button>
            <button
              type="button"
              onClick={() => setPixelGrid(new Uint8Array(OLED_WIDTH * OLED_HEIGHT))}
              className="min-h-[42px] rounded-full border border-[#D0D0D0] px-4 font-mono text-[11px] uppercase tracking-[0.12em] text-[#6E6E6E] transition-colors duration-150 hover:border-[#0A0A0A] hover:text-[#0A0A0A] dark:border-[#262626] dark:text-[#8C8C8C] dark:hover:border-white dark:hover:text-white"
            >
              Clear
            </button>
          </div>

          <div className="flex flex-wrap items-center gap-2">
            <input
              type="text"
              value={artworkName}
              onChange={(e) => setArtworkName(e.target.value)}
              placeholder="Title"
              className="min-h-[44px] flex-1 rounded-full border border-[#D0D0D0] bg-[#F2F2F2] px-4 font-mono text-xs text-[#0A0A0A] focus:border-[#0A0A0A] focus:outline-none dark:border-[#262626] dark:bg-black dark:text-white dark:focus:border-white"
            />
            <button
              type="button"
              onClick={handleSaveArtwork}
              className="min-h-[44px] rounded-full border border-[#D0D0D0] px-4 font-mono text-[11px] uppercase tracking-[0.12em] text-[#0A0A0A] transition-colors duration-150 hover:border-[#0A0A0A] dark:border-[#262626] dark:text-white dark:hover:border-white"
            >
              Save
            </button>
            <button
              type="button"
              onClick={() => onTransmitBitmap(packGridToBitmap(pixelGrid), `Pixel Art (${artworkName})`)}
              className="min-h-[44px] rounded-full bg-[#D71921] px-5 font-mono text-xs uppercase tracking-[0.14em] text-white transition-opacity duration-150 hover:opacity-90"
            >
              Cast
            </button>
          </div>

          {savedArtworks.length > 0 && (
            <div className="border-t border-[#D0D0D0] pt-3 dark:border-[#262626]">
              <p className="mb-2 font-mono text-[10px] uppercase tracking-[0.14em] text-[#6E6E6E] dark:text-[#8C8C8C]">
                SAVED
              </p>
              <div className="grid grid-cols-1 gap-2 sm:grid-cols-2">
                {savedArtworks.map((art) => (
                  <div
                    key={art.id}
                    className="flex items-center justify-between rounded-full border border-[#D0D0D0] bg-[#F2F2F2] px-4 py-2 font-mono text-xs dark:border-[#262626] dark:bg-black"
                  >
                    <button
                      type="button"
                      onClick={() => setPixelGrid(unpackBitmapToGrid(hexToBytes(art.bitmapHex)))}
                      className="truncate text-left text-[#0A0A0A] hover:underline dark:text-white"
                    >
                      {art.name}
                    </button>
                    <button
                      type="button"
                      onClick={() => handleDeleteArtwork(art.id)}
                      aria-label={`Delete ${art.name}`}
                      className="ml-2 text-[#6E6E6E] hover:text-[#D71921] dark:text-[#8C8C8C]"
                    >
                      <Trash2 className="h-3.5 w-3.5" />
                    </button>
                  </div>
                ))}
              </div>
            </div>
          )}
        </div>
      )}

      {/* BUILT-IN OLED ANIMATIONS */}
      {mode === 'anim' && (
        <div className="rounded-[28px] border border-[#D0D0D0] bg-white p-6 dark:border-[#262626] dark:bg-[#0A0A0A] space-y-4">
          <div className="flex items-center justify-between">
            <div>
              <p className="font-mono text-[10px] uppercase tracking-[0.14em] text-[#6E6E6E] dark:text-[#8C8C8C]">
                BUILTIN
              </p>
              <h2 className="mt-1 font-dot text-lg text-[#0A0A0A] dark:text-white">
                ANIMATIONS
              </h2>
            </div>

            <button
              type="button"
              onClick={onStopAnim}
              className="min-h-[40px] rounded-full border border-[#D0D0D0] px-4 font-mono text-[11px] uppercase tracking-[0.12em] text-[#0A0A0A] transition-colors duration-150 hover:border-[#0A0A0A] dark:border-[#262626] dark:text-white dark:hover:border-white"
            >
              Stop
            </button>
          </div>

          <div className="grid grid-cols-2 gap-3">
            {BUILTIN_ANIMS.map((anim) => (
              <button
                key={anim.id}
                type="button"
                onClick={() => onStartAnim(anim.id)}
                className="min-h-[52px] rounded-full border border-[#D0D0D0] px-4 font-mono text-xs uppercase tracking-[0.14em] text-[#0A0A0A] transition-colors duration-150 hover:border-[#0A0A0A] dark:border-[#262626] dark:text-white dark:hover:border-white"
              >
                {anim.label}
              </button>
            ))}
          </div>
        </div>
      )}
    </div>
  );
};
