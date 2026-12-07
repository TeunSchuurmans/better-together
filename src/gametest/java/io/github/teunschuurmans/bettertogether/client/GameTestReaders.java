package io.github.teunschuurmans.bettertogether.client;

import java.util.List;
import net.minecraft.client.Minecraft;

/**
 * Test-only door to the mod's package-private readers, so game tests read the sidebar and tab list
 * exactly the way the mod does. Lives in the game test source set, never in the mod jar.
 */
public final class GameTestReaders {
  private GameTestReaders() {}

  /** The sidebar lines as the mod reads them. Call on the client thread. */
  public static List<String> sidebar(Minecraft client) {
    return SidebarReader.read(client);
  }

  /** The tab list lines as the mod reads them. Call on the client thread. */
  public static List<String> tabList(Minecraft client) {
    return TabListReader.read(client);
  }
}
