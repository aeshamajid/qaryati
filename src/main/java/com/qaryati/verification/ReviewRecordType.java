package com.qaryati.verification;

/**
 * Types of village records that can be reviewed, each mapped to its table.
 * The table and column names are fixed constants (never user input),
 * so building SQL from them is safe from injection.
 */
public enum ReviewRecordType {

    VILLAGE("villages", "id"),
    HISTORICAL_EVENT("historical_events", "village_id"),
    LANDMARK("landmarks", "village_id"),
    POPULATION_RECORD("population_records", "village_id"),
    VILLAGE_HISTORY("village_history", "village_id"),
    CULTURAL_HERITAGE("cultural_heritage", "village_id"),
    ECONOMIC_ACTIVITY("economic_activities", "village_id"),
    FACILITY("facilities", "village_id");

    private final String tableName;
    private final String villageIdColumn;

    ReviewRecordType(String tableName, String villageIdColumn) {
        this.tableName = tableName;
        this.villageIdColumn = villageIdColumn;
    }

    /** Table that stores records of this type. */
    public String tableName() {
        return tableName;
    }

    /** Column holding the owning village id ("id" for the village itself). */
    public String villageIdColumn() {
        return villageIdColumn;
    }
}