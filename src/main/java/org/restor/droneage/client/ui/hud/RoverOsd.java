package org.restor.droneage.client.ui.hud;

import net.minecraft.client.KeyMapping;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.util.Mth;
import org.restor.droneage.Config;
import org.restor.droneage.client.ModKeyBindings;
import org.restor.droneage.controller.RCController;
import org.restor.droneage.entity.RoverEntity;

import static org.restor.droneage.client.ui.hud.HudWidgets.*;

final class RoverOsd {
    private RoverOsd() {}

    static void render(GuiGraphics graphics, int width, int height, org.restor.droneage.entity.RoverUnit rover, float partialTick) {
        Font font = MC.font;
        int lh = lineHeight();
        int y = MARGIN;

        if (Config.HUD_HINTS.get()) {
            if (rover.hasCombatModule()) {
                if (rover.hasMineModule()) {
                    y = keyHints(graphics, y,
                        new KeyMapping[]{ModKeyBindings.OPEN_SETTINGS, ModKeyBindings.TOGGLE_HUD},
                        bindHint(MC.options.keyInventory, "hud.droneage.hint_cargo"),
                        bindHint(MC.options.keyShift, "hud.droneage.hint_exit"),
                        bindHint(MC.options.keyAttack, "hud.droneage.hint_fire"),
                        bindHint(ModKeyBindings.RELOAD_WEAPON, "hud.droneage.hint_reload"),
                        bindHint(MC.options.keyAttack, "hud.droneage.hint_mine"),
                        "[W/S] DRIVE   [A/D] STEER");
                } else {
                    y = keyHints(graphics, y,
                        new KeyMapping[]{ModKeyBindings.OPEN_SETTINGS, ModKeyBindings.TOGGLE_HUD},
                        bindHint(MC.options.keyInventory, "hud.droneage.hint_cargo"),
                        bindHint(MC.options.keyShift, "hud.droneage.hint_exit"),
                        bindHint(MC.options.keyAttack, "hud.droneage.hint_fire"),
                        bindHint(ModKeyBindings.RELOAD_WEAPON, "hud.droneage.hint_reload"),
                        "[W/S] DRIVE   [A/D] STEER");
                }
            } else if (rover.hasMineModule()) {
                y = keyHints(graphics, y,
                    new KeyMapping[]{ModKeyBindings.OPEN_SETTINGS, ModKeyBindings.TOGGLE_HUD},
                    bindHint(MC.options.keyInventory, "hud.droneage.hint_cargo"),
                    bindHint(MC.options.keyShift, "hud.droneage.hint_exit"),
                    bindHint(MC.options.keyAttack, "hud.droneage.hint_mine"),
                    "[W/S] DRIVE   [A/D] STEER");
            } else if (org.restor.droneage.item.RcLink.isTransmitter(rover.getSlotItem(0))) {
                y = keyHints(graphics, y,
                    new KeyMapping[]{ModKeyBindings.OPEN_SETTINGS, ModKeyBindings.TOGGLE_HUD},
                    bindHint(MC.options.keyInventory, "hud.droneage.hint_cargo"),
                    bindHint(MC.options.keyShift, "hud.droneage.hint_exit"),
                    bindHint(ModKeyBindings.FIRE_WEAPON, "hud.droneage.hint_connect"),
                    "[W/S] DRIVE   [A/D] STEER");
            } else {
                y = keyHints(graphics, y,
                    new KeyMapping[]{ModKeyBindings.OPEN_SETTINGS, ModKeyBindings.TOGGLE_HUD},
                    bindHint(MC.options.keyInventory, "hud.droneage.hint_cargo"),
                    bindHint(MC.options.keyShift, "hud.droneage.hint_exit"),
                    "[W/S] DRIVE   [A/D] STEER");
            }
        }

        float speed = rover.getSpeed();
        float steer = rover.getSteer();
        if (Config.HUD_TELEMETRY.get()) {
            String gear = speed > 0.2f ? "FWD" : speed < -0.2f ? "REV" : "STOP";
            graphics.drawString(font, rover.isBoat() ? "DRONE BOAT" : rover.isTracked() ? "ROVER TRACKED" : "ROVER 4x4", MARGIN, y, GREEN);
            y += lh;
            graphics.drawString(font, String.format("SPD: %.0f km/h  %.1f m/s",
                Math.abs(speed) * 3.6f, Math.abs(speed)), MARGIN, y, GREEN);
            y += lh;
            graphics.drawString(font, "DRIVE: " + gear, MARGIN, y,
                "STOP".equals(gear) ? 0xFFFFFF55 : GREEN);
            y += lh;
            graphics.drawString(font, String.format("STEER: %+.0f%%", steer * 100f), MARGIN, y,
                Math.abs(steer) > 0.05f ? 0xFFFFFF55 : GREEN);
            y += lh;
            graphics.drawString(font, String.format("BODY: P %+.1f  R %+.1f",
                rover.getBodyPitch(), rover.getBodyRoll()), MARGIN, y, GREEN);
            y += lh;
            graphics.drawString(font, String.format(rover.isBoat() ? "JET: %.0f deg" : rover.isTracked() ? "TRACK: %.0f deg" : "WHEEL: %.0f deg",
                ((rover.getWheelSpinDegrees(partialTick) % 360f) + 360f) % 360f), MARGIN, y, GREEN);
            y += lh;
            if (rover.hasCombatModule()) {
                if (rover.hasGrenadeLauncherModule() || rover.hasMortarModule()) {
                    if (rover.hasMortarModule()) {
                        int mortarCount = 0;
                        for (int i = org.restor.droneage.entity.RoverUnit.SLOT_AMMO;
                             i <= org.restor.droneage.entity.RoverUnit.SLOT_AMMO_END; i++) {
                            net.minecraft.world.item.ItemStack st = rover.getSlotItem(i);
                            if (!st.isEmpty() && st.is(org.restor.droneage.item.ModItems.MORTAR_SHELL.get()))
                                mortarCount += st.getCount();
                        }
                        graphics.drawString(font, "MORTAR" + (rover.hasMortarCannonMode() ? " [CANNON]" : " [ARC]")
                            + ": " + mortarCount + "  RLD 3.3s", MARGIN, y, mortarCount > 0 ? GREEN : 0xFFFFAA00);
                        y += lh;
                        graphics.drawString(font, rover.hasMortarCannonMode()
                            ? "[M] ARC MODE   AIM: CROSSHAIR"
                            : "[M] CANNON MODE   WHEEL: RANGE", MARGIN, y, 0xFFB8C8FF);
                        y += lh;
                    }
                    if (rover.hasGrenadeLauncherModule()) {
                        int agsReserve = 0;
                        for (int i = org.restor.droneage.entity.RoverUnit.SLOT_AMMO;
                             i <= org.restor.droneage.entity.RoverUnit.SLOT_AMMO_END; i++) {
                            net.minecraft.world.item.ItemStack st = rover.getSlotItem(i);
                            if (!st.isEmpty() && st.is(org.restor.droneage.item.ModItems.AMMO_AGS.get()))
                                agsReserve += st.getCount();
                        }
                        boolean agsOk = rover.getAgsAmmo() > 0 || agsReserve > 0;
                        graphics.drawString(font, "AGS: " + rover.getAgsAmmo() + "/" + rover.agsCapacity()
                            + "  RES: " + agsReserve, MARGIN, y, agsOk ? GREEN : 0xFFFFAA00);
                        y += lh;
                    }
                } else {
                boolean dual = rover.hasDualGunModule();
                int gunSlots = dual ? 2 : 1;
                for (int side = 0; side < gunSlots; side++) {
                    int gunSlot = side == 0
                        ? org.restor.droneage.entity.RoverUnit.SLOT_WEAPON
                        : org.restor.droneage.entity.RoverUnit.SLOT_WEAPON_2;
                    net.minecraft.world.item.ItemStack weapon = rover.getSlotItem(gunSlot);
                    String gunName = weapon.isEmpty() ? "NONE" : weapon.getHoverName().getString();
                    if (font.width(gunName) > 112) {
                        while (gunName.length() > 1 && font.width(gunName) > 108) {
                            gunName = gunName.substring(0, gunName.length() - 1);
                        }
                        gunName += "..";
                    }
                    String label = dual ? (side == 0 ? "LMB: " : "RMB: ") : "GUN: ";
                    graphics.drawString(font, label + gunName, MARGIN, y,
                        weapon.isEmpty() ? 0xFFFFFF55 : GREEN);
                    y += lh;
                    String mag = weapon.isEmpty() ? null
                        : org.restor.droneage.combat.WeaponSupport.weaponAmmoText(weapon);
                    int reserve = 0;
                    if (!weapon.isEmpty()) {
                        for (int i = org.restor.droneage.entity.RoverUnit.SLOT_AMMO;
                             i <= org.restor.droneage.entity.RoverUnit.SLOT_AMMO_END; i++) {
                            net.minecraft.world.item.ItemStack st = rover.getSlotItem(i);
                            if (!st.isEmpty() && org.restor.droneage.combat.WeaponSupport.isCompatibleAmmo(weapon, st)) {
                                reserve += org.restor.droneage.combat.WeaponSupport.ammoRounds(weapon, st);
                            }
                        }
                    }
                    boolean dry = mag != null && mag.startsWith("0/") && reserve == 0;
                    String ammoText = mag != null ? "AMMO: " + mag + "  RES: " + reserve : "AMMO: " + reserve;
                    graphics.drawString(font, ammoText, MARGIN, y,
                        dry ? 0xFFFF5555 : (reserve == 0 ? 0xFFFFAA00 : GREEN));
                    y += lh;
                }
                }
            }
            if (rover.hasRocketModule()) {
                graphics.drawString(font, "RKT: " + rover.getRocketAmmo() + "/" + rover.rocketCapacity(),
                    MARGIN, y, rover.getRocketAmmo() > 0 ? GREEN : 0xFFFFAA00);
                y += lh;
            }
            if (rover.hasMineModule()) {
                graphics.drawString(font, "MINES: " + rover.getMineApAmmo() + "AP " + rover.getMineAtAmmo()
                    + "AT  " + rover.mineAmmo() + "/" + rover.mineCapacity(), MARGIN, y,
                    rover.mineAmmo() > 0 ? GREEN : 0xFFFFAA00);
                y += lh;
            }
            if (rover.hasDroneLauncherModule()) {
                graphics.drawString(font, "DRONES: " + rover.getDroneLauncherAmmo() + "/" + rover.droneCapacity(),
                    MARGIN, y, rover.getDroneLauncherAmmo() > 0 ? GREEN : 0xFFFFAA00);
                y += lh;
            }
            float camYaw = rover.getCamYaw();
            float camPitch = rover.getCamPitch();
            if (org.restor.droneage.assembly.CameraViewState.isExternal()) {
                camYaw = 0f;
                camPitch = 0f;
            } else if (MC.player != null && (MC.player.getVehicle() == rover
                || org.restor.droneage.client.LineOfSightSession.rover() == rover
                || org.restor.droneage.client.LineOfSightSession.boat() == rover)) {
                camYaw = Mth.wrapDegrees(Mth.rotLerp(partialTick, MC.player.yRotO, MC.player.getYRot()) - ((net.minecraft.world.entity.Entity) rover).getYRot());
                camPitch = Mth.clamp(Mth.lerp(partialTick, MC.player.xRotO, MC.player.getXRot()), -85f, 60f);
            }
            cameraWidget(graphics, MARGIN, y + 2, camYaw, camPitch);
            if (rover.hasMortarModule()) mortarAimScale(graphics, width, height, rover.getMortarRange(),
                rover.hasMortarCannonMode());
            String ctrl;
            boolean remoteLink = org.restor.droneage.client.LineOfSightSession.rover() == rover
                || org.restor.droneage.client.LineOfSightSession.boat() == rover;
            if (rover.isAutonomous()) {
                ctrl = "AI: " + net.minecraft.network.chat.Component.translatable(
                    rover.getAutoMode().translationKey()).getString();
            } else if (remoteLink && MC.player != null && rover instanceof net.minecraft.world.entity.Entity craft) {
                ctrl = String.format("LINK: REMOTE  %.0f m", Math.sqrt(MC.player.distanceToSqr(craft)));
            } else {
                ctrl = RCController.isConnected()
                    ? "TX: " + RCController.getControllerName() : "TX: LOCAL";
            }
            graphics.drawString(font, ctrl, MARGIN, height - MARGIN - lh,
                rover.isAutonomous() ? 0xFFFFFF55 : GREEN);
        }

        if (Config.HUD_HEADING.get()) heading(graphics, width, height, ((net.minecraft.world.entity.Entity) rover).getYRot());
        if (Config.HUD_THROTTLE_BAR.get()) speedBar(graphics, width, height,
            Mth.clamp(Math.abs(speed) / Math.max(0.1f, rover.maxForwardSpeed()), 0f, 1f), speed < -0.2f);
        if (Config.HUD_CROSSHAIR.get()) crosshair(graphics, width, height);
    }


    private static void mortarAimScale(GuiGraphics g, int width, int height, int rangeMeters, boolean cannonMode) {
        Font font = MC.font;
        int x = width / 2 + 36;
        int top = height / 2 - 64;
        int bottom = height / 2 + 64;
        g.fill(x - 5, top - 24, x + 70, bottom + 10, 0x66000000);
        g.fill(x, top, x + 2, bottom, 0xFFB8C0A0);
        int maxChunks = Math.round(org.restor.droneage.entity.RoverUnit.MORTAR_MAX_RANGE / 16f);
        for (int chunks = 3; chunks <= maxChunks; chunks++) {
            float t = (chunks - 3) / (float) (maxChunks - 3);
            int ty = Math.round(Mth.lerp(1f - t, bottom, top));
            g.fill(x - 1, ty, x + 7, ty + 2, 0xFFE0E4D0);
            g.drawString(font, chunks + "ch", x + 10, ty - 4, 0xFFD0D8C0);
        }
        float range = rangeMeters;
        float t = (range - org.restor.droneage.entity.RoverUnit.MORTAR_MIN_RANGE)
            / (org.restor.droneage.entity.RoverUnit.MORTAR_MAX_RANGE
                - org.restor.droneage.entity.RoverUnit.MORTAR_MIN_RANGE);
        t = Math.max(0f, Math.min(1f, t));
        int my = Math.round(Mth.lerp(1f - t, bottom, top));
        g.fill(x - 5, my - 1, x + 16, my + 1, 0xFFFFAA00);
        g.fill(x + 14, my - 4, x + 18, my + 4, 0xFFFFAA00);
        g.drawString(font, String.format(cannonMode ? "CANNON  %.0fm" : "ARC %.1fch  %.0fm",
            cannonMode ? (float) rangeMeters : rangeMeters / 16f, (float) rangeMeters),
            x - 4, top - 21, 0xFFFFD060);
    }

    private static void cameraWidget(GuiGraphics g, int x, int y, float camYaw, float camPitch) {
        Font font = MC.font;
        int panelW = 142;
        int panelH = 56;
        g.fill(x - 3, y, x - 3 + panelW, y + panelH, 0x66000000);
        int cx = x + 24;
        int cy = y + 28;
        // top-down rover icon: front is up, right side is screen-right
        g.fill(cx - 15, cy - 15, cx - 10, cy - 5, 0xFF121217);
        g.fill(cx + 10, cy - 15, cx + 15, cy - 5, 0xFF121217);
        g.fill(cx - 15, cy + 5, cx - 10, cy + 15, 0xFF121217);
        g.fill(cx + 10, cy + 5, cx + 15, cy + 15, 0xFF121217);
        g.fill(cx - 10, cy - 19, cx + 10, cy + 19, 0xFF20241C);
        g.fill(cx - 8, cy - 17, cx + 8, cy + 17, 0xFF6E7747);
        g.fill(cx - 7, cy - 16, cx + 7, cy - 7, 0xFF59613B);
        g.fill(cx - 7, cy - 4, cx + 7, cy + 13, 0xFF3E442F);
        // camera mast pivot at the rear-right corner
        int mx = cx + 6;
        int my = cy + 9;
        g.fill(mx - 2, my - 2, mx + 2, my + 2, 0xFFD9DCE4);
        double rad = Math.toRadians(camYaw);
        double fov = Math.toRadians(20);
        int len = 16;
        int ex = (int) Math.round(mx + Math.sin(rad) * len);
        int ey = (int) Math.round(my - Math.cos(rad) * len);
        int lx = (int) Math.round(mx + Math.sin(rad - fov) * (len - 2));
        int ly = (int) Math.round(my - Math.cos(rad - fov) * (len - 2));
        int rx = (int) Math.round(mx + Math.sin(rad + fov) * (len - 2));
        int ry = (int) Math.round(my - Math.cos(rad + fov) * (len - 2));
        drawHudLine(g, mx, my, lx, ly, 0x8833FF33);
        drawHudLine(g, mx, my, rx, ry, 0x8833FF33);
        drawHudLine(g, mx, my, ex, ey, 0xFF66FF66);
        int tx = x + 50;
        float pitchUp = -camPitch;
        g.drawString(font, "CAMERA", tx, y + 3, GREEN);
        g.drawString(font, String.format("YAW %+.0f\u00b0", camYaw), tx, y + 14, GREEN);
        g.drawString(font, String.format("UP  %+.0f\u00b0", pitchUp), tx, y + 25, GREEN);
        // pitch gauge: bottom is -30 deg (down), top is +85 deg (up)
        int bx = x + panelW - 11;
        int by0 = y + 6;
        int by1 = y + 49;
        g.fill(bx, by0, bx + 3, by1, 0x99000000);
        g.fill(bx - 2, by1 - 9, bx + 5, by1 - 8, 0xFF555555);
        g.fill(bx - 2, by0 + 6, bx + 5, by0 + 7, 0xFF555555);
        float pf = Mth.clamp((pitchUp + 30f) / 115f, 0f, 1f);
        int py = Math.round(Mth.lerp(pf, by1 - 2, by0 + 2));
        g.fill(bx - 2, py - 1, bx + 5, py + 2, 0xFFFFFF55);
    }

    private static void drawHudLine(GuiGraphics g, int x0, int y0, int x1, int y1, int color) {
        int steps = Math.max(1, Math.max(Math.abs(x1 - x0), Math.abs(y1 - y0)));
        for (int i = 0; i <= steps; i++) {
            int px = x0 + (x1 - x0) * i / steps;
            int py = y0 + (y1 - y0) * i / steps;
            g.fill(px, py, px + 2, py + 2, color);
        }
    }

    private static void speedBar(GuiGraphics graphics, int width, int height, float fraction, boolean reverse) {
        Font font = MC.font;
        int barWidth = 6;
        int barHeight = (int) (height * 0.3);
        int barX = width - MARGIN - barWidth;
        int barY = height / 2 - barHeight / 2;
        graphics.fill(barX, barY, barX + barWidth, barY + barHeight, 0x88000000);
        int fillH = Math.round(fraction * barHeight);
        graphics.fill(barX, barY + barHeight - fillH, barX + barWidth, barY + barHeight,
            reverse ? 0xFFFFAA00 : GREEN);
        graphics.drawString(font, "SPD", barX - 2, barY - lineHeight(), GREEN);
        String pct = String.format("%.0f%%", fraction * 100f);
        graphics.drawString(font, pct, barX + barWidth - font.width(pct), barY + barHeight + 3, GREEN);
    }
}
