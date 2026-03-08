package com.example.easygate_001;

import com.google.gson.annotations.SerializedName;
import java.util.List;

/**
 * Response model for login endpoint
 */
public class LoginResponse {

    @SerializedName("success")
    private boolean success;

    @SerializedName("has_override_group")
    private boolean hasOverrideGroup;

    @SerializedName("override_group_clients")
    private List<String> overrideGroupClients;

    public boolean isSuccess() {
        return success;
    }

    public void setSuccess(boolean success) {
        this.success = success;
    }

    public boolean hasOverrideGroup() {
        return hasOverrideGroup;
    }

    public void setHasOverrideGroup(boolean hasOverrideGroup) {
        this.hasOverrideGroup = hasOverrideGroup;
    }

    public List<String> getOverrideGroupClients() {
        return overrideGroupClients;
    }

    public void setOverrideGroupClients(List<String> overrideGroupClients) {
        this.overrideGroupClients = overrideGroupClients;
    }
}