package com.example.easygate_001;

import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.app.AppCompatDelegate;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout;
import java.io.IOException;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

/**
 * Activity for displaying gate history logs
 */
public class GateHistoryActivity extends AppCompatActivity {

    private static final String TAG = "GateHistoryActivity";
    private static final int PAGE_SIZE = 100;

    private RecyclerView recyclerView;
    private RecyclerAdapterHistory adapter;
    private ProgressBar progressBar;
    private SwipeRefreshLayout swipeRefresh;
    private TextView emptyView;
    private TextView titleText;

    private int gateId;
    private int currentPage = 0;
    private boolean isLoading = false;
    private boolean hasMoreData = true;
    private int totalRecords = 0;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        // Force light mode
        AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_NO);

        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_gate_history);

        // Get gate ID from intent
        gateId = getIntent().getIntExtra("gate_id", -1);
        String gateName = getIntent().getStringExtra("gate_name");

        if (gateId == -1) {
            Toast.makeText(this, "שגיאה: לא נמצא מזהה שער", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        // Initialize views
        initViews();

        // Set gate name in title
        if (gateName != null && !gateName.isEmpty()) {
            titleText.setText("היסטוריה: " + gateName);
        }

        // Setup RecyclerView
        setupRecyclerView();

        // Setup swipe to refresh
        setupSwipeRefresh();

        // Load first page
        loadHistoryPage(0);
    }

    /**
     * Initialize all views
     */
    private void initViews() {
        recyclerView = findViewById(R.id.historyRecyclerView);
        progressBar = findViewById(R.id.historyProgressBar);
        swipeRefresh = findViewById(R.id.historySwipeRefresh);
        emptyView = findViewById(R.id.historyEmptyView);
        titleText = findViewById(R.id.historyTitleText);

        // Setup back button
        findViewById(R.id.historyBackButton).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                finish();
            }
        });
    }

    /**
     * Setup RecyclerView with adapter and scroll listener
     */
    private void setupRecyclerView() {
        adapter = new RecyclerAdapterHistory();
        recyclerView.setAdapter(adapter);
        recyclerView.setLayoutManager(new LinearLayoutManager(this));

        // Add scroll listener for pagination
        recyclerView.addOnScrollListener(new RecyclerView.OnScrollListener() {
            @Override
            public void onScrolled(@NonNull RecyclerView recyclerView, int dx, int dy) {
                super.onScrolled(recyclerView, dx, dy);

                LinearLayoutManager layoutManager = (LinearLayoutManager) recyclerView.getLayoutManager();
                if (layoutManager != null && !isLoading && hasMoreData) {
                    int visibleItemCount = layoutManager.getChildCount();
                    int totalItemCount = layoutManager.getItemCount();
                    int firstVisibleItemPosition = layoutManager.findFirstVisibleItemPosition();

                    // Load more when scrolled to bottom
                    if ((visibleItemCount + firstVisibleItemPosition) >= totalItemCount
                            && firstVisibleItemPosition >= 0
                            && totalItemCount >= PAGE_SIZE) {
                        loadMoreData();
                    }
                }
            }
        });
    }

    /**
     * Setup swipe to refresh
     */
    private void setupSwipeRefresh() {
        swipeRefresh.setOnRefreshListener(new SwipeRefreshLayout.OnRefreshListener() {
            @Override
            public void onRefresh() {
                currentPage = 0;
                hasMoreData = true;
                adapter.clearLogs();
                loadHistoryPage(0);
            }
        });
    }

    /**
     * Load a page of history data
     */
    private void loadHistoryPage(int page) {
        if (isLoading) return;

        isLoading = true;

        if (page == 0) {
            progressBar.setVisibility(View.VISIBLE);
            emptyView.setVisibility(View.GONE);
        }


        // Create request
        int start = page * PAGE_SIZE;
        GateHistoryRequest request = new GateHistoryRequest(
                start,
                PAGE_SIZE,
                null,  // no search filter
                "event_time",  // order by time
                "desc"  // newest first
        );

        // Make API call
        EasyGateAPI api = ServerRequest.Request.retrofit.create(EasyGateAPI.class);
        Call<GateHistoryResponse> call = api.getGateHistory(gateId, request);

        call.enqueue(new Callback<GateHistoryResponse>() {
            @Override
            public void onResponse(@NonNull Call<GateHistoryResponse> call, @NonNull Response<GateHistoryResponse> response) {
                isLoading = false;
                progressBar.setVisibility(View.GONE);
                swipeRefresh.setRefreshing(false);

                if (response.isSuccessful() && response.body() != null) {
                    GateHistoryResponse historyResponse = response.body();
                    totalRecords = historyResponse.getRecordsTotal();


                    if (page == 0) {
                        // First page - replace all data
                        adapter.updateLogs(historyResponse.getData());
                    } else {
                        // Additional page - append data
                        adapter.addLogs(historyResponse.getData());
                    }

                    // Check if we have more data
                    int currentlyLoaded = adapter.getItemCount();
                    if (currentlyLoaded >= totalRecords) {
                        hasMoreData = false;
                    } else {
                        hasMoreData = true;
                    }

                    // Show empty view if no data
                    if (adapter.getItemCount() == 0) {
                        emptyView.setVisibility(View.VISIBLE);
                        emptyView.setText("אין היסטוריית פתיחות");
                    } else {
                        emptyView.setVisibility(View.GONE);
                    }

                } else {
                    handleError("שגיאה בטעינת ההיסטוריה");
                }
            }

            @Override
            public void onFailure(@NonNull Call<GateHistoryResponse> call, @NonNull Throwable t) {
                isLoading = false;
                progressBar.setVisibility(View.GONE);
                swipeRefresh.setRefreshing(false);


                String errorMsg = "שגיאה בטעינת ההיסטוריה";
                if (t instanceof IOException) {
                    errorMsg = "בעיית תקשורת - בדוק את החיבור לאינטרנט";
                }

                handleError(errorMsg);
            }
        });
    }

    /**
     * Load more data (next page)
     */
    private void loadMoreData() {
        currentPage++;
        loadHistoryPage(currentPage);
    }

    /**
     * Handle error and show appropriate message
     */
    private void handleError(String message) {
        Toast.makeText(this, message, Toast.LENGTH_LONG).show();

        if (adapter.getItemCount() == 0) {
            emptyView.setVisibility(View.VISIBLE);
            emptyView.setText(message);
        }
    }
}