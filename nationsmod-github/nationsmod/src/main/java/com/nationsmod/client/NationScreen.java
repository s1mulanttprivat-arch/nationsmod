package com.nationsmod.client;

import com.nationsmod.GovernmentType;
import com.nationsmod.NationActions;
import com.nationsmod.network.ActionPacket;
import com.nationsmod.network.ActionPacket.Action;
import com.nationsmod.network.NationNetwork;
import com.nationsmod.network.SyncPacket;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import java.util.List;

public class NationScreen extends Screen {
    private static final int PW = 380, PH = 240;

    private String nameText = "";
    private String inviteText = "";
    private int govIndex = 0;
    private boolean confirmDisband = false;
    private int left, top;

    public NationScreen() {
        super(Component.literal("Nationen"));
    }

    public void refresh() {
        confirmDisband = false;
        rebuildWidgets();
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    private void send(Action a, String s1, String s2) {
        NationNetwork.CHANNEL.sendToServer(new ActionPacket(a, s1, s2));
    }

    @Override
    protected void init() {
        left = (this.width - PW) / 2;
        top = (this.height - PH) / 2;
        int x0 = left + 10;
        int x1 = left + 230;

        addRenderableWidget(Button.builder(Component.literal("Schließen"), b -> onClose())
                .bounds(x1, top + PH - 30, 140, 20).build());

        SyncPacket d = ClientNationData.data;
        if (d == null) return;

        if (!d.inNation) {
            EditBox nameBox = new EditBox(this.font, x0, top + 40, 210, 20, Component.literal("Name"));
            nameBox.setMaxLength(32);
            nameBox.setValue(nameText);
            nameBox.setResponder(s -> nameText = s);
            addRenderableWidget(nameBox);

            GovernmentType gov = GovernmentType.values()[govIndex];
            addRenderableWidget(Button.builder(Component.literal("Staatsform: " + gov.displayName), b -> {
                govIndex = (govIndex + 1) % GovernmentType.values().length;
                rebuildWidgets();
            }).bounds(x0, top + 64, 210, 20).build());

            addRenderableWidget(Button.builder(Component.literal("Gründen als " + gov.leaderTitle),
                    b -> send(Action.CREATE, nameText, gov.id)).bounds(x0, top + 88, 210, 20).build());

            if (!d.pendingInvite.isEmpty()) {
                addRenderableWidget(Button.builder(Component.literal("Einladung annehmen: " + d.pendingInvite),
                        b -> send(Action.JOIN, "", "")).bounds(x0, top + 150, 210, 20).build());
            }
        } else {
            Button claim = Button.builder(
                    Component.literal("Chunk beanspruchen (" + NationActions.CLAIM_COST + ")"),
                    b -> send(Action.CLAIM, "", "")).bounds(x0, top + 104, 210, 20).build();
            Button unclaim = Button.builder(Component.literal("Chunk freigeben"),
                    b -> send(Action.UNCLAIM, "", "")).bounds(x0, top + 126, 210, 20).build();
            claim.active = d.isLeader;
            unclaim.active = d.isLeader;
            addRenderableWidget(claim);
            addRenderableWidget(unclaim);

            EditBox inviteBox = new EditBox(this.font, x0, top + 150, 135, 20, Component.literal("Spieler"));
            inviteBox.setMaxLength(16);
            inviteBox.setValue(inviteText);
            inviteBox.setResponder(s -> inviteText = s);
            inviteBox.active = d.isLeader;
            addRenderableWidget(inviteBox);
            Button invite = Button.builder(Component.literal("Einladen"),
                    b -> send(Action.INVITE, inviteText, "")).bounds(x0 + 140, top + 150, 70, 20).build();
            invite.active = d.isLeader;
            addRenderableWidget(invite);

            addRenderableWidget(Button.builder(Component.literal("Verlassen"),
                    b -> send(Action.LEAVE, "", "")).bounds(x0, top + 174, 100, 20).build());

            Button disband = Button.builder(
                    Component.literal(confirmDisband ? "Wirklich?" : "Auflösen"), b -> {
                        if (confirmDisband) {
                            send(Action.DISBAND, "", "");
                        } else {
                            confirmDisband = true;
                            rebuildWidgets();
                        }
                    }).bounds(x0 + 110, top + 174, 100, 20).build();
            disband.active = d.isLeader;
            addRenderableWidget(disband);
        }
    }

    @Override
    public boolean keyPressed(int key, int scan, int mods) {
        boolean typing = getFocused() instanceof EditBox;
        if (!typing && ClientModEvents.OPEN_KEY.matches(key, scan)) {
            onClose();
            return true;
        }
        return super.keyPressed(key, scan, mods);
    }

    private String fit(String s, int w) {
        return this.font.plainSubstrByWidth(s, w);
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float pt) {
        renderBackground(g);
        g.fill(left, top, left + PW, top + PH, 0xE0141420);
        g.fill(left, top, left + PW, top + 20, 0xFF2A3A5A);
        g.drawCenteredString(this.font, "Nationen-Menü", left + PW / 2, top + 6, 0xFFFFFFFF);

        SyncPacket d = ClientNationData.data;
        if (d == null) {
            g.drawCenteredString(this.font, "Lade Daten...", left + PW / 2, top + PH / 2, 0xFFAAAAAA);
            super.render(g, mx, my, pt);
            return;
        }

        int x0 = left + 10;
        int x1 = left + 230;

        if (!d.inNation) {
            g.drawString(this.font, "Neue Nation gründen", x0, top + 28, 0xFFFFD700);
            if (!d.pendingInvite.isEmpty()) {
                g.drawString(this.font, "Du hast eine Einladung!", x0, top + 138, 0xFF55FF55);
            }
        } else {
            GovernmentType gov = GovernmentType.valueOf(d.govName);
            int y = top + 28;
            g.drawString(this.font, fit(d.nationName, 210), x0, y, 0xFFFFD700);
            g.drawString(this.font, "Staatsform: " + gov.displayName, x0, y += 11, 0xFFFFFFFF);
            g.drawString(this.font, fit(gov.leaderTitle + ": " + d.leaderName, 210), x0, y += 11, 0xFFFFFFFF);
            g.drawString(this.font, fit("Bürger: " + String.join(", ", d.members), 210), x0, y += 11, 0xFFFFFFFF);
            g.drawString(this.font, "Gebiet: " + d.claims + " Chunks   Kasse: " + d.treasury, x0, y += 11, 0xFFFFFFFF);
            String here = d.chunkOwner.isEmpty() ? "Aktueller Chunk: frei"
                    : "Aktueller Chunk: " + d.chunkOwner;
            g.drawString(this.font, fit(here, 210), x0, y + 11, 0xFFAAAAAA);
            if (!d.isLeader) {
                g.drawString(this.font, "Nur der Regierungschef kann Land und Bürger verwalten.",
                        x0, top + 198, 0xFF888888);
            }
        }

        // Rechte Spalte: alle Nationen
        g.drawString(this.font, "Nationen der Welt", x1, top + 28, 0xFFFFD700);
        List<String> all = d.allNations;
        if (all.isEmpty()) {
            g.drawString(this.font, "Noch keine", x1, top + 42, 0xFF888888);
        }
        for (int i = 0; i < Math.min(all.size(), 13); i++) {
            g.drawString(this.font, fit(all.get(i), 140), x1, top + 42 + i * 11, 0xFFFFFFFF);
        }

        // Statusmeldung
        if (!d.message.isEmpty()) {
            g.drawString(this.font, fit(d.message, 215), x0, top + PH - 22,
                    d.error ? 0xFFFF5555 : 0xFF55FF55);
        }

        super.render(g, mx, my, pt);
    }
}
