package nl.enjarai.recursiveresources.compat.shared_resources;

import net.minecraft.server.packs.repository.Pack;
import nl.enjarai.recursiveresources.pack.NestedFolderRepositorySource;

import java.nio.file.Path;
import java.util.function.Consumer;
import java.util.function.Supplier;

public class ExternalNestedFolderRepositorySource extends NestedFolderRepositorySource {
    protected final Supplier<Path> pathSupplier;

    public ExternalNestedFolderRepositorySource(Supplier<Path> pathSupplier) {
        super(pathSupplier.get().toFile());
        this.pathSupplier = pathSupplier;
    }

    @Override
    public void loadPacks(Consumer<Pack> profileAdder) {
        Path path = pathSupplier.get();
        if (path == null) return;
        root = path.toFile();
        rootLength = root.getAbsolutePath().length();

        super.loadPacks(profileAdder);
    }
}
