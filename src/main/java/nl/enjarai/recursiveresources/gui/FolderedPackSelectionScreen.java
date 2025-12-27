package nl.enjarai.recursiveresources.gui;

import com.google.common.collect.Lists;
import nl.enjarai.recursiveresources.RecursiveResources;
import nl.enjarai.recursiveresources.pack.FolderMeta;
import nl.enjarai.recursiveresources.pack.FolderPack;
import nl.enjarai.recursiveresources.util.ResourcePackListProcessor;
import nl.enjarai.recursiveresources.util.ResourcePackUtils;
import org.jetbrains.annotations.Nullable;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.packs.PackSelectionModel;
import net.minecraft.client.gui.screens.packs.PackSelectionScreen;
import net.minecraft.client.gui.screens.packs.TransferableSelectionList;
import net.minecraft.client.gui.screens.packs.TransferableSelectionList.PackEntry;
import net.minecraft.network.chat.Component;
import net.minecraft.server.packs.repository.PackRepository;

public class FolderedPackSelectionScreen extends PackSelectionScreen {
    private static final Path ROOT_FOLDER = Path.of("");

    private static final Component OPEN_PACK_FOLDER = Component.translatable("pack.openFolder");
    private static final Component DONE = Component.translatable("gui.done");
    private static final Component SORT_AZ = Component.translatable("recursiveresources.sort.a-z");
    private static final Component SORT_ZA = Component.translatable("recursiveresources.sort.z-a");
    private static final Component VIEW_FOLDER = Component.translatable("recursiveresources.view.folder");
    private static final Component VIEW_FLAT = Component.translatable("recursiveresources.view.flat");
    private static final Component AVAILABLE_PACKS_TITLE_HOVER = Component.translatable("recursiveresources.availablepacks.title.hover");
    private static final Component SELECTED_PACKS_TITLE_HOVER = Component.translatable("recursiveresources.selectedpacks.title.hover");

    protected final Minecraft minecraft = Minecraft.getInstance();
    protected final Screen parent;

    private final ResourcePackListProcessor listProcessor = new ResourcePackListProcessor(this::reload);
    private Comparator<PackEntry> currentSorter;
    
    private FolderedTransferableSelectionList customAvailablePacks;
    private FolderedTransferableSelectionList customSelectedPacks;
    private Button viewButton;

    private Path currentFolder = ROOT_FOLDER;
    private FolderMeta currentFolderMeta;
    private boolean folderView = true;
    public final List<Path> roots;

    public FolderedPackSelectionScreen(Screen parent, PackRepository packManager, Consumer<PackRepository> applier, File mainRoot, Component title, List<Path> roots) {
        super(packManager, applier, mainRoot.toPath(), title);
        this.parent = parent;
        this.roots = roots;
        this.currentFolderMeta = FolderMeta.loadMetaFile(roots, currentFolder);
        this.currentSorter = (pack1, pack2) -> Integer.compare(
                currentFolderMeta.sortEntry(pack1, currentFolder),
                currentFolderMeta.sortEntry(pack2, currentFolder)
        );
    }

    // Components
    @Override
    protected void init() {
        super.init();
        assert availablePackList != null;
        assert selectedPackList != null;
        assert search != null;
        
        addRenderableWidget(
            viewButton = Button.builder(folderView ? VIEW_FOLDER : VIEW_FLAT, btn -> {
                folderView = !folderView;
                btn.setMessage(folderView ? VIEW_FOLDER : VIEW_FLAT);
                reload();
                customAvailablePacks.setScrollAmount(0.0);
            })
            .bounds(Button.DEFAULT_WIDTH/2, Button.DEFAULT_HEIGHT, Button.DEFAULT_WIDTH/2 - 5, search.getHeight())
            .build()
        );
        // Replacing the available pack list with our custom implementation
        TransferableSelectionList originalAvailablePackList = availablePackList;
        removeWidget(originalAvailablePackList);
        addRenderableWidget(customAvailablePacks = new FolderedTransferableSelectionList(minecraft, this,
            availablePackList.getWidth(), availablePackList.getHeight(), availablePackList.title));
        // Make the title of the available packs selector clickable to load all packs
        customAvailablePacks.setCustomHeader(AVAILABLE_PACKS_TITLE_HOVER, null, () -> {
            for (TransferableSelectionList.Entry entry : Lists.reverse(List.copyOf(customAvailablePacks.children()))) {
                if (entry instanceof PackEntry packEntry) {
                    if (packEntry.pack.canSelect()) {
                        packEntry.pack.select();
                    }
                }
            }
        });
        customAvailablePacks.setPosition(availablePackList.getX(), availablePackList.getY());
        availablePackList = customAvailablePacks;
        
        // Replacing the selected pack list with our custom implementation
        TransferableSelectionList originalSelectedPackList = selectedPackList;
        removeWidget(originalSelectedPackList);
        addRenderableWidget(customSelectedPacks = new FolderedTransferableSelectionList(minecraft, this,
            selectedPackList.getWidth(), selectedPackList.getHeight(), selectedPackList.title));
        // Also make the selected packs title clickable to unload them
        customSelectedPacks.setCustomHeader(SELECTED_PACKS_TITLE_HOVER, null, () -> {
            for (TransferableSelectionList.Entry entry : Lists.reverse(List.copyOf(customSelectedPacks.children()))) {
                if (entry instanceof PackEntry packEntry) {
                    if ((this.currentFolderMeta.containsEntry(packEntry, this.currentFolder) || currentFolder.equals(ROOT_FOLDER)) && packEntry.pack.canUnselect()) {
                        packEntry.pack.unselect();
                    }
                }
            }
        });
        customSelectedPacks.setPosition(selectedPackList.getX(), selectedPackList.getY());
        selectedPackList = customSelectedPacks;

        listProcessor.pauseCallback();
        listProcessor.setSorter(currentSorter == null ? (currentSorter = ResourcePackListProcessor.sortAZ) : currentSorter);
        listProcessor.setFilter(search.getValue());
        listProcessor.resumeCallback();
        search.setResponder(listProcessor::setFilter);
        
        this.repositionElements();
    }
    
    @Override
    protected void repositionElements() {
        super.repositionElements();
        
        if (viewButton != null && search != null){
            viewButton.setX(search.getX() - viewButton.getWidth() - 3);
            viewButton.setY(search.getY());
        }
    }

    @Override
    public void populateLists(@Nullable PackSelectionModel.EntryBase focused) {
        super.populateLists(focused);
        if (customAvailablePacks != null) {
            onFiltersUpdated();
        }
    }
    
    // Processing
    private Path getParentFileSafe(Path file) {
        var parent = file.getParent();
        return parent == null ? ROOT_FOLDER : parent;
    }

    private boolean notInRoot() {
        return folderView && !currentFolder.equals(ROOT_FOLDER);
    }

    private void onFiltersUpdated() {
        List<PackEntry> folders = new ArrayList<>();
        if (folderView) {
            // add a ".." entry when not in the root folder
            if (notInRoot()) {
                var rootFolder = getParentFileSafe(currentFolder);
                var meta = FolderMeta.loadMetaFile(roots, currentFolder);
                var entry = customAvailablePacks.createEntry(minecraft,this, currentFolder, rootFolder, true, meta);
                folders.add(entry);
            }
            
            // create entries for all the folders that aren't packs
            var createdFolders = new ArrayList<Path>();
            for (Path root : roots) {
                var absolute = root.resolve(currentFolder);
                
                try (var contents = Files.list(absolute)) {
                    for (Path folder : contents.filter(ResourcePackUtils::isFolderButNotFolderBasedPack).toList()) {
                        var relative = root.relativize(folder.normalize());
                        
                        if (createdFolders.contains(relative)) {
                            continue;
                        }

                        var meta = FolderMeta.loadMetaFile(roots, relative);
                        
                        var entry = customAvailablePacks.createEntry(minecraft,this, relative, null, false, meta);
                        if (((FolderPack) entry.pack).isVisible()) {
                            folders.add(entry);
                        }
    
                        createdFolders.add(relative);
                    }
                } catch (IOException e) {
                    RecursiveResources.LOGGER.error("Failed to read contents of {}", absolute, e);
                }
            }
        }
        
        folders.forEach(packEntry -> customAvailablePacks.addEntry(packEntry));
        var toFilter = new ArrayList<PackEntry>();
        var noFilter = new ArrayList<TransferableSelectionList.Entry>();
        for (TransferableSelectionList.Entry entry : customAvailablePacks.children()) {
            if (entry instanceof PackEntry resourcePackEntry) {
                toFilter.add(resourcePackEntry);
            } else {
                noFilter.add(entry);
            }
        }
        customAvailablePacks.children.clear();
        customAvailablePacks.children.addAll(noFilter);
        List<PackEntry> fromFilter = new ArrayList<>();
        listProcessor.apply(toFilter, null, fromFilter);
        customAvailablePacks.children.addAll(fromFilter);

        // filter out all entries that aren't in the current folder
        if (folderView) {
            var filteredPacks = customAvailablePacks.children.stream().filter(entry -> {
                // if it's a folder, it's already relative, so we can check easily
                if (entry instanceof FolderedTransferableSelectionList.FolderedResourcePackEntry folder) {
                    return folder.isUp || currentFolder.equals(getParentFileSafe(folder.folder));
                }
                
                // if it's a pack, we can use the FolderMeta to check if it should be shown
                if (entry instanceof PackEntry packEntry) {
                    return currentFolderMeta.containsEntry(packEntry, currentFolder);
                }
                return true;
            }).toList();

            customAvailablePacks.children.clear();
            customAvailablePacks.children.addAll(filteredPacks);
        }

        customAvailablePacks.setScrollAmount(customAvailablePacks.scrollAmount());
    }

    public void moveToFolder(Path folder) {
        currentFolder = folder;
        currentFolderMeta = FolderMeta.loadMetaFile(roots, currentFolder);
        reload();
        customAvailablePacks.setScrollAmount(0.0);
    }

    @Override
    public void onClose() {
        super.onClose();
        minecraft.setScreen(parent);
        minecraft.options.loadSelectedResourcePacks(minecraft.getResourcePackRepository());
    }
}
