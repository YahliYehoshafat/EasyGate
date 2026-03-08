package com.example.easygate_001;

import java.util.ArrayList;
import java.util.List;

/**
 * Request body for gate history API call
 * Fixed to match DataTables format expected by server
 */
public class GateHistoryRequest {
    private int start;
    private int length;
    private SearchParams search;
    private List<OrderParams> order;  // ✅ Changed to List!
    private List<ColumnParams> columns;  // ✅ Added columns!

    // Default constructor
    public GateHistoryRequest() {
        this.start = 0;
        this.length = 20;
        this.search = new SearchParams("");
        this.order = new ArrayList<>();
        this.columns = new ArrayList<>();
    }

    // Constructor with parameters
    public GateHistoryRequest(int start, int length, String searchValue, String orderCol, String orderDir) {
        this.start = start;
        this.length = length;

        // Search params
        if (searchValue != null && !searchValue.isEmpty()) {
            this.search = new SearchParams(searchValue);
        } else {
            this.search = new SearchParams("");
        }

        // Order params - as array
        this.order = new ArrayList<>();
        if (orderCol != null && !orderCol.isEmpty()) {
            this.order.add(new OrderParams(0, orderDir != null ? orderDir : "desc"));
        }

        // Columns params
        this.columns = new ArrayList<>();
        if (orderCol != null && !orderCol.isEmpty()) {
            this.columns.add(new ColumnParams(orderCol));
        } else {
            this.columns.add(new ColumnParams("event_time"));
        }
    }

    // Getters and Setters
    public int getStart() {
        return start;
    }

    public void setStart(int start) {
        this.start = start;
    }

    public int getLength() {
        return length;
    }

    public void setLength(int length) {
        this.length = length;
    }

    public SearchParams getSearch() {
        return search;
    }

    public void setSearch(SearchParams search) {
        this.search = search;
    }

    public List<OrderParams> getOrder() {
        return order;
    }

    public void setOrder(List<OrderParams> order) {
        this.order = order;
    }

    public List<ColumnParams> getColumns() {
        return columns;
    }

    public void setColumns(List<ColumnParams> columns) {
        this.columns = columns;
    }

    /**
     * Inner class for search parameters
     */
    public static class SearchParams {
        private String value;

        public SearchParams(String value) {
            this.value = value;
        }

        public String getValue() {
            return value;
        }

        public void setValue(String value) {
            this.value = value;
        }
    }

    /**
     * Inner class for order parameters - DataTables format
     */
    public static class OrderParams {
        private int column;  // ✅ Changed from "col" to "column" and int
        private String dir;

        public OrderParams(int column, String dir) {
            this.column = column;
            this.dir = dir;
        }

        public int getColumn() {
            return column;
        }

        public void setColumn(int column) {
            this.column = column;
        }

        public String getDir() {
            return dir;
        }

        public void setDir(String dir) {
            this.dir = dir;
        }
    }

    /**
     * Inner class for column parameters - DataTables format
     */
    public static class ColumnParams {
        private String data;

        public ColumnParams(String data) {
            this.data = data;
        }

        public String getData() {
            return data;
        }

        public void setData(String data) {
            this.data = data;
        }
    }
}