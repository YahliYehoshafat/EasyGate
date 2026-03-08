package com.example.easygate_001;

import java.util.List;

/**
 * Response model for gate history API call
 */
public class GateHistoryResponse {
    private List<GateHistoryLog> data;
    private int recordsTotal;
    private int recordsFiltered;

    // Constructor
    public GateHistoryResponse(List<GateHistoryLog> data, int recordsTotal, int recordsFiltered) {
        this.data = data;
        this.recordsTotal = recordsTotal;
        this.recordsFiltered = recordsFiltered;
    }

    // Getters
    public List<GateHistoryLog> getData() {
        return data;
    }

    public int getRecordsTotal() {
        return recordsTotal;
    }

    public int getRecordsFiltered() {
        return recordsFiltered;
    }

    // Setters
    public void setData(List<GateHistoryLog> data) {
        this.data = data;
    }

    public void setRecordsTotal(int recordsTotal) {
        this.recordsTotal = recordsTotal;
    }

    public void setRecordsFiltered(int recordsFiltered) {
        this.recordsFiltered = recordsFiltered;
    }
}
