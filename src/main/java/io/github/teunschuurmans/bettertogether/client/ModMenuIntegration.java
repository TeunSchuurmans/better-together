package io.github.teunschuurmans.bettertogether.client;

import com.terraformersmc.modmenu.api.ConfigScreenFactory;
import com.terraformersmc.modmenu.api.ModMenuApi;

/**
 * Opens the Better Together screen from the mod's entry in Mod Menu. Mod Menu is optional: Fabric
 * only loads this class when Mod Menu is installed.
 */
public final class ModMenuIntegration implements ModMenuApi {
  @Override
  public ConfigScreenFactory<?> getModConfigScreenFactory() {
    return parent -> new LoadingScreen(parent, ClientSetup.api());
  }
}
