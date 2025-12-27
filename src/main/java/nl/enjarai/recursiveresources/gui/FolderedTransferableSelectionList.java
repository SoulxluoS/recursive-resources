package nl.enjarai.recursiveresources.gui;

import com.google.common.collect.Lists;
import nl.enjarai.recursiveresources.RecursiveResources;
import nl.enjarai.recursiveresources.pack.FolderMeta;
import nl.enjarai.recursiveresources.pack.FolderPack;
import org.jetbrains.annotations.Nullable;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Comparator;
import java.util.List;
import java.util.function.Function;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.packs.PackSelectionScreen;
import net.minecraft.client.gui.screens.packs.TransferableSelectionList;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.CommonColors;

public class FolderedTransferableSelectionList extends TransferableSelectionList {
    private Component textHover;
    @Nullable
    private Component textTooltip;
    @Nullable
    private Runnable titleClickEvent;
    
    public FolderedTransferableSelectionList(Minecraft client, PackSelectionScreen screen, int width, int height, Component title) {
        super(client, screen, width, height, title);
    }
    
    public void setCustomHeader(Component textHover, Component textTooltip, Runnable titleClickEvent) {
        this.textHover = textHover;
        this.textTooltip = textTooltip;
        this.titleClickEvent = titleClickEvent;
    }
    
    @Override
    protected int addEntry(net.minecraft.client.gui.screens.packs.TransferableSelectionList.Entry entry) {
        return super.addEntry(entry);
    }
    
    @Override
    protected int addEntry(net.minecraft.client.gui.screens.packs.TransferableSelectionList.Entry entry, int entryHeight) {
        if (entry instanceof HeaderEntry) {
            Component text = Component.empty().append(this.title).withStyle(ChatFormatting.UNDERLINE, ChatFormatting.BOLD);
            entry = new TransferableSelectionList.HeaderEntry(this.minecraft.font, text) {
                    @Override
                    public boolean mouseClicked(MouseButtonEvent click, boolean doubled) {
                        if (super.mouseClicked(click, doubled)) {
                            if (titleClickEvent != null) {
                                titleClickEvent.run();
                            }
                            return true;
                        }
                        return false;
                    }
                    
                    @Override
                    public void renderContent(GuiGraphics context, int mouseX, int mouseY, boolean hovered, float deltaTicks) {
                        if (textHover != null) {
                            var text = Component.empty().append(textHover).withStyle(ChatFormatting.UNDERLINE, ChatFormatting.BOLD, ChatFormatting.ITALIC);
                            //int textWidth = client.textRenderer.getWidth(text);
                            
                            //int left = getX() + getWidth() / 2 - textWidth / 2;
                            int top = Math.min(this.getY() + 3, getY());
                            //int right = left + textWidth;
                            int bottom = top + minecraft.font.lineHeight;
                            
                            if (mouseX >= getX() && mouseX <= getX() + getWidth() && mouseY >= top && mouseY <= bottom) {
                                context.drawCenteredString(minecraft.font, text, this.getX() + this.getWidth() / 2, this.getContentYMiddle() - 9 / 2, CommonColors.WHITE);
                                if (textTooltip != null) {
                                    context.setTooltipForNextFrame(List.of(textTooltip.getVisualOrderText()), mouseX, mouseY);
                                }
                                return;
                            }
                        }
                        super.renderContent(context, mouseX, mouseY, hovered, deltaTicks);
                    }
                };
        }
        return super.addEntry(entry, entryHeight);
    }
    
    @Override
    protected void clearEntries() {
        super.clearEntries();
    }
    
    public FolderedResourcePackEntry createEntry(Minecraft client, FolderedPackSelectionScreen ownerScreen, Path folder, @Nullable Path rootFolder, boolean isUp, FolderMeta meta) {
        return new FolderedResourcePackEntry(client, ownerScreen.availablePackList, ownerScreen.selectedPackList, ownerScreen, folder, rootFolder, isUp, meta);
    }
    
    public class FolderedResourcePackEntry extends TransferableSelectionList.PackEntry {
        public static final ResourceLocation WIDGETS_TEXTURE = RecursiveResources.id("textures/gui/widgets.png");
        public static final String UP_TEXT = "..";
        
        private static final Component BACK_DESCRIPTION = Component.translatable("recursiveresources.folder.back");
        private static final Component FOLDER_DESCRIPTION = Component.translatable("recursiveresources.folder.folder");
        private static final Component ERRORED_NAME = Component.translatable("recursiveresources.folder.errored").withStyle(ChatFormatting.DARK_RED);
        private static final Component ERRORED_DESCRIPTION = Component.translatable("recursiveresources.folder.errored_description").withStyle(ChatFormatting.RED);
        
        private final FolderedPackSelectionScreen ownerScreen;
        public final Path folder;
        @Nullable
        public final Path rootFolder;
        public final boolean isUp;
        public final List<PackEntry> children;
        public final FolderMeta meta;
        private final TransferableSelectionList selectedList;
        
        private static Function<Path, Path> getIconFileResolver(List<Path> roots, Path folder) {
            return iconPath -> {
                if (iconPath.isAbsolute()) {
                    return iconPath;
                } else {
                    for (var root : roots) {
                        var iconFile = root
                            .resolve(folder)
                            .resolve(iconPath);
                        
                        if (Files.exists(iconFile)) return iconFile;
                    }
                }
                return null;
            };
        }
        
        public FolderedResourcePackEntry(Minecraft client, TransferableSelectionList availablePacks, TransferableSelectionList selectedList, FolderedPackSelectionScreen ownerScreen, Path folder, @Nullable Path rootFolder, boolean isUp, FolderMeta meta) {
            super(
                client, availablePacks,
                new FolderPack(
                    meta.errored() ? ERRORED_NAME : Component.nullToEmpty(isUp ? UP_TEXT : String.valueOf(folder.getFileName())),
                    isUp ? BACK_DESCRIPTION : meta.errored() ? ERRORED_DESCRIPTION : FOLDER_DESCRIPTION,
                    getIconFileResolver(ownerScreen.roots, folder),
                    folder, meta
                )
            );
            this.selectedList = selectedList;
            this.ownerScreen = ownerScreen;
            this.folder = folder;
            this.rootFolder = rootFolder;
            this.isUp = isUp;
            this.meta = meta;
            this.children = resolveChildren();
        }
        
        @Override
        public boolean mouseClicked(MouseButtonEvent click, boolean doubled) {
            double relativeMouseX = click.x() - (double) parent.getRowLeft();
            if (relativeMouseX <= 32.0D) {
                if (getChildren().isEmpty()) {
                    disableChildren();
                } else {
                    enableChildren();
                }
                return true;
            }
            
            if (!this.parent.scrolling) {
                ownerScreen.moveToFolder(this.isUp ? this.rootFolder : this.folder);
            }
            return true;
        }
        
        @Override
        public void renderContent(GuiGraphics context, int mouseX, int mouseY, boolean hovered, float deltaTicks) {
            if (pack instanceof FolderPack folderPack) {
                folderPack.setHovered(hovered);
            }
            super.renderContent(context, mouseX, mouseY, hovered, deltaTicks);
            
            if (hovered) {
                context.fill(getX(), getY(), getX() + 32, getY() + 32, 0xa0909090);
                int relativeMouseX = mouseX - getX();
                context.blit(RenderPipelines.GUI_TEXTURED, WIDGETS_TEXTURE, getX(), getY(), getChildren().isEmpty() ? 32.0F : 0.0F, relativeMouseX < 32 ? 32.0F : 0.0F, 32, 32, 256, 256);
            }
        }
        
        private void enableChildren() {
            for (TransferableSelectionList.Entry entry : Lists.reverse(List.copyOf(getChildren()))) {
                if (entry instanceof PackEntry packEntry) {
                    if (packEntry.pack.canSelect()) {
                        packEntry.pack.select();
                    }
                }
            }
        }
        
        private void disableChildren() {
            for (TransferableSelectionList.Entry entry : Lists.reverse(List.copyOf(this.selectedList.children()))) {
                if (entry instanceof PackEntry packEntry) {
                    if (this.meta.containsEntry(packEntry, this.folder) && packEntry.pack.canUnselect()) {
                        packEntry.pack.unselect();
                    }
                }
            }
        }
        
        private List<PackEntry> getChildren() {
            return children;
        }
        
        private List<PackEntry> resolveChildren() {
            return parent.children().stream()
                .filter(entry -> entry instanceof PackEntry packEntry
                    && !(packEntry instanceof FolderedResourcePackEntry) && meta.containsEntry(packEntry, folder))
                .sorted(Comparator.comparingInt(entry -> meta.sortEntry((PackEntry) entry, folder)).reversed())
                .map(entry -> (PackEntry)entry)
                .toList();
        }
    }
}
