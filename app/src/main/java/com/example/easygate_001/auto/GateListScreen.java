package com.example.easygate_001.auto;

import androidx.annotation.NonNull;
import androidx.car.app.CarContext;
import androidx.car.app.Screen;
import androidx.car.app.model.Action;
import androidx.car.app.model.ActionStrip;
import androidx.car.app.model.ItemList;
import androidx.car.app.model.ListTemplate;
import androidx.car.app.model.Row;
import androidx.car.app.model.Template;

import com.example.easygate_001.EasyGateAPI;
import com.example.easygate_001.Gate;
import com.example.easygate_001.GatesObject;
import com.example.easygate_001.ServerRequest;

import java.io.IOException;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import retrofit2.Response;

public class GateListScreen extends Screen {

    private enum LoadState { LOADING, SUCCESS, ERROR_NETWORK, ERROR_SESSION }

    private LoadState loadState = LoadState.LOADING;
    private List<Gate> gateList = null;
    private String errorMessage = null;

    private final ExecutorService executor = Executors.newSingleThreadExecutor();

    public GateListScreen(@NonNull CarContext carContext) {
        super(carContext);
        loadGates();
    }

    private void loadGates() {
        loadState = LoadState.LOADING;
        invalidate();

        executor.execute(() -> {
            try {
                EasyGateAPI api = ServerRequest.Request.retrofit.create(EasyGateAPI.class);
                Response<GatesObject> response = api.gates_obj().execute();

                if (response.code() == 401 || response.code() == 403) {
                    loadState = LoadState.ERROR_SESSION;
                } else if (response.isSuccessful() && response.body() != null
                        && response.body().gates != null) {
                    gateList = response.body().gates;
                    loadState = LoadState.SUCCESS;
                } else {
                    errorMessage = "Server error: " + response.code();
                    loadState = LoadState.ERROR_NETWORK;
                }
            } catch (IOException e) {
                errorMessage = "Network error. Check connection.";
                loadState = LoadState.ERROR_NETWORK;
            }

            getCarContext().getMainExecutor().execute(this::invalidate);
        });
    }

    @NonNull
    @Override
    public Template onGetTemplate() {
        switch (loadState) {
            case LOADING:
                return buildLoadingTemplate();
            case ERROR_SESSION:
                return buildSessionErrorTemplate();
            case ERROR_NETWORK:
                return buildNetworkErrorTemplate();
            case SUCCESS:
            default:
                return buildGateListTemplate();
        }
    }

    private Template buildLoadingTemplate() {
        return new ListTemplate.Builder()
                .setTitle("EasyGate")
                .setHeaderAction(Action.APP_ICON)
                .setLoading(true)
                .build();
    }

    private Template buildGateListTemplate() {
        ItemList.Builder listBuilder = new ItemList.Builder();

        if (gateList == null || gateList.isEmpty()) {
            listBuilder.setNoItemsMessage("No gates available.");
        } else {
            for (Gate gate : gateList) {
                final Gate finalGate = gate;
                listBuilder.addItem(
                    new Row.Builder()
                        .setTitle(gate.name != null ? gate.name : "Unnamed Gate")
                        .setOnClickListener(() -> onGateTapped(finalGate))
                        .build()
                );
            }
        }

        return new ListTemplate.Builder()
                .setTitle("My Gates")
                .setHeaderAction(Action.APP_ICON)
                .setSingleList(listBuilder.build())
                .build();
    }

    private Template buildNetworkErrorTemplate() {
        String msg = errorMessage != null ? errorMessage : "Unknown network error.";
        return new ListTemplate.Builder()
                .setTitle("EasyGate")
                .setHeaderAction(Action.APP_ICON)
                .setSingleList(
                    new ItemList.Builder()
                        .setNoItemsMessage(msg + "\nTap Retry to try again.")
                        .build()
                )
                .setActionStrip(
                    new ActionStrip.Builder()
                        .addAction(
                            new Action.Builder()
                                .setTitle("Retry")
                                .setOnClickListener(this::loadGates)
                                .build()
                        )
                        .build()
                )
                .build();
    }

    private Template buildSessionErrorTemplate() {
        return new ListTemplate.Builder()
                .setTitle("EasyGate")
                .setHeaderAction(Action.APP_ICON)
                .setSingleList(
                    new ItemList.Builder()
                        .setNoItemsMessage("Session expired. Please open the EasyGate app on your phone to log in again.")
                        .build()
                )
                .build();
    }

    private void onGateTapped(Gate gate) {
        getScreenManager().push(new GateActionScreen(getCarContext(), gate));
    }
}
