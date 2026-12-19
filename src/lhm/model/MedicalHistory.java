package lhm.model;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import lhm.course.Service;

/**
 * A patient's full medical history (A1: MedicalHistory).
 * Composition: the history owns 0..* MedicalRecord.
 */
public class MedicalHistory {

    private final String historyId;
    private final List<MedicalRecord> records = new ArrayList<MedicalRecord>();

    public MedicalHistory(String historyId) {
        this.historyId = historyId;
    }

    public void addRecord(MedicalRecord r) {
        lhm.ocl.Ocl.pre("BR10", r != null, "record must not be null");
        records.add(r);
    }

    /** Records in a time interval, as the case study asks ("different time intervals"). */
    public List<MedicalRecord> getRecords(LocalDate from, LocalDate to) {
        List<MedicalRecord> result = new ArrayList<MedicalRecord>();
        for (MedicalRecord r : records) {
            if (!r.getDate().isBefore(from) && !r.getDate().isAfter(to)) {
                result.add(r);
            }
        }
        return result;
    }

    public List<MedicalRecord> getAllRecords() {
        return Collections.unmodifiableList(records);
    }

    /**
     * Navigation: history -> records -> allergy, compared with each service's
     * substance. Returns one message per clash (empty list = no conflict).
     */
    public List<String> findAllergyConflicts(List<Service> services) {
        List<String> conflicts = new ArrayList<String>();
        for (MedicalRecord r : records) {
            if (r.getAllergy() == null) {
                continue;
            }
            for (Service s : services) {
                if (s.getSubstance() != null && s.getSubstance().equalsIgnoreCase(r.getAllergy())) {
                    conflicts.add(s.getDescription() + " contains " + r.getAllergy());
                }
            }
        }
        return conflicts;
    }

    public String getHistoryId() {
        return historyId;
    }
}