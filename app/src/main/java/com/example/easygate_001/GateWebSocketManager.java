package com.example.easygate_001;

import android.os.Handler;
import android.os.Looper;
import android.util.Log;
import org.json.JSONException;
import org.json.JSONObject;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.Response;
import okhttp3.WebSocket;
import okhttp3.WebSocketListener;
import okio.ByteString;

/**
 * WebSocket manager for receiving real-time gate status updates
 * Connects to /api/ws/gates endpoint
 */
public class GateWebSocketManager {
    private static final String TAG = "GateWebSocket";
    private static final String WS_URL = "wss://gates.crea-cell.com/api/ws/gates";

    private WebSocket webSocket;
    private OkHttpClient client;
    private GateUpdateListener listener;
    private boolean isConnected = false;
    private boolean shouldReconnect = true;
    private Handler reconnectHandler;
    private static final long RECONNECT_DELAY = 5000; // 5 seconds

    /**
     * Interface for receiving gate status updates
     */
    public interface GateUpdateListener {
        void onGateListeningChanged(int gateId, boolean isListening);
        void onGateSwitchChanged(int gateId, boolean switchOn);
    }

    public GateWebSocketManager(GateUpdateListener listener) {
        this.listener = listener;
        this.reconnectHandler = new Handler(Looper.getMainLooper());

        // Create OkHttpClient with cookie jar (same as ServerRequest)
        this.client = new OkHttpClient.Builder()
                .cookieJar(new Cookie.SessionCookieJar())
                .build();
    }

    /**
     * Connect to WebSocket server
     */
    public void connect() {
        if (webSocket != null) {
            return;
        }

        shouldReconnect = true;

        Request request = new Request.Builder()
                .url(WS_URL)
                .build();

        webSocket = client.newWebSocket(request, new WebSocketListener() {
            @Override
            public void onOpen(WebSocket webSocket, Response response) {
                isConnected = true;
            }

            @Override
            public void onMessage(WebSocket webSocket, String text) {
                // OPTIMIZATION: Removed log - too frequent
                handleMessage(text);
            }

            @Override
            public void onMessage(WebSocket webSocket, ByteString bytes) {
                // OPTIMIZATION: Removed log - not needed
            }

            @Override
            public void onClosing(WebSocket webSocket, int code, String reason) {
                webSocket.close(1000, null);
                isConnected = false;
            }

            @Override
            public void onClosed(WebSocket webSocket, int code, String reason) {
                isConnected = false;
                GateWebSocketManager.this.webSocket = null;

                // Auto-reconnect if needed
                if (shouldReconnect) {
                    scheduleReconnect();
                }
            }

            @Override
            public void onFailure(WebSocket webSocket, Throwable t, Response response) {
                isConnected = false;
                GateWebSocketManager.this.webSocket = null;

                // Auto-reconnect
                if (shouldReconnect) {
                    scheduleReconnect();
                }
            }
        });
    }

    /**
     * Schedule reconnection attempt
     */
    private void scheduleReconnect() {
        reconnectHandler.postDelayed(new Runnable() {
            @Override
            public void run() {
                if (shouldReconnect && !isConnected) {
                    connect();
                }
            }
        }, RECONNECT_DELAY);
    }

    /**
     * Handle incoming WebSocket message
     *
     * Expected format:
     * {
     *   "gate": <gate_id>,
     *   "event": "listening" or "closed",
     *   "switch": "on" or "off"
     * }
     */
    private void handleMessage(String message) {
        try {
            JSONObject json = new JSONObject(message);

            // Parse gate ID
            int gateId = json.optInt("gate", -1);
            if (gateId == -1) {
                // OPTIMIZATION: Removed log - too frequent
                return;
            }

            // Parse event (listening/closed)
            String event = json.optString("event", "");
            if (!event.isEmpty()) {
                boolean isListening = event.equals("listening");
                // OPTIMIZATION: Removed log - too frequent

                if (listener != null) {
                    listener.onGateListeningChanged(gateId, isListening);
                }
            }

            // Parse switch (on/off)
            String switchState = json.optString("switch", "");
            if (!switchState.isEmpty()) {
                boolean switchOn = switchState.equals("on");
                // OPTIMIZATION: Removed log - too frequent

                if (listener != null) {
                    listener.onGateSwitchChanged(gateId, switchOn);
                }
            }

        } catch (JSONException e) {
            // Keep error logs for debugging
        }
    }

    /**
     * Disconnect from WebSocket server
     */
    public void disconnect() {
        shouldReconnect = false;
        reconnectHandler.removeCallbacksAndMessages(null);

        if (webSocket != null) {
            webSocket.close(1000, "Client closing");
            webSocket = null;
        }
        isConnected = false;
    }

    /**
     * Check if WebSocket is connected
     */
    public boolean isConnected() {
        return isConnected;
    }

    /**
     * Send a message to the server (if needed in the future)
     */
    public void sendMessage(String message) {
        if (webSocket != null && isConnected) {
            webSocket.send(message);
        } else {
        }
    }
}