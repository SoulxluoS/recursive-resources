package nl.enjarai.recursiveresources.gui;

import net.minecraft.client.gui.components.ImageButton;
import net.minecraft.client.gui.components.WidgetSprites;
import net.minecraft.client.sounds.SoundManager;

public class SilentTexturedButtonWidget extends ImageButton {
    public SilentTexturedButtonWidget(int x, int y, int width, int height, WidgetSprites textures, OnPress pressAction) {
        super(x, y, width, height, textures, pressAction);
    }

    @Override
    public void playDownSound(SoundManager soundManager) {
        // Do nothing
    }
}
