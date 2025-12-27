package nl.enjarai.recursiveresources.pack;

import net.minecraft.network.chat.Component;
import net.minecraft.server.packs.FilePackResources;
import net.minecraft.server.packs.PackLocationInfo;
import net.minecraft.server.packs.PackSelectionConfig;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.PathPackResources;
import net.minecraft.server.packs.repository.Pack;
import net.minecraft.server.packs.repository.Pack.Position;
import net.minecraft.server.packs.repository.PackSource;
import net.minecraft.server.packs.repository.RepositorySource;
import nl.enjarai.recursiveresources.util.ResourcePackUtils;
import org.apache.commons.lang3.StringUtils;

import java.io.File;
import java.util.Optional;
import java.util.function.Consumer;

public class NestedFolderRepositorySource implements RepositorySource {
    protected File root;
    protected int rootLength;

    public NestedFolderRepositorySource(File root) {
        this.root = root;
        this.rootLength = root.getAbsolutePath().length();
    }

    @Override
    public void loadPacks(Consumer<Pack> profileAdder) {
        File[] folders = root.listFiles(ResourcePackUtils::isFolderButNotFolderBasedPack);

        for (File folder : ResourcePackUtils.wrap(folders)) {
            processFolder(folder, profileAdder);
        }
    }

    public void processFolder(File folder, Consumer<Pack> profileAdder) {
        if (ResourcePackUtils.isFolderBasedPack(folder)) {
            addPack(folder, profileAdder);
            return;
        }

        File[] zipFiles = folder.listFiles(file -> file.isFile() && file.getName().endsWith(".zip"));

        for (File zipFile : ResourcePackUtils.wrap(zipFiles)) {
            addPack(zipFile, profileAdder);
        }

        File[] nestedFolders = folder.listFiles(File::isDirectory);

        for (File nestedFolder : ResourcePackUtils.wrap(nestedFolders)) {
            processFolder(nestedFolder, profileAdder);
        }
    }

    public void addPack(File fileOrFolder, Consumer<Pack> profileAdder) {
        String displayName = fileOrFolder.getName();
        String name = "file/" + StringUtils.removeStart(
                fileOrFolder.getAbsolutePath().substring(rootLength).replace('\\', '/'), "/");
        Pack info;
        //Path rootPath = root.toPath();
        //Path filePath = rootPath.relativize(fileOrFolder.toPath());
        //FolderedPackSource packSource = new FolderedPackSource(rootPath, filePath);

        if (fileOrFolder.isDirectory()) {
            info = Pack.readMetaAndCreate(
                    new PackLocationInfo(name, Component.literal(displayName), PackSource.DEFAULT, Optional.empty()),
                    new PathPackResources.PathResourcesSupplier(fileOrFolder.toPath()),
                    PackType.CLIENT_RESOURCES,
                    new PackSelectionConfig(false, Position.TOP, false)
            );
        } else {
            info = Pack.readMetaAndCreate(
                    new PackLocationInfo(name, Component.literal(displayName), PackSource.DEFAULT, Optional.empty()),
                    new FilePackResources.FileResourcesSupplier(fileOrFolder),
                    PackType.CLIENT_RESOURCES,
                    new PackSelectionConfig(false, Position.TOP, false)
            );
        }

        if (info != null) {
            profileAdder.accept(info);
        }
    }
}
