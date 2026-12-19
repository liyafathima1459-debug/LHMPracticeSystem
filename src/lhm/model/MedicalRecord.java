package lhm.model;

import java.time.LocalDate;

/**
 * One entry of a patient's history (A1: MedicalRecord).
 * allergy holds the name of a substance the patient reacts to, or null.
 */
public class MedicalRecord {

    private final String recordId;
    private final LocalDate date;
    private final String description;
    private final String allergy;

    public MedicalRecord(String recordId, LocalDate date, String description, String allergy) {
        this.recordId = recordId;
        this.date = date;
        this.description = description;
        this.allergy = allergy;
    }

    public String getRecordId() { return recordId; }
    public LocalDate getDate() { return date; }
    public String getDescription() { return description; }
    public String getAllergy() { return allergy; }

    @Override
    public String toString() {
        return date + " " + description + (allergy != null ? " [allergy: " + allergy + "]" : "");
    }
}
