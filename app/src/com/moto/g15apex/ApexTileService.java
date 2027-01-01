package com.moto.g15apex;

import android.service.quicksettings.Tile;
import android.service.quicksettings.TileService;
import android.widget.Toast;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Android 15 Quick Settings Tile to reapply non-persistent Mali-G52 Guard, blurs off,
 * cached apps freezer, and eMMC fstrim with one tap after a reboot (100% no-root via Shizuku).
 */
public class ApexTileService extends TileService {
    private final ExecutorService executor = Executors.newSingleThreadExecutor();

    @Override
    public void onStartListening() {
        Tile t = getQsTile();
        if (t == null) return;
        boolean ready = ShellExecutor.detectBackend() == ShellExecutor.Backend.SHIZUKU_SHELL;
        t.setState(ready ? Tile.STATE_INACTIVE : Tile.STATE_UNAVAILABLE);
        t.setSubtitle(ready ? "Listo (Shizuku)" : "Inicia Shizuku");
        t.updateTile();
    }

    @Override
    public void onClick() {
        Tile t = getQsTile();
        if (ShellExecutor.detectBackend() != ShellExecutor.Backend.SHIZUKU_SHELL) {
            Toast.makeText(this, "Inicia y autoriza Shizuku en G15 Apex primero.", Toast.LENGTH_SHORT).show();
            return;
        }
        if (t != null) {
            t.setState(Tile.STATE_ACTIVE);
            t.setSubtitle("Aplicando...");
            t.updateTile();
        }
        executor.execute(() -> {
            ShellExecutor.Result r = ShellExecutor.exec(TuningCatalog.buildQuickTileBoostScript());
            if (t != null) {
                t.setState(r.ok() ? Tile.STATE_ACTIVE : Tile.STATE_INACTIVE);
                t.setSubtitle(r.ok() ? "Boost activo" : "Error (" + r.exitCode + ")");
                t.updateTile();
            }
        });
    }

    @Override
    public void onDestroy() {
        executor.shutdownNow();
        super.onDestroy();
    }
}
