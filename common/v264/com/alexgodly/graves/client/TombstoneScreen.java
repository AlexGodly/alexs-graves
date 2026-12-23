package com.alexgodly.graves.client;

import com.alexgodly.graves.TombstoneBlockEntity;
import com.alexgodly.graves.net.Payloads;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import com.mojang.blaze3d.platform.InputConstants;

/** Write on a placed grave style: four lines, like a sign. */
public class TombstoneScreen extends Screen {
    private static final int W = 220, H = 156;
    private final BlockPos pos;
    private final EditBox[] boxes = new EditBox[TombstoneBlockEntity.LINES];
    private int left, top;

    public TombstoneScreen(BlockPos pos) {
        super(Component.literal("Engrave"));
        this.pos = pos;
    }

    @Override
    protected void init() {
        left = (width - W) / 2;
        top = (height - H) / 2;
        String[] old = {"", "", "", ""};
        if (minecraft.level != null && minecraft.level.getBlockEntity(pos) instanceof TombstoneBlockEntity be) old = be.lines.clone();
        for (int i = 0; i < boxes.length; i++) {
            EditBox e = new EditBox(font, left + 24, top + 36 + i * 20, W - 48, 10, Component.literal("Line " + (i + 1)));
            e.setBordered(false);
            e.setTextColor(Theme.BONE);
            e.setMaxLength(TombstoneBlockEntity.MAX);
            e.setValue(boxes[i] != null ? boxes[i].getValue() : old[i]);
            boxes[i] = e;
            addRenderableWidget(e);
        }
        setInitialFocus(boxes[0]);
        addRenderableWidget(HButton.of(left + 8, top + H - 28, (W - 20) / 2, 20, "Done", this::save).kind(HButton.Kind.PRIMARY));
        addRenderableWidget(HButton.of(left + 12 + (W - 20) / 2, top + H - 28, (W - 20) / 2, 20, "Cancel", this::onClose));
    }

    private void save() {
        String[] lines = new String[boxes.length];
        for (int i = 0; i < boxes.length; i++) lines[i] = boxes[i].getValue();
        Payloads.toServer.accept(new Payloads.Action(Payloads.Action.EDIT_TEXT, 0, 0, TombstoneBlockEntity.editJson(pos, lines)));
        onClose();
    }

    @Override
    public boolean keyPressed(net.minecraft.client.input.KeyEvent ev) {
        int key = ev.key(), mods = ev.modifiers();
        if (key == InputConstants.KEY_RETURN || key == InputConstants.KEY_NUMPADENTER || key == InputConstants.KEY_DOWN || key == InputConstants.KEY_UP) {
            int at = -1;
            for (int i = 0; i < boxes.length; i++) if (boxes[i].isFocused()) at = i;
            int next = key == InputConstants.KEY_UP ? at - 1 : at + 1;
            if (at >= 0 && next >= 0 && next < boxes.length) {
                setFocused(boxes[next]);
                return true;
            }
            if (key != InputConstants.KEY_UP && at == boxes.length - 1 && key != InputConstants.KEY_DOWN) {
                save();
                return true;
            }
        }
        return super.keyPressed(ev);
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor g) {
        Theme.backdrop(g, width, height);
        Theme.panel(g, font, left, top, W, H, Component.literal("✝ Engrave the stone"));
        for (EditBox e : boxes) Theme.field(g, e.getX() - 6, e.getY() - 5, e.getWidth() + 12, 18, e.isFocused());
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g) {
        int mx = g.mouseX(), my = g.mouseY();
        float pt = g.partialTicks();
        super.extractRenderState(g);
        g.text(font, Theme.fit(font, "Dye: colour · Glow ink sac: glow · Ink sac: plain", W - 16), left + 8, top + Theme.HEADER + 5, Theme.DIM, false);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
