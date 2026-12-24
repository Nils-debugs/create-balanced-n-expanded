package andesite.fixes;

import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.util.Collections;
import java.util.HexFormat;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.WeakHashMap;
import java.util.concurrent.ConcurrentHashMap;

import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import io.netty.channel.ChannelFutureListener;
import io.netty.channel.ChannelHandlerContext;
import io.netty.util.ReferenceCountUtil;
import net.minecraft.network.Connection;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.common.ClientboundResourcePackPushPacket;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.server.ServerStartedEvent;

/**
 * Offers the server resource pack to every player who joins, and serves the file itself on the game port.
 * The game port answers a plain HTTP request for the pack, so no web host and no second port are needed:
 * the download address is the address the player typed to join (taken from the handshake), which reaches this server by definition.
 */
public final class ServerPack {
    private static final Map<Connection, String> ADDRESS = Collections.synchronizedMap(new WeakHashMap<>());
    private static final Map<InetAddress, long[]> RECENT = new ConcurrentHashMap<>();
    private static final int DOWNLOADS_PER_MINUTE = 6;
    private static volatile byte[] pack;
    private static volatile String sha1, path;
    private static volatile UUID id;

    private ServerPack() {}

    static void started(ServerStartedEvent event) {
        pack = null;
        MinecraftServer server = event.getServer();
        if (!server.isDedicatedServer()) return;
        String file = AndesiteFixes.PACK_FILE.get().trim();
        if (file.isEmpty()) return;
        Path p = server.getServerDirectory().resolve(file);
        if (!Files.isRegularFile(p)) {
            AndesiteFixes.LOG.warn("Server resource pack {} not found, no pack is offered", p);
            return;
        }
        try {
            byte[] bytes = Files.readAllBytes(p);
            sha1 = HexFormat.of().formatHex(MessageDigest.getInstance("SHA-1").digest(bytes));
            id = UUID.nameUUIDFromBytes(("andesite_fixes:" + sha1).getBytes(StandardCharsets.UTF_8));
            path = "/andesite-pack-" + sha1.substring(0, 12) + ".zip";
            pack = bytes;
        } catch (Exception e) {
            AndesiteFixes.LOG.error("Could not read the server resource pack {}", p, e);
            return;
        }
        String url = AndesiteFixes.PACK_URL.get().trim();
        AndesiteFixes.LOG.info("Server resource pack {} ({} KB, sha1 {}) is offered on join, {}", p.getFileName(), pack.length / 1024, sha1,
            url.isEmpty() ? "served on the game port at " + path : "from " + url);
        if (url.isEmpty() && !server.repliesToStatus())
            AndesiteFixes.LOG.warn("enable-status is false in server.properties, so the game port cannot serve the pack. Set it to true or fill in resourcePackUrl.");
    }

    /** Called from the handshake: the host name and port the player's game connected to. */
    public static void remember(Connection connection, String host, int port) {
        if (host == null) return;
        int cut = host.indexOf('\0');
        if (cut >= 0) host = host.substring(0, cut);
        if (host.endsWith(".")) host = host.substring(0, host.length() - 1);
        if (host.isEmpty() || host.length() > 255 || !host.matches("[A-Za-z0-9.:\\-\\[\\]%]+") || port <= 0 || port > 65535) return;
        if (host.indexOf(':') >= 0 && !host.startsWith("[")) host = "[" + host + "]";
        ADDRESS.put(connection, host + ":" + port);
    }

    static void login(PlayerEvent.PlayerLoggedInEvent event) {
        byte[] bytes = pack;
        if (bytes == null || !(event.getEntity() instanceof ServerPlayer player)) return;
        String url = AndesiteFixes.PACK_URL.get().trim();
        if (url.isEmpty()) {
            String address = ADDRESS.get(player.connection.getConnection());
            if (address == null) {
                AndesiteFixes.LOG.warn("No join address known for {}, the resource pack is not offered", player.getGameProfile().getName());
                return;
            }
            url = "http://" + address + path;
        }
        player.connection.send(new ClientboundResourcePackPushPacket(id, url, sha1, AndesiteFixes.PACK_REQUIRED.get(),
            Optional.of(Component.literal(AndesiteFixes.PACK_PROMPT.get()))));
    }

    /** Called for the first bytes of every new connection on the game port. True when it was an HTTP request and has been answered. */
    public static boolean serve(ChannelHandlerContext ctx, Object msg) {
        byte[] bytes = pack;
        if (bytes == null || !(msg instanceof ByteBuf buf) || buf.readableBytes() < 5) return false;
        String head = buf.toString(buf.readerIndex(), Math.min(buf.readableBytes(), 2048), StandardCharsets.ISO_8859_1);
        boolean get = head.startsWith("GET "), headOnly = head.startsWith("HEAD ");
        if (!get && !headOnly) return false;
        int a = head.indexOf(' '), b = head.indexOf(' ', a + 1);
        String target = b > a ? head.substring(a + 1, b) : "";
        ByteBuf out;
        if (!target.equals(path)) out = response("404 Not Found", "text/plain", "not found\n".getBytes(StandardCharsets.US_ASCII), headOnly);
        else if (tooMany(ctx)) out = response("429 Too Many Requests", "text/plain", "try again in a minute\n".getBytes(StandardCharsets.US_ASCII), headOnly);
        else out = response("200 OK", "application/zip", bytes, headOnly);
        ReferenceCountUtil.release(msg);
        ctx.pipeline().firstContext().writeAndFlush(out).addListener(ChannelFutureListener.CLOSE);
        return true;
    }

    private static ByteBuf response(String status, String type, byte[] body, boolean headOnly) {
        byte[] header = ("HTTP/1.1 " + status + "\r\nContent-Type: " + type + "\r\nContent-Length: " + body.length
            + "\r\nCache-Control: no-cache\r\nConnection: close\r\n\r\n").getBytes(StandardCharsets.US_ASCII);
        return headOnly ? Unpooled.wrappedBuffer(header) : Unpooled.wrappedBuffer(header, body);
    }

    private static boolean tooMany(ChannelHandlerContext ctx) {
        if (!(ctx.channel().remoteAddress() instanceof InetSocketAddress remote)) return false;
        long now = System.currentTimeMillis();
        if (RECENT.size() > 4096) RECENT.values().removeIf(w -> now - w[0] > 60_000);
        long[] window = RECENT.compute(remote.getAddress(), (k, w) -> w == null || now - w[0] > 60_000 ? new long[] {now, 0} : w);
        synchronized (window) {
            return ++window[1] > DOWNLOADS_PER_MINUTE;
        }
    }
}
