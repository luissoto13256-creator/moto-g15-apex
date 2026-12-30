package com.moto.g15apex;

import android.os.ParcelFileDescriptor;

import java.io.BufferedReader;
import java.io.FileInputStream;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.TimeUnit;

import moe.shizuku.server.IRemoteProcess;
import rikka.shizuku.ShizukuBridge;

/**
 * Unified command runner supporting:
 * 1) Shizuku IPC (non-root ADB shell UID 2000 or Root UID 0)
 * 2) Direct Root (su -c)
 * 3) Read-only / ADB script export fallback
 */
public final class ShellExecutor {
    public enum Backend {
        ROOT("ROOT (UID 0)"),
        SHIZUKU_SHELL("SHIZUKU (ADB UID 2000)"),
        SHIZUKU_ROOT("SHIZUKU (ROOT UID 0)"),
        ADB_ONLY("SOLO LECTURA / ADB");

        public final String label;
        Backend(String label) { this.label = label; }
    }

    public static final class Result {
        public final int exitCode;
        public final String stdout;
        public final String stderr;
        public final Backend backend;
        public final long durationMs;

        public Result(int exitCode, String stdout, String stderr, Backend backend, long durationMs) {
            this.exitCode = exitCode;
            this.stdout = stdout == null ? "" : stdout.trim();
            this.stderr = stderr == null ? "" : stderr.trim();
            this.backend = backend;
            this.durationMs = durationMs;
        }

        public boolean ok() {
            return exitCode == 0;
        }
    }

    private static volatile Boolean sRootAvailable = null;

    private ShellExecutor() {}

    public static Backend detectBackend(boolean forceCheckRoot) {
        if (ShizukuBridge.isBinderAlive() && ShizukuBridge.hasPermission()) {
            return ShizukuBridge.getServerUid() == 0 ? Backend.SHIZUKU_ROOT : Backend.SHIZUKU_SHELL;
        }
        if (forceCheckRoot || sRootAvailable == null) {
            sRootAvailable = checkRootBinary();
        }
        if (Boolean.TRUE.equals(sRootAvailable)) {
            return Backend.ROOT;
        }
        return Backend.ADB_ONLY;
    }

    public static boolean isShizukuWaitingPermission() {
        return ShizukuBridge.isBinderAlive() && !ShizukuBridge.hasPermission();
    }

    private static boolean checkRootBinary() {
        Process p = null;
        try {
            p = new ProcessBuilder("su", "-c", "id -u").start();
            String out = readStream(p.getInputStream());
            if (!p.waitFor(3, TimeUnit.SECONDS)) {
                p.destroyForcibly();
                return false;
            }
            return p.exitValue() == 0 && "0".equals(out.trim());
        } catch (Throwable ignored) {
            return false;
        } finally {
            if (p != null) p.destroy();
        }
    }

    public static Result exec(String shellCmd) {
        long start = System.currentTimeMillis();
        Backend backend = detectBackend(false);
        try {
            if (backend == Backend.SHIZUKU_SHELL || backend == Backend.SHIZUKU_ROOT) {
                return execShizuku(shellCmd, backend, start);
            }
            if (backend == Backend.ROOT) {
                return execSu(shellCmd, start);
            }
            return new Result(
                -1,
                "",
                "Sin Shizuku ni Root activo. Usa 'Copiar ADB' o inicia Shizuku desde Depuración inalámbrica.",
                Backend.ADB_ONLY,
                System.currentTimeMillis() - start
            );
        } catch (Throwable t) {
            return new Result(-2, "", t.getClass().getSimpleName() + ": " + t.getMessage(),
                backend, System.currentTimeMillis() - start);
        }
    }

    public static Result execLocalReadOnly(String cmd) {
        long start = System.currentTimeMillis();
        Process p = null;
        try {
            p = new ProcessBuilder("sh", "-c", cmd).start();
            final StringBuilder errBuf = new StringBuilder();
            Process finalP = p;
            Thread errReader = new Thread(() -> errBuf.append(readStream(finalP.getErrorStream())));
            errReader.start();
            String out = readStream(p.getInputStream());
            p.waitFor(5, TimeUnit.SECONDS);
            errReader.join(1000);
            return new Result(p.exitValue(), out, errBuf.toString(), Backend.ADB_ONLY,
                System.currentTimeMillis() - start);
        } catch (Throwable t) {
            return new Result(-1, "", String.valueOf(t.getMessage()), Backend.ADB_ONLY,
                System.currentTimeMillis() - start);
        } finally {
            if (p != null) p.destroy();
        }
    }

    private static Result execShizuku(String shellCmd, Backend backend, long start) throws Exception {
        IRemoteProcess proc = ShizukuBridge.newProcess(new String[]{"sh", "-c", shellCmd});
        ParcelFileDescriptor inFd = proc.getInputStream();
        ParcelFileDescriptor errFd = proc.getErrorStream();

        final StringBuilder errBuf = new StringBuilder();
        Thread errThread = new Thread(() -> {
            try (FileInputStream fis = new FileInputStream(errFd.getFileDescriptor())) {
                errBuf.append(readStream(fis));
            } catch (Throwable ignored) {}
        });
        errThread.start();

        String out;
        try (FileInputStream fis = new FileInputStream(inFd.getFileDescriptor())) {
            out = readStream(fis);
        }
        int code = proc.waitFor();
        errThread.join(1500);
        try { inFd.close(); } catch (Throwable ignored) {}
        try { errFd.close(); } catch (Throwable ignored) {}
        try { proc.destroy(); } catch (Throwable ignored) {}
        return new Result(code, out, errBuf.toString(), backend, System.currentTimeMillis() - start);
    }

    private static Result execSu(String shellCmd, long start) throws Exception {
        Process p = new ProcessBuilder("su", "-c", shellCmd).start();
        final StringBuilder errBuf = new StringBuilder();
        Thread errThread = new Thread(() -> errBuf.append(readStream(p.getErrorStream())));
        errThread.start();
        String out = readStream(p.getInputStream());
        boolean done = p.waitFor(120, TimeUnit.SECONDS);
        if (!done) {
            p.destroyForcibly();
            return new Result(124, out, "Timeout ejecutando comando root.", Backend.ROOT,
                System.currentTimeMillis() - start);
        }
        errThread.join(1500);
        return new Result(p.exitValue(), out, errBuf.toString(), Backend.ROOT,
            System.currentTimeMillis() - start);
    }

    private static String readStream(InputStream is) {
        if (is == null) return "";
        StringBuilder sb = new StringBuilder();
        try (BufferedReader br = new BufferedReader(new InputStreamReader(is, StandardCharsets.UTF_8))) {
            String line;
            while ((line = br.readLine()) != null) {
                if (sb.length() < 64000) {
                    sb.append(line).append('\n');
                }
            }
        } catch (Throwable ignored) {}
        return sb.toString();
    }
}
