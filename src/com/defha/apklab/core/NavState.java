package com.defha.apklab.core;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Pure-Java navigation state for one project workspace (v1.5):
 * sections المحادثة/الكود/الملفات/التقرير, a deep-screen stack
 * (class/file/editor), chat-return target, and per-screen scroll.
 * The Activity owns the Views; this holder owns the decisions so
 * they can be unit-tested on the JVM.
 */
public final class NavState {
    public static final String PROJECTS = "projects";
    public static final String CHAT = "chat";
    public static final String CODE = "code";
    public static final String PAGES = "pages";
    public static final String PAGE_DETAIL = "page";
    public static final String FILES = "files";
    public static final String REPORT = "report";
    public static final String CLASS_DETAIL = "class";
    public static final String FILE_DETAIL = "file";
    public static final String EDITOR = "editor";

    private String projectId = "";
    private String section = CHAT;
    private final List<String> deepStack = new ArrayList<String>();
    private String chatReturnScreen;   // deep screen to return to from chat
    private String editorReturnScreen; // screen under the current editor
    private final Map<String, Integer> scroll = new HashMap<String, Integer>();

    public void resetForProject(String pid) {
        projectId = pid != null ? pid : "";
        section = CHAT;
        deepStack.clear();
        chatReturnScreen = null;
        editorReturnScreen = null;
        scroll.clear();
    }

    public String projectId() { return projectId; }

    public String section() { return section; }

    public void setSection(String s) {
        if (CHAT.equals(s) || CODE.equals(s) || PAGES.equals(s)
                || FILES.equals(s) || REPORT.equals(s)) {
            section = s;
        }
    }

    /** Highlighted bar section for any screen (deep screens map to parent). */
    public String sectionForScreen(String screen) {
        if (CLASS_DETAIL.equals(screen)) return CODE;
        if (PAGE_DETAIL.equals(screen)) return PAGES;
        if (FILE_DETAIL.equals(screen) || EDITOR.equals(screen)) {
            return FILES.equals(section) || CODE.equals(section)
                    ? section : FILES;
        }
        if (CHAT.equals(screen) || CODE.equals(screen)
                || PAGES.equals(screen) || FILES.equals(screen)
                || REPORT.equals(screen)) {
            return screen;
        }
        return section;
    }

    public void pushDeep(String screen) {
        if (screen == null) return;
        if (!deepStack.isEmpty()
                && deepStack.get(deepStack.size() - 1).equals(screen)) {
            return;
        }
        deepStack.add(screen);
    }

    public String popDeep() {
        if (deepStack.isEmpty()) return null;
        return deepStack.remove(deepStack.size() - 1);
    }

    public String currentDeep() {
        return deepStack.isEmpty() ? null
                : deepStack.get(deepStack.size() - 1);
    }

    public int deepDepth() { return deepStack.size(); }

    public void setEditorReturn(String screen) {
        editorReturnScreen = screen;
    }

    public String editorReturn() { return editorReturnScreen; }

    /** Jump to chat from a deep screen; back must return to that screen. */
    public void openChatFrom(String fromScreen) {
        if (fromScreen != null && !CHAT.equals(fromScreen)
                && !PROJECTS.equals(fromScreen)) {
            chatReturnScreen = fromScreen;
        }
        section = CHAT;
    }

    public String chatReturn() { return chatReturnScreen; }

    public String consumeChatReturn() {
        String r = chatReturnScreen;
        chatReturnScreen = null;
        return r;
    }

    public void clearChatReturn() { chatReturnScreen = null; }

    /**
     * Where system/on-screen back goes from {@code screen}:
     * editor → screen under it; class → code; file → files;
     * code/files/report → chat; chat → deep screen it came from,
     * else projects list.
     */
    public String backTarget(String screen) {
        if (EDITOR.equals(screen)) {
            return editorReturnScreen != null ? editorReturnScreen : FILES;
        }
        if (CLASS_DETAIL.equals(screen)) return CODE;
        if (PAGE_DETAIL.equals(screen)) return PAGES;
        if (FILE_DETAIL.equals(screen)) return FILES;
        if (CODE.equals(screen) || FILES.equals(screen)
                || PAGES.equals(screen) || REPORT.equals(screen)) {
            return CHAT;
        }
        if (CHAT.equals(screen)) {
            return chatReturnScreen != null ? chatReturnScreen : PROJECTS;
        }
        return PROJECTS;
    }

    public void saveScroll(String screen, int y) {
        if (screen != null) scroll.put(screen, Math.max(0, y));
    }

    public int scrollFor(String screen) {
        Integer y = scroll.get(screen);
        return y != null ? y : 0;
    }
}
