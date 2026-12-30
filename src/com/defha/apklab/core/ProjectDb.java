package com.defha.apklab.core;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;
import java.util.ArrayList;
import java.util.List;

/** SQLite store: projects, conversations (project + general ideas), messages. */
public final class ProjectDb extends SQLiteOpenHelper {
    private static ProjectDb instance;

    public static synchronized ProjectDb get(Context ctx) {
        if (instance == null) instance = new ProjectDb(ctx.getApplicationContext());
        return instance;
    }

    private ProjectDb(Context ctx) {
        super(ctx, "apklab.db", null, 2);
    }

    public static final class Project {
        public String id, name, label, packageName, versionName, sha256, apkPath;
        public String report, condensed;
        public long versionCode, size, createdAt, lastOpened;
        public int messageCount;
    }

    public static final class Conversation {
        public long id;
        public String projectId; // null = general ideas chat
        public String title, draft;
        public String provider, model; // AI provider/model for this conversation
        public long createdAt, updatedAt;
        public int messageCount;
    }

    public static final class Message {
        public long id, conversationId, createdAt;
        public String role, text;
        public String provider, model; // who produced a model reply
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE projects ("
                + "id TEXT PRIMARY KEY, name TEXT, label TEXT, package_name TEXT,"
                + "version_name TEXT, version_code INTEGER, sha256 TEXT, size INTEGER,"
                + "apk_path TEXT, report TEXT, condensed TEXT,"
                + "created_at INTEGER, last_opened INTEGER)");
        db.execSQL("CREATE TABLE conversations ("
                + "id INTEGER PRIMARY KEY AUTOINCREMENT, project_id TEXT,"
                + "title TEXT, draft TEXT, provider TEXT, model TEXT,"
                + "created_at INTEGER, updated_at INTEGER)");
        db.execSQL("CREATE TABLE messages ("
                + "id INTEGER PRIMARY KEY AUTOINCREMENT, conversation_id INTEGER,"
                + "role TEXT, text TEXT, provider TEXT, model TEXT,"
                + "created_at INTEGER)");
        db.execSQL("CREATE INDEX idx_msg_conv ON messages(conversation_id, id)");
        db.execSQL("CREATE INDEX idx_conv_project ON conversations(project_id, updated_at)");
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldV, int newV) {
        if (oldV < 2) {
            // v1.3: per-conversation provider/model + reply attribution.
            // Old conversations default to Gemini (null -> gemini in UI).
            addColumn(db, "conversations", "provider", "TEXT");
            addColumn(db, "conversations", "model", "TEXT");
            addColumn(db, "messages", "provider", "TEXT");
            addColumn(db, "messages", "model", "TEXT");
        }
    }

    private void addColumn(SQLiteDatabase db, String table, String col, String type) {
        try {
            db.execSQL("ALTER TABLE " + table + " ADD COLUMN " + col + " " + type);
        } catch (Exception ignored) {
            // column already exists
        }
    }

    // ---------------- projects ----------------
    public void upsertProject(Project p) {
        SQLiteDatabase db = getWritableDatabase();
        Project existing = getProject(p.id);
        ContentValues v = new ContentValues();
        v.put("id", p.id);
        v.put("name", existing != null && existing.name != null
                && !existing.name.equals(existing.label) ? existing.name : p.name);
        v.put("label", p.label);
        v.put("package_name", p.packageName);
        v.put("version_name", p.versionName);
        v.put("version_code", p.versionCode);
        v.put("sha256", p.sha256);
        v.put("size", p.size);
        v.put("apk_path", p.apkPath);
        v.put("report", p.report);
        v.put("condensed", p.condensed);
        v.put("created_at", existing != null ? existing.createdAt : p.createdAt);
        v.put("last_opened", p.lastOpened);
        db.insertWithOnConflict("projects", null, v, SQLiteDatabase.CONFLICT_REPLACE);
    }

    public Project getProject(String id) {
        Cursor c = getReadableDatabase().rawQuery(
                "SELECT * FROM projects WHERE id=?", new String[]{id});
        try {
            return c.moveToFirst() ? readProject(c) : null;
        } finally { c.close(); }
    }

    public List<Project> listProjects() {
        List<Project> out = new ArrayList<Project>();
        Cursor c = getReadableDatabase().rawQuery(
                "SELECT p.*, (SELECT COUNT(*) FROM messages m"
                        + " JOIN conversations cv ON m.conversation_id=cv.id"
                        + " WHERE cv.project_id=p.id) AS msg_count"
                        + " FROM projects p ORDER BY p.last_opened DESC", null);
        try {
            while (c.moveToNext()) {
                Project p = readProject(c);
                p.messageCount = c.getInt(c.getColumnIndexOrThrow("msg_count"));
                out.add(p);
            }
        } finally { c.close(); }
        return out;
    }

    private Project readProject(Cursor c) {
        Project p = new Project();
        p.id = c.getString(c.getColumnIndexOrThrow("id"));
        p.name = c.getString(c.getColumnIndexOrThrow("name"));
        p.label = c.getString(c.getColumnIndexOrThrow("label"));
        p.packageName = c.getString(c.getColumnIndexOrThrow("package_name"));
        p.versionName = c.getString(c.getColumnIndexOrThrow("version_name"));
        p.versionCode = c.getLong(c.getColumnIndexOrThrow("version_code"));
        p.sha256 = c.getString(c.getColumnIndexOrThrow("sha256"));
        p.size = c.getLong(c.getColumnIndexOrThrow("size"));
        p.apkPath = c.getString(c.getColumnIndexOrThrow("apk_path"));
        p.report = c.getString(c.getColumnIndexOrThrow("report"));
        p.condensed = c.getString(c.getColumnIndexOrThrow("condensed"));
        p.createdAt = c.getLong(c.getColumnIndexOrThrow("created_at"));
        p.lastOpened = c.getLong(c.getColumnIndexOrThrow("last_opened"));
        return p;
    }

    public void touchProject(String id) {
        ContentValues v = new ContentValues();
        v.put("last_opened", System.currentTimeMillis());
        getWritableDatabase().update("projects", v, "id=?", new String[]{id});
    }

    public void renameProject(String id, String name) {
        ContentValues v = new ContentValues();
        v.put("name", name);
        getWritableDatabase().update("projects", v, "id=?", new String[]{id});
    }

    public void deleteProject(String id) {
        SQLiteDatabase db = getWritableDatabase();
        db.execSQL("DELETE FROM messages WHERE conversation_id IN"
                + " (SELECT id FROM conversations WHERE project_id=?)",
                new Object[]{id});
        db.delete("conversations", "project_id=?", new String[]{id});
        db.delete("projects", "id=?", new String[]{id});
    }

    // ---------------- conversations ----------------
    public long createConversation(String projectId, String title) {
        ContentValues v = new ContentValues();
        if (projectId == null) v.putNull("project_id"); else v.put("project_id", projectId);
        v.put("title", title);
        v.put("draft", "");
        long now = System.currentTimeMillis();
        v.put("created_at", now);
        v.put("updated_at", now);
        return getWritableDatabase().insert("conversations", null, v);
    }

    public long createConversation(String projectId, String title,
                                   String provider, String model) {
        long id = createConversation(projectId, title);
        setConversationProvider(id, provider, model);
        return id;
    }

    public void setConversationProvider(long id, String provider, String model) {
        ContentValues v = new ContentValues();
        if (provider == null) v.putNull("provider"); else v.put("provider", provider);
        if (model == null) v.putNull("model"); else v.put("model", model);
        getWritableDatabase().update("conversations", v, "id=?",
                new String[]{String.valueOf(id)});
    }

    public Conversation getConversation(long id) {
        Cursor c = getReadableDatabase().rawQuery(
                "SELECT *, (SELECT COUNT(*) FROM messages WHERE conversation_id=conversations.id)"
                        + " AS msg_count FROM conversations WHERE id=?",
                new String[]{String.valueOf(id)});
        try {
            return c.moveToFirst() ? readConversation(c) : null;
        } finally { c.close(); }
    }

    /** projectId null -> general ideas chats. */
    public List<Conversation> listConversations(String projectId) {
        List<Conversation> out = new ArrayList<Conversation>();
        String sql = "SELECT *, (SELECT COUNT(*) FROM messages"
                + " WHERE conversation_id=conversations.id) AS msg_count"
                + " FROM conversations WHERE "
                + (projectId == null ? "project_id IS NULL" : "project_id=?")
                + " ORDER BY updated_at DESC";
        Cursor c = getReadableDatabase().rawQuery(sql,
                projectId == null ? null : new String[]{projectId});
        try {
            while (c.moveToNext()) out.add(readConversation(c));
        } finally { c.close(); }
        return out;
    }

    private Conversation readConversation(Cursor c) {
        Conversation cv = new Conversation();
        cv.id = c.getLong(c.getColumnIndexOrThrow("id"));
        int pi = c.getColumnIndexOrThrow("project_id");
        cv.projectId = c.isNull(pi) ? null : c.getString(pi);
        cv.title = c.getString(c.getColumnIndexOrThrow("title"));
        cv.draft = c.getString(c.getColumnIndexOrThrow("draft"));
        cv.createdAt = c.getLong(c.getColumnIndexOrThrow("created_at"));
        cv.updatedAt = c.getLong(c.getColumnIndexOrThrow("updated_at"));
        cv.messageCount = c.getInt(c.getColumnIndexOrThrow("msg_count"));
        int pri = c.getColumnIndex("provider");
        cv.provider = pri >= 0 && !c.isNull(pri) ? c.getString(pri) : null;
        int moi = c.getColumnIndex("model");
        cv.model = moi >= 0 && !c.isNull(moi) ? c.getString(moi) : null;
        return cv;
    }

    public void renameConversation(long id, String title) {
        ContentValues v = new ContentValues();
        v.put("title", title);
        getWritableDatabase().update("conversations", v, "id=?",
                new String[]{String.valueOf(id)});
    }

    public void deleteConversation(long id) {
        SQLiteDatabase db = getWritableDatabase();
        db.delete("messages", "conversation_id=?", new String[]{String.valueOf(id)});
        db.delete("conversations", "id=?", new String[]{String.valueOf(id)});
    }

    public void saveDraft(long conversationId, String draft) {
        ContentValues v = new ContentValues();
        v.put("draft", draft == null ? "" : draft);
        getWritableDatabase().update("conversations", v, "id=?",
                new String[]{String.valueOf(conversationId)});
    }

    // ---------------- messages ----------------
    public long addMessage(long conversationId, String role, String text) {
        SQLiteDatabase db = getWritableDatabase();
        ContentValues v = new ContentValues();
        v.put("conversation_id", conversationId);
        v.put("role", role);
        v.put("text", text);
        v.put("created_at", System.currentTimeMillis());
        long id = db.insert("messages", null, v);
        ContentValues up = new ContentValues();
        up.put("updated_at", System.currentTimeMillis());
        db.update("conversations", up, "id=?",
                new String[]{String.valueOf(conversationId)});
        return id;
    }

    public long addMessage(long conversationId, String role, String text,
                           String provider, String model) {
        long id = addMessage(conversationId, role, text);
        ContentValues v = new ContentValues();
        if (provider == null) v.putNull("provider"); else v.put("provider", provider);
        if (model == null) v.putNull("model"); else v.put("model", model);
        getWritableDatabase().update("messages", v, "id=?",
                new String[]{String.valueOf(id)});
        return id;
    }

    public List<Message> listMessages(long conversationId) {
        List<Message> out = new ArrayList<Message>();
        Cursor c = getReadableDatabase().rawQuery(
                "SELECT * FROM messages WHERE conversation_id=? ORDER BY id ASC",
                new String[]{String.valueOf(conversationId)});
        try {
            while (c.moveToNext()) {
                Message m = new Message();
                m.id = c.getLong(c.getColumnIndexOrThrow("id"));
                m.conversationId = conversationId;
                m.role = c.getString(c.getColumnIndexOrThrow("role"));
                m.text = c.getString(c.getColumnIndexOrThrow("text"));
                m.createdAt = c.getLong(c.getColumnIndexOrThrow("created_at"));
                int pri = c.getColumnIndex("provider");
                m.provider = pri >= 0 && !c.isNull(pri) ? c.getString(pri) : null;
                int moi = c.getColumnIndex("model");
                m.model = moi >= 0 && !c.isNull(moi) ? c.getString(moi) : null;
                out.add(m);
            }
        } finally { c.close(); }
        return out;
    }
}
