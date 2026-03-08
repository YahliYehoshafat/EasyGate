/**
 * This is the main activity class for controlling gates in the application.
 * It manages Bluetooth connectivity, gate operations, and user permissions.
 * The activity extends DrawerBaseActivity to include navigation drawer functionality.
 */
package com.example.easygate_001;

import androidx.activity.result.ActivityResult;
import androidx.activity.result.ActivityResultCallback;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.DefaultItemAnimator;
import androidx.recyclerview.widget.ItemTouchHelper;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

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
import android.bluetooth.le.ScanFilter;
import android.bluetooth.le.ScanResult;
import android.bluetooth.le.ScanRecord;
import java.util.Map;
import android.bluetooth.le.ScanSettings;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.graphics.drawable.Drawable;
import android.os.Build;
import android.os.Bundle;
import android.os.CountDownTimer;
import android.os.Handler;
import android.os.Looper;
import android.os.ParcelUuid;
import android.util.Log;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;
import com.example.easygate_001.databinding.ActivityGateBinding;

import android.Manifest;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import retrofit2.Call;

public class GateActivity extends DrawerBaseActivity implements RecyclerAdapterGates.RecyclerViewClickListener {

    // Data structures and adapters
    private ArrayList<Gate> gateArrayList; // List of gates
    private RecyclerAdapterGates adapter; // Adapter for RecyclerView
    private UserCanOpenGate userCanOpenGate; // Object related to gate permissions
    public static ArrayList<GateDB> roomGateArrayList = new ArrayList<>(); // List of room gates
    private DeviceCallback savedCallback;
    private static final String[] REQUIRED_PERMISSIONS = new String[] {
            Manifest.permission.BLUETOOTH_SCAN,
            Manifest.permission.BLUETOOTH_CONNECT,
            Manifest.permission.ACCESS_FINE_LOCATION
    };

    private static final int REQUEST_CODE_PERMISSIONS = 1001;
    public static RecyclerView recyclerView; // RecyclerView for displaying gates
    private RecyclerAdapterGates.RecyclerViewClickListener listener; // Click listener for RecyclerView
    public static GateDB gate; // Current selected gate object
    public static Children children; // Object related to children
    public static Relays relays; // Object related to relays
    private ArrayList<Integer> childrenDeviceId = new ArrayList<>();

    // Database and DAO objects
    private UserDatabase userDatabase;
    private GatesDao gatesDao;
    private ChildrenDao childrenDao;
    private RelaysDao relaysDao;
    private final Map<String, BluetoothDevice> foundDevices = new HashMap<>(); // key = device name (lowercase)
    public static List<Gate> gateList;
    private Relay gateRelay;
    private BluetoothDevice device;
    private BluetoothDevice connectedDevice;
    public static final int REQUEST_ENABLE_BT = 1;
    ActivityGateBinding activityGateBinding;
    private Menu menu;
    private View view;

    // Drag and drop support - NEW
    private ItemTouchHelper itemTouchHelper;

    // Bluetooth related variables
    private BluetoothAdapter bluetoothAdapter;
    private BluetoothLeScanner bluetoothLeScanner;
    private BluetoothGatt bluetoothGatt;
    private BluetoothGattCharacteristic characteristic;

    // NEW: Track if BLE scanning is enabled in the app (independent of device Bluetooth state)
    private boolean isBLEScanningEnabled = true;  // Default: enabled

    private String deviceId;
    public static int rssi;
    private int currentPosition;
    private int mtuSize = 20;
    private byte[] commandData;  // FIX: Store command data for chunked transmission
    private String savedDeviceId;
    private int chunkSize = 20;
    private int currentOffset = 0;
    private List<Relays> relaysList = new ArrayList<>();
    private Map<String, Integer> deviceRssiMap = new HashMap<>();
    private Map<String, Long> deviceLastSeenMap = new HashMap<>(); // address -> last scan timestamp

    // FIX: Cache for gate RSSI values to persist icon state during RecyclerView scrolling
    // Maps position -> RSSI value for each gate
    public static Map<Integer, Integer> gateRssiCache = new HashMap<>();
    public static Map<Integer, String> gateNameCache = new HashMap<>();
    // Cache for non-BLE gates listening status to prevent icon changes during scroll
    public static Map<Integer, Boolean> gateListeningCache = new HashMap<>();

    // RSSI timeout tracking - when was each gate last seen
    public static Map<Integer, Long> rssiLastUpdateTime = new HashMap<>();
    public static final long DEVICE_FRESH_TIMEOUT = 1000;  // RSSI considered "live" if seen within 1s
    public static final long RSSI_TIMEOUT = 10000;          // Yellow window: 10s after last live signal

    // WebSocket manager for real-time updates
    private GateWebSocketManager webSocketManager;

    private Map<Integer, Integer> gateIdToPositionMap = new HashMap<>();

    private Handler updateHandler = new Handler(Looper.getMainLooper());
    private Set<Integer> pendingUpdates = new HashSet<>();
    private Runnable updateRunnable = new Runnable() {
        @Override
        public void run() {
            if (!pendingUpdates.isEmpty()) {
                // Batch update all changed items
                for (Integer position : pendingUpdates) {
                    if (position < RecyclerAdapterGates.gateDBList.size()) {
                        adapter.notifyItemChanged(position);
                    }
                }
                pendingUpdates.clear();
            }
        }
    };

    // NEW: Handler for periodic gate icon updates
    private Handler iconUpdateHandler = new Handler();
    private Runnable iconUpdateRunnable = new Runnable() {
        @Override
        public void run() {
            updateAllGateIcons();
            iconUpdateHandler.postDelayed(this, 500);
        }
    };

    private final int REQUEST_MTU_SIZE = 512;  // You can request up to 512 bytes

    // Bluetooth service and characteristic UUIDs
    private static final UUID SERVICE_UUID = UUID.fromString("0000ffe0-0000-1000-8000-00805f9b34fb");
    private static final UUID CHARACTERISTIC_UUID = UUID.fromString("0000ffe1-0000-1000-8000-00805f9b34fb");

    // DES encryption key
    private static final int[] deskey = {
            17, 15, 24, 14, 28, 12, 16, 3, 11, 4, 13, 29, 10, 1, 0, 21,
            5, 23, 6, 20, 30, 26, 9, 18, 31, 25, 7, 27, 19, 8, 2, 22
    };

    public interface DeviceCallback {
        void onDeviceFound(BluetoothDevice device);
    }

    private void findDeviceByIdWithPermissions(String deviceId, DeviceCallback callback) {
        savedDeviceId = deviceId;
        savedCallback = callback;

        // בודקים הרשאות
        if (ActivityCompat.checkSelfPermission(this, Manifest.permission.BLUETOOTH_CONNECT) != PackageManager.PERMISSION_GRANTED) {
            // מבקשים הרשאות
            ActivityCompat.requestPermissions(this,
                    new String[]{Manifest.permission.BLUETOOTH_CONNECT},
                    REQUEST_ENABLE_BT);
        } else {
            // יש הרשאות, מחפשים את המכשיר ומחזירים דרך callback
            BluetoothDevice device = getDeviceById(deviceId);
            callback.onDeviceFound(device);
        }
    }


    private BluetoothDevice getDeviceById(String deviceId) {
        if (ActivityCompat.checkSelfPermission(this, Manifest.permission.BLUETOOTH_CONNECT) != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(this,
                    new String[]{Manifest.permission.BLUETOOTH_CONNECT},
                    REQUEST_ENABLE_BT);
            return null;
        }


        // exact name match (O(1))
        BluetoothDevice exact = foundDevices.get(deviceId.toLowerCase());
        if (exact != null) return exact;

        // fallback: match by digits only (e.g. "cr12345678" matches "12345678")
        String deviceNumber = deviceId.toLowerCase().replaceAll("[^0-9]", "");
        if (deviceNumber.isEmpty()) return null;

        for (BluetoothDevice device : foundDevices.values()) {
            String foundDeviceNumber = device.getName().toLowerCase().replaceAll("[^0-9]", "");
            if (deviceNumber.equals(foundDeviceNumber)) return device;
        }
        return null;
    }

    /**
     * IMPROVED VERSION: Finds the closest BLE child gate from a GROUP based on RSSI signal strength
     * This version includes extensive debugging to help diagnose issues.
     *
     * @param position The position of the GROUP gate in the list
     * @return The device ID of the closest child gate, or null if none found
     */
    private String findClosestChildGate(int position) {
        // Validation checks
        if (gateList == null) {
            return null;
        }

        if (position >= gateList.size()) {
            return null;
        }

        Gate parentGate = gateList.get(position);

        // Check if this gate has children (is a GROUP)
        if (parentGate.children == null) {
            return null;
        }

        if (parentGate.children.isEmpty()) {
            return null;
        }
        String closestDeviceId = null;
        int strongestRssi = Integer.MIN_VALUE;

        // Iterate through all children to find the one with strongest signal
        for (Gate.children child : parentGate.children) {
            String childDeviceId = child.getDevice_id();
            if (childDeviceId == null || childDeviceId.isEmpty()) {
                continue;
            }

            // Try to find this child in our scanned devices
            BluetoothDevice childDevice = getDeviceById(childDeviceId);

            if (childDevice == null) {
                continue;
            }
            // Get the RSSI for this device from our map
            Integer rssi = deviceRssiMap.get(childDevice.getAddress());

            if (rssi == null) {
                continue;
            }
            // Update if this is the strongest signal so far
            if (rssi > strongestRssi) {
                strongestRssi = rssi;
                closestDeviceId = childDeviceId;
            }
        }
        if (closestDeviceId != null) {
        } else {
        }
        return closestDeviceId;
    }


    /**
     * Initializes the Bluetooth adapter and other necessary components when the activity is created.
     * Handles RecyclerView setup, permissions, and initialization of database and Bluetooth.
     *
     * @param savedInstanceState Bundle object containing the activity's previously saved state.
     */
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);


        // Inflate layout using data binding
        activityGateBinding = ActivityGateBinding.inflate(getLayoutInflater());
        setContentView(activityGateBinding.getRoot());

        // Set activity title
        allocateActivityTitle("My Gates");

        // DEBUG: Check Emergency button visibility
        SharedPreferences prefs = getSharedPreferences("userDetails", MODE_PRIVATE);
        // Initialize Bluetooth components
        BluetoothManager bluetoothManager = (BluetoothManager) getSystemService(Context.BLUETOOTH_SERVICE);
        if (bluetoothManager != null) {
            bluetoothAdapter = bluetoothManager.getAdapter();
        }

        // FIX: Initialize isBLEScanningEnabled based on device Bluetooth state
        if (bluetoothAdapter != null && bluetoothAdapter.isEnabled()) {
            isBLEScanningEnabled = true;
        } else {
            isBLEScanningEnabled = false;
        }

        checkPermissionsAndStartScan();

        // Initialize RecyclerView and retrieve gate list from server
        recyclerView = findViewById(R.id.recyclerView);
        gateArrayList = new ArrayList<>();
        getGateList();
    }

    private ActivityResultLauncher<String[]> requestPermissionsLauncher =
            registerForActivityResult(new ActivityResultContracts.RequestMultiplePermissions(), result -> {
                boolean allGranted = true;
                for (Boolean granted : result.values()) {
                    if (!granted) {
                        allGranted = false;
                        break;
                    }
                }

                if (allGranted) {
                    startScan(); // מפעילה את הסריקה רק אם המשתמש אישר הכל
                } else {
                    Toast.makeText(this, "לא התקבלו כל ההרשאות", Toast.LENGTH_SHORT).show();
                }
            });

    private void checkPermissionsAndStartScan() {
        if (allPermissionsGranted()) {
            startScan();
        } else {
            requestPermissionsLauncher.launch(REQUIRED_PERMISSIONS); // ← פה הדיאלוג נשלח למשתמש
        }
    }

    private boolean allPermissionsGranted() {
        for (String permission : REQUIRED_PERMISSIONS) {
            if (ContextCompat.checkSelfPermission(this, permission) != PackageManager.PERMISSION_GRANTED) {
                return false;
            }
        }
        return true;
    }


    // Register for Activity Result for Bluetooth Enable
    private ActivityResultLauncher<Intent> requestBluetooth = registerForActivityResult(
            new ActivityResultContracts.StartActivityForResult(),
            new ActivityResultCallback<ActivityResult>() {
                @Override
                public void onActivityResult(ActivityResult result) {
                    // CRITICAL: Run on UI thread to ensure icon updates
                    runOnUiThread(() -> {
                        if (result.getResultCode() == RESULT_OK) {
                            // Enable BLE scanning in app
                            isBLEScanningEnabled = true;
                            // Update icon
                            if (menu != null) {
                                MenuItem bluetoothItem = menu.findItem(R.id.bluetooth);
                                if (bluetoothItem != null) {
                                    bluetoothItem.setIcon(R.drawable.ble_light_blue);
                                }
                            }
                            // Start BLE scan
                            startScan();
                            Toast.makeText(GateActivity.this, "BLE scanning enabled", Toast.LENGTH_SHORT).show();
                        } else {
                            // Keep scanning disabled
                            isBLEScanningEnabled = false;
                            Toast.makeText(GateActivity.this, "Bluetooth is required for BLE scanning", Toast.LENGTH_SHORT).show();
                        }
                    });
                }
            }
    );

    /**
     * NEW: Setup drag and drop functionality for RecyclerView
     */
    private void setupDragAndDrop() {
        // Create the callback
        GateItemTouchHelperCallback callback = new GateItemTouchHelperCallback(adapter);

        // Create ItemTouchHelper
        itemTouchHelper = new ItemTouchHelper(callback);

        // Attach to RecyclerView
        itemTouchHelper.attachToRecyclerView(recyclerView);

        // Set in adapter
        adapter.setItemTouchHelper(itemTouchHelper);

        // Set listener for saving order
        adapter.setOnItemMoveListener(new RecyclerAdapterGates.OnItemMoveListener() {
            @Override
            public void onItemMove(int fromPosition, int toPosition) {
                // נקרא במהלך הגרירה - בדרך כלל לא צריך לעשות כאן כלום
            }

            @Override
            public void onItemMoved(int fromPosition, int toPosition) {
                // נקרא כשהגרירה מסתיימת - שמור את הסדר החדש
                // NOTE: gateDBList and roomGateArrayList point to the same ArrayList object,
                // so when Adapter modifies gateDBList, roomGateArrayList is automatically updated!
                saveGateOrder();
                // FIX: Update all gate icons after drag & drop to refresh the UI
                // The cache was cleared in onItemMoved, so this will rebuild it with correct positions
                updateAllGateIcons();

                Toast.makeText(GateActivity.this, "סדר השערים עודכן", Toast.LENGTH_SHORT).show();
            }
        });
    }

    /**
     * NEW: Save gate order to SharedPreferences
     */
    private void saveGateOrder() {
        new Thread(() -> {
            SharedPreferences prefs = getSharedPreferences("GateOrder", MODE_PRIVATE);
            SharedPreferences.Editor editor = prefs.edit();

            ArrayList<GateDB> gates = RecyclerAdapterGates.gateDBList;
            StringBuilder orderBuilder = new StringBuilder();

            for (int i = 0; i < gates.size(); i++) {
                if (i > 0) orderBuilder.append(",");
                orderBuilder.append(gates.get(i).id);
            }

            editor.putString("gate_order", orderBuilder.toString());
            editor.apply();
        }).start();
    }

    /**
     * NEW: Load gate order from SharedPreferences
     */
    private void loadGateOrder() {
        SharedPreferences prefs = getSharedPreferences("GateOrder", MODE_PRIVATE);
        String orderString = prefs.getString("gate_order", null);

        if (orderString != null && !orderString.isEmpty()) {
            String[] ids = orderString.split(",");
            ArrayList<GateDB> orderedGates = new ArrayList<>();

            for (String idStr : ids) {
                try {
                    int id = Integer.parseInt(idStr);
                    for (GateDB gate : RecyclerAdapterGates.gateDBList) {
                        if (gate.id == id) {
                            orderedGates.add(gate);
                            break;
                        }
                    }
                } catch (NumberFormatException e) {
                    e.printStackTrace();
                }
            }

            // הוסף שערים חדשים שלא היו בסדר השמור
            for (GateDB gate : RecyclerAdapterGates.gateDBList) {
                if (!orderedGates.contains(gate)) {
                    orderedGates.add(gate);
                }
            }
            RecyclerAdapterGates.gateDBList.clear();
            RecyclerAdapterGates.gateDBList.addAll(orderedGates);
        }
        // FIX: ALWAYS rebuild listening cache after this function
        // Whether we loaded saved order or not, cache needs to be initialized
        gateListeningCache.clear();
        for (int i = 0; i < roomGateArrayList.size(); i++) {
            gateListeningCache.put(i, roomGateArrayList.get(i).isListening);
        }

        // OPTIMIZATION: Build HashMap for fast gate lookup
        buildGateIdMap();

        // Initialize WebSocket
        initWebSocket();
    }

    /**
     * OPTIMIZATION: Build HashMap for O(1) gate lookup by ID
     * This dramatically improves WebSocket update performance
     */
    private void buildGateIdMap() {
        gateIdToPositionMap.clear();
        if (gateList != null) {
            for (int i = 0; i < gateList.size(); i++) {
                gateIdToPositionMap.put(gateList.get(i).id, i);
            }
        }
    }

    /**
     * OPTIMIZATION: Get RSSI from cache only if it's fresh (within timeout)
     * Returns null if RSSI is too old (stale)
     */
    public static Integer getFreshRssi(GateActivity activity, int position) {
        if (activity == null) return gateRssiCache.get(position);

        Integer cachedRssi = gateRssiCache.get(position);
        if (cachedRssi == null) return null;

        Long lastUpdate = activity.rssiLastUpdateTime.get(position);
        if (lastUpdate == null) return cachedRssi; // No timestamp, assume fresh

        long age = System.currentTimeMillis() - lastUpdate;
        if (age > activity.RSSI_TIMEOUT) {
            // RSSI is too old - clear it and return null
            gateRssiCache.remove(position);
            gateNameCache.remove(position);
            activity.rssiLastUpdateTime.remove(position);
            return null;
        }

        return cachedRssi;
    }



    /**
     * Retrieves the list of gates from the server using Retrofit API call.
     * Initializes local database with retrieved gate information and updates UI accordingly.
     */
    public void getGateList() {
        // PERFORMANCE FIX: Move network call off main thread
        new Thread(() -> {
            EasyGateAPI easyGate = ServerRequest.Request.retrofit.create(EasyGateAPI.class);
            Call<GatesObject> call = easyGate.gates_obj();
            gateList = new ArrayList<>();
            try {
                retrofit2.Response<GatesObject> response = call.execute();
                if (response.body() != null) {
                    gateList = response.body().gates;
                }
                sortGatesByType(gateList);
                buildGateIdMap();
            } catch (IOException e) {
                return;
            }
            setGateInfo(gateList);
            initializationDB();
            RecyclerAdapterGates.gateDBList.clear();
            RecyclerAdapterGates.gateDBList = roomGateArrayList;
        }).start();
    }

    /**
     * Initializes local database with gate and related information retrieved from the server.
     * Uses database DAOs to insert gates, children, and relays information.
     * Updates RecyclerView adapter and UI on the main thread.
     */
    private void initializationDB() {
        // CRITICAL FIX: Clear roomGateArrayList to prevent duplicates!
        roomGateArrayList.clear();

        // Initialize and insert data into local database using DAOs
        userDatabase = UserDatabase.getDatabase(GateActivity.this);
        gatesDao = userDatabase.gatesDao();
        childrenDao = userDatabase.childrenDao();
        relaysDao = userDatabase.relaysDao();
        UserDatabase.databaseWriteExecutor.execute((new Runnable() {
            @Override
            public void run() {
                for (Gate tmpGate : gateList) {
                    // Create GateDB object and populate with retrieved information
                    gate = new GateDB();
                    gate.id = tmpGate.getId();
                    gate.name = tmpGate.getName();
                    gate.deviceId = tmpGate.getDevice_id();
                    gate.deviceHw = tmpGate.getDevice_hw();
                    gate.userTypeNew = tmpGate.getUser_type_new();
                    gate.deviceTypeNew = tmpGate.getDevice_type_new();
                    gate.userType = tmpGate.getUser_type();
                    gate.deviceType = tmpGate.getDevice_type();
                    gate.isListening = tmpGate.isIs_listening();
                    if (tmpGate.isHas_limits() == true) {
                        gate.hasLimits = "true";
                    }
                    if (tmpGate.isHas_limits() == false) {
                        gate.hasLimits = "false";
                    }
                    if (tmpGate.isSwitch_on() == true) {
                        gate.switchOn = "true";
                    }
                    if (tmpGate.isSwitch_on() == false) {
                        gate.switchOn = "false";
                    }
                    gate.isBlocked = tmpGate.isIs_blocked();
                    gatesDao.insertGates(gate);
                    roomGateArrayList.add(gate);
                    if (tmpGate.children != null) {
                        children = new Children();
                        for (Gate.children child : tmpGate.children) {
                            children.id = child.getId();
                            children.deviceId = child.getDevice_id();
                            children.name = child.getName();
                            children.gateId = gate.id;
                            childrenDao.insertChildren(children);
                            childrenDeviceId.add(children.id);
                            children = new Children();
                        }
                    }

                    // Handle relays information if available
                    if (tmpGate.relays != null) {
                        relays = new Relays();
                        for (Gate.relays relay : tmpGate.relays) {
                            relays.delay = relay.getDelay();
                            relays.relay = relay.getRelay();
                            if (relay.getType() != null) {
                                relays.type = relay.getType();
                            }
                            relays.gateId = gate.id;
                            relaysDao.insertRelays(relays);
                            relaysList.add(relays);
                        }
                    }
                }

                // Update UI on the main thread after database operations
                runOnUiThread(new Runnable() {
                    @Override
                    public void run() {
                        setOnClickListner();
                        adapter = new RecyclerAdapterGates(listener);
                        recyclerView.setAdapter(adapter);
                        recyclerView.setLayoutManager(new LinearLayoutManager(GateActivity.this));

                        // NEW: Setup drag and drop AFTER adapter is created
                        setupDragAndDrop();

                        // NEW: Load saved gate order (this also rebuilds listening cache)
                        loadGateOrder();

                        // Notify adapter of any changes
                        adapter.notifyDataSetChanged();
                    }
                });
            }
        }));
    }

    /**
     * Sets up the RecyclerView adapter and click listener.
     * Initializes adapter with data and attaches it to the RecyclerView.
     */
    private void setAdapter() {
        setOnClickListner();
        adapter = new RecyclerAdapterGates(listener);
        RecyclerView.LayoutManager layoutManager = new LinearLayoutManager(getApplicationContext());
        recyclerView.setLayoutManager(layoutManager);
        recyclerView.setItemAnimator(new DefaultItemAnimator());
        recyclerView.setAdapter(adapter);

        // NEW: Setup drag and drop
        setupDragAndDrop();

        // NEW: Update all gate icons after RecyclerView is ready
        // Use postDelayed to ensure the RecyclerView has finished laying out
        recyclerView.postDelayed(() -> {
            updateAllGateIcons();
        }, 500);  // Small delay to ensure RecyclerView is fully initialized
    }

    /**
     * Sets up a RecyclerView click listener to handle button clicks and item clicks.
     * Handles button click to open a gate or item click to update gate details.
     */
    private void setOnClickListner() {
        listener = new RecyclerAdapterGates.RecyclerViewClickListener() {
            @Override
            public void onButtonClick(int position) {
                // Handle button click on RecyclerView item
                try {
                    if (position < 0) {
                        Toast.makeText(GateActivity.this, "שגיאה: מיקום שלילי", Toast.LENGTH_SHORT).show();
                        return;
                    }

                    if (position >= RecyclerAdapterGates.gateDBList.size()) {
                        Toast.makeText(GateActivity.this, "שגיאה: מיקום " + position + " מחוץ לטווח (גודל: " + RecyclerAdapterGates.gateDBList.size() + ")", Toast.LENGTH_LONG).show();
                        return;
                    }

                    // Use gateDBList which is always synchronized with Adapter
                    GateDB tmpGate = RecyclerAdapterGates.gateDBList.get(position);
                    Intent intent = new Intent(getApplicationContext(), UpdateGateActivity.class);
                    intent.putExtra("ID", tmpGate.deviceId);
                    intent.putExtra("intID", tmpGate.id);
                    startActivity(intent);
                } catch (Exception e) {
                    Toast.makeText(GateActivity.this, "שגיאה: " + e.getMessage(), Toast.LENGTH_LONG).show();
                }
            }

            @Override
            public void onItemClick(int position, View view) {
                GateActivity.this.view = view;

                // PRIORITY 1: Check if this is RC gate FIRST!
                GateDB tmpGate = roomGateArrayList.get(position);
                String deviceType = tmpGate.deviceType;
                String deviceTypeNew = tmpGate.deviceTypeNew;
                boolean isRCGate = (deviceType != null && deviceType.equalsIgnoreCase("rc"))
                        || (deviceTypeNew != null && deviceTypeNew.equalsIgnoreCase("rc"));

                if (isRCGate) {
                    Integer cachedRssi = gateRssiCache.get(position);
                    if (cachedRssi != null) {
                        // Has RSSI - open RemoteControlActivity
                        try {
                            Intent intent = new Intent(GateActivity.this, RemoteControlActivity.class);
                            intent.putExtra("gate_id", tmpGate.id);
                            intent.putExtra("gate_name", tmpGate.name);
                            intent.putExtra("device_id", tmpGate.deviceId);
                            startActivity(intent);
                        } catch (Exception e) {
                            Toast.makeText(GateActivity.this, "RemoteControlActivity not found", Toast.LENGTH_LONG).show();
                        }
                    } else {
                        // No RSSI - show message
                        Toast.makeText(GateActivity.this, "Remote control is not connected", Toast.LENGTH_LONG).show();
                    }
                    return;  // CRITICAL: Exit - don't open gate!
                }

                // Continue with regular gate logic
                ImageView imageView;
                currentPosition = position;
                deviceId = tmpGate.deviceId;
                int[] binaryDeviceHw = convertDecimal(Integer.parseInt(tmpGate.deviceHw));
                int[] binaryType = convertDecimal(tmpGate.userTypeNew);
                EasyGateAPI easyGate = ServerRequest.Request.retrofit.create(EasyGateAPI.class);
                if (tmpGate.hasLimits.equals("true")) {
                    if (binaryType[1] == 1 && binaryDeviceHw[0] == 1) {
                        if(!roomGateArrayList.get(position).isListening){
                            Toast.makeText(GateActivity.this, "device is not connected", Toast.LENGTH_LONG).show();
                        }else{
                            new Thread(() -> {
                                try {
                                    UserCanOpenGate canOpen = easyGate.userCanOpenGate(tmpGate.id).execute().body();
                                    GateActivity.this.userCanOpenGate = canOpen;
                                    retrofit2.Response<Relay> openResp = easyGate.openGate(tmpGate.deviceId).execute();
                                    if (openResp.code() == 200) {
                                        runOnUiThread(() -> {
                                            ImageView iv = view.findViewById(R.id.gateImg);
                                            iv.setImageResource(R.drawable.gate_open);
                                            Toast.makeText(GateActivity.this, "Gate opened", Toast.LENGTH_LONG).show();
                                            new CountDownTimer(1000, 100) {
                                                @Override public void onTick(long ms) {}
                                                @Override public void onFinish() {
                                                    iv.setImageResource(roomGateArrayList.get(position).isListening
                                                            ? R.drawable.gate_clased_green : R.drawable.gate_clased_gray);
                                                }
                                            }.start();
                                        });
                                    }
                                } catch (IOException e) {
                                    runOnUiThread(() -> Toast.makeText(GateActivity.this, "Network error", Toast.LENGTH_SHORT).show());
                                }
                            }).start();
                        }
                    } else {
                        if (ActivityCompat.checkSelfPermission(GateActivity.this, Manifest.permission.BLUETOOTH_CONNECT) != PackageManager.PERMISSION_GRANTED) {
                            requestMultiplePermissions.launch(new String[]{Manifest.permission.BLUETOOTH_SCAN, Manifest.permission.BLUETOOTH_CONNECT,
                                    Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.READ_CONTACTS, Manifest.permission.BLUETOOTH_ADMIN
                            });
                        }

                        // NEW FEATURE: For GROUP gates, find the closest child automatically
                        String targetDeviceId = findClosestChildGate(position);
                        if (targetDeviceId == null) {
                            // Fallback to original behavior if no close child found
                            targetDeviceId = getBLEDeviceId(position);
                        } else {
                            Toast.makeText(GateActivity.this, "פותח שער קרוב: " + targetDeviceId, Toast.LENGTH_SHORT).show();
                        }

                        final String finalDeviceId = targetDeviceId;
                        findDeviceByIdWithPermissions(finalDeviceId, device2 -> {
                            if (device2 != null) {
                                tryConnectToDevice(device2, view);
                            } else {
                                Toast.makeText(GateActivity.this, "BLE device is out of range or permission denied", Toast.LENGTH_LONG).show();
                            }
                        });

                    }

                } else {
                    if (binaryType[1] == 1 && binaryDeviceHw[1] == 1) {
                        if(!roomGateArrayList.get(position).isListening){
                            Toast.makeText(GateActivity.this, "device is not connected", Toast.LENGTH_LONG).show();
                        }else {
                            new Thread(() -> {
                                try {
                                    retrofit2.Response<Relay> openResp = easyGate.openGate(tmpGate.deviceId).execute();
                                    if (openResp.code() == 200) {
                                        runOnUiThread(() -> {
                                            ImageView iv = view.findViewById(R.id.gateImg);
                                            iv.setImageResource(R.drawable.gate_open);
                                            Toast.makeText(GateActivity.this, "Gate opened", Toast.LENGTH_LONG).show();
                                            new CountDownTimer(1000, 100) {
                                                @Override public void onTick(long ms) {}
                                                @Override public void onFinish() {
                                                    iv.setImageResource(roomGateArrayList.get(position).isListening
                                                            ? R.drawable.gate_clased_green : R.drawable.gate_clased_gray);
                                                }
                                            }.start();
                                        });
                                    }
                                } catch (IOException e) {
                                    runOnUiThread(() -> Toast.makeText(GateActivity.this, "Network error", Toast.LENGTH_SHORT).show());
                                }
                            }).start();
                        }
                    } else {
                        if (ActivityCompat.checkSelfPermission(GateActivity.this, Manifest.permission.BLUETOOTH_CONNECT) != PackageManager.PERMISSION_GRANTED) {
                            requestMultiplePermissions.launch(new String[]{Manifest.permission.BLUETOOTH_SCAN, Manifest.permission.BLUETOOTH_CONNECT,
                                    Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.READ_CONTACTS, Manifest.permission.BLUETOOTH_ADMIN
                            });
                        }

                        // NEW FEATURE: For GROUP gates, find the closest child automatically
                        String targetDeviceId = findClosestChildGate(position);
                        if (targetDeviceId == null) {
                            // Fallback to original behavior if no close child found
                            targetDeviceId = getBLEDeviceId(position);
                        } else {
                            Toast.makeText(GateActivity.this, "פותח שער קרוב: " + targetDeviceId, Toast.LENGTH_SHORT).show();
                        }

                        final String finalDeviceId = targetDeviceId;
                        findDeviceByIdWithPermissions(finalDeviceId, device2 -> {
                            if (device2 != null) {
                                tryConnectToDevice(device2, view);
                            } else {
                                Toast.makeText(GateActivity.this, "BLE device is out of range or permission denied", Toast.LENGTH_LONG).show();
                            }
                        });

                    }

                }
            }
        };
    }

    public boolean isDeviceIdExist(String deviceId, ArrayList<Gate.children> children){
        for(Gate.children tmpChildren: children){
            if(tmpChildren.getDevice_id().equals(deviceId)){
                return true;
            }
        }
        return false;
    }

    /**
     * FIX: Get the actual BLE device ID (child) instead of the group ID
     */
    private String getBLEDeviceId(int position) {
        // For BLE gates with children, use the first child's device ID
        if (gateList.get(position).children != null && !gateList.get(position).children.isEmpty()) {
            String childId = gateList.get(position).children.get(0).getDevice_id();
            return childId;
        }
        // Fallback to group ID if no children
        return roomGateArrayList.get(position).deviceId;
    }

    /**
     * Sets the gate information in the gateArrayList.
     *
     * @param gates The list of gates to be added to the gateArrayList.
     */
    private void setGateInfo(List<Gate> gates) {
        gateArrayList = new ArrayList<>();
        for (Gate tempGate : gates) {
            gateArrayList.add(tempGate);
        }
    }

    /**
     * NEW: Sorts gates list so GROUP gates (with children) appear first
     *
     * @param gates The list of gates to sort
     */
    private void sortGatesByType(List<Gate> gates) {
        if (gates == null || gates.isEmpty()) {
            return;
        }

        Collections.sort(gates, (gate1, gate2) -> {
            boolean gate1IsGroup = gate1.children != null && !gate1.children.isEmpty();
            boolean gate2IsGroup = gate2.children != null && !gate2.children.isEmpty();

            // GROUP gates come first (return -1 means gate1 comes before gate2)
            if (gate1IsGroup && !gate2IsGroup) {
                return -1;  // gate1 (GROUP) comes first
            } else if (!gate1IsGroup && gate2IsGroup) {
                return 1;   // gate2 (GROUP) comes first
            } else {
                return 0;   // Keep original order if both are same type
            }
        });
    }

    /**
     * Handles button click event for RecyclerView items. Currently not implemented.
     *
     * @param position The position of the clicked item in the RecyclerView.
     */
    @Override
    public void onButtonClick(int position) {
        // Not implemented
    }

    /**
     * Handles item click event for RecyclerView items.
     * Opens the gate or connects to the device based on gate properties.
     *
     * @param position The position of the clicked item in the RecyclerView.
     * @param view     The view that was clicked.
     */
    @Override
    public void onItemClick(int position, View view) {
        GateActivity.this.view = view;
        ImageView imageView;

        // FIX: Use gateDBList instead of roomGateArrayList (consistent with onButtonClick)
        GateDB tmpGate = roomGateArrayList.get(position);
        currentPosition = position;
        deviceId = tmpGate.deviceId;

        // PRIORITY 1: Handle RC (Remote Control) gates
        String deviceType = tmpGate.deviceType;
        String deviceTypeNew = tmpGate.deviceTypeNew;

        // DEBUG: Always log these values when clicking

        boolean isRCGate = (deviceType != null && deviceType.equalsIgnoreCase("rc"))
                || (deviceTypeNew != null && deviceTypeNew.equalsIgnoreCase("rc"));


        if (isRCGate) {
            Integer cachedRssi = gateRssiCache.get(position);

            if (cachedRssi != null) {
                // Has RSSI - open RemoteControlActivity
                try {
                    Intent intent = new Intent(GateActivity.this, RemoteControlActivity.class);
                    intent.putExtra("gate_id", tmpGate.id);
                    intent.putExtra("gate_name", tmpGate.name);
                    intent.putExtra("device_id", tmpGate.deviceId);
                    startActivity(intent);
                } catch (Exception e) {
                    Toast.makeText(this, "RemoteControlActivity not found", Toast.LENGTH_LONG).show();
                }
            } else {
                // No RSSI - show message
                Toast.makeText(this, "Remote control is not connected", Toast.LENGTH_LONG).show();
            }
            return;  // Exit - don't process regular gate logic
        }


        int[] binaryDeviceHw = convertDecimal(Integer.parseInt(tmpGate.deviceHw));
        int[] binaryType = convertDecimal(tmpGate.userTypeNew);

        // NEW: Check if this is a BLE gate and if scanning is disabled
        // A gate is BLE if it will call tryConnectToDevice (not openGate API)
        // This happens when: hasLimits=true AND NOT (binaryType[1]==1 AND binaryDeviceHw[1]==1)
        // OR when: hasLimits=false AND NOT (binaryType[1]==1 AND binaryDeviceHw[1]==1)

        boolean willUseBLE = false;

        if (tmpGate.hasLimits.equals("true")) {
            // Has limits
            if (!(binaryType[1] == 1 && binaryDeviceHw[1] == 1)) {
                // NOT the condition for openGate API → will use BLE
                willUseBLE = true;
            }
        } else {
            // No limits
            if (!(binaryType[1] == 1 && binaryDeviceHw[1] == 1)) {
                // NOT the condition for openGate API → will use BLE
                willUseBLE = true;
            }
        }

        if (willUseBLE && !isBLEScanningEnabled) {
            Toast.makeText(this, "Please enable BLE scanning to open this gate", Toast.LENGTH_LONG).show();
            return;  // Don't allow opening BLE gates when scanning is disabled
        }

        EasyGateAPI easyGate = ServerRequest.Request.retrofit.create(EasyGateAPI.class);
        if (tmpGate.hasLimits.equals("true")) {
            if (binaryType[1] == 1 && binaryDeviceHw[1] == 1) {
                if(!roomGateArrayList.get(position).isListening){
                    Toast.makeText(GateActivity.this, "device is not connected", Toast.LENGTH_LONG).show();
                }else{
                    new Thread(() -> {
                        try {
                            GateActivity.this.userCanOpenGate = easyGate.userCanOpenGate(tmpGate.id).execute().body();
                            retrofit2.Response<Relay> openResp = easyGate.openGate(tmpGate.deviceId).execute();
                            if (openResp.code() == 200) {
                                runOnUiThread(() -> {
                                    ImageView iv = view.findViewById(R.id.gateImg);
                                    iv.setImageResource(R.drawable.gate_open);
                                    Toast.makeText(GateActivity.this, "Gate opened", Toast.LENGTH_LONG).show();
                                    new CountDownTimer(1000, 100) {
                                        @Override public void onTick(long ms) {}
                                        @Override public void onFinish() {
                                            iv.setImageResource(roomGateArrayList.get(position).isListening
                                                    ? R.drawable.gate_clased_green : R.drawable.gate_clased_gray);
                                        }
                                    }.start();
                                });
                            }
                        } catch (IOException e) {
                            runOnUiThread(() -> Toast.makeText(GateActivity.this, "Network error", Toast.LENGTH_SHORT).show());
                        }
                    }).start();
                }
            } else {
                if (ActivityCompat.checkSelfPermission(GateActivity.this, Manifest.permission.BLUETOOTH_CONNECT) != PackageManager.PERMISSION_GRANTED) {
                    requestMultiplePermissions.launch(new String[]{Manifest.permission.BLUETOOTH_SCAN, Manifest.permission.BLUETOOTH_CONNECT,
                            Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.READ_CONTACTS, Manifest.permission.BLUETOOTH_ADMIN
                    });
                }

                // NEW FEATURE: For GROUP gates, find the closest child automatically
                String targetDeviceId = findClosestChildGate(position);
                if (targetDeviceId == null) {
                    // Fallback to original behavior if no close child found
                    targetDeviceId = getBLEDeviceId(position);
                } else {
                    Toast.makeText(GateActivity.this, "פותח שער קרוב: " + targetDeviceId, Toast.LENGTH_SHORT).show();
                }

                final String finalDeviceId = targetDeviceId;
                findDeviceByIdWithPermissions(finalDeviceId, device2 -> {
                    if (device2 != null) {
                        tryConnectToDevice(device2, view);
                    } else {
                        Toast.makeText(GateActivity.this, "BLE device is out of range or permission denied", Toast.LENGTH_LONG).show();
                    }
                });

            }

        } else {
            if (binaryType[1] == 1 && binaryDeviceHw[1] == 1) {
                if(!roomGateArrayList.get(position).isListening){
                    Toast.makeText(GateActivity.this, "device is not connected", Toast.LENGTH_LONG).show();
                }else {
                    new Thread(() -> {
                        try {
                            retrofit2.Response<Relay> openResp = easyGate.openGate(tmpGate.deviceId).execute();
                            if (openResp.code() == 200) {
                                runOnUiThread(() -> {
                                    ImageView iv = view.findViewById(R.id.gateImg);
                                    iv.setImageResource(R.drawable.gate_open);
                                    Toast.makeText(GateActivity.this, "Gate opened", Toast.LENGTH_LONG).show();
                                    new CountDownTimer(1000, 100) {
                                        @Override public void onTick(long ms) {}
                                        @Override public void onFinish() {
                                            iv.setImageResource(roomGateArrayList.get(position).isListening
                                                    ? R.drawable.gate_clased_green : R.drawable.gate_clased_gray);
                                        }
                                    }.start();
                                });
                            }
                        } catch (IOException e) {
                            runOnUiThread(() -> Toast.makeText(GateActivity.this, "Network error", Toast.LENGTH_SHORT).show());
                        }
                    }).start();
                }
            } else {
                if(!roomGateArrayList.get(position).isListening){
                    Toast.makeText(GateActivity.this, "device is not connected", Toast.LENGTH_LONG).show();
                }
                else {
                    if (ActivityCompat.checkSelfPermission(GateActivity.this, Manifest.permission.BLUETOOTH_CONNECT) != PackageManager.PERMISSION_GRANTED) {
                        requestMultiplePermissions.launch(new String[]{Manifest.permission.BLUETOOTH_SCAN, Manifest.permission.BLUETOOTH_CONNECT,
                                Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.READ_CONTACTS, Manifest.permission.BLUETOOTH_ADMIN
                        });
                    }

                    // NEW FEATURE: For GROUP gates, find the closest child automatically
                    String targetDeviceId = findClosestChildGate(position);
                    if (targetDeviceId == null) {
                        // Fallback to original behavior if no close child found
                        targetDeviceId = getBLEDeviceId(position);
                    } else {
                        Toast.makeText(GateActivity.this, "פותח שער קרוב: " + targetDeviceId, Toast.LENGTH_SHORT).show();
                    }

                    final String finalDeviceId = targetDeviceId;
                    findDeviceByIdWithPermissions(finalDeviceId, device2 -> {
                        if (device2 != null) {
                            tryConnectToDevice(device2, view);
                        } else {
                            Toast.makeText(GateActivity.this, "BLE device is out of range or permission denied", Toast.LENGTH_LONG).show();
                        }
                    });
                }
            }
        }
    }



    /**
     * Creates options menu for the activity.
     *
     * @param menu The options menu.
     * @return true if the menu is created successfully, false otherwise.
     */
    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        // FIX: Save menu reference so updateBluetoothMenuItem can access it
        this.menu = menu;
        getMenuInflater().inflate(R.menu.menu, menu);
        // Set icon based on isBLEScanningEnabled (not device Bluetooth state)
        MenuItem bluetoothItem = menu.findItem(R.id.bluetooth);
        if (bluetoothItem != null) {
            if (isBLEScanningEnabled) {
                bluetoothItem.setIcon(R.drawable.ble_light_blue);
            } else {
                bluetoothItem.setIcon(R.drawable.baseline_bluetooth_disabled_24);
            }
        }

        if (!hasOverrideGroup()) {
            menu.findItem(R.id.emergency).setVisible(false);
        }
        return super.onCreateOptionsMenu(menu);
    }

    private final BroadcastReceiver bluetoothReceiver = new BroadcastReceiver() {
        @Override
        public void onReceive(Context context, Intent intent) {
            if (BluetoothAdapter.ACTION_STATE_CHANGED.equals(intent.getAction())) {
                int state = intent.getIntExtra(BluetoothAdapter.EXTRA_STATE, BluetoothAdapter.ERROR);
                String stateName;
                switch (state) {
                    case BluetoothAdapter.STATE_OFF:
                        stateName = "STATE_OFF";
                        break;
                    case BluetoothAdapter.STATE_TURNING_ON:
                        stateName = "STATE_TURNING_ON";
                        break;
                    case BluetoothAdapter.STATE_ON:
                        stateName = "STATE_ON";
                        break;
                    case BluetoothAdapter.STATE_TURNING_OFF:
                        stateName = "STATE_TURNING_OFF";
                        break;
                    default:
                        stateName = "UNKNOWN (" + state + ")";
                }
                updateBluetoothMenuItem(state);
            }
        }
    };

    private void updateBluetoothMenuItem(int state) {
        if (menu == null) {
            return;
        }

        MenuItem bluetoothMenuItem = menu.findItem(R.id.bluetooth);
        if (bluetoothMenuItem == null) {
            return;
        }

        // FIX: Only update the icon based on state, don't call enable()/disable()
        // The enable/disable is already called from onOptionsItemSelected
        if (state == BluetoothAdapter.STATE_ON || state == BluetoothAdapter.STATE_TURNING_ON) {
            bluetoothMenuItem.setIcon(R.drawable.ble_light_blue);
        } else if (state == BluetoothAdapter.STATE_OFF || state == BluetoothAdapter.STATE_TURNING_OFF) {
            bluetoothMenuItem.setIcon(R.drawable.baseline_bluetooth_disabled_24);
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        IntentFilter filter = new IntentFilter(BluetoothAdapter.ACTION_STATE_CHANGED);
        registerReceiver(bluetoothReceiver, filter);
        // NOTE: Icon reflects app scanning state (isBLEScanningEnabled), not device Bluetooth state
        // So we don't change the icon here based on bluetoothAdapter.isEnabled()
        // CRITICAL FIX: Start BLE scanning when activity resumes (only if enabled in app)
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.BLUETOOTH_SCAN) == PackageManager.PERMISSION_GRANTED) {
            startScan();  // This will check isBLEScanningEnabled internally
        } else {
        }
        iconUpdateHandler.postDelayed(iconUpdateRunnable, 500);  // Start after 0.5 seconds (faster on app open!)

        // Connect WebSocket
        if (webSocketManager != null) {
            webSocketManager.connect();
        }
    }

    @Override
    protected void onPause() {
        super.onPause();
        unregisterReceiver(bluetoothReceiver);
        stopScan();
        iconUpdateHandler.removeCallbacks(iconUpdateRunnable);

        // Disconnect WebSocket
        if (webSocketManager != null) {
            webSocketManager.disconnect();
        }
    }


    /**
     * Handles item selection in the options menu.
     *
     * @param item The selected menu item.
     * @return true if the item selection is handled successfully, false otherwise.
     */
    @Override
    public boolean onOptionsItemSelected(@NonNull MenuItem item) {
        if (item.getItemId() == R.id.bluetooth) {
            if (bluetoothAdapter == null) {
                Toast.makeText(this, "Bluetooth adapter not available", Toast.LENGTH_SHORT).show();
                return super.onOptionsItemSelected(item);
            }

            // Check if device Bluetooth is enabled
            if (!bluetoothAdapter.isEnabled()) {
                Toast.makeText(this, "Please enable Bluetooth on your device", Toast.LENGTH_LONG).show();

                Intent enableBtIntent = new Intent(BluetoothAdapter.ACTION_REQUEST_ENABLE);
                requestBluetooth.launch(enableBtIntent);
                return super.onOptionsItemSelected(item);
            }

            // Toggle BLE scanning in the app
            isBLEScanningEnabled = !isBLEScanningEnabled;

            if (isBLEScanningEnabled) {
                // Enable BLE scanning in app
                item.setIcon(R.drawable.ble_light_blue);
                Toast.makeText(this, "BLE scanning enabled", Toast.LENGTH_SHORT).show();
                // Start scanning
                if (ContextCompat.checkSelfPermission(this, Manifest.permission.BLUETOOTH_SCAN) == PackageManager.PERMISSION_GRANTED) {
                    startScan();
                }
            } else {
                // Disable BLE scanning in app
                item.setIcon(R.drawable.baseline_bluetooth_disabled_24);
                Toast.makeText(this, "BLE scanning disabled", Toast.LENGTH_SHORT).show();

                // Stop scanning
                stopScan();

                // FIX: Update all gate icons to show they're unavailable
                updateAllGateIcons();
            }
        }
        if (item.getItemId() == R.id.emergency) {
            Intent intent = new Intent(getApplicationContext(), SetAllGatesActivity.class);
            startActivity(intent);
        }
        return super.onOptionsItemSelected(item);
    }

    private final ActivityResultLauncher<String[]> requestMultiplePermissions = registerForActivityResult(
            new ActivityResultContracts.RequestMultiplePermissions(),
            permissions -> {
                boolean granted = true;
                for (Boolean b : permissions.values()) {
                    if (!b) {
                        granted = false;
                        break;
                    }
                }
                if (granted) {
                    startScan();
                } else {
                    Toast.makeText(this, "Permissions denied", Toast.LENGTH_SHORT).show();
                }
            }
    );

    /**
     * Starts Bluetooth scan with specified filters and settings.
     * Checks for necessary permissions and starts the scan if granted.
     */
    private void startScan() {

        if (!isBLEScanningEnabled) {
            return;
        }

        // בדיקת הרשאות נדרשות
        List<String> neededPermissions = new ArrayList<>();

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) { // Android 12 ומעלה
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.BLUETOOTH_SCAN) != PackageManager.PERMISSION_GRANTED) {
                neededPermissions.add(Manifest.permission.BLUETOOTH_SCAN);
            }
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.BLUETOOTH_CONNECT) != PackageManager.PERMISSION_GRANTED) {
                neededPermissions.add(Manifest.permission.BLUETOOTH_CONNECT);
            }
        }

        if (ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
            neededPermissions.add(Manifest.permission.ACCESS_FINE_LOCATION);
        }

        if (!neededPermissions.isEmpty()) {
            requestMultiplePermissions.launch(neededPermissions.toArray(new String[0]));
            return;
        }

        // FIX: Check if Bluetooth is enabled BEFORE trying to scan
        // Don't auto-request enable - just skip scanning silently
        if (bluetoothAdapter == null) {
            return;
        }

        if (!bluetoothAdapter.isEnabled()) {
            // Don't show dialog here - user can enable via menu button
            return;
        }

        bluetoothLeScanner = bluetoothAdapter.getBluetoothLeScanner();
        if (bluetoothLeScanner == null) {
            Toast.makeText(this, "Bluetooth LE Scanner not available", Toast.LENGTH_SHORT).show();
            return;
        }

        ScanSettings settings = new ScanSettings.Builder()
                .setScanMode(ScanSettings.SCAN_MODE_LOW_LATENCY)  // Fastest scan mode
                .setReportDelay(0)  // Report immediately (no batching)
                .setCallbackType(ScanSettings.CALLBACK_TYPE_ALL_MATCHES)  // Get all results
                .build();

        // CRITICAL FIX: Clear all caches to prevent stale RSSI data
        foundDevices.clear();
        deviceRssiMap.clear();
        deviceLastSeenMap.clear();
        gateRssiCache.clear();

        // Scan without OS-level UUID filter - manual filtering done in onScanResult
        bluetoothLeScanner.startScan(null, settings, scanCallback);

    }

    private void stopScan() {
        // בדיקה שהרשאת SCAN קיימת (רק מ-API 31 ומעלה נדרשת הרשאה זו)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.BLUETOOTH_SCAN)
                    != PackageManager.PERMISSION_GRANTED) {
                return;
            }
        }

        if (bluetoothLeScanner != null) {
            bluetoothLeScanner.stopScan(scanCallback);
        }
    }

    /**
     * NEW FEATURE: Updates all gate icons based on current RSSI values
     * This should be called after the RecyclerView is populated and whenever we want to refresh all icons
     */
    private void updateAllGateIcons() {
        long currentTime = System.currentTimeMillis();
        List<Integer> keysToRemove = new ArrayList<>();

        for (Map.Entry<Integer, Long> entry : rssiLastUpdateTime.entrySet()) {
            long age = currentTime - entry.getValue();
            if (age > RSSI_TIMEOUT) {
                keysToRemove.add(entry.getKey());
            }
        }

        for (Integer key : keysToRemove) {
            gateRssiCache.remove(key);
            rssiLastUpdateTime.remove(key);
            gateNameCache.remove(key);
        }

        // Remove devices from deviceLastSeenMap/deviceRssiMap/foundDevices that haven't been
        // seen for longer than RSSI_TIMEOUT (yellow window expired).
        deviceLastSeenMap.entrySet().removeIf(e -> currentTime - e.getValue() > RSSI_TIMEOUT);
        deviceRssiMap.keySet().retainAll(deviceLastSeenMap.keySet());
        foundDevices.values().removeIf(d -> !deviceLastSeenMap.containsKey(d.getAddress()));

        if (recyclerView == null) {
            return;
        }
        if (roomGateArrayList == null) {
            return;
        }
        if (gateList == null) {
            return;
        }

        // NEW: If BLE scanning is disabled in app, show all BLE gates as unavailable (gray)
        if (!isBLEScanningEnabled) {

            for (int i = 0; i < roomGateArrayList.size(); i++) {
                GateDB currentGate = roomGateArrayList.get(i);

                if (i >= gateList.size()) {
                    continue;
                }

                // FIX: Only use hasChildren (GROUP gates) for reliable BLE detection
                // Don't use deviceId alone - non-BLE gates can also have deviceId!
                boolean hasChildren = gateList.get(i).children != null && !gateList.get(i).children.isEmpty();

                if (!hasChildren) {
                    // Not a GROUP gate - might be BLE or non-BLE
                    // Check if it's actually in our BLE scan results
                    String deviceId = currentGate.deviceId;
                    if (deviceId == null || deviceId.isEmpty()) {
                        continue;  // Not BLE
                    }

                    BluetoothDevice device = getDeviceById(deviceId);
                    if (device == null) {
                        continue;  // Not a BLE gate (or not in range)
                    }
                }
                // Clear cache for this gate
                gateRssiCache.remove(i);
                gateNameCache.remove(i);

                final int position = i;
                runOnUiThread(() -> {
                    RecyclerView.ViewHolder viewHolder = recyclerView.findViewHolderForAdapterPosition(position);
                    if (viewHolder == null || viewHolder.itemView == null) {
                        return;
                    }

                    ImageView gateImg = viewHolder.itemView.findViewById(R.id.gateImg);
                    if (gateImg != null) {
                        gateImg.setBackground(null);
                        gateImg.setImageResource(R.drawable.gate_clased_gray);
                    }

                    TextView rssiTxt = viewHolder.itemView.findViewById(R.id.rssiTxt);
                    if (rssiTxt != null) {
                        rssiTxt.setVisibility(View.GONE);
                    }
                });
            }
            return;
        }
        // FIX: Update data model first, then notify adapter
        for (int i = 0; i < roomGateArrayList.size(); i++) {
            if (i >= gateList.size()) {
                continue;
            }

            // NEW: Handle both GROUP gates (with children) and single BLE gates (without children)
            boolean hasChildren = gateList.get(i).children != null && !gateList.get(i).children.isEmpty();
            int strongestRssi = Integer.MIN_VALUE;
            String strongestChildId = null;
            String strongestChildName = null;  // NEW: Track the name too!

            long now = System.currentTimeMillis();
            if (hasChildren) {
                // Find the strongest *fresh* RSSI among all children
                for (Gate.children child : gateList.get(i).children) {
                    String childDeviceId = child.getDevice_id();
                    if (childDeviceId == null || childDeviceId.isEmpty()) continue;

                    BluetoothDevice childDevice = getDeviceById(childDeviceId);
                    if (childDevice == null) continue;

                    String addr = childDevice.getAddress();
                    Long lastSeen = deviceLastSeenMap.get(addr);
                    if (lastSeen == null || now - lastSeen > DEVICE_FRESH_TIMEOUT) continue;

                    Integer rssi = deviceRssiMap.get(addr);
                    if (rssi == null) continue;

                    if (rssi > strongestRssi) {
                        strongestRssi = rssi;
                        strongestChildId = childDeviceId;
                        strongestChildName = child.getName();
                    }
                }
            } else {
                // Single BLE gate (no children)
                String deviceId = roomGateArrayList.get(i).deviceId;
                if (deviceId != null && !deviceId.isEmpty()) {
                    BluetoothDevice device = getDeviceById(deviceId);
                    if (device != null) {
                        String addr = device.getAddress();
                        Long lastSeen = deviceLastSeenMap.get(addr);
                        if (lastSeen != null && now - lastSeen <= DEVICE_FRESH_TIMEOUT) {
                            Integer rssi = deviceRssiMap.get(addr);
                            if (rssi != null) {
                                strongestRssi = rssi;
                                strongestChildId = deviceId;
                                strongestChildName = null;
                            }
                        }
                    }
                }
            }
            // Fresh RSSI found - update cache and timestamp
            if (strongestRssi != Integer.MIN_VALUE) {
                gateRssiCache.put(i, strongestRssi);
                gateNameCache.put(i, strongestChildName);
                rssiLastUpdateTime.put(i, System.currentTimeMillis());
            }
            // No fresh RSSI - keep cache as-is so yellow/gray logic can use the last known timestamp

            // FIX: Store the RSSI data in the model instead of updating UI directly
            // This way, when RecyclerView recycles views, onBindViewHolder will use the correct data
            GateDB currentGate = roomGateArrayList.get(i);

            String deviceType = currentGate.deviceType;
            String deviceTypeNew = currentGate.deviceTypeNew;
            boolean isRCGate = (deviceType != null && deviceType.equalsIgnoreCase("rc"))
                    || (deviceTypeNew != null && deviceTypeNew.equalsIgnoreCase("rc"));

            if (isRCGate) {
                // RC gate: update arrow icon and RSSI text directly on the visible view
                final int rcPosition = i;
                final int rcRssi = strongestRssi;
                runOnUiThread(() -> {
                    RecyclerView.ViewHolder vh = recyclerView.findViewHolderForAdapterPosition(rcPosition);
                    if (vh == null || vh.itemView == null) return;

                    ImageView gateImg = vh.itemView.findViewById(R.id.gateImg);
                    TextView rssiTxt = vh.itemView.findViewById(R.id.rssiTxt);

                    if (gateImg != null) {
                        gateImg.setBackground(null);
                        if (rcRssi != Integer.MIN_VALUE) {
                            gateImg.setImageResource(R.drawable.up_and_down_arrows_green);
                        } else {
                            Integer cached = gateRssiCache.get(rcPosition);
                            gateImg.setImageResource(cached != null
                                    ? R.drawable.up_and_down_arrows_green
                                    : R.drawable.up_and_down_arrows_grey);
                        }
                    }

                    if (rssiTxt != null) {
                        Integer displayRssi;
                        if (rcRssi != Integer.MIN_VALUE) {
                            displayRssi = rcRssi;
                        } else {
                            displayRssi = gateRssiCache.get(rcPosition);
                        }
                        if (displayRssi != null) {
                            rssiTxt.setText(displayRssi + " dBm");
                            rssiTxt.setVisibility(View.VISIBLE);
                        } else {
                            rssiTxt.setVisibility(View.GONE);
                        }
                    }
                });
                continue;
            }

            // FIX: Check if this is a BLE gate before updating UI
            // Non-BLE gates should NOT be touched by this function - they use listening cache instead

            // Use hasChildren as primary indicator for GROUP (BLE) gates
            boolean isBLEGate = hasChildren;

            // If not a GROUP, check if it's a single BLE gate (deviceId found in scan)
            if (!isBLEGate && strongestChildId != null) {
                isBLEGate = true;
            }

            // Skip non-BLE gates entirely
            if (!isBLEGate) {
                continue;
            }

            // Store RSSI in a field we can use later (we'll add these fields to GateDB or use a Map)
            // For now, we'll update the view only if it's currently visible
            final int position = i;
            final int finalStrongestRssi = strongestRssi;
            final String finalStrongestChildName = strongestChildName;

            // Determine yellow/gray BEFORE entering runOnUiThread
            Long lastSeen = rssiLastUpdateTime.get(i);
            long ageMs = (lastSeen != null) ? (System.currentTimeMillis() - lastSeen) : Long.MAX_VALUE;
            final boolean inYellowWindow = (lastSeen != null) && (ageMs <= RSSI_TIMEOUT);
            final Integer cachedRssiForDisplay = gateRssiCache.get(i);

            runOnUiThread(() -> {
                RecyclerView.ViewHolder viewHolder = recyclerView.findViewHolderForAdapterPosition(position);
                if (viewHolder == null || viewHolder.itemView == null) return;

                ImageView gateImg = viewHolder.itemView.findViewById(R.id.gateImg);
                if (gateImg == null) return;

                gateImg.setBackground(null);

                int iconResource;
                if (finalStrongestRssi != Integer.MIN_VALUE) {
                    // Fresh RSSI this cycle → GREEN
                    iconResource = R.drawable.gate_clased_green;
                } else if (inYellowWindow) {
                    // Signal lost but within 10s timeout → YELLOW
                    iconResource = R.drawable.gate_clased_idle;
                } else {
                    // No signal for over 10s or never had signal → GRAY
                    iconResource = R.drawable.gate_clased_gray;
                }

                gateImg.setImageResource(iconResource);

                // Update RSSI text display
                TextView rssiTxt = viewHolder.itemView.findViewById(R.id.rssiTxt);
                TextView childNameTxt = viewHolder.itemView.findViewById(R.id.childNameTxt);

                // Use fresh RSSI or last cached value (during yellow window)
                // NOTE: cast to Integer to prevent unboxing NPE in ternary operator
                Integer displayRssi;
                if (finalStrongestRssi != Integer.MIN_VALUE) {
                    displayRssi = finalStrongestRssi;
                } else if (inYellowWindow && cachedRssiForDisplay != null) {
                    displayRssi = cachedRssiForDisplay;
                } else {
                    displayRssi = null;
                }

                if (rssiTxt != null) {
                    if (displayRssi != null) {
                        // Show RSSI value (fresh or last cached)
                        String rssiText = displayRssi + " dBm";
                        rssiTxt.setText(rssiText);

                        // Add antenna icon to the left of the RSSI
                        Drawable antennaIcon = getResources().getDrawable(R.drawable.ic_signal_cellular_alt, null);
                        if (antennaIcon != null) {
                            // Set icon size - 16dp
                            int iconSize = (int) (16 * getResources().getDisplayMetrics().density);
                            antennaIcon.setBounds(0, 0, iconSize, iconSize);

                            rssiTxt.setCompoundDrawables(
                                    antennaIcon, // left icon
                                    null,        // top
                                    null,        // right
                                    null         // bottom
                            );
                            rssiTxt.setCompoundDrawablePadding((int) (4 * getResources().getDisplayMetrics().density)); // 4dp padding
                        }

                        rssiTxt.setVisibility(View.VISIBLE);

                        // Show child name only for GROUP gates
                        if (childNameTxt != null) {
                            if (finalStrongestChildName != null && !finalStrongestChildName.isEmpty()) {
                                // GROUP gate - show child name
                                childNameTxt.setText(finalStrongestChildName);
                                childNameTxt.setVisibility(View.VISIBLE);
                            } else {
                                // Single BLE gate - hide child name
                                childNameTxt.setVisibility(View.GONE);
                            }
                        }
                    } else {
                        // No signal and timeout expired → hide RSSI display
                        rssiTxt.setVisibility(View.GONE);
                        if (childNameTxt != null) {
                            childNameTxt.setVisibility(View.GONE);
                        }
                    }
                }
            });
        }
    }

    // ScanCallback to handle the scan results
    private final ScanCallback scanCallback = new ScanCallback() {
        @Override
        public void onScanResult(int callbackType, ScanResult result) {
            if (ContextCompat.checkSelfPermission(GateActivity.this, Manifest.permission.BLUETOOTH_SCAN) != PackageManager.PERMISSION_GRANTED) {
                ActivityCompat.requestPermissions(GateActivity.this,
                        new String[]{Manifest.permission.BLUETOOTH_SCAN},
                        REQUEST_ENABLE_BT);
                return;
            }

            BluetoothDevice device = result.getDevice();
            if (device == null) return;

            // Filter: only process EasyGate devices identified by name prefix "cr"
            String deviceName = device.getName();
            if (deviceName == null || !deviceName.toLowerCase().startsWith("cr")) return;

            int rssi = result.getRssi();
            String deviceAddress = device.getAddress();

            // Track device for later lookup (keyed by lowercase name for O(1) lookup)
            foundDevices.put(deviceName.toLowerCase(), device);

            // Update RSSI map and last-seen timestamp
            deviceRssiMap.put(deviceAddress, rssi);
            deviceLastSeenMap.put(deviceAddress, System.currentTimeMillis());

            // Icon update is handled by iconUpdateHandler running every 500ms
        }


        @Override
        public void onScanFailed(int errorCode) {
            if (ContextCompat.checkSelfPermission(GateActivity.this, Manifest.permission.BLUETOOTH_SCAN)
                    != PackageManager.PERMISSION_GRANTED) {
                return;
            }
            if (errorCode == SCAN_FAILED_APPLICATION_REGISTRATION_FAILED) {
                // Android throttles scanning if startScan() is called too frequently.
                // Wait 35 seconds before retrying to clear the throttle window.
                iconUpdateHandler.postDelayed(() -> {
                    if (isBLEScanningEnabled) startScan();
                }, 35000);
            }
        }
    };

    private boolean checkBluetoothEnabledBeforeAction() {
        if (bluetoothAdapter == null || !bluetoothAdapter.isEnabled()) {
            Toast.makeText(this, "יש להפעיל את ה-Bluetooth במכשיר על מנת לפתוח את השער", Toast.LENGTH_LONG).show();
            return false;
        }
        return true;
    }

    private void tryConnectToDevice(BluetoothDevice device, @Nullable View view) {
        if (!checkBluetoothEnabledBeforeAction()) {
            return; // אם Bluetooth לא פעיל – לא ממשיכים
        }

        // NEW: Check if BLE scanning is enabled in the app
        if (!isBLEScanningEnabled) {
            Toast.makeText(this, "Please enable BLE scanning to open this gate", Toast.LENGTH_LONG).show();
            return;
        }

        connectToDevice(device);
    }



    /**
     * Connects to a Bluetooth device.
     *
     * @param device The Bluetooth device to connect to.
     */
    private void connectToDevice(BluetoothDevice device) {
        if (device == null) {
            Toast.makeText(this, "שגיאה: מכשיר לא נמצא", Toast.LENGTH_SHORT).show();
            return;
        }

        // בדיקת הרשאות
        if (ActivityCompat.checkSelfPermission(this, Manifest.permission.BLUETOOTH_CONNECT) != PackageManager.PERMISSION_GRANTED) {
            requestMultiplePermissions.launch(new String[]{
                    Manifest.permission.BLUETOOTH_SCAN,
                    Manifest.permission.BLUETOOTH_CONNECT
            });
            return;
        }

        // סגירת חיבור קודם אם קיים
        if (bluetoothGatt != null) {
            bluetoothGatt.close();
            bluetoothGatt = null;
        }
        connectedDevice = device;
        bluetoothGatt = device.connectGatt(this, false, gattCallback);
    }



    // GATT Callback to handle GATT events
    private final BluetoothGattCallback gattCallback = new BluetoothGattCallback() {
        @Override
        public void onConnectionStateChange(BluetoothGatt gatt, int status, int newState) {
            super.onConnectionStateChange(gatt, status, newState);

            if (status == BluetoothGatt.GATT_SUCCESS) {
                if (newState == BluetoothProfile.STATE_CONNECTED) {
                    runOnUiThread(() -> Toast.makeText(GateActivity.this, "מחובר למכשיר", Toast.LENGTH_SHORT).show());

                    // בדיקת הרשאות לפני קריאה ל discoverServices
                    if (ActivityCompat.checkSelfPermission(GateActivity.this, Manifest.permission.BLUETOOTH_CONNECT) == PackageManager.PERMISSION_GRANTED) {
                        gatt.discoverServices();
                    } else {
                        runOnUiThread(() -> Toast.makeText(GateActivity.this, "אין הרשאת BLUETOOTH_CONNECT", Toast.LENGTH_SHORT).show());
                        closeGattConnection();
                    }
                } else if (newState == BluetoothProfile.STATE_DISCONNECTED) {
                    runOnUiThread(() -> Toast.makeText(GateActivity.this, "נותקת מהמכשיר", Toast.LENGTH_SHORT).show());
                    closeGattConnection();
                }
            } else {
                runOnUiThread(() -> Toast.makeText(GateActivity.this, "שגיאה בחיבור: " + status, Toast.LENGTH_SHORT).show());
                closeGattConnection();
            }
        }


        @Override
        public void onServicesDiscovered(BluetoothGatt gatt, int status) {
            if (status == BluetoothGatt.GATT_SUCCESS) {
                BluetoothGattService service = gatt.getService(SERVICE_UUID);
                if (service != null) {
                    BluetoothGattCharacteristic foundCharacteristic = service.getCharacteristic(CHARACTERISTIC_UUID);
                    if (foundCharacteristic != null) {
                        GateActivity.this.characteristic = foundCharacteristic;
                        String openGateCommand = openBLEGateCommand();
                        sendData(openGateCommand);

                    } else {
                        closeGattConnection();
                    }
                } else {
                    closeGattConnection();
                }
            } else {
                closeGattConnection();
            }
        }


        @Override
        public void onCharacteristicWrite(BluetoothGatt gatt, BluetoothGattCharacteristic characteristic, int status) {
            super.onCharacteristicWrite(gatt, characteristic, status);

            if (status == BluetoothGatt.GATT_SUCCESS) {
                // FIX: Check if there are more chunks to send
                if (commandData != null && currentOffset < commandData.length) {
                    sendNextChunk();
                } else {
                    runOnUiThread(() -> {
                        Toast.makeText(GateActivity.this, "השער נפתח בהצלחה", Toast.LENGTH_SHORT).show();

                        if (view != null) {
                            ImageView gateImg = view.findViewById(R.id.gateImg);
                            gateImg.setImageResource(R.drawable.gate_open);

                            new CountDownTimer(3000, 100) {
                                @Override
                                public void onTick(long millisUntilFinished) {}

                                @Override
                                public void onFinish() {
                                    // לדוגמה: שינוי אייקון לסגור (אפשר להוסיף לוגיקה לפי RSSI)
                                    gateImg.setImageResource(R.drawable.gate_clased_green);
                                }
                            }.start();
                        }
                    });

                    // FIX: Close connection only after ALL chunks are sent
                    closeGattConnection();
                }
            } else {
                runOnUiThread(() -> Toast.makeText(GateActivity.this, "כשל בשליחת פקודה", Toast.LENGTH_SHORT).show());
                closeGattConnection();
            }
        }

        @Override
        public void onCharacteristicRead(BluetoothGatt gatt, BluetoothGattCharacteristic characteristic, int status) {
            super.onCharacteristicRead(gatt, characteristic, status);
            if (status == BluetoothGatt.GATT_SUCCESS) {
                byte[] data = characteristic.getValue();
            }
        }
    };


    private void closeGattConnection() {
        if (bluetoothGatt != null) {
            if (ActivityCompat.checkSelfPermission(this, Manifest.permission.BLUETOOTH_CONNECT) != PackageManager.PERMISSION_GRANTED) {
                return; // לא ניתן לבצע ניתוק ללא הרשאה
            }
            bluetoothGatt.disconnect();
            bluetoothGatt.close();
            bluetoothGatt = null;
        }
    }

    public void sendData(String data) {
        // FIX: Store the command data so all chunks use the SAME command
        commandData = data.getBytes();
        currentOffset = 0;
        sendNextChunk();
    }

    private void sendNextChunk() {
        // FIX: Use the stored commandData instead of creating a new command
        if (commandData == null || currentOffset >= commandData.length) {
            return; // All data sent
        }

        int bytesRemaining = commandData.length - currentOffset;
        int chunkLength = Math.min(bytesRemaining, chunkSize);
        byte[] chunk = new byte[chunkLength];
        System.arraycopy(commandData, currentOffset, chunk, 0, chunkLength);
        characteristic.setValue(chunk);
        if (ActivityCompat.checkSelfPermission(this, Manifest.permission.BLUETOOTH_CONNECT) != PackageManager.PERMISSION_GRANTED) {
            requestMultiplePermissions.launch(new String[]{
                    Manifest.permission.BLUETOOTH_SCAN,
                    Manifest.permission.BLUETOOTH_CONNECT
            });
            return;
        }
        bluetoothGatt.writeCharacteristic(characteristic);

        currentOffset += chunkLength;
    }

    /**
     * Converts a decimal number to a binary array representation.
     *
     * @param decimal The decimal number to convert.
     * @return An array representing the binary equivalent of the decimal number.
     */
    private int[] convertDecimal(int decimal) {
        int binary[] = new int[5];
        int index = 0;
        while (decimal > 0 && index < 5) {
            binary[index++] = decimal % 2;
            decimal = decimal / 2;
        }
        return binary;
    }

    /**
     * Encrypts data using a custom algorithm.
     *
     * @param data      The data to be encrypted.
     * @param encrypted The array to hold the encrypted data.
     */
    public static void getEncryptedData(long[] data, char[] encrypted) {
        long d, s, dt;
        int i;
        char ch;

        dt = data[0];
        s = 0L;
        for (i = 0; i < 32; i++, dt >>= 1) {
            s |= (dt & 1L) << deskey[i];
        }

        s |= 1L << 31;

        int index = 0;
        encrypted[index++] = '"';
        do {
            d = s % 36L;
            ch = (char) d;
            ch = (ch < 26) ? (char) ('Z' - ch) : (char) (ch + 22);
            encrypted[index++] = ch;
            s -= d;
            s /= 23L;
        } while (s > 0);

        encrypted[index++] = '"';
        encrypted[index] = '\0';
    }

    /**
     * Check if user has override group permissions
     * @return true if user has override group access
     */
    private boolean hasOverrideGroup() {
        SharedPreferences sharedPreferences = getSharedPreferences("userDetails", MODE_PRIVATE);
        return sharedPreferences.getBoolean("has_override_group", false);
    }

    /**
     * Constructs the command to open a BLE gate.
     *
     * @return The command string to open the BLE gate.
     */
    public String openBLEGateCommand() {
        if (ActivityCompat.checkSelfPermission(this, Manifest.permission.BLUETOOTH_CONNECT) != PackageManager.PERMISSION_GRANTED) {
            requestMultiplePermissions.launch(new String[]{Manifest.permission.BLUETOOTH_SCAN, Manifest.permission.BLUETOOTH_CONNECT,
                    Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.READ_CONTACTS, Manifest.permission.BLUETOOTH_ADMIN
            });
        }

        if (connectedDevice == null || connectedDevice.getName() == null) {
            return "";
        }

        long deviceIdWithoutCR = Long.parseLong(connectedDevice.getName().substring(2));
        long[] data = {deviceIdWithoutCR};
        char[]  encrypted = new char[100];
        final int[] relayNumber = new int[1];
        final int[] delay = new int[1];

        getEncryptedData(data, encrypted);
        String encryptedData = new String(encrypted).trim();

        String BLEOpenGateCommand = "{\"e\":[";
        BLEOpenGateCommand += encryptedData;
        BLEOpenGateCommand += "],\"g\":[";

        BLEOpenGateCommand += gateList.get(currentPosition).relays.get(0).getRelay();
        BLEOpenGateCommand += ",";
        BLEOpenGateCommand += gateList.get(currentPosition).relays.get(0).getDelay();
        BLEOpenGateCommand += "]}#";
        return BLEOpenGateCommand;
    }

    // WebSocket methods
    private void initWebSocket() {
        webSocketManager = new GateWebSocketManager(new GateWebSocketManager.GateUpdateListener() {
            public void onGateListeningChanged(final int gateId, final boolean isListening) {
                runOnUiThread(new Runnable() {
                    public void run() {
                        updateGateStatus(gateId, isListening, true);
                    }
                });
            }

            public void onGateSwitchChanged(final int gateId, final boolean switchOn) {
                runOnUiThread(new Runnable() {
                    public void run() {
                        updateGateStatus(gateId, switchOn, false);
                    }
                });
            }
        });
    }

    /**
     * OPTIMIZED: Update gate status with HashMap lookup and debounced UI updates
     * Much faster than the original O(n) for loop approach
     */
    private void updateGateStatus(int gateId, boolean value, boolean updateListening) {
        // OPTIMIZATION: O(1) lookup instead of O(n) for loop
        Integer position = gateIdToPositionMap.get(gateId);

        if (position != null && position < RecyclerAdapterGates.gateDBList.size()) {
            // Update the data
            if (updateListening) {
                RecyclerAdapterGates.gateDBList.get(position).isListening = value;
                gateListeningCache.put(position, value);
            } else {
                RecyclerAdapterGates.gateDBList.get(position).switchOn = value ? "true" : "false";
            }

            // OPTIMIZATION: Debounced update - batch multiple updates together
            // Instead of updating UI immediately, add to pending list
            pendingUpdates.add(position);

            // Cancel previous update and schedule new one after 300ms
            // This batches rapid updates together
            updateHandler.removeCallbacks(updateRunnable);
            updateHandler.postDelayed(updateRunnable, 300);
        }
    }
}