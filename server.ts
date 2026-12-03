import express from 'express';
import crypto from 'crypto';
import fs from 'fs';
import path from 'path';
import JSZip from 'jszip';
import { createServer as createViteServer } from 'vite';
import 'dotenv/config';

const PORT = 3000;
const ROOT_DIR = process.cwd();
const ANDROID_DIR = path.join(ROOT_DIR, 'android-project');
const FIRMWARE_DIR = path.join(ROOT_DIR, 'esp32-firmware');
const NANO_DIR = path.join(ROOT_DIR, 'arduino-nano-cast');

const COOKIE_NAME = 'minicast_gh_sid';
const ghSessions = new Map<string, { token: string; login: string; avatarUrl: string; name: string }>();
const oauthStates = new Set<string>();

interface ProjectFileEntry {
  category: 'android' | 'firmware' | 'nano';
  relativePath: string;
  content: string;
  isBinary?: boolean;
  sizeBytes: number;
}

const BINARY_EXTS = new Set(['.ttf', '.otf', '.png', '.webp', '.jar', '.keystore']);

function collectFiles(
  baseDir: string,
  category: 'android' | 'firmware' | 'nano',
  currentDir = baseDir
): ProjectFileEntry[] {
  if (!fs.existsSync(currentDir)) return [];
  const entries = fs.readdirSync(currentDir, { withFileTypes: true });
  const results: ProjectFileEntry[] = [];

  for (const entry of entries) {
    const fullPath = path.join(currentDir, entry.name);
    if (entry.isDirectory()) {
      results.push(...collectFiles(baseDir, category, fullPath));
    } else if (entry.isFile()) {
      const ext = path.extname(entry.name).toLowerCase();
      const isBinary = BINARY_EXTS.has(ext);
      const rawBuf = fs.readFileSync(fullPath);
      const content = isBinary ? rawBuf.toString('base64') : rawBuf.toString('utf-8');
      const relativePath = path.relative(baseDir, fullPath).split(path.sep).join('/');
      results.push({
        category,
        relativePath,
        content,
        isBinary,
        sizeBytes: rawBuf.byteLength,
      });
    }
  }
  return results.sort((a, b) => a.relativePath.localeCompare(b.relativePath));
}

function buildNanoBundleFiles(): Array<{ path: string; content: string }> {
  const nanoFiles = collectFiles(NANO_DIR, 'nano');
  const androidFiles = collectFiles(path.join(ANDROID_DIR, 'ESP32MiniCast'), 'android');
  const out: Array<{ path: string; content: string }> = [];

  for (const f of nanoFiles) {
    out.push({ path: f.relativePath, content: f.content });
  }
  for (const f of androidFiles) {
    if (f.relativePath.startsWith('.github/')) continue;
    let content = f.content;
    if (f.relativePath.endsWith('strings.xml')) {
      content = content.replace('>ESP32 MiniCast<', '>Arduino Nano Cast<');
    }
    if (f.relativePath.endsWith('HomeScreen.kt')) {
      content = content.replace('Text("ESP32 MiniCast"', 'Text("Arduino Nano Cast"');
    }
    out.push({ path: `android-app/${f.relativePath}`, content });
  }
  return out;
}

function parseCookies(cookieHeader: string | undefined): Record<string, string> {
  const out: Record<string, string> = {};
  if (!cookieHeader) return out;
  cookieHeader.split(';').forEach((part) => {
    const idx = part.indexOf('=');
    if (idx > 0) {
      const k = part.slice(0, idx).trim();
      const v = part.slice(idx + 1).trim();
      out[k] = decodeURIComponent(v);
    }
  });
  return out;
}

function getAppBaseUrl(): string {
  const raw = process.env.APP_URL;
  if (raw && raw !== 'MY_APP_URL') {
    return raw.replace(/\/+$/, '');
  }
  return `http://localhost:${PORT}`;
}

function isOAuthConfigured(): boolean {
  const cid = process.env.GITHUB_CLIENT_ID;
  const csec = process.env.GITHUB_CLIENT_SECRET;
  return Boolean(cid && csec && cid !== 'MY_GITHUB_CLIENT_ID' && csec !== 'MY_GITHUB_CLIENT_SECRET');
}

async function githubFetch(url: string, token: string, init: RequestInit = {}) {
  const res = await fetch(url, {
    ...init,
    headers: {
      Authorization: `Bearer ${token}`,
      Accept: 'application/vnd.github+json',
      'User-Agent': 'ESP32-MiniCast-Studio',
      'X-GitHub-Api-Version': '2022-11-28',
      ...(init.headers || {}),
    },
  });
  const text = await res.text();
  let json: unknown = null;
  try {
    json = text ? JSON.parse(text) : null;
  } catch {
    json = { message: text };
  }
  if (!res.ok) {
    const errMsg = (json as { message?: string } | null)?.message || `GitHub API error (${res.status})`;
    throw new Error(errMsg);
  }
  return json;
}

async function startServer() {
  const app = express();
  app.use(express.json({ limit: '2mb' }));

  app.get('/api/deliverables', (_req, res) => {
    try {
      const androidFiles = collectFiles(ANDROID_DIR, 'android');
      const firmwareFiles = collectFiles(FIRMWARE_DIR, 'firmware');
      const nanoFiles = collectFiles(NANO_DIR, 'nano');
      res.json({
        androidFiles,
        firmwareFiles,
        nanoFiles,
        apkBuildStatus: {
          canCompileInSandbox: false,
          reason:
            'This web runtime container does not include JDK or Android SDK/Gradle. Push to GitHub to run the included GitHub Actions APK Release workflow, or open the Android project locally in Android Studio.',
        },
      });
    } catch (err) {
      res.status(500).json({ error: (err as Error).message });
    }
  });

  app.get('/api/download-bundle', async (req, res) => {
    try {
      const target = String(req.query.target || 'all');
      const zip = new JSZip();

      if (target === 'nano') {
        for (const f of buildNanoBundleFiles()) {
          zip.file(f.path, f.content);
        }
      } else {
        if (target === 'all' || target === 'android') {
          const androidFiles = collectFiles(ANDROID_DIR, 'android');
          for (const f of androidFiles) {
            zip.file(`android-project/${f.relativePath}`, f.isBinary ? Buffer.from(f.content, 'base64') : f.content);
          }
        }
        if (target === 'all' || target === 'firmware') {
          const firmwareFiles = collectFiles(FIRMWARE_DIR, 'firmware');
          for (const f of firmwareFiles) {
            zip.file(`esp32-firmware/${f.relativePath}`, f.isBinary ? Buffer.from(f.content, 'base64') : f.content);
          }
        }
      }

      const buffer = await zip.generateAsync({ type: 'nodebuffer', compression: 'DEFLATE' });
      const filename =
        target === 'nano'
          ? 'Arduino-Nano-Cast-Complete.zip'
          : target === 'android'
            ? 'ESP32-MiniCast-Android-Studio.zip'
            : target === 'firmware'
              ? 'ESP32-MiniCast-Firmware.zip'
              : 'ESP32-MiniCast-Complete-Bundle.zip';

      res.setHeader('Content-Type', 'application/zip');
      res.setHeader('Content-Disposition', `attachment; filename="${filename}"`);
      res.send(buffer);
    } catch (err) {
      res.status(500).json({ error: (err as Error).message });
    }
  });

  app.get('/api/github/status', (req, res) => {
    const cookies = parseCookies(req.headers.cookie);
    const sid = cookies[COOKIE_NAME];
    const session = sid ? ghSessions.get(sid) : undefined;
    const baseUrl = getAppBaseUrl();
    res.json({
      configured: isOAuthConfigured(),
      connected: Boolean(session),
      user: session
        ? { login: session.login, avatarUrl: session.avatarUrl, name: session.name }
        : null,
      callbackUrl: `${baseUrl}/auth/github/callback`,
    });
  });

  app.get('/api/github/auth/url', (_req, res) => {
    if (!isOAuthConfigured()) {
      res.status(400).json({
        error: 'GITHUB_CLIENT_ID and GITHUB_CLIENT_SECRET are not configured in AI Studio Secrets yet.',
        callbackUrl: `${getAppBaseUrl()}/auth/github/callback`,
      });
      return;
    }

    const state = crypto.randomBytes(16).toString('hex');
    oauthStates.add(state);
    const redirectUri = `${getAppBaseUrl()}/auth/github/callback`;
    const params = new URLSearchParams({
      client_id: process.env.GITHUB_CLIENT_ID!,
      redirect_uri: redirectUri,
      scope: 'repo read:user workflow',
      state,
    });
    res.json({ url: `https://github.com/login/oauth/authorize?${params.toString()}` });
  });

  app.post('/api/github/logout', (req, res) => {
    const cookies = parseCookies(req.headers.cookie);
    const sid = cookies[COOKIE_NAME];
    if (sid) ghSessions.delete(sid);
    res.clearCookie(COOKIE_NAME, { sameSite: 'none', secure: true, httpOnly: true });
    res.json({ ok: true });
  });

  app.get(['/auth/github/callback', '/auth/github/callback/'], async (req, res) => {
    const code = typeof req.query.code === 'string' ? req.query.code : '';
    const state = typeof req.query.state === 'string' ? req.query.state : '';

    if (!code || !state || !oauthStates.has(state)) {
      res.status(400).send('<html><body><p>Invalid or expired GitHub OAuth state.</p></body></html>');
      return;
    }
    oauthStates.delete(state);

    try {
      const tokenRes = await fetch('https://github.com/login/oauth/access_token', {
        method: 'POST',
        headers: {
          Accept: 'application/json',
          'Content-Type': 'application/json',
        },
        body: JSON.stringify({
          client_id: process.env.GITHUB_CLIENT_ID,
          client_secret: process.env.GITHUB_CLIENT_SECRET,
          code,
          redirect_uri: `${getAppBaseUrl()}/auth/github/callback`,
        }),
      });
      const tokenData = (await tokenRes.json()) as { access_token?: string; error_description?: string };
      if (!tokenData.access_token) {
        throw new Error(tokenData.error_description || 'Failed to exchange code for GitHub access token');
      }

      const user = (await githubFetch('https://api.github.com/user', tokenData.access_token)) as {
        login: string;
        avatar_url: string;
        name: string | null;
      };

      const sid = crypto.randomUUID();
      ghSessions.set(sid, {
        token: tokenData.access_token,
        login: user.login,
        avatarUrl: user.avatar_url,
        name: user.name || user.login,
      });

      res.cookie(COOKIE_NAME, sid, {
        httpOnly: true,
        secure: true,
        sameSite: 'none',
        maxAge: 1000 * 60 * 60 * 12,
      });

      res.send(`<!doctype html>
<html>
  <body style="background:#0B0E14;color:#F1F5F9;font-family:system-ui,sans-serif;padding:24px;">
    <script>
      if (window.opener) {
        window.opener.postMessage({ type: 'GITHUB_OAUTH_SUCCESS', login: ${JSON.stringify(user.login)} }, '*');
        window.close();
      } else {
        window.location.href = '/';
      }
    </script>
    <p>Connected to GitHub as ${user.login}. You may close this window.</p>
  </body>
</html>`);
    } catch (err) {
      res
        .status(500)
        .send(`<html><body><p>GitHub OAuth failed: ${(err as Error).message}</p></body></html>`);
    }
  });

  app.post('/api/github/push', async (req, res) => {
    const cookies = parseCookies(req.headers.cookie);
    const sid = cookies[COOKIE_NAME];
    const session = sid ? ghSessions.get(sid) : undefined;
    if (!session) {
      res.status(401).json({ error: 'Not authenticated with GitHub.' });
      return;
    }

    const targetBoard = req.body?.targetBoard === 'nano' ? 'nano' : 'esp32';
    const defaultRepo = targetBoard === 'nano' ? 'Arduino-nano-cast' : 'Esp32-display-casting';
    const repoName = String(req.body?.repoName || defaultRepo)
      .trim()
      .replace(/[^a-zA-Z0-9._-]/g, '-');
    const isPrivate = Boolean(req.body?.isPrivate ?? false);

    if (!repoName) {
      res.status(400).json({ error: 'Repository name is required.' });
      return;
    }

    try {
      let repo: { full_name: string; html_url: string; default_branch: string };
      try {
        repo = (await githubFetch(
          `https://api.github.com/repos/${session.login}/${repoName}`,
          session.token
        )) as typeof repo;
      } catch {
        repo = (await githubFetch('https://api.github.com/user/repos', session.token, {
          method: 'POST',
          body: JSON.stringify({
            name: repoName,
            description:
              targetBoard === 'nano'
                ? 'Arduino Nano Cast — Interactive Robotic Eye, HC-05 Bluetooth SPP Firmware & Android Jetpack Compose App'
                : 'ESP32 MiniCast — Interactive Robotic Eye, Bluetooth Classic SPP Firmware & Android Jetpack Compose App',
            private: isPrivate,
            auto_init: true,
          }),
        })) as typeof repo;
        await new Promise((r) => setTimeout(r, 1500));
      }

      const branch = repo.default_branch || 'main';
      const refData = (await githubFetch(
        `https://api.github.com/repos/${repo.full_name}/git/ref/heads/${branch}`,
        session.token
      )) as { object: { sha: string } };

      const parentCommitSha = refData.object.sha;
      const parentCommit = (await githubFetch(
        `https://api.github.com/repos/${repo.full_name}/git/commits/${parentCommitSha}`,
        session.token
      )) as { tree: { sha: string } };

      let filesToPush: Array<{ path: string; content: string; isBinary?: boolean }> = [];
      if (targetBoard === 'nano') {
        filesToPush = buildNanoBundleFiles();
      } else {
        const androidFiles = collectFiles(ANDROID_DIR, 'android');
        const firmwareFiles = collectFiles(FIRMWARE_DIR, 'firmware');
        filesToPush = [
          ...androidFiles.map((f) => ({
            path: f.relativePath.startsWith('.github/')
              ? f.relativePath
              : `android-project/${f.relativePath}`,
            content: f.content,
            isBinary: f.isBinary,
          })),
          ...firmwareFiles.map((f) => ({
            path: `esp32-firmware/${f.relativePath}`,
            content: f.content,
            isBinary: f.isBinary,
          })),
        ];
        const rootWf = path.join(ROOT_DIR, '.github/workflows/build-apk.yml');
        if (fs.existsSync(rootWf)) {
          filesToPush.push({
            path: '.github/workflows/build-apk.yml',
            content: fs.readFileSync(rootWf, 'utf-8'),
          });
        }
      }

      const treeEntries: Array<{ path: string; mode: string; type: string; sha: string }> = [];
      for (let i = 0; i < filesToPush.length; i += 6) {
        const batch = filesToPush.slice(i, i + 6);
        const blobs = await Promise.all(
          batch.map(async (file) => {
            const created = (await githubFetch(
              `https://api.github.com/repos/${repo.full_name}/git/blobs`,
              session.token,
              {
                method: 'POST',
                body: JSON.stringify({
                  content: file.content,
                  encoding: file.isBinary ? 'base64' : 'utf-8',
                }),
              }
            )) as { sha: string };
            return {
              path: file.path,
              mode: '100644',
              type: 'blob',
              sha: created.sha,
            };
          })
        );
        treeEntries.push(...blobs);
      }

      const newTree = (await githubFetch(
        `https://api.github.com/repos/${repo.full_name}/git/trees`,
        session.token,
        {
          method: 'POST',
          body: JSON.stringify({
            base_tree: parentCommit.tree.sha,
            tree: treeEntries,
          }),
        }
      )) as { sha: string };

      const newCommit = (await githubFetch(
        `https://api.github.com/repos/${repo.full_name}/git/commits`,
        session.token,
        {
          method: 'POST',
          body: JSON.stringify({
            message:
              targetBoard === 'nano'
                ? 'Push Arduino Nano Cast firmware, Android Studio project & APK release workflow'
                : 'Push ESP32 MiniCast Android Studio project, ESP32 firmware & APK workflow',
            tree: newTree.sha,
            parents: [parentCommitSha],
          }),
        }
      )) as { sha: string };

      await githubFetch(
        `https://api.github.com/repos/${repo.full_name}/git/refs/heads/${branch}`,
        session.token,
        {
          method: 'PATCH',
          body: JSON.stringify({ sha: newCommit.sha, force: false }),
        }
      );

      res.json({
        ok: true,
        repoUrl: repo.html_url,
        fullName: repo.full_name,
        commitSha: newCommit.sha,
        filesCount: filesToPush.length,
        actionsUrl: `${repo.html_url}/actions`,
        releasesUrl: `${repo.html_url}/releases`,
      });
    } catch (err) {
      res.status(500).json({ error: (err as Error).message });
    }
  });

  const isProd = process.env.NODE_ENV === 'production';
  if (!isProd) {
    const vite = await createViteServer({
      server: { middlewareMode: true },
      appType: 'spa',
    });
    app.use(vite.middlewares);
  } else {
    const distPath = path.join(ROOT_DIR, 'dist');
    app.use(express.static(distPath));
    app.get('*', (_req, res) => {
      res.sendFile(path.join(distPath, 'index.html'));
    });
  }

  app.listen(PORT, '0.0.0.0', () => {
    console.log(`ESP32 MiniCast server running on http://0.0.0.0:${PORT}`);
  });
}

startServer();
