package com.alexgodly.graves.client;

import com.alexgodly.graves.TombstoneBlockEntity;
import com.alexgodly.graves.net.Payloads;

import com.alexgodly.graves.client.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import org.lwjgl.glfw.GLFW;

/** Write on a placed grave style: four lines, like a sign. */
public class TombstoneScreen extends Screen {
    private static final int W = 220, H = 156;
    private final BlockPos pos;
    private final EditBox[] boxes = new EditBox[TombstoneBlockEntity.LINES];
    private int left, top;

    public TombstoneScreen(BlockPos pos) {
        super(new net.minecraft.network.chat.TextComponent("Engrave"));
        this.pos = pos;
    }

    @Override
    protected void init() {
        left = (width - W) / 2;
        top = (height - H) / 2;
        String[] old = {"", "", "", ""};
        if (minecraft.level != null && minecraft.level.getBlockEntity(pos) instanceof TombstoneBlockEntity be) old = be.lines.clone();
        for (int i = 0; i < boxes.length; i++) {
            EditBox e = new EditBox(font, left + 24, top + 36 + i * 20, W - 48, 10, new net.minecraft.network.chat.TextComponent("Line " + (i + 1)));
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
    public boolean keyPressed(int key, int scan, int mods) {
        if (key == GLFW.GLFW_KEY_ENTER || key == GLFW.GLFW_KEY_KP_ENTER || key == GLFW.GLFW_KEY_DOWN || key == GLFW.GLFW_KEY_UP) {
            int at = -1;
            for (int i = 0; i < boxes.length; i++) if (boxes[i].isFocused()) at = i;
            int next = key == GLFW.GLFW_KEY_UP ? at - 1 : at + 1;
            if (at >= 0 && next >= 0 && next < boxes.length) {
                setFocused(boxes[next]);
                return true;
            }
            if (key != GLFW.GLFW_KEY_UP && at == boxes.length - 1 && key != GLFW.GLFW_KEY_DOWN) {
                save();
                return true;
            }
        }
        return super.keyPressed(key, scan, mods);
    }

    @Override
    public void renderBackground(com.mojang.blaze3d.vertex.PoseStack ps) {
        GuiGraphics g = new GuiGraphics(ps);
        Theme.backdrop(g, width, height);
        Theme.panel(g, font, left, top, W, H, new net.minecraft.network.chat.TextComponent("✝ Engrave the stone"));
        for (EditBox e : boxes) Theme.field(g, e.x - 6, e.y - 5, e.getWidth() + 12, 18, e.isFocused());
    }

    @Override
    public void render(com.mojang.blaze3d.vertex.PoseStack ps, int mx, int my, float pt) {
        GuiGraphics g = new GuiGraphics(ps);
        renderBackground(ps);
        super.render(ps, mx, my, pt);
        g.drawString(font, Theme.fit(font, "Dye: colour · Glow ink sac: glow · Ink sac: plain", W - 16), left + 8, top + Theme.HEADER + 5, Theme.DIM, false);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
