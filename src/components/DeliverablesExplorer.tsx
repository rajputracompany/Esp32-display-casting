import React, { useCallback, useEffect, useState } from 'react';
import { Check, Copy, Cpu, Download, ExternalLink, FileCode2, FolderTree, GitBranch, Loader2, LogOut, Smartphone } from 'lucide-react';
import { ProjectFileEntry } from '../types/minicast';

interface DeliverablesResponse {
  androidFiles: ProjectFileEntry[];
  firmwareFiles: ProjectFileEntry[];
  nanoFiles: ProjectFileEntry[];
  apkBuildStatus: {
    canCompileInSandbox: boolean;
    reason: string;
  };
}

interface GitHubStatusResponse {
  configured: boolean;
  connected: boolean;
  user: {
    login: string;
    avatarUrl: string;
    name: string;
  } | null;
  callbackUrl: string;
}

interface GitHubPushResult {
  repoUrl: string;
  fullName: string;
  commitSha: string;
  filesCount: number;
  actionsUrl: string;
  releasesUrl?: string;
}

export const DeliverablesExplorer: React.FC = () => {
  const [data, setData] = useState<DeliverablesResponse | null>(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);
  const [targetBoard, setTargetBoard] = useState<'esp32' | 'nano'>('esp32');
  const [scope, setScope] = useState<'android' | 'firmware' | 'nano'>('android');
  const [selectedPath, setSelectedPath] = useState<string>('');
  const [copied, setCopied] = useState(false);
  const [imgFailed, setImgFailed] = useState(false);

  const [ghStatus, setGhStatus] = useState<GitHubStatusResponse | null>(null);
  const [ghError, setGhError] = useState<string | null>(null);
  const [repoName, setRepoName] = useState('Esp32-display-casting');
  const [isPrivateRepo, setIsPrivateRepo] = useState(false);
  const [isPushing, setIsPushing] = useState(false);
  const [pushResult, setPushResult] = useState<GitHubPushResult | null>(null);

  const refreshGitHubStatus = useCallback(async () => {
    try {
      const res = await fetch('/api/github/status');
      if (res.ok) {
        const json = (await res.json()) as GitHubStatusResponse;
        setGhStatus(json);
      }
    } catch {
      // Ignore initial check failure
    }
  }, []);

  useEffect(() => {
    refreshGitHubStatus();
  }, [refreshGitHubStatus]);

  useEffect(() => {
    const onMessage = (event: MessageEvent) => {
      const origin = event.origin;
      if (
        !origin.endsWith('.run.app') &&
        !origin.includes('localhost') &&
        origin !== window.location.origin
      ) {
        return;
      }
      if (event.data?.type === 'GITHUB_OAUTH_SUCCESS') {
        setGhError(null);
        refreshGitHubStatus();
      }
    };
    window.addEventListener('message', onMessage);
    return () => window.removeEventListener('message', onMessage);
  }, [refreshGitHubStatus]);

  useEffect(() => {
    fetch('/api/deliverables')
      .then((r) => {
        if (!r.ok) throw new Error(`HTTP ${r.status}`);
        return r.json();
      })
      .then((json: DeliverablesResponse) => {
        setData(json);
        if (json.androidFiles.length > 0) {
          const main = json.androidFiles.find((f) => f.relativePath.endsWith('MainActivity.kt')) || json.androidFiles[0];
          setSelectedPath(main.relativePath);
        }
        setLoading(false);
      })
      .catch((err) => {
        setError((err as Error).message);
        setLoading(false);
      });
  }, []);

  const handleBoardSwitch = (board: 'esp32' | 'nano') => {
    setTargetBoard(board);
    setRepoName(board === 'nano' ? 'Arduino-nano-cast' : 'Esp32-display-casting');
    setPushResult(null);
    if (board === 'nano') {
      setScope('nano');
      if (data?.nanoFiles[0]) setSelectedPath(data.nanoFiles[0].relativePath);
    } else {
      setScope('firmware');
      if (data?.firmwareFiles[0]) setSelectedPath(data.firmwareFiles[0].relativePath);
    }
  };

  const handleConnectGitHub = async () => {
    setGhError(null);
    try {
      const res = await fetch('/api/github/auth/url');
      const json = (await res.json()) as { url?: string; error?: string };
      if (!res.ok || !json.url) {
        setGhError(json.error || 'Could not start GitHub OAuth flow.');
        return;
      }
      const popup = window.open(json.url, 'github_oauth_popup', 'width=620,height=720');
      if (!popup) {
        setGhError('Popup was blocked by your browser. Allow popups for this site and try again.');
      }
    } catch (err) {
      setGhError((err as Error).message);
    }
  };

  const handleDisconnectGitHub = async () => {
    await fetch('/api/github/logout', { method: 'POST' });
    setPushResult(null);
    refreshGitHubStatus();
  };

  const handlePushToGitHub = async () => {
    setGhError(null);
    setIsPushing(true);
    setPushResult(null);
    try {
      const res = await fetch('/api/github/push', {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({ repoName, isPrivate: isPrivateRepo, targetBoard }),
      });
      const json = (await res.json()) as GitHubPushResult & { error?: string };
      if (!res.ok) {
        throw new Error(json.error || 'Failed to push repository to GitHub.');
      }
      setPushResult(json);
    } catch (err) {
      setGhError((err as Error).message);
    } finally {
      setIsPushing(false);
    }
  };

  const currentList = data
    ? scope === 'android'
      ? data.androidFiles
      : scope === 'nano'
        ? data.nanoFiles
        : data.firmwareFiles
    : [];
  const activeFile = currentList.find((f) => f.relativePath === selectedPath) || currentList[0] || null;

  const handleCopy = async () => {
    if (!activeFile) return;
    await navigator.clipboard.writeText(activeFile.content);
    setCopied(true);
    setTimeout(() => setCopied(false), 1600);
  };

  return (
    <div className="space-y-5">
      {/* Board Target Selector */}
      <div className="flex flex-wrap items-center justify-between gap-4 rounded-[28px] border border-[#D0D0D0] bg-white px-6 py-4 dark:border-[#262626] dark:bg-[#0A0A0A]">
        <div>
          <p className="font-mono text-[10px] uppercase tracking-[0.14em] text-[#6E6E6E] dark:text-[#8C8C8C]">
            DELIVERABLES
          </p>
          <h2 className="mt-0.5 font-dot text-base text-[#0A0A0A] dark:text-white">
            HARDWARE BUNDLE
          </h2>
        </div>

        <div className="flex items-center gap-1 rounded-full border border-[#D0D0D0] bg-[#F2F2F2] p-1 dark:border-[#262626] dark:bg-black">
          <button
            type="button"
            onClick={() => handleBoardSwitch('esp32')}
            className={`min-h-[38px] rounded-full px-4 font-mono text-[11px] uppercase tracking-[0.12em] transition-colors whitespace-nowrap ${
              targetBoard === 'esp32'
                ? 'bg-[#0A0A0A] text-white dark:bg-white dark:text-black'
                : 'text-[#6E6E6E] hover:text-[#0A0A0A] dark:text-[#8C8C8C] dark:hover:text-white'
            }`}
          >
            ESP32 MiniCast
          </button>
          <button
            type="button"
            onClick={() => handleBoardSwitch('nano')}
            className={`min-h-[38px] rounded-full px-4 font-mono text-[11px] uppercase tracking-[0.12em] transition-colors whitespace-nowrap ${
              targetBoard === 'nano'
                ? 'bg-[#0A0A0A] text-white dark:bg-white dark:text-black'
                : 'text-[#6E6E6E] hover:text-[#0A0A0A] dark:text-[#8C8C8C] dark:hover:text-white'
            }`}
          >
            Nano Cast
          </button>
        </div>
      </div>

      {/* Download & Hardware Card */}
      <div className="grid grid-cols-1 items-stretch gap-5 lg:grid-cols-12">
        <div className="flex flex-col justify-between rounded-[28px] border border-[#D0D0D0] bg-white p-6 dark:border-[#262626] dark:bg-[#0A0A0A] lg:col-span-7">
          <div>
            <h3 className="font-dot text-lg text-[#0A0A0A] dark:text-white">
              {targetBoard === 'nano' ? 'ARDUINO NANO CAST' : 'ESP32 MINICAST'}
            </h3>
            <p className="mt-2 text-sm leading-relaxed text-[#6E6E6E] dark:text-[#8C8C8C]">
              {targetBoard === 'nano'
                ? 'Zero-heap C-string firmware optimized for Arduino Nano 2 KB SRAM over HC-05 SoftwareSerial, paired with the Android Jetpack Compose project.'
                : 'Complete Kotlin Jetpack Compose Android Studio project with Nothing OS UI, Gradle build scripts, unit tests, and ESP32 BluetoothSerial firmware.'}
            </p>
            {data?.apkBuildStatus && (
              <p className="mt-3 rounded-[18px] border border-[#D0D0D0] bg-[#F2F2F2] px-4 py-3 font-mono text-xs leading-relaxed text-[#0A0A0A] dark:border-[#262626] dark:bg-black dark:text-[#8C8C8C]">
                {data.apkBuildStatus.reason}
              </p>
            )}
          </div>

          <div className="mt-5 flex flex-wrap gap-2.5">
            {targetBoard === 'nano' ? (
              <a
                href="/api/download-bundle?target=nano"
                className="flex min-h-[44px] items-center gap-2 rounded-full bg-[#D71921] px-5 font-mono text-xs uppercase tracking-[0.12em] text-white transition-opacity hover:opacity-90 whitespace-nowrap"
              >
                <Download className="h-4 w-4" />
                Download Zip
              </a>
            ) : (
              <>
                <a
                  href="/api/download-bundle?target=all"
                  className="flex min-h-[44px] items-center gap-2 rounded-full bg-[#D71921] px-5 font-mono text-xs uppercase tracking-[0.12em] text-white transition-opacity hover:opacity-90 whitespace-nowrap"
                >
                  <Download className="h-4 w-4" />
                  Full Bundle
                </a>
                <a
                  href="/api/download-bundle?target=android"
                  className="flex min-h-[44px] items-center gap-2 rounded-full border border-[#D0D0D0] px-4 font-mono text-xs uppercase tracking-[0.12em] text-[#0A0A0A] transition-colors hover:border-[#0A0A0A] dark:border-[#262626] dark:text-white dark:hover:border-white whitespace-nowrap"
                >
                  <Smartphone className="h-4 w-4" />
                  Android App
                </a>
                <a
                  href="/api/download-bundle?target=firmware"
                  className="flex min-h-[44px] items-center gap-2 rounded-full border border-[#D0D0D0] px-4 font-mono text-xs uppercase tracking-[0.12em] text-[#0A0A0A] transition-colors hover:border-[#0A0A0A] dark:border-[#262626] dark:text-white dark:hover:border-white whitespace-nowrap"
                >
                  <Cpu className="h-4 w-4" />
                  Firmware
                </a>
              </>
            )}
          </div>
        </div>

        <div className="overflow-hidden rounded-[28px] border border-[#D0D0D0] bg-white dark:border-[#262626] dark:bg-[#0A0A0A] lg:col-span-5">
          {!imgFailed ? (
            <img
              src="/src/assets/images/minicast_hardware_setup_1794766714350.jpg"
              alt="Microcontroller wired to 128x64 OLED display"
              referrerPolicy="no-referrer"
              onError={() => setImgFailed(true)}
              className="h-full w-full object-cover grayscale"
            />
          ) : (
            <div className="flex h-full min-h-[220px] flex-col items-center justify-center bg-[#F2F2F2] p-6 text-center dark:bg-black">
              <Cpu className="h-7 w-7 text-[#0A0A0A] dark:text-white" />
              <p className="mt-2 font-mono text-xs uppercase tracking-[0.12em] text-[#0A0A0A] dark:text-white">
                {targetBoard === 'nano' ? 'Arduino Nano + SSD1306' : 'ESP32 + SSD1306'}
              </p>
              <p className="mt-1 font-mono text-[11px] text-[#6E6E6E] dark:text-[#8C8C8C]">
                {targetBoard === 'nano' ? 'SDA A4 · SCL A5 · D10/D11' : 'SDA 21 · SCL 22 · 0x3C'}
              </p>
            </div>
          )}
        </div>
      </div>

      {/* GitHub Push */}
      <div className="rounded-[28px] border border-[#D0D0D0] bg-white p-6 dark:border-[#262626] dark:bg-[#0A0A0A] space-y-4">
        <div className="flex flex-wrap items-center justify-between gap-3">
          <div>
            <p className="font-mono text-[10px] uppercase tracking-[0.14em] text-[#6E6E6E] dark:text-[#8C8C8C]">
              GITHUB ACTIONS
            </p>
            <h3 className="mt-0.5 font-dot text-base text-[#0A0A0A] dark:text-white">
              CLOUD APK BUILD
            </h3>
          </div>

          {ghStatus?.connected && ghStatus.user ? (
            <div className="flex items-center gap-3">
              <span className="font-mono text-xs text-[#0A0A0A] dark:text-white">@{ghStatus.user.login}</span>
              <button
                type="button"
                onClick={handleDisconnectGitHub}
                className="flex min-h-[40px] items-center gap-1.5 rounded-full border border-[#D0D0D0] px-4 font-mono text-[11px] uppercase tracking-[0.1em] text-[#0A0A0A] hover:border-[#0A0A0A] dark:border-[#262626] dark:text-white dark:hover:border-white"
              >
                <LogOut className="h-3.5 w-3.5" />
                Disconnect
              </button>
            </div>
          ) : (
            <button
              type="button"
              onClick={handleConnectGitHub}
              className="flex min-h-[44px] items-center gap-2 rounded-full border border-[#0A0A0A] px-4 font-mono text-xs uppercase tracking-[0.12em] text-[#0A0A0A] transition-colors hover:bg-[#0A0A0A] hover:text-white dark:border-white dark:text-white dark:hover:bg-white dark:hover:text-black whitespace-nowrap"
            >
              <GitBranch className="h-4 w-4" />
              Connect GitHub
            </button>
          )}
        </div>

        {ghError && (
          <div className="rounded-[18px] border border-[#D71921] px-4 py-3 font-mono text-xs text-[#D71921]">
            {ghError}
          </div>
        )}

        {!ghStatus?.configured && (
          <div className="rounded-[18px] border border-[#D0D0D0] bg-[#F2F2F2] p-4 font-mono text-xs leading-relaxed text-[#6E6E6E] dark:border-[#262626] dark:bg-black dark:text-[#8C8C8C] space-y-1">
            <p className="text-[#0A0A0A] dark:text-white">CALLBACK: {ghStatus?.callbackUrl || '...'}</p>
            <p>SET GITHUB_CLIENT_ID AND GITHUB_CLIENT_SECRET IN SECRETS TO ENABLE PUSH.</p>
          </div>
        )}

        {ghStatus?.connected && (
          <div className="flex flex-wrap items-end gap-3 border-t border-[#D0D0D0] pt-4 dark:border-[#262626]">
            <div className="min-w-[200px] flex-1">
              <label
                htmlFor="gh-repo-name"
                className="block font-mono text-[10px] uppercase tracking-[0.14em] text-[#6E6E6E] dark:text-[#8C8C8C]"
              >
                REPOSITORY
              </label>
              <input
                id="gh-repo-name"
                type="text"
                value={repoName}
                onChange={(e) => setRepoName(e.target.value)}
                className="mt-1.5 w-full rounded-full border border-[#D0D0D0] bg-[#F2F2F2] px-4 py-2 font-mono text-sm text-[#0A0A0A] focus:border-[#0A0A0A] focus:outline-none dark:border-[#262626] dark:bg-black dark:text-white dark:focus:border-white"
              />
            </div>

            <label className="flex min-h-[42px] cursor-pointer items-center gap-2 rounded-full border border-[#D0D0D0] px-4 font-mono text-xs dark:border-[#262626]">
              <input
                type="checkbox"
                checked={isPrivateRepo}
                onChange={(e) => setIsPrivateRepo(e.target.checked)}
              />
              Private
            </label>

            <button
              type="button"
              disabled={isPushing || !repoName.trim()}
              onClick={handlePushToGitHub}
              className="flex min-h-[42px] items-center gap-2 rounded-full bg-[#D71921] px-5 font-mono text-xs uppercase tracking-[0.12em] text-white transition-opacity hover:opacity-90 disabled:opacity-50 whitespace-nowrap"
            >
              {isPushing ? (
                <>
                  <Loader2 className="h-4 w-4 animate-spin" />
                  Pushing...
                </>
              ) : (
                <>
                  <GitBranch className="h-4 w-4" />
                  Push Repo
                </>
              )}
            </button>
          </div>
        )}

        {pushResult && (
          <div className="flex flex-wrap items-center justify-between gap-3 rounded-[18px] border border-[#0A0A0A] px-4 py-3 font-mono text-xs dark:border-white">
            <span>
              PUSHED {pushResult.filesCount} FILES · {pushResult.fullName}
            </span>
            <div className="flex items-center gap-4">
              <a
                href={pushResult.repoUrl}
                target="_blank"
                rel="noreferrer"
                className="inline-flex items-center gap-1 underline-offset-4 hover:underline"
              >
                Repo <ExternalLink className="h-3.5 w-3.5" />
              </a>
              <a
                href={pushResult.releasesUrl || pushResult.actionsUrl}
                target="_blank"
                rel="noreferrer"
                className="inline-flex items-center gap-1 text-[#D71921] underline-offset-4 hover:underline"
              >
                APK Release <ExternalLink className="h-3.5 w-3.5" />
              </a>
            </div>
          </div>
        )}
      </div>

      {/* File Browser & Code Viewer */}
      <div className="overflow-hidden rounded-[28px] border border-[#D0D0D0] bg-white dark:border-[#262626] dark:bg-[#0A0A0A]">
        <div className="flex flex-wrap items-center justify-between gap-3 border-b border-[#D0D0D0] px-5 py-3.5 dark:border-[#262626]">
          <div className="flex flex-wrap items-center gap-2">
            <button
              type="button"
              onClick={() => {
                setScope('android');
                if (data?.androidFiles[0]) setSelectedPath(data.androidFiles[0].relativePath);
              }}
              className={`rounded-full px-3.5 py-1.5 font-mono text-[11px] uppercase tracking-[0.1em] transition-colors ${
                scope === 'android'
                  ? 'bg-[#0A0A0A] text-white dark:bg-white dark:text-black'
                  : 'text-[#6E6E6E] hover:text-[#0A0A0A] dark:text-[#8C8C8C] dark:hover:text-white'
              }`}
            >
              Android ({data?.androidFiles.length ?? 0})
            </button>
            <button
              type="button"
              onClick={() => {
                setScope('firmware');
                if (data?.firmwareFiles[0]) setSelectedPath(data.firmwareFiles[0].relativePath);
              }}
              className={`rounded-full px-3.5 py-1.5 font-mono text-[11px] uppercase tracking-[0.1em] transition-colors ${
                scope === 'firmware'
                  ? 'bg-[#0A0A0A] text-white dark:bg-white dark:text-black'
                  : 'text-[#6E6E6E] hover:text-[#0A0A0A] dark:text-[#8C8C8C] dark:hover:text-white'
              }`}
            >
              ESP32 ({data?.firmwareFiles.length ?? 0})
            </button>
            <button
              type="button"
              onClick={() => {
                setScope('nano');
                if (data?.nanoFiles[0]) setSelectedPath(data.nanoFiles[0].relativePath);
              }}
              className={`rounded-full px-3.5 py-1.5 font-mono text-[11px] uppercase tracking-[0.1em] transition-colors ${
                scope === 'nano'
                  ? 'bg-[#0A0A0A] text-white dark:bg-white dark:text-black'
                  : 'text-[#6E6E6E] hover:text-[#0A0A0A] dark:text-[#8C8C8C] dark:hover:text-white'
              }`}
            >
              Nano ({data?.nanoFiles.length ?? 0})
            </button>
          </div>

          {activeFile && (
            <button
              type="button"
              onClick={handleCopy}
              className="flex items-center gap-1.5 rounded-full border border-[#D0D0D0] px-3.5 py-1.5 font-mono text-[11px] uppercase tracking-[0.1em] text-[#0A0A0A] hover:border-[#0A0A0A] dark:border-[#262626] dark:text-white dark:hover:border-white"
            >
              {copied ? <Check className="h-3.5 w-3.5 text-[#D71921]" /> : <Copy className="h-3.5 w-3.5" />}
              {copied ? 'Copied' : 'Copy'}
            </button>
          )}
        </div>

        {loading ? (
          <div className="p-8 text-center font-mono text-xs uppercase tracking-[0.14em] text-[#6E6E6E] dark:text-[#8C8C8C]">
            LOADING SOURCE...
          </div>
        ) : error ? (
          <div className="p-8 text-center font-mono text-xs text-[#D71921]">
            ERROR: {error}
          </div>
        ) : (
          <div className="grid grid-cols-1 lg:grid-cols-12">
            <div className="max-h-[480px] overflow-y-auto border-b border-[#D0D0D0] bg-[#F2F2F2] p-3 dark:border-[#262626] dark:bg-black lg:col-span-4 lg:border-b-0 lg:border-r">
              <div className="mb-2 flex items-center gap-2 px-2 font-mono text-[10px] uppercase tracking-[0.14em] text-[#6E6E6E] dark:text-[#8C8C8C]">
                <FolderTree className="h-3.5 w-3.5" />
                FILES
              </div>
              <div className="space-y-0.5">
                {currentList.map((file) => {
                  const isSel = activeFile?.relativePath === file.relativePath;
                  return (
                    <button
                      key={file.relativePath}
                      type="button"
                      onClick={() => setSelectedPath(file.relativePath)}
                      className={`flex w-full items-center justify-between gap-2 rounded-full px-3 py-1.5 text-left text-xs transition-colors ${
                        isSel
                          ? 'bg-[#0A0A0A] text-white dark:bg-white dark:text-black'
                          : 'text-[#0A0A0A] hover:bg-[#D0D0D0]/40 dark:text-[#8C8C8C] dark:hover:bg-[#262626]/40'
                      }`}
                    >
                      <span className="flex min-w-0 items-center gap-2">
                        <FileCode2 className="h-3.5 w-3.5 shrink-0 opacity-70" />
                        <span className="truncate font-mono text-[11px]">{file.relativePath}</span>
                      </span>
                      <span className="shrink-0 font-mono text-[10px] opacity-60 tabular-nums">
                        {(file.sizeBytes / 1024).toFixed(1)}K
                      </span>
                    </button>
                  );
                })}
              </div>
            </div>

            <div className="max-h-[480px] overflow-auto bg-[#F2F2F2] p-4 dark:bg-black lg:col-span-8">
              {activeFile ? (
                <pre className="font-mono text-xs leading-relaxed text-[#0A0A0A] dark:text-white">
                  <code>{activeFile.content}</code>
                </pre>
              ) : (
                <p className="font-mono text-xs text-[#6E6E6E] dark:text-[#8C8C8C]">Select a file.</p>
              )}
            </div>
          </div>
        )}
      </div>
    </div>
  );
};
