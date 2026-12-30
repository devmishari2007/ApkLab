package com.defha.apklab.core;

/**
 * State holder for the optional two-pane file browser (like MT Manager's
 * dual window). Pure logic: each pane remembers its own folder, category
 * filter, search text and selection; the UI just renders {@link #a} and
 * {@link #b} and routes actions to {@link #activePane()}.
 *
 * <p>Folders are zip-entry style paths: {@code ""} is the root and a
 * non-empty folder normally ends with {@code /} (e.g. {@code "res/layout/"}).
 * Helpers tolerate a missing trailing slash.
 */
public final class DualPane {
    public static final class Pane {
        public String folder = "";
        public int category = 0;
        public String search = "";
        public int scroll = 0;
        public String selected = null;
        public boolean contentSearch = false;

        public Pane() {
        }

        /** Copy every field from {@code other} into this pane. */
        public void copyFrom(Pane other) {
            if (other == null) return;
            folder = other.folder == null ? "" : other.folder;
            category = other.category;
            search = other.search == null ? "" : other.search;
            scroll = other.scroll;
            selected = other.selected;
            contentSearch = other.contentSearch;
        }

        public void reset() {
            folder = "";
            category = 0;
            search = "";
            scroll = 0;
            selected = null;
            contentSearch = false;
        }
    }

    public Pane a = new Pane();
    public Pane b = new Pane();
    /** 0 = pane {@link #a} is active, 1 = pane {@link #b}. */
    public int active = 0;
    /** Whether the UI should show both panes side by side. */
    public boolean dual = false;

    public DualPane() {
    }

    public Pane activePane() {
        return active == 1 ? b : a;
    }

    public Pane otherPane() {
        return active == 1 ? a : b;
    }

    /** Make pane 0 or 1 active; any other value is treated as 0. */
    public void setActive(int index) {
        active = index == 1 ? 1 : 0;
    }

    /**
     * Exchange the two panes (left &lt;-&gt; right). The active index flips
     * too, so the pane that was active stays active, just on the other
     * side.
     */
    public void swap() {
        Pane tmp = a;
        a = b;
        b = tmp;
        active = active == 1 ? 0 : 1;
    }

    /** Make the inactive pane an exact copy of the active one. */
    public void syncOtherToActive() {
        otherPane().copyFrom(activePane());
    }

    /**
     * Destination entry name when copying/moving {@code entryName} from
     * the active pane into the other pane: the other pane's folder plus
     * the entry's base name. Returns the other folder itself for a
     * null/empty entry name.
     */
    public String targetPathFor(String entryName) {
        String folder = otherPane().folder;
        if (folder == null) folder = "";
        if (folder.length() > 0 && !folder.endsWith("/")) folder += "/";
        String base = basename(entryName);
        return base.length() == 0 ? folder : folder + base;
    }

    /**
     * Last path segment: {@code "res/layout/main.xml" -> "main.xml"},
     * {@code "res/layout/" -> "layout"}, {@code ""}/{@code null} -> "".
     * Both {@code /} and {@code \} count as separators.
     */
    public static String basename(String entryName) {
        if (entryName == null) return "";
        int end = entryName.length();
        while (end > 0 && (entryName.charAt(end - 1) == '/'
                || entryName.charAt(end - 1) == '\\')) {
            end--;
        }
        if (end == 0) return "";
        int slash = Math.max(entryName.lastIndexOf('/', end - 1),
                entryName.lastIndexOf('\\', end - 1));
        return entryName.substring(slash + 1, end);
    }

    /**
     * Parent folder of a path, always {@code ""} or ending with {@code /}:
     * {@code "res/layout/main.xml" -> "res/layout/"},
     * {@code "res/layout/" -> "res/"}, {@code "res/" -> ""},
     * {@code "main.xml" -> ""}, {@code ""}/{@code null} -> "".
     * A path without a trailing slash is treated as an entry name, so
     * {@code "res/layout" -> "res/"}.
     */
    public static String parentFolder(String path) {
        if (path == null) return "";
        int end = path.length();
        while (end > 0 && (path.charAt(end - 1) == '/'
                || path.charAt(end - 1) == '\\')) {
            end--;
        }
        if (end == 0) return "";
        int slash = Math.max(path.lastIndexOf('/', end - 1),
                path.lastIndexOf('\\', end - 1));
        if (slash < 0) return "";
        return path.substring(0, slash + 1).replace('\\', '/');
    }
}
