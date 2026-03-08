package com.example.easygate_001;

/**
 * Request body for override group action
 *
 * POST to: /api/override-group/action
 * Body: {"action": "open-all", "client": "mefalsim"}
 */
public class OverrideGroupActionRequest {
    private String action;
    private String client;

    /**
     * Constructor
     *
     * @param action Action to perform: "open-all", "close-all", or "auto"
     * @param client Client name from login response (override_group_clients)
     */
    public OverrideGroupActionRequest(String action, String client) {
        this.action = action;
        this.client = client;
    }

    // Getters and Setters

    public String getAction() {
        return action;
    }

    public void setAction(String action) {
        this.action = action;
    }

    public String getClient() {
        return client;
    }

    public void setClient(String client) {
        this.client = client;
    }
}