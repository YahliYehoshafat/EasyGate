package com.example.easygate_001;

import android.Manifest;
import android.bluetooth.BluetoothAdapter;
import android.bluetooth.BluetoothDevice;
import android.bluetooth.BluetoothGatt;
import android.bluetooth.BluetoothGattCallback;
import android.bluetooth.BluetoothGattCharacteristic;
import android.bluetooth.BluetoothGattService;
import android.bluetooth.BluetoothManager;
import android.bluetooth.BluetoothProfile;
import android.bluetooth.le.BluetoothLeScanner;
import android.bluetooth.le.ScanCallback;
import android.bluetooth.le.ScanResult;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;
import android.view.MotionEvent;
import android.widget.ImageButton;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;

import java.util.LinkedList;
import java.util.Queue;
import java.util.UUID;

public class RemoteControlActivity extends AppCompatActivity {

    private static final String TAG = "RemoteControlActivity";
    private static final UUID SERVICE_UUID       = UUID.fromString("0000ffe0-0000-1000-8000-00805f9b34fb");
    private static final UUID CHARACTERISTIC_UUID = UUID.fromString("0000ffe1-0000-1000-8000-00805f9b34fb");
    private static final int  CHUNK_SIZE         = 20;

    private static final int[] deskey = {
            17, 15, 24, 14, 28, 12, 16, 3, 11, 4, 13, 29, 10, 1, 0, 21,
            5, 23, 6, 20, 30, 26, 9, 18, 31, 25, 7, 27, 19, 8, 2, 22
    };

    // Intent extras
    private String deviceId;
    private String gateName;
    private int gateId;

    // BLE
    private BluetoothAdapter            bluetoothAdapter;
    private BluetoothLeScanner          bluetoothLeScanner;
    private BluetoothGatt               bluetoothGatt;
    private BluetoothGattCharacteristic characteristic;

    // Chunk queue – guarantees ordered, non-overlapping BLE writes
    private final Queue<byte[]> chunkQueue = new LinkedList<>();
    private volatile boolean    isWriting  = false;

    // 50 ms repeat handler
    private final Handler  repeatHandler = new Handler(Looper.getMainLooper());
    private       Runnable repeatRunnable;

    private String  pressedDirection   = null;
    private boolean bleReady           = false;
    private boolean initialCommandSent = false;

    // Scan timeout
    private static final long SCAN_TIMEOUT_MS   = 10_000;
    private final Handler     scanTimeoutHandler = new Handler(Looper.getMainLooper());

    // -------------------------------------------------------------------------
    // Lifecycle
    // -------------------------------------------------------------------------

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_remote_control);

        gateId   = getIntent().getIntExtra("gate_id", -1);
        gateName = getIntent().getStringExtra("gate_name");
        deviceId = getIntent().getStringExtra("device_id");

        TextView tvGateName = findViewById(R.id.tvGateName);
        if (gateName != null) tvGateName.setText(gateName);

        findViewById(R.id.backButton).setOnClickListener(v -> finish());

        ImageButton btnUp   = findViewById(R.id.btnUp);
        ImageButton btnDown = findViewById(R.id.btnDown);

        btnUp.setOnTouchListener((v, event)   -> { handleButtonTouch(event, "up");   return true; });
        btnDown.setOnTouchListener((v, event) -> { handleButtonTouch(event, "down"); return true; });

        BluetoothManager bluetoothManager =
                (BluetoothManager) getSystemService(BLUETOOTH_SERVICE);
        bluetoothAdapter = bluetoothManager.getAdapter();

        startScanForDevice();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        stopSendingCommand();
        scanTimeoutHandler.removeCallbacksAndMessages(null);
        stopScan();
        closeGatt();
    }

    // -------------------------------------------------------------------------
    // Touch handling
    // -------------------------------------------------------------------------

    private void handleButtonTouch(MotionEvent event, String direction) {
        ImageButton btn = direction.equals("up")
                ? findViewById(R.id.btnUp)
                : findViewById(R.id.btnDown);

        switch (event.getAction()) {
            case MotionEvent.ACTION_DOWN:
                pressedDirection   = direction;
                initialCommandSent = false;
                btn.setAlpha(0.5f);
                if (bleReady) startSendingCommand();
                break;

            case MotionEvent.ACTION_UP:
            case MotionEvent.ACTION_CANCEL:
                pressedDirection   = null;
                initialCommandSent = false;
                btn.setAlpha(1.0f);
                stopSendingCommand();
                break;
        }
    }

    // -------------------------------------------------------------------------
    // BLE Scanning
    // -------------------------------------------------------------------------

    private void startScanForDevice() {
        if (ActivityCompat.checkSelfPermission(this, Manifest.permission.BLUETOOTH_SCAN)
                != PackageManager.PERMISSION_GRANTED) {
            Toast.makeText(this, "Missing BLUETOOTH_SCAN permission", Toast.LENGTH_SHORT).show();
            return;
        }
        bluetoothLeScanner = bluetoothAdapter.getBluetoothLeScanner();
        if (bluetoothLeScanner == null) {
            Toast.makeText(this, "BLE scanner unavailable", Toast.LENGTH_SHORT).show();
            return;
        }
        bluetoothLeScanner.startScan(scanCallback);
        scanTimeoutHandler.postDelayed(() -> {
            stopScan();
            if (!bleReady)
                runOnUiThread(() ->
                        Toast.makeText(this, "Device not found", Toast.LENGTH_SHORT).show());
        }, SCAN_TIMEOUT_MS);
    }

    private void stopScan() {
        if (bluetoothLeScanner == null) return;
        if (ActivityCompat.checkSelfPermission(this, Manifest.permission.BLUETOOTH_SCAN)
                != PackageManager.PERMISSION_GRANTED) return;
        bluetoothLeScanner.stopScan(scanCallback);
    }

    private final ScanCallback scanCallback = new ScanCallback() {
        @Override
        public void onScanResult(int callbackType, ScanResult result) {
            BluetoothDevice device = result.getDevice();
            if (ActivityCompat.checkSelfPermission(RemoteControlActivity.this,
                    Manifest.permission.BLUETOOTH_CONNECT)
                    != PackageManager.PERMISSION_GRANTED) return;

            String name = device.getName();
            if (name == null) return;

            if (name.equalsIgnoreCase(deviceId)) {
                stopScan();
                scanTimeoutHandler.removeCallbacksAndMessages(null);
                connectToDevice(device);
            }
        }
    };

    // -------------------------------------------------------------------------
    // BLE Connection
    // -------------------------------------------------------------------------

    private void connectToDevice(BluetoothDevice device) {
        if (ActivityCompat.checkSelfPermission(this, Manifest.permission.BLUETOOTH_CONNECT)
                != PackageManager.PERMISSION_GRANTED) return;
        bluetoothGatt = device.connectGatt(this, false, gattCallback);
    }

    private final BluetoothGattCallback gattCallback = new BluetoothGattCallback() {

        @Override
        public void onConnectionStateChange(BluetoothGatt gatt, int status, int newState) {
            if (newState == BluetoothProfile.STATE_CONNECTED
                    && status == BluetoothGatt.GATT_SUCCESS) {
                if (ActivityCompat.checkSelfPermission(RemoteControlActivity.this,
                        Manifest.permission.BLUETOOTH_CONNECT)
                        == PackageManager.PERMISSION_GRANTED) {
                    gatt.discoverServices();
                }
            } else if (newState == BluetoothProfile.STATE_DISCONNECTED) {
                bleReady = false;
                runOnUiThread(RemoteControlActivity.this::stopSendingCommand);
            }
        }

        @Override
        public void onServicesDiscovered(BluetoothGatt gatt, int status) {
            if (status != BluetoothGatt.GATT_SUCCESS) { closeGatt(); return; }

            BluetoothGattService service = gatt.getService(SERVICE_UUID);
            if (service == null) { closeGatt(); return; }

            BluetoothGattCharacteristic found = service.getCharacteristic(CHARACTERISTIC_UUID);
            if (found == null) { closeGatt(); return; }

            characteristic = found;
            bleReady = true;
            Log.d(TAG, "BLE ready");

            if (pressedDirection != null)
                runOnUiThread(RemoteControlActivity.this::startSendingCommand);
        }

        /**
         * Called after every writeCharacteristic() completes.
         * Only here is it safe to send the next chunk.
         */
        @Override
        public void onCharacteristicWrite(BluetoothGatt gatt,
                                          BluetoothGattCharacteristic characteristic,
                                          int status) {
            if (status != BluetoothGatt.GATT_SUCCESS) {
                Log.w(TAG, "Write failed, status=" + status);
                chunkQueue.clear();
                isWriting = false;
                return;
            }
            Log.d(TAG, "Chunk OK, queue=" + chunkQueue.size());
            isWriting = false;
            drainQueue();
        }
    };

    // -------------------------------------------------------------------------
    // Command sending – 50 ms repeat loop
    // -------------------------------------------------------------------------

    private void startSendingCommand() {
        stopSendingCommand();
        repeatRunnable = new Runnable() {
            @Override
            public void run() {
                if (pressedDirection != null && bleReady) {
                    sendCommand(pressedDirection);
                    repeatHandler.postDelayed(this, 50);
                }
            }
        };
        repeatHandler.post(repeatRunnable);
    }

    private void stopSendingCommand() {
        if (repeatRunnable != null) {
            repeatHandler.removeCallbacks(repeatRunnable);
            repeatRunnable = null;
        }
    }

    /**
     * Protocol:
     *   First press  → {"e":["<encrypted id>"],"i":["up"]}  (full JSON – identify + open)
     *   Held down    → "up" or "down"  (plain string every 50 ms)
     */
    private void sendCommand(String direction) {
        if (characteristic == null || !bleReady) return;

        String payload;

        if (!initialCommandSent) {
            // Full identification command sent only once per press
            String encryptedId = buildEncryptedId();
            payload = "{\"e\":[" + encryptedId + "],\"i\":[\"" + direction + "\"]}";
            initialCommandSent = true;
        } else {
            // Keep-alive: just the direction string
            payload = direction;
        }

        Log.d(TAG, "sendCommand: " + payload);
        enqueueCommand(payload.getBytes());
    }

    // -------------------------------------------------------------------------
    // Chunk queue – safe, ordered, non-overlapping BLE writes
    // -------------------------------------------------------------------------

    private void enqueueCommand(byte[] data) {
        for (int offset = 0; offset < data.length; offset += CHUNK_SIZE) {
            int    len   = Math.min(CHUNK_SIZE, data.length - offset);
            byte[] chunk = new byte[len];
            System.arraycopy(data, offset, chunk, 0, len);
            chunkQueue.add(chunk);
        }
        drainQueue();
    }

    private void drainQueue() {
        if (isWriting || chunkQueue.isEmpty()) return;
        if (bluetoothGatt == null || characteristic == null) return;
        if (ActivityCompat.checkSelfPermission(this, Manifest.permission.BLUETOOTH_CONNECT)
                != PackageManager.PERMISSION_GRANTED) return;

        byte[] chunk = chunkQueue.poll();
        if (chunk == null) return;

        isWriting = true;

        /*
         * KEY FIX: use the new API on Android 13+ (API 33).
         * The old characteristic.setValue() + writeCharacteristic() path
         * does NOT reliably fire onCharacteristicWrite on API 33+, which
         * caused the queue to stall and commands to arrive truncated.
         */
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            bluetoothGatt.writeCharacteristic(
                    characteristic,
                    chunk,
                    BluetoothGattCharacteristic.WRITE_TYPE_NO_RESPONSE);
        } else {
            characteristic.setWriteType(BluetoothGattCharacteristic.WRITE_TYPE_NO_RESPONSE);
            characteristic.setValue(chunk);
            bluetoothGatt.writeCharacteristic(characteristic);
        }

        Log.d(TAG, "drainQueue: sent " + chunk.length + " bytes");
    }

    // -------------------------------------------------------------------------
    // Encryption
    // -------------------------------------------------------------------------

    private String buildEncryptedId() {
        if (deviceId == null || deviceId.length() <= 2) return "\"\"";
        try {
            long   numericId = Long.parseLong(deviceId.substring(2));
            long[] data      = {numericId};
            char[] encrypted = new char[100];
            getEncryptedData(data, encrypted);
            return new String(encrypted).trim();
        } catch (NumberFormatException e) {
            Log.e(TAG, "Invalid device id: " + deviceId);
            return "\"\"";
        }
    }

    private static void getEncryptedData(long[] data, char[] encrypted) {
        long d, s, dt;
        int  i;
        char ch;

        dt = data[0];
        s  = 0L;
        for (i = 0; i < 32; i++, dt >>= 1) {
            s |= (dt & 1L) << deskey[i];
        }
        s |= 1L << 31;

        int index = 0;
        encrypted[index++] = '"';
        do {
            d  = s % 36L;
            ch = (char) d;
            ch = (ch < 26) ? (char) ('Z' - ch) : (char) (ch + 22);
            encrypted[index++] = ch;
            s -= d;
            s /= 23L;
        } while (s > 0);
        encrypted[index++] = '"';
        encrypted[index]   = '\0';
    }

    // -------------------------------------------------------------------------
    // Cleanup
    // -------------------------------------------------------------------------

    private void closeGatt() {
        bleReady = false;
        if (bluetoothGatt != null) {
            if (ActivityCompat.checkSelfPermission(this, Manifest.permission.BLUETOOTH_CONNECT)
                    == PackageManager.PERMISSION_GRANTED) {
                bluetoothGatt.disconnect();
                bluetoothGatt.close();
            }
            bluetoothGatt = null;
        }
    }
}