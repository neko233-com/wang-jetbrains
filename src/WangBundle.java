package com.neko233.wang;

import com.intellij.openapi.extensions.PluginAware;
import com.intellij.openapi.extensions.PluginDescriptor;
import org.jetbrains.plugins.textmate.api.TextMateBundleProvider;
import java.nio.file.Path;
import java.util.List;

public final class WangBundle implements TextMateBundleProvider, PluginAware {
    private Path bundle;

    @Override
    public void setPluginDescriptor(PluginDescriptor descriptor) {
        bundle = descriptor.getPluginPath().resolve("bundle");
    }

    @Override
    public List<PluginBundle> getBundles() {
        return List.of(new PluginBundle("Wang", bundle));
    }
}
