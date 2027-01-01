package com.moto.g15apex;

import android.os.ParcelFileDescriptor;

import java.io.BufferedReader;
import java.io.FileInputStream;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;

import moe.shizuku.server.IRemoteProcess;
import rikka.shizuku.ShizukuBridge;

/**
 * 100% NO-ROOT command runner backed by Shizuku IPC (ADB UID 2000) with ADB script fallback.
 */
public final class ShellExecutor {
    public enum Backend {
        SHIZUKU_SHELL("SHIZUKU · SIN ROOT"),
        ADB_ONLY("MODO ADB / SCRIPT");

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

    private ShellExecutor() {}

    public static Backend detectBackend() {
        if (ShizukuBridge.isBinderAlive() && ShizukuBridge.hasPermission()) {
            return Backend.SHIZUKU_SHELL;
        }
        return Backend.ADB_ONLY;
    }

    public static boolean isShizukuWaitingPermission() {
        return ShizukuBridge.isBinderAlive() && !ShizukuBridge.hasPermission();
    }

    public static Result exec(String shellCmd) {
        long start = System.currentTimeMillis();
        Backend backend = detectBackend();
        if (backend != Backend.SHIZUKU_SHELL) {
            return new Result(
                -1,
                "",
                "Shizuku no está autorizado/activo. Inicia Shizuku desde Depuración inalámbrica o usa 'Copiar ADB'.",
                Backend.ADB_ONLY,
                System.currentTimeMillis() - start
            );
        }
        try {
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
        } catch (Throwable t) {
            return new Result(-2, "", t.getClass().getSimpleName() + ": " + t.getMessage(),
                backend, System.currentTimeMillis() - start);
        }
    }

    public static String queryValue(String cmd, String fallback) {
        if (detectBackend() != Backend.SHIZUKU_SHELL) return fallback;
        Result r = exec(cmd);
        if (r.ok() && !r.stdout.isEmpty()) {
            return r.stdout.split("\n")[0].trim();
        }
        return fallback;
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
