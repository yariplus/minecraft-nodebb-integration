package com.radiofreederp.nodebbintegration.socketio;

import com.radiofreederp.nodebbintegration.MinecraftServerEvents;
import com.radiofreederp.nodebbintegration.NodeBBIntegrationPlugin;
import com.radiofreederp.nodebbintegration.configuration.PluginConfig;
import com.radiofreederp.nodebbintegration.ranks.GroupSync;
import com.radiofreederp.nodebbintegration.tasks.TaskPing;
import com.radiofreederp.nodebbintegration.tasks.TaskStatus;
import com.radiofreederp.nodebbintegration.utils.ForumURL;
import com.radiofreederp.nodebbintegration.utils.Logger;
import io.socket.client.Ack;
import io.socket.client.IO;
import io.socket.client.Manager;
import io.socket.client.Socket;
import io.socket.thread.EventThread;
import okhttp3.HttpUrl;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.Response;
import okhttp3.ResponseBody;
import org.json.JSONException;
import org.json.JSONObject;

import javax.net.ssl.SSLHandshakeException;
import java.io.IOException;
import java.net.ConnectException;
import java.net.URI;
import java.net.URISyntaxException;
import java.net.URLEncoder;
import java.net.UnknownHostException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.TimeUnit;

public final class SocketIOClient {

    // Singleton, for now.
    private static SocketIOClient instance;

    private final NodeBBIntegrationPlugin plugin;
    private final Object connectLock = new Object();

    private volatile Socket socket;

    // Our own HTTP client, so that its threads can be stopped when the plugin is disabled.
    private final OkHttpClient http = new OkHttpClient();

    // The forum only accepts a socket that presents a session cookie and that session's CSRF token.
    private String cookie;
    private String csrf;

    // Don't repeat the "not configured" notice every minute.
    private boolean warnedUnconfigured = false;

    // The ping is sent every second, so only report a rejected API key once per connection.
    private volatile boolean warnedKey = false;

    // Events this forum doesn't know, as an older forum plugin answers.
    // Not sent again until the next connect, in case the forum was updated.
    private final Set<String> refused = ConcurrentHashMap.newKeySet();
    // Said once while the server runs, not at every connect.
    private final Set<String> reportedRefusals = ConcurrentHashMap.newKeySet();
    // Events this forum answered without an error since the last connect.
    private final Set<String> accepted = ConcurrentHashMap.newKeySet();

    // The ping is sent every second, so only report the same error once until its event succeeds.
    private final RepeatedErrors errors = new RepeatedErrors();

    // Last time the forum rejected our session, to avoid reconnecting in a loop.
    private volatile long lastSessionReset = 0;

    private static boolean hasSocket() {
        return instance != null && instance.socket != null;
    }

    public static void connect() { if (instance != null) instance.connectSocket(); }

    // Called every second while disconnected. Tries again after 5, 10, 20 and 40 seconds, then every minute.
    public static void retry() { if (instance != null) instance.retrySocket(); }

    private static final long FIRST_RETRY_DELAY = 5000;
    private static final long MAX_RETRY_DELAY = 60000;
    private volatile long retryDelay = FIRST_RETRY_DELAY;
    private volatile long retryAt = 0;

    private void retrySocket() {
        long now = System.currentTimeMillis();

        if (retryAt == 0) {
            retryAt = now + retryDelay;
            return;
        }
        if (now < retryAt) return;

        retryDelay = Math.min(retryDelay * 2, MAX_RETRY_DELAY);
        retryAt = now + retryDelay;

        connectSocket();
    }
    public static boolean connected() { return hasSocket() && instance.socket.connected(); }
    public static boolean disconnected() { return !connected(); }
    // Called when the plugin is disabled. Waits for the socket to finish closing.
    public static void close() {
        GroupSync.close();
        if (instance != null) instance.shutdown();
    }

    /**
     * Gets the error message of a NodeBB socket callback, or null if the call succeeded.
     * NodeBB calls back with (error, result), where error is null or {message}.
     */
    public static String getError(Object... args) {
        if (args == null || args.length == 0 || args[0] == null || JSONObject.NULL.equals(args[0])) return null;
        if (args[0] instanceof JSONObject) return ((JSONObject) args[0]).optString("message", args[0].toString());
        return args[0].toString();
    }

    /**
     * Gets the result of a NodeBB socket callback, or null if there was none.
     */
    public static boolean refused(String event) {
        return instance != null && instance.refused.contains(event);
    }

    // NodeBB's answer to an event no plugin registered.
    private static boolean isUnknownEvent(String error) {
        return error.startsWith("[[error:invalid-event");
    }

    private static String refusalMessage(String event) {
        if (ESocketEvent.BACKEND_STATUS.equals(event)) {
            return "This forum does not accept a backend server's status, so only chat is sent from this server."
                + " Update the forum's Minecraft Integration plugin to show its TPS, world and scoreboards.";
        }
        return "This forum does not know the request " + event + ". Updating the forum's Minecraft Integration plugin may fix this.";
    }

    public static Object getResult(Object... args) {
        if (args == null || args.length < 2 || JSONObject.NULL.equals(args[1])) return null;
        return args[1];
    }

    public static void emit(final String event, final JSONObject data, final Ack ack) {
        if (disconnected()) return;

        final String name = PluginConfig.instance.getSocketNamespace() + "." + event;

        try {
            data.put("key", PluginConfig.instance.getForumAPIKey());
        } catch (JSONException e) {
            e.printStackTrace();
        }

        Logger.log("Sending socket request: " + name);

        instance.socket.emit(name, data, (Ack) args -> {
            String error = getError(args);

            if (error == null) {
                instance.accepted.add(event);
                instance.errors.succeeded(event);
                Logger.log(name + " callback received without error.");
            } else if (isUnknownEvent(error)) {
                instance.refused.add(event);
                if (instance.reportedRefusals.add(event)) Logger.notice(refusalMessage(event));
            } else if (error.equals("Invalid API key.") || error.equals("No API key.")) {
                if (!instance.warnedKey) {
                    instance.warnedKey = true;
                    Logger.error("The forum did not accept this server's API key.");
                    Logger.error("Use `/nodebb key KEY` to set the key shown on the forum's Minecraft Integration admin page.");
                }
            } else {
                String message = name + " callback received with error: " + error;
                if (instance.errors.isNew(event, error)) Logger.error(message);
                else Logger.log(message);

                // The forum dropped our session, so get a new one.
                if (error.contains("revalidate-failure") || error.contains("invalid-session")) instance.resetSession();
            }

            if (ack != null) ack.call(args);
        });
    }

    // Create instance during plugin load.
    public static SocketIOClient create(NodeBBIntegrationPlugin plugin) {
        if (instance == null) instance = new SocketIOClient(plugin);

        return instance;
    }

    // Initial connection when created.
    private SocketIOClient(NodeBBIntegrationPlugin _plugin) {
        plugin = _plugin;

        connectSocket();
    }

    private void messageOps(final String message) {
        // Socket events arrive on the socket's own thread.
        try {
            plugin.runTask(() -> plugin.getMinecraftServer().sendMessageToOps(message));
        } catch (Exception ignored) {} // The plugin is shutting down.
    }

    private void resetSession() {
        long now = System.currentTimeMillis();
        if (now - lastSessionReset < 30000) return;
        lastSessionReset = now;

        Logger.error("The forum session expired, reconnecting.");
        connectSocket();
    }

    // Setup Socket Events
    private void setupSocket(final Socket socket) {
        socket.on(Socket.EVENT_CONNECT, args -> {
            warnedKey = false;
            refused.clear();
            accepted.clear();
            retryAt = 0;
            retryDelay = FIRST_RETRY_DELAY;
            Logger.notice("Connected to the forum.");
            messageOps("Connected to the forum.");
            try {
                if (TaskStatus.getTask() != null) plugin.runTask(TaskStatus.getTask());
                if (TaskPing.getTask() != null) plugin.runTaskAsynchronously(TaskPing.getTask());
            } catch (Exception ignored) {} // The plugin is shutting down.
            GroupSync.onConnect();
        });

        socket.on(Socket.EVENT_DISCONNECT, args -> {
            // Ignore sockets we replaced or closed ourselves.
            if (this.socket != socket) return;

            Logger.error("Lost connection to the forum.");
            messageOps("Lost connection to the forum.");
            if (args.length > 0 && args[0] != null) Logger.error(args[0].toString());
        });

        socket.on(Socket.EVENT_CONNECT_ERROR, args -> {
            if (this.socket != socket) return;

            Logger.error("Error connecting to the forum.");
            if (args.length > 0 && args[0] != null) {
                Logger.error(args[0].toString());
                if (PluginConfig.getDebug() && args[0] instanceof Throwable) ((Throwable) args[0]).printStackTrace();
            }
        });

        // Sent by the forum when our session cookie is no longer valid.
        socket.on("event:invalid_session", args -> resetSession());

        // The forum sends these to every instance using the API key. Behind a
        // proxy that shares it, the proxy shows them to its players.
        socket.on("eventWebChat", args -> {
            if (args.length > 0 && PluginConfig.instance.getRole().showsForumMessages()) plugin.eventWebChat(args[0]);
        });
        socket.on("eventNotification", args -> {
            if (args.length > 0 && PluginConfig.instance.getRole().showsForumMessages()) MinecraftServerEvents.onNotification(args[0]);
        });
        // Every instance sharing the key applies it: they may each have their own permissions.
        socket.on("eventSetRank", args -> {
            if (args.length > 0) GroupSync.onSetRank(args[0]);
        });
        socket.on("eventPlayerLink", args -> {
            if (args.length > 0) MinecraftServerEvents.onPlayerLink(args[0]);
        });
        socket.on("eventGetPlayerVotes", args -> {
            if (args.length > 0) plugin.eventGetPlayerVotes(args[0]);
        });
    }

    private void closeSocket() {
        synchronized (connectLock) {
            Socket old = socket;
            socket = null;

            if (old != null) {
                try {
                    old.off();
                    old.close();
                } catch (Exception ignored) {}
            }
        }
    }

    // The socket closes on the socket thread and OkHttp's threads. Wait for them to
    // finish: the server closes the plugin's jar right after the plugin is disabled,
    // and those threads still load classes from it while closing.
    private void shutdown() {
        // Waiting on the socket thread from the socket thread would never finish.
        if (!EventThread.isCurrent()) sendShutdownEvents();

        CountDownLatch closed = new CountDownLatch(1);
        boolean open = false;

        synchronized (connectLock) {
            Socket old = socket;
            if (old != null) {
                try {
                    open = old.connected();
                    if (open) old.io().once(Manager.EVENT_CLOSE, args -> closed.countDown());
                } catch (Exception ignored) {}
            }
            closeSocket();
        }

        // Waiting on the socket thread from the socket thread would never finish.
        if (EventThread.isCurrent()) return;

        try {
            if (open) closed.await(2, TimeUnit.SECONDS);

            // Cancel requests still in flight and wait for their callbacks to run.
            http.dispatcher().cancelAll();
            ExecutorService pool = http.dispatcher().executorService();
            pool.shutdown();
            pool.awaitTermination(2, TimeUnit.SECONDS);
            http.connectionPool().evictAll();

            // Let the socket thread finish what those callbacks handed it.
            CountDownLatch done = new CountDownLatch(1);
            EventThread.nextTick(done::countDown);
            done.await(1, TimeUnit.SECONDS);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    // Tells the forum that this instance's players quit and that it is gone,
    // so that they stop counting at once instead of when its status is
    // overdue. The quits matter where proxies share an API key and report
    // each other's players, as with ValioBungee: the others' reports would
    // list these players until their next status. Waits briefly for the
    // answers: the socket is closed right after.
    private void sendShutdownEvents() {
        Socket open = socket;
        if (open == null || !open.connected()) return;

        String prefix = PluginConfig.instance.getSocketNamespace() + ".";
        String key = PluginConfig.instance.getForumAPIKey();

        List<JSONObject> quits = MinecraftServerEvents.takeJoinedPlayers();
        if (!PluginConfig.instance.getRole().sendsJoinQuit()) quits.clear();
        // A backend only once the forum took its status: an older forum would
        // take its stop for a proxy's, and recount the players without it.
        boolean stop = PluginConfig.instance.getRole().sendsStatus()
            || (PluginConfig.instance.getRole().sendsBackendStatus() && accepted.contains(ESocketEvent.BACKEND_STATUS));
        if (quits.isEmpty() && !stop) return;

        CountDownLatch answered = new CountDownLatch(quits.size() + (stop ? 1 : 0));

        try {
            for (JSONObject quit : quits) {
                quit.put("key", key);
                open.emit(prefix + ESocketEvent.PLAYER_QUIT, quit, (Ack) args -> answered.countDown());
            }

            if (stop) {
                JSONObject data = new JSONObject();
                data.put("key", key);
                data.put("instance", PluginConfig.instance.getInstanceId());

                // Sent directly: a forum without the event answers with an error,
                // which isn't worth logging at every shutdown.
                open.emit(prefix + ESocketEvent.INSTANCE_STOP, data, (Ack) args -> answered.countDown());
            }

            answered.await(2, TimeUnit.SECONDS);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        } catch (Exception ignored) {} // The plugin is shutting down.
    }

    // True if the forum address and API key have been changed from the defaults.
    private boolean isConfigured() {
        String url = PluginConfig.instance.getForumURL();
        String key = PluginConfig.instance.getForumAPIKey();

        return url != null && key != null
            && !url.isEmpty() && !key.isEmpty()
            && !url.equals(PluginConfig.defForumUrl)
            && !key.equals(PluginConfig.defForumAPIKey);
    }

    // Disconnect the socket and reconnect asynchronously.
    private void connectSocket() {
        if (!isConfigured()) {
            closeSocket();
            if (!warnedUnconfigured) {
                warnedUnconfigured = true;
                Logger.notice("Not connected to a forum yet.");
                Logger.notice("Use `/nodebb url URL` to set the forum address.");
                Logger.notice("Use `/nodebb key KEY` to set the forum key.");
            }
            return;
        }
        warnedUnconfigured = false;

        Logger.log("Reconnecting socket...");

        // Fetching the session blocks, so keep it off the server thread.
        plugin.runTaskAsynchronously(() -> {
            synchronized (connectLock) {
                try {
                    // Close previous sockets.
                    closeSocket();

                    // Get config.
                    // Addresses typed into the config file get the same scheme as from /nodebb url.
                    String url = ForumURL.format(plugin.getMinecraftServer().removeColors(PluginConfig.instance.getForumURL()));
                    String live = plugin.getMinecraftServer().removeColors(PluginConfig.instance.getSocketAddress());
                    live = live == null || live.trim().isEmpty() ? url : ForumURL.format(live);
                    List<String> transports = PluginConfig.instance.getSocketTransports();

                    // Get a session cookie and its CSRF token.
                    if (!getSession(url)) return;

                    // The path of the address is where the forum is installed, not a socket.io namespace.
                    URI liveURI = new URI(live);
                    String path = liveURI.getRawPath() == null ? "/" : liveURI.getRawPath();
                    URI origin = new URI(liveURI.getScheme(), null, liveURI.getHost(), liveURI.getPort(), null, null, null);

                    // Send the session cookie with requests.
                    Map<String, List<String>> headers = new HashMap<>();
                    headers.put("Cookie", Collections.singletonList(cookie));
                    headers.put("Referer", Collections.singletonList(url));

                    // Set SocketIO options.
                    IO.Options options = new IO.Options();
                    options.forceNew = true;
                    options.path = path + "socket.io";
                    options.query = "_csrf=" + URLEncoder.encode(csrf, "UTF-8");
                    options.extraHeaders = headers;
                    options.callFactory = http;
                    options.webSocketFactory = http;
                    if (transports != null && !transports.isEmpty()) options.transports = transports.toArray(new String[0]);

                    // Create a new socket.
                    Socket created = IO.socket(origin, options);

                    // Setup events and such.
                    setupSocket(created);

                    // Connect to the forum.
                    socket = created;
                    created.connect();

                } catch (URISyntaxException | IllegalArgumentException e) {
                    Logger.error("The forum URL may be incorrectly formatted.");
                    if (PluginConfig.getDebug()) e.printStackTrace();
                } catch (IOException e) {
                    Logger.error("The forum URL may be invalid: " + e.getMessage());
                    if (PluginConfig.getDebug()) e.printStackTrace();
                }
            }
        });
    }

    // Get the express session cookie and the CSRF token that belongs to it.
    private boolean getSession(String url) throws IOException, URISyntaxException {
        String configUrl = url + "api/config";

        Logger.info("Getting session from: " + configUrl);

        cookie = null;
        csrf = null;

        HttpUrl address = HttpUrl.parse(new URI(configUrl).toString());
        if (address == null) throw new URISyntaxException(configUrl, "Not an http or https address");

        // Through the socket's own client, which tries each of the forum's
        // addresses in turn. Java's own connection tries only the first, so
        // a server whose Java prefers IPv6 (NeoForge's launcher sets this)
        // could not reach a forum that only listens on IPv4.
        OkHttpClient client = http.newBuilder()
            .followRedirects(false)
            .followSslRedirects(false)
            .connectTimeout(10, TimeUnit.SECONDS)
            .readTimeout(10, TimeUnit.SECONDS)
            .build();
        Request request = new Request.Builder().url(address).header("Accept", "application/json").build();

        try (Response connection = client.newCall(request).execute()) {
            int response = connection.code();

            if (response / 100 == 3) {
                Logger.error("Forum returned a " + response + " Redirect to " + connection.header("Location") + ", please use the actual forum address.");
                return false;
            }
            if (response / 100 != 2) {
                Logger.error("Forum returned a " + response + " error, you may need to whitelist your server's IP address on your forum's firewall or cloudflare proxy.");
                return false;
            }

            // Keep the name=value part of each cookie.
            List<String> cookies = new ArrayList<>();
            for (String value : connection.headers("Set-Cookie")) cookies.add(value.split(";", 2)[0].trim());

            ResponseBody responseBody = connection.body();
            String body = responseBody == null ? "" : responseBody.string();

            String token;
            try {
                token = new JSONObject(body).optString("csrf_token", "");
            } catch (JSONException e) {
                Logger.error("The address " + url + " did not answer like a NodeBB forum.");
                return false;
            }

            if (cookies.isEmpty() || token.isEmpty() || token.equals("false")) {
                Logger.error("The forum at " + url + " did not provide a session. NodeBB v4 or later is required.");
                return false;
            }

            cookie = String.join("; ", cookies);
            csrf = token;

            Logger.info("Got a forum session.");
            return true;
        } catch (SSLHandshakeException e) {
            Logger.error("Failed to verify SSL certificates from your forum, you may need to manually add these to your Java trust store.");
            if (PluginConfig.getDebug()) e.printStackTrace();
        } catch (UnknownHostException | ConnectException e) {
            Logger.error("Can't connect to forum at " + url);
            Logger.error("Use `/nodebb url URL` to set the forum address.");
            Logger.error("Use `/nodebb key KEY` to set the forum key.");
            messageOps("Can't connect to forum at " + url);
            messageOps("Use `/nodebb url URL` to set the forum address.");
            messageOps("Use `/nodebb key KEY` to set the forum key.");
        }

        return false;
    }
}
