package com.campus.errandhub.manager;

import com.campus.errandhub.exception.ErrandNotFoundException;
import com.campus.errandhub.exception.InvalidDataException;
import com.campus.errandhub.model.Errand;
import com.campus.errandhub.model.ErrandPriority;
import com.campus.errandhub.storage.FileManager;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

/**
 * Stores errands in a plain Errand[] array plus a counter.
 *
 * <p>Phase 2 deliberately had no ErrandManager. Phase 3 needs somewhere to load
 * errands.txt into at startup, so this class now provides the same array +
 * counter + unique-id pattern as the other managers. The Smart Errand Assistant
 * will use it as its data source in Phase 5.</p>
 */
@Service
public class ErrandManager {

    public static final int MAX_ERRANDS = 500;

    private final Errand[] errands = new Errand[MAX_ERRANDS];
    private int errandCount = 0;
    private int nextErrandId = 1;
    private final FileManager fileManager;

    /** Used by unit tests that do not need persistence. */
    public ErrandManager() {
        this.fileManager = null;
    }

    @Autowired
    public ErrandManager(FileManager fileManager) {
        this.fileManager = fileManager;
    }

    public Errand addErrand(int studentId, String title, ErrandPriority priority,
                            String location, int durationMinutes, String earliestStart) {
        ensureCapacity();
        int id = nextErrandId;
        Errand errand = new Errand(id, studentId, title, priority, location,
                durationMinutes, earliestStart);
        errands[errandCount] = errand;
        errandCount++;
        nextErrandId++;
        saveErrands();
        return errand;
    }

    public Errand findById(int id) {
        for (int i = 0; i < errandCount; i++) {
            if (errands[i].getId() == id) {
                return errands[i];
            }
        }
        throw new ErrandNotFoundException("No errand found with id " + id + ".");
    }

    public Errand[] findByStudent(int studentId) {
        int matches = 0;
        for (int i = 0; i < errandCount; i++) {
            if (errands[i].getStudentId() == studentId) {
                matches++;
            }
        }
        Errand[] result = new Errand[matches];
        int index = 0;
        for (int i = 0; i < errandCount; i++) {
            if (errands[i].getStudentId() == studentId) {
                result[index] = errands[i];
                index++;
            }
        }
        return result;
    }

    public Errand[] findAll() {
        Errand[] copy = new Errand[errandCount];
        for (int i = 0; i < errandCount; i++) {
            copy[i] = errands[i];
        }
        return copy;
    }

    public void markCompleted(int errandId) {
        findById(errandId).markCompleted();
        saveErrands();
    }

    public void reopen(int errandId) {
        findById(errandId).reopen();
        saveErrands();
    }

    /** Removes an errand by shifting the following elements left. */
    public void deleteErrand(int errandId) {
        int index = -1;
        for (int i = 0; i < errandCount; i++) {
            if (errands[i].getId() == errandId) {
                index = i;
                break;
            }
        }
        if (index < 0) {
            throw new ErrandNotFoundException("No errand found with id " + errandId + ".");
        }
        for (int i = index; i < errandCount - 1; i++) {
            errands[i] = errands[i + 1];
        }
        errands[errandCount - 1] = null;
        errandCount--;
        saveErrands();
    }

    /** Persists direct edits made to an Errand object (title, priority, ...). */
    public void saveAll() {
        saveErrands();
    }

    public int getErrandCount() {
        return errandCount;
    }

    public int getNextErrandId() {
        return nextErrandId;
    }

    /** Used by DataLoader when restoring errands.txt. Does not save. */
    public void addLoadedErrand(Errand errand) {
        if (errand == null) {
            throw new InvalidDataException("errand must not be null.");
        }
        ensureCapacity();
        for (int i = 0; i < errandCount; i++) {
            if (errands[i].getId() == errand.getId()) {
                throw new InvalidDataException("Duplicate errand id " + errand.getId() + ".");
            }
        }
        errands[errandCount] = errand;
        errandCount++;
        if (errand.getId() >= nextErrandId) {
            nextErrandId = errand.getId() + 1;
        }
    }

    private void ensureCapacity() {
        if (errandCount >= errands.length) {
            throw new InvalidDataException("Errand storage is full (maximum " + MAX_ERRANDS + " errands).");
        }
    }

    private void saveErrands() {
        if (fileManager != null) {
            fileManager.saveErrands(errands, errandCount);
        }
    }
}
