package com.defha.apklab.core;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Pending file changes for one project, persisted on disk so they survive
 * leaving the screen / restarting the app:
 *   <dir>/changes.txt  lines: R\t<name> | A\t<name> | D\t<name> | N\t<old>\t<new>
 *   <dir>/files/<n>    replacement/added bytes, n = index in changes order
 * The original project APK is never touched.
 *
 * <p>Recycle bin (سلة المحذوفات): changes removed with {@link #removeAt}
 * or {@link #clear} are not lost; they move to the trash, persisted the
 * same way in {@code <dir>/trash.txt} + {@code <dir>/trashfiles/<n>}, and
 * can be brought back with {@link #restoreTrashAt} or dropped for good
 * with {@link #purgeTrashAt}/{@link #clearTrash}. Internal superseding
 * (e.g. {@link #putDelete} cancelling a pending addition, or editing a
 * file again) does not go through the trash.
 */
public final class PendingChanges {
    public static final String REPLACE = "R";
    public static final String ADD = "A";
    public static final String DELETE = "D";
    public static final String RENAME = "N";

    public static final class Change {
        public String kind;
        public String name;      // entry name (old name for rename)
        public String newName;   // rename only
        public File dataFile;    // replace/add only
        public String note;      // e.g. تحرير Smali / AXML / arsc / Hex

        public String describe() {
            if (REPLACE.equals(kind)) return (note != null && note.length() > 0
                    ? note + ": " : "استبدال/تحرير: ") + name;
            if (ADD.equals(kind)) return "إضافة: " + name;
            if (DELETE.equals(kind)) return "حذف: " + name;
            if (RENAME.equals(kind)) return "إعادة تسمية: " + name + " ← " + newName;
            return kind + ": " + name;
        }
    }

    private final File dir;
    private final List<Change> changes = new ArrayList<Change>();
    private final List<Change> trash = new ArrayList<Change>();

    public PendingChanges(File dir) {
        this.dir = dir;
        load();
    }

    public List<Change> list() {
        return new ArrayList<Change>(changes);
    }

    public boolean isEmpty() {
        return changes.isEmpty();
    }

    public int size() {
        return changes.size();
    }

    private File filesDir() {
        return new File(dir, "files");
    }

    private File trashFilesDir() {
        return new File(dir, "trashfiles");
    }

    private void load() {
        loadInto(changes, new File(dir, "changes.txt"), filesDir());
        loadInto(trash, new File(dir, "trash.txt"), trashFilesDir());
    }

    private void loadInto(List<Change> into, File manifest, File dataDir) {
        into.clear();
        if (!manifest.exists()) return;
        try {
            BufferedReader r = new BufferedReader(new InputStreamReader(
                    new FileInputStream(manifest), "UTF-8"));
            String line;
            int idx = 0;
            while ((line = r.readLine()) != null) {
                String[] parts = line.split("\t", -1);
                if (parts.length < 2) continue;
                Change c = new Change();
                c.kind = parts[0];
                c.name = parts[1];
                if (RENAME.equals(c.kind) && parts.length >= 3) {
                    c.newName = parts[2];
                }
                if (REPLACE.equals(c.kind) || ADD.equals(c.kind)) {
                    c.dataFile = new File(dataDir, String.valueOf(idx));
                }
                if (parts.length >= 4) c.note = parts[3];
                into.add(c);
                idx++;
            }
            r.close();
        } catch (Exception ignored) {
            // corrupted manifest: start clean rather than crash
            into.clear();
        }
    }

    private void save() {
        saveList(changes, new File(dir, "changes.txt"), filesDir());
    }

    private void saveTrash() {
        saveList(trash, new File(dir, "trash.txt"), trashFilesDir());
    }

    /**
     * Persist one list (active or trash) in the shared line format.
     * Data files are renumbered to their list index in two phases
     * (copy to a temp name, then move into place) so renumbering can
     * never overwrite a data file that a later change still needs.
     * Files in the data dir that no change references are removed.
     */
    private void saveList(List<Change> list, File manifest, File dataDir) {
        try {
            if (!dir.exists()) dir.mkdirs();
            if (!dataDir.exists()) dataDir.mkdirs();
            // phase 1: stage every data file that is not already in place
            File[] staged = new File[list.size()];
            for (int i = 0; i < list.size(); i++) {
                Change c = list.get(i);
                if (c.dataFile == null) continue;
                File target = new File(dataDir, String.valueOf(i));
                if (target.getAbsolutePath().equals(
                        c.dataFile.getAbsolutePath())) {
                    continue;
                }
                if (c.dataFile.exists()) {
                    File tmp = new File(dataDir,
                            "stage-" + System.nanoTime() + "-" + i);
                    copy(c.dataFile, tmp);
                    staged[i] = tmp;
                }
                c.dataFile = target;
            }
            // phase 2: move staged files onto their index names
            for (int i = 0; i < list.size(); i++) {
                if (staged[i] == null) continue;
                File target = new File(dataDir, String.valueOf(i));
                if (target.exists()) target.delete();
                if (!staged[i].renameTo(target)) {
                    copy(staged[i], target);
                    staged[i].delete();
                }
            }
            OutputStreamWriter w = new OutputStreamWriter(
                    new FileOutputStream(manifest), "UTF-8");
            for (Change c : list) {
                w.write(c.kind + "\t" + c.name
                        + (c.newName != null || c.note != null
                                ? "\t" + (c.newName != null ? c.newName : "")
                                : "")
                        + (c.note != null ? "\t" + c.note : "") + "\n");
            }
            w.close();
            // drop stale data files (old indices, tmp-*, purged entries)
            Set<String> keep = new LinkedHashSet<String>();
            for (Change c : list) {
                if (c.dataFile != null) {
                    keep.add(c.dataFile.getAbsolutePath());
                }
            }
            File[] files = dataDir.listFiles();
            if (files != null) {
                for (File f : files) {
                    if (f.isFile()
                            && !keep.contains(f.getAbsolutePath())) {
                        f.delete();
                    }
                }
            }
        } catch (Exception ignored) {
        }
    }

    private static void copy(File src, File dest) throws Exception {
        FileInputStream in = new FileInputStream(src);
        FileOutputStream out = new FileOutputStream(dest);
        byte[] buf = new byte[65536];
        int n;
        while ((n = in.read(buf)) > 0) out.write(buf, 0, n);
        in.close();
        out.close();
    }

    private Change find(String kind, String name) {
        for (Change c : changes) {
            if (c.kind.equals(kind) && c.name.equals(name)) return c;
        }
        return null;
    }

    public void putReplace(String name, byte[] data, boolean isNew) {
        putReplace(name, data, isNew, null);
    }

    /** Replace/edit with a label shown in the pending-changes list. */
    public void putReplace(String name, byte[] data, boolean isNew,
                           String note) {
        Change existing = find(REPLACE, name);
        if (existing == null) existing = find(ADD, name);
        // a delete of the same name is cancelled by replacing it
        Change del = find(DELETE, name);
        if (del != null) changes.remove(del);
        try {
            if (!filesDir().exists()) filesDir().mkdirs();
            File tmp = new File(filesDir(), "tmp-" + System.nanoTime());
            FileOutputStream out = new FileOutputStream(tmp);
            out.write(data);
            out.close();
            if (existing != null) {
                existing.dataFile = tmp;
                if (note != null) existing.note = note;
            } else {
                Change c = new Change();
                c.kind = isNew ? ADD : REPLACE;
                c.name = name;
                c.dataFile = tmp;
                c.note = note;
                changes.add(c);
            }
            save();
        } catch (Exception ignored) {
        }
    }

    public void putDelete(String name) {
        Change add = find(ADD, name);
        if (add != null) {
            // deleting a not-yet-built addition just cancels it
            changes.remove(add);
            save();
            return;
        }
        Change rep = find(REPLACE, name);
        if (rep != null) changes.remove(rep);
        if (find(DELETE, name) == null) {
            Change c = new Change();
            c.kind = DELETE;
            c.name = name;
            changes.add(c);
        }
        save();
    }

    public void putRename(String oldName, String newName) {
        if (oldName.equals(newName)) return;
        Change rep = find(REPLACE, oldName);
        if (rep != null) rep.name = newName;
        Change add = find(ADD, oldName);
        if (add != null) {
            add.name = newName;
            save();
            return;
        }
        Change existing = find(RENAME, oldName);
        if (existing != null) {
            existing.newName = newName;
        } else {
            Change c = new Change();
            c.kind = RENAME;
            c.name = oldName;
            c.newName = newName;
            changes.add(c);
        }
        save();
    }

    /**
     * Remove the change at {@code index} from the active list, moving it
     * (with its data file, if any) to the recycle bin instead of losing it.
     */
    public void removeAt(int index) {
        if (index >= 0 && index < changes.size()) {
            Change removed = changes.remove(index);
            trash.add(removed);
            // copy its data into trashfiles/ before renumbering files/
            saveTrash();
            save();
        }
    }

    /**
     * Move every active change to the recycle bin. The active list is
     * empty afterwards, exactly as before the trash existed.
     */
    public void clear() {
        if (!changes.isEmpty()) {
            trash.addAll(changes);
            changes.clear();
            // preserve data in trashfiles/ before wiping files/
            saveTrash();
        }
        save();
        File[] files = filesDir().listFiles();
        if (files != null) for (File f : files) f.delete();
    }

    // ------------------------------------------------------------------
    // Recycle bin (سلة المحذوفات)
    // ------------------------------------------------------------------

    /** Trashed changes, oldest first. */
    public List<Change> trashList() {
        return new ArrayList<Change>(trash);
    }

    public int trashSize() {
        return trash.size();
    }

    /**
     * Bring a trashed change back to the active list.
     *
     * <p>Conflicts: if an active change already covers the same entry in
     * an incompatible way, the restored change replaces it in place
     * (keeping its position) and the displaced change is dropped.
     * Incompatible means: same name with any of replace/add/delete on
     * either side, rename vs rename of the same old name, or rename vs
     * delete of the same old name. Compatible changes (e.g. a restored
     * replace next to an active rename of the same entry) are kept side
     * by side; with no conflict the restored change is appended.
     */
    public void restoreTrashAt(int idx) {
        if (idx < 0 || idx >= trash.size()) return;
        Change restored = trash.remove(idx);
        int conflictAt = -1;
        for (int i = 0; i < changes.size(); i++) {
            if (conflicts(changes.get(i), restored)) {
                conflictAt = i;
                break;
            }
        }
        if (conflictAt >= 0) {
            // drop any further conflicting duplicates, then take the
            // first conflicting change's place
            for (int i = changes.size() - 1; i > conflictAt; i--) {
                if (conflicts(changes.get(i), restored)) changes.remove(i);
            }
            changes.set(conflictAt, restored);
        } else {
            changes.add(restored);
        }
        // copy its data into files/ before renumbering trashfiles/,
        // otherwise renumbering could overwrite the restored data
        save();
        saveTrash();
    }

    private static boolean conflicts(Change active, Change restored) {
        if (!active.name.equals(restored.name)) return false;
        if (RENAME.equals(active.kind) && RENAME.equals(restored.kind)) {
            return true;
        }
        if (RENAME.equals(active.kind) || RENAME.equals(restored.kind)) {
            // rename conflicts only with a delete of the same old name
            return DELETE.equals(active.kind) || DELETE.equals(restored.kind);
        }
        // replace/add/delete of the same entry are mutually exclusive
        return true;
    }

    /** Permanently delete one trashed change and its data file. */
    public void purgeTrashAt(int idx) {
        if (idx < 0 || idx >= trash.size()) return;
        trash.remove(idx);
        saveTrash();
    }

    /** Permanently delete every trashed change and its data file. */
    public void clearTrash() {
        trash.clear();
        saveTrash();
    }

    /** Effective entry name after renames/deletes, for UI state. */
    public boolean isDeleted(String name) {
        return find(DELETE, name) != null;
    }

    public boolean isModified(String name) {
        return find(REPLACE, name) != null || find(ADD, name) != null
                || find(RENAME, name) != null;
    }

    /** Data for a pending replace/add, or null. */
    public byte[] pendingData(String name) {
        Change c = find(REPLACE, name);
        if (c == null) c = find(ADD, name);
        if (c == null || c.dataFile == null || !c.dataFile.exists()) return null;
        try {
            return DexParser.readAll(new FileInputStream(c.dataFile));
        } catch (Exception e) {
            return null;
        }
    }

    public Map<String, byte[]> replacementsMap() throws Exception {
        Map<String, byte[]> map = new LinkedHashMap<String, byte[]>();
        for (Change c : changes) {
            if ((REPLACE.equals(c.kind) || ADD.equals(c.kind))
                    && c.dataFile != null && c.dataFile.exists()) {
                map.put(c.name, DexParser.readAll(new FileInputStream(c.dataFile)));
            }
        }
        return map;
    }

    public Set<String> deletionsSet() {
        Set<String> set = new LinkedHashSet<String>();
        for (Change c : changes) if (DELETE.equals(c.kind)) set.add(c.name);
        return set;
    }

    public Map<String, String> renamesMap() {
        Map<String, String> map = new LinkedHashMap<String, String>();
        for (Change c : changes) {
            if (RENAME.equals(c.kind)) map.put(c.name, c.newName);
        }
        return map;
    }
}
