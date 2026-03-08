package com.example.easygate_001.auto;

import androidx.annotation.NonNull;
import androidx.car.app.CarContext;
import androidx.car.app.Screen;
import androidx.core.content.ContextCompat;
import androidx.car.app.model.Action;
import androidx.car.app.model.CarColor;
import androidx.car.app.model.MessageTemplate;
import androidx.car.app.model.Template;

import com.example.easygate_001.EasyGateAPI;
import com.example.easygate_001.Gate;
import com.example.easygate_001.Relay;
import com.example.easygate_001.ServerRequest;
import com.example.easygate_001.UserCanOpenGate;

import java.io.IOException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import retrofit2.Response;

public class GateActionScreen extends Screen {

    private enum ActionState {
        CONFIRM,
        OPENING,
        SUCCESS,
        ERROR_LIMITS,
        ERROR_NETWORK,
        ERROR_SESSION,
        ERROR_SERVER
    }

    private final Gate gate;
    private ActionState state = ActionState.CONFIRM;
    private String errorDetail = null;

    private final ExecutorService executor = Executors.newSingleThreadExecutor();

    public GateActionScreen(@NonNull CarContext carContext, @NonNull Gate gate) {
        super(carContext);
        this.gate = gate;
    }

    @NonNull
    @Override
    public Template onGetTemplate() {
        switch (state) {
            case CONFIRM:
                return buildConfirmTemplate();
            case OPENING:
                return buildOpeningTemplate();
            case SUCCESS:
                return buildSuccessTemplate();
            case ERROR_LIMITS:
                return buildErrorTemplate("Access denied",
                        "You are not permitted to open \"" + gate.name + "\" at this time.");
            case ERROR_SESSION:
                return buildErrorTemplate("Session expired",
                        "Please open the EasyGate app on your phone to log in again.");
            case ERROR_SERVER:
                return buildErrorTemplate("Server error",
                        errorDetail != null ? errorDetail : "Unexpected server response.");
            case ERROR_NETWORK:
            default:
                return buildErrorTemplate("Network error",
                        errorDetail != null ? errorDetail : "Check your internet connection.");
        }
    }

    private Template buildConfirmTemplate() {
        return new MessageTemplate.Builder("Open gate \"" + gate.name + "\"?")
                .setTitle(gate.name != null ? gate.name : "Gate")
                .setHeaderAction(Action.BACK)
                .addAction(
                    new Action.Builder()
                        .setTitle("Open")
                        .setBackgroundColor(CarColor.GREEN)
                        .setOnClickListener(this::openGate)
                        .build()
                )
                .addAction(
                    new Action.Builder()
                        .setTitle("Cancel")
                        .setOnClickListener(() -> getScreenManager().pop())
                        .build()
                )
                .build();
    }

    private Template buildOpeningTemplate() {
        return new MessageTemplate.Builder("Opening gate...")
                .setTitle(gate.name != null ? gate.name : "Gate")
                .setHeaderAction(Action.BACK)
                .build();
    }

    private Template buildSuccessTemplate() {
        return new MessageTemplate.Builder("Gate opened successfully!")
                .setTitle(gate.name != null ? gate.name : "Gate")
                .setHeaderAction(Action.BACK)
                .addAction(
                    new Action.Builder()
                        .setTitle("Done")
                        .setOnClickListener(() -> getScreenManager().pop())
                        .build()
                )
                .build();
    }

    private Template buildErrorTemplate(String title, String message) {
        return new MessageTemplate.Builder(message)
                .setTitle(title)
                .setHeaderAction(Action.BACK)
                .addAction(
                    new Action.Builder()
                        .setTitle("Close")
                        .setOnClickListener(() -> getScreenManager().pop())
                        .build()
                )
                .build();
    }

    private void openGate() {
        state = ActionState.OPENING;
        invalidate();

        executor.execute(() -> {
            try {
                // Guard: device_id is required for API open
                if (gate.device_id == null || gate.device_id.isEmpty()) {
                    errorDetail = "This gate cannot be opened via the app.";
                    state = ActionState.ERROR_SERVER;
                    ContextCompat.getMainExecutor(getCarContext()).execute(this::invalidate);
                    return;
                }

                EasyGateAPI api = ServerRequest.Request.retrofit.create(EasyGateAPI.class);

                // Check time limits if gate has them
                if (gate.has_limits) {
                    Response<UserCanOpenGate> limitResponse =
                            api.userCanOpenGate(gate.id).execute();

                    if (!limitResponse.isSuccessful()) {
                        handleHttpError(limitResponse.code());
                        return;
                    }

                    UserCanOpenGate canOpen = limitResponse.body();
                    if (canOpen == null || !canOpen.isWithinLimits) {
                        state = ActionState.ERROR_LIMITS;
                        ContextCompat.getMainExecutor(getCarContext()).execute(this::invalidate);
                        return;
                    }
                }

                // Open the gate
                Response<Relay> openResponse = api.openGate(gate.device_id).execute();

                if (openResponse.code() == 401 || openResponse.code() == 403) {
                    state = ActionState.ERROR_SESSION;
                } else if (openResponse.isSuccessful()) {
                    state = ActionState.SUCCESS;
                } else {
                    errorDetail = "Server returned " + openResponse.code();
                    state = ActionState.ERROR_SERVER;
                }

            } catch (IOException e) {
                errorDetail = "Network error: " + e.getMessage();
                state = ActionState.ERROR_NETWORK;
            }

            ContextCompat.getMainExecutor(getCarContext()).execute(this::invalidate);
        });
    }

    private void handleHttpError(int code) {
        if (code == 401 || code == 403) {
            state = ActionState.ERROR_SESSION;
        } else {
            errorDetail = "HTTP " + code;
            state = ActionState.ERROR_SERVER;
        }
        ContextCompat.getMainExecutor(getCarContext()).execute(this::invalidate);
    }
}
