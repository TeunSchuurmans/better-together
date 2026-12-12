package io.github.teunschuurmans.bettertogether.gametest;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.CopyOnWriteArrayList;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

/**
 * Hypixel's party system, as far as Better Together needs it: {@code /p invite <name>}, {@code /p
 * accept <name>}, invites that expire, and the chat lines both players see. Fake waiters (names
 * added with {@link #addFakePlayer}) can be made to accept from the test. Test-only.
 *
 * <p>The invite, invited-you and joined lines match Hypixel's captured lines (2026-12-12) without
 * the rank prefixes, which the mod's parser skips anyway. The other lines are still from memory.
 */
public final class MockParty {
  static final String SEPARATOR = "-----------------------------------------------------";
  static final String INVITED = "%s invited %s to the party! They have 60 seconds to accept.";
  static final String INVITED_YOU = "%s has invited you to join their party!";
  static final String JOINED = "%s joined the party.";
  static final String YOU_JOINED = "You have joined %s's party!";
  static final String EXPIRED = "The party invite to %s has expired";
  static final String NOT_FOUND = "Couldn't find a player with that name!";
  static final String NO_INVITE = "You don't have an invite from that player!";

  /** Default invite lifetime: Hypixel's 60 seconds. Tests may shorten it. */
  static final int DEFAULT_EXPIRY_TICKS = 60 * 20;

  private static final Set<String> FAKE_PLAYERS = new LinkedHashSet<>();

  /** Open invites: invitee name to invite. */
  private static final Map<String, Invite> INVITES = new LinkedHashMap<>();

  /** Every chat line sent to a fake player, as "name: line", so tests can check what they saw. */
  private static final List<String> FAKE_INBOX = new CopyOnWriteArrayList<>();

  private static int expiryTicks = DEFAULT_EXPIRY_TICKS;
  private static long tick;

  private MockParty() {}

  private record Invite(String inviter, String invitee, long expiresAt) {}

  /** Clears all party state between tests. Call on the server thread. */
  static synchronized void reset() {
    FAKE_PLAYERS.clear();
    INVITES.clear();
    FAKE_INBOX.clear();
    expiryTicks = DEFAULT_EXPIRY_TICKS;
  }

  /** A fake waiter who is "online" on the mock server and can receive invites. */
  static synchronized void addFakePlayer(String name) {
    FAKE_PLAYERS.add(name);
  }

  static synchronized void setExpiryTicks(int ticks) {
    expiryTicks = ticks;
  }

  /** Lines a fake player has seen, in order. */
  static List<String> inbox(String name) {
    String prefix = name + ": ";
    return FAKE_INBOX.stream()
        .filter(entry -> entry.startsWith(prefix))
        .map(entry -> entry.substring(prefix.length()))
        .toList();
  }

  /** The fake player {@code invitee} accepts the invite from {@code inviter}, as by a click. */
  static synchronized boolean acceptAsFake(MinecraftServer server, String invitee, String inviter) {
    return accept(server, invitee, inviter);
  }

  /** Registers {@code /p} and {@code /party} on the mock server. */
  static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
    for (String root : List.of("p", "party")) {
      LiteralArgumentBuilder<CommandSourceStack> command = Commands.literal(root);
      command.then(
          Commands.literal("invite")
              .then(
                  Commands.argument("name", StringArgumentType.word())
                      .executes(
                          context ->
                              invite(
                                  context.getSource().getPlayerOrException(),
                                  StringArgumentType.getString(context, "name")))));
      command.then(
          Commands.literal("accept")
              .then(
                  Commands.argument("name", StringArgumentType.word())
                      .executes(
                          context -> {
                            ServerPlayer player = context.getSource().getPlayerOrException();
                            boolean ok =
                                accept(
                                    context.getSource().getServer(),
                                    player.getGameProfile().name(),
                                    StringArgumentType.getString(context, "name"));
                            return ok ? 1 : 0;
                          })));
      dispatcher.register(command);
    }
  }

  /** Expires invites; called every server tick. */
  static synchronized void onTick(MinecraftServer server) {
    tick++;
    List<Invite> expired = new ArrayList<>();
    INVITES.values().removeIf(invite -> invite.expiresAt() <= tick && expired.add(invite));
    for (Invite invite : expired) {
      send(server, invite.inviter(), EXPIRED.formatted(invite.invitee()));
    }
  }

  private static synchronized int invite(ServerPlayer inviter, String inviteeName) {
    MinecraftServer server = inviter.level().getServer();
    String inviterName = inviter.getGameProfile().name();
    if (!isOnline(server, inviteeName)) {
      send(server, inviterName, NOT_FOUND);
      return 0;
    }
    INVITES.put(inviteeName, new Invite(inviterName, inviteeName, tick + expiryTicks));
    send(server, inviterName, SEPARATOR);
    send(server, inviterName, INVITED.formatted(inviterName, inviteeName));
    send(server, inviterName, SEPARATOR);
    send(server, inviteeName, INVITED_YOU.formatted(inviterName));
    return 1;
  }

  private static boolean accept(MinecraftServer server, String invitee, String inviter) {
    Invite invite = INVITES.get(invitee);
    if (invite == null || !invite.inviter().equals(inviter)) {
      send(server, invitee, NO_INVITE);
      return false;
    }
    INVITES.remove(invitee);
    send(server, inviter, JOINED.formatted(invitee));
    send(server, invitee, YOU_JOINED.formatted(inviter));
    return true;
  }

  private static boolean isOnline(MinecraftServer server, String name) {
    return FAKE_PLAYERS.contains(name) || server.getPlayerList().getPlayerByName(name) != null;
  }

  private static void send(MinecraftServer server, String name, String line) {
    ServerPlayer player = server.getPlayerList().getPlayerByName(name);
    if (player != null) {
      player.sendSystemMessage(Component.literal(line));
    } else if (FAKE_PLAYERS.contains(name)) {
      FAKE_INBOX.add(name + ": " + line);
    }
  }
}
