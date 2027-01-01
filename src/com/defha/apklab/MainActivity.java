package com.defha.apklab;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.ActivityInfo;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.content.pm.ProviderInfo;
import android.content.pm.ServiceInfo;
import android.content.pm.Signature;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.pdf.PdfRenderer;
import android.os.ParcelFileDescriptor;
import android.text.SpannableStringBuilder;
import android.text.Spanned;
import android.text.style.ForegroundColorSpan;
import android.text.style.BackgroundColorSpan;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.Editable;
import android.text.InputType;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.HorizontalScrollView;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.RelativeLayout;
import android.widget.ScrollView;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.MediaController;
import android.widget.SeekBar;
import android.widget.Toast;
import android.widget.VideoView;
import com.defha.apklab.core.ApkCompare;
import com.defha.apklab.core.Audit;
import com.defha.apklab.core.Recipes;
import com.defha.apklab.core.ArscEditor;
import com.defha.apklab.core.AxmlEditor;
import com.defha.apklab.core.AxmlParser;
import com.defha.apklab.core.HexDoc;
import com.defha.apklab.core.SmaliTools;
import com.defha.apklab.core.CertGen;
import com.defha.apklab.core.ContextBuilder;
import com.defha.apklab.core.DexIndex;
import com.defha.apklab.core.DexUnpack;
import com.defha.apklab.core.DexParser;
import com.defha.apklab.core.Explainer;
import com.defha.apklab.core.FileKnowledge;
import com.defha.apklab.core.KnowledgePack;
import com.defha.apklab.core.LocalAssistant;
import com.defha.apklab.core.NavState;
import com.defha.apklab.core.NavLayout;
import com.defha.apklab.core.PerfCache;
import com.defha.apklab.core.OfflineModel;
import com.defha.apklab.core.Pages;
import com.defha.apklab.core.PendingChanges;
import com.defha.apklab.core.SourceGen;
import com.defha.apklab.core.RenameTools;
import com.defha.apklab.core.ReplaceCheck;
import com.defha.apklab.core.SearchTools;
import com.defha.apklab.core.GeminiClient;
import com.defha.apklab.core.ProjectDb;
import com.defha.apklab.core.ProviderClient;
import com.defha.apklab.core.SecureKeyStore;
import com.defha.apklab.core.Signing;
import com.defha.apklab.core.TextTools;
import com.defha.apklab.core.Syntax;
import com.defha.apklab.core.DiffTools;
import com.defha.apklab.core.DualPane;
import com.defha.apklab.core.SqlTools;
import com.defha.apklab.core.SvgDoc;
import com.defha.apklab.core.NinePatch;
import com.defha.apklab.core.ElfTools;
import com.defha.apklab.core.ZipTools;
import com.defha.apklab.core.InstalledApps;
import com.defha.apklab.core.Colors;
import com.defha.apklab.core.AppTheme;
import com.defha.apklab.core.SourceProjects;
import com.defha.apklab.core.LibCatalog;
import com.defha.apklab.core.OnDeviceBuilder;
import java.io.ByteArrayInputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.security.KeyStore;
import java.security.MessageDigest;
import java.security.PrivateKey;
import java.security.cert.CertificateFactory;
import java.security.cert.X509Certificate;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.Enumeration;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class MainActivity extends Activity {
    private static int BLUE = 0xFF0A84FF;
    private static int BG = 0xFF0F1115;
    private static int SURFACE = 0xFF1A1E26;
    private static int SURFACE2 = 0xFF232936;
    private static int INK = 0xFFF2F4F8;
    private static int GRAY = 0xFF9AA3B2;
    private static final int GREEN = 0xFF30D158;
    private static final int RED = 0xFFFF453A;
    private static final int AMBER = 0xFFFF9F0A;

    private static final int REQ_PICK_APK = 1;
    private static final int REQ_SAVE_REPORT = 2;
    private static final int REQ_EXTRACT = 3;
    private static final int REQ_REPLACE_PICK = 4;
    private static final int REQ_SAVE_REBUILT = 5;
    private static final int REQ_IMPORT_KS = 6;
    private static final int REQ_EXPORT_KS = 7;
    private static final int REQ_PICK_APK_SIGN = 8;
    private static final int REQ_SAVE_SIGNED = 9;
    private static final int REQ_PICK_APK_VERIFY = 10;
    private static final int REQ_ADD_FILE = 11;
    private static final int REQ_REPLACE_ENTRY = 12;
    private static final int REQ_SAVE_SOURCE_ZIP = 13;
    private static final int REQ_IMPORT_SMALI_ZIP = 14;
    private static final int REQ_PICK_DB = 15;
    private static final int REQ_SAVE_CSV = 16;
    private static final int REQ_SAVE_DB = 17;
    private static final int REQ_PICK_SOURCE_ZIP = 18;
    private static final int REQ_EXPORT_SOURCE_ZIP = 19;

    private final ExecutorService bg = Executors.newCachedThreadPool();
    private final Handler ui = new Handler(Looper.getMainLooper());
    private ProjectDb db;
    private SharedPreferences prefs;

    private final List<View> pages = new ArrayList<View>();
    private final List<Button> tabButtons = new ArrayList<Button>();
    private int currentTab = 0;
    private FrameLayout drawerOverlay;
    private FrameLayout settingsFrame;
    private View settingsListView;
    private LinearLayout settingsListCol;
    private String settingsCategory;
    private LinearLayout toolsListCol;
    private EditText toolsSearch;
    private String toolsCategory = "الكل";
    private LinearLayout toolWorkCol;
    private final boolean[] pageBuilt = new boolean[NavLayout.PAGE_COUNT];
    private final PerfCache.Lru<Drawable> iconCache =
            new PerfCache.Lru<Drawable>(220);
    private String projectsSignature = "";
    private String dashboardSignature = "";
    private int installedShown = PerfCache.PAGE_SIZE;
    private long installedLoadedAt = 0;
    private String expandedProvider;
    private final Runnable installedSearchRun = new Runnable() {
        public void run() {
            installedShown = PerfCache.PAGE_SIZE;
            renderInstalledApps();
        }
    };
    private LinearLayout drawerCol;

    // projects tab sub-views
    private FrameLayout projectsFrame;
    private View projectsListView;
    private LinearLayout projectsCol;
    private TextView projectsStatus;
    private View workspaceView;
    private View codeView;
    private View reportView;
    private View classDetailView;
    private View fileDetailView;
    private View pagesView;
    private View pageDetailView;
    private ScrollView pagesScrollView;
    private ScrollView pageDetailScroll;
    private EditText pageSearch;
    private LinearLayout pageList;
    private TextView pageStatus;
    private List<Pages.Page> pagesList = new ArrayList<Pages.Page>();
    private Pages.Resolver pagesResolver;
    private java.util.Map<String, Pages.Node> layoutTrees =
            new java.util.HashMap<String, Pages.Node>();
    private String pagesLoadedFor = "";
    private Pages.Page detailPage;
    private LinearLayout pageDetailCol;
    private boolean previewGhost = true;
    private boolean previewOutline = false;
    private boolean previewDarkBg = false;
    private float previewZoom = 1f;
    private KnowledgePack knowledgePack;
    private boolean knowledgePackTried;
    private byte[] pendingSourceZip;
    private String pendingSourceName = "";
    // v1.5 workspace navigation
    private final NavState nav = new NavState();
    private LinearLayout workspaceBar;
    private final List<Button> barButtons = new ArrayList<Button>();
    private View chatReturnView;
    private String workspaceForKey = "";
    private ScrollView classScrollView;
    private ScrollView fileScrollView;
    private ScrollView reportScrollView;
    private ScrollView classDetailScroll;
    private ScrollView fileDetailScroll;
    private ScrollView editorScrollView;
    private EditText currentEditorText;
    private boolean editorDirty = false;

    // current workspace state
    private ProjectDb.Project currentProject;
    private ProjectDb.Conversation currentConv;
    private TextView wsDot;
    private Button wsProviderBtn;
    private TextView contextEstimate;
    private ScrollView chatScroll;
    private LinearLayout chatCol;
    private LinearLayout chipsCol;
    private EditText draftInput;
    private Switch contextSwitch;
    private TextView typingView;
    private LinearLayout chatErrorRow;
    private final List<String[]> chips = new ArrayList<String[]>(); // {label, content}
    private boolean sending = false;
    private int typingStep = 0;

    // code view state
    private String codeLoadedFor = "";
    private List<ZipTools.EntryInfo> entries = new ArrayList<ZipTools.EntryInfo>();
    private DexParser.Result dexResult;
    private DexIndex.Index dexIndex;
    private PendingChanges pendingChanges;
    private String pendingForProject = "";
    // file manager state
    private String currentFolder = "";
    private int fileCategory = FileKnowledge.CAT_ALL;
    private boolean sortBySize = false;
    private LinearLayout categoryRow;
    private TextView breadcrumbView;
    private LinearLayout pendingBar;
    private TextView pendingText;
    private boolean contentSearchMode = false;
    private boolean[] contentSearchCancel = {false};
    // class detail state
    private DexIndex.ClassInfo detailClass;
    private LinearLayout classDetailCol;
    private EditText memberSearch;
    private LinearLayout memberList;
    // file detail state
    private String detailEntry;
    private LinearLayout fileDetailCol;
    private android.media.MediaPlayer mediaPlayer;
    private SeekBar audioSeek;
    private TextView audioTime;
    private Button audioPlayBtn;
    private final Handler mediaHandler = new Handler(Looper.getMainLooper());
    // offline model state
    private LinearLayout offlineCol;
    private String downloadingModelId;
    private boolean[] downloadCancel = {false};
    private final java.util.Map<String, TextView> modelStatusViews =
            new java.util.HashMap<String, TextView>();
    private final java.util.Map<String, ProgressBar> modelProgressViews =
            new java.util.HashMap<String, ProgressBar>();
    private Button stopGenBtn;
    private TextView streamTextView;
    private String selectedEntry;
    private File pendingRebuilt;
    private EditText classSearch;
    private LinearLayout classList;
    private TextView classStatus;
    private EditText fileSearch;
    private LinearLayout fileList;
    private TextView fileStatus;
    private TextView selectedEntryView;
    private View classesPane;
    private View filesPane;
    private Button classesTabBtn;
    private Button filesTabBtn;
    // v1.8 dual pane + viewers state
    private final DualPane dualPane = new DualPane();
    private LinearLayout panesContainer;
    private LinearLayout paneBCol;
    private LinearLayout paneBList;
    private EditText paneBSearch;
    private TextView paneBBreadcrumb;
    private TextView paneBStatus;
    private LinearLayout paneBCategoryRow;
    private ScrollView paneBScroll;
    private Button dualToggleBtn;
    private TextView paneAHeader;
    private TextView paneBHeader;
    private boolean syntaxOn = true;
    private String compareFirstEntry;
    private String compareFirstClass;
    private byte[] pendingCsvBytes;
    private File pendingDbFile;
    private android.database.sqlite.SQLiteDatabase openDb;
    private String openDbEntry;
    private File openDbCacheFile;
    private boolean openDbFromApk;
    private PdfRenderer pdfRenderer;
    private ParcelFileDescriptor pdfFd;

    // report view
    private TextView reportTitle;
    private TextView reportMono;


    // tools
    private EditText toolInput;
    private EditText toolKey;
    private EditText toolIv;
    private TextView toolOutput;
    private TextView toolOpLabel;
    private String toolOp = "b64enc";

    // signing
    private TextView ksStatus;
    private EditText ksAlias;
    private EditText ksCn;
    private EditText ksStorePass;
    private EditText ksKeyPass;
    private TextView signStatus;
    private TextView verifyView;
    private File apkToSign;
    private File pendingSigned;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        db = ProjectDb.get(this);
        prefs = getSharedPreferences("apklab", MODE_PRIVATE);
        migratePrefsV12();
        syntaxOn = prefs.getBoolean("syntax_on", true);
        applyThemeFromPrefs();

        FrameLayout rootFrame = new FrameLayout(this);
        rootFrame.setBackgroundColor(BG);
        rootFrame.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);

        LinearLayout header = new LinearLayout(this);
        header.setOrientation(LinearLayout.HORIZONTAL);
        header.setGravity(Gravity.CENTER_VERTICAL);
        header.setPadding(dp(16), dp(14), dp(16), dp(8));
        LinearLayout headerText = new LinearLayout(this);
        headerText.setOrientation(LinearLayout.VERTICAL);
        TextView title = new TextView(this);
        title.setText("مختبر APK");
        title.setTextSize(24);
        title.setTypeface(Typeface.DEFAULT_BOLD);
        title.setTextColor(INK);
        headerText.addView(title);
        TextView sub = new TextView(this);
        sub.setText("هندسة وبرمجة التطبيقات من الجوال");
        sub.setTextSize(12);
        sub.setTextColor(GRAY);
        headerText.addView(sub);
        header.addView(headerText, new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        Button drawerBtn = smallBtn("☰", new View.OnClickListener() {
            public void onClick(View v) { openDrawer(); }
        });
        header.addView(drawerBtn);
        root.addView(header);

        FrameLayout content = new FrameLayout(this);
        root.addView(content, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
        pages.add(buildHomePage());
        pageBuilt[NavLayout.PAGE_HOME] = true;
        pages.add(buildProjectsTab());
        pageBuilt[NavLayout.PAGE_PROJECTS] = true;
        for (int i = NavLayout.PAGE_DEVICE; i < NavLayout.PAGE_COUNT; i++) {
            FrameLayout placeholder = new FrameLayout(this);
            placeholder.setBackgroundColor(BG);
            pages.add(placeholder);
        }
        for (View p : pages) content.addView(p);

        LinearLayout tabs = new LinearLayout(this);
        tabs.setOrientation(LinearLayout.HORIZONTAL);
        tabs.setBackgroundColor(0xFF151922);
        tabs.setPadding(dp(8), dp(6), dp(8), dp(10));
        String[] labels = NavLayout.TAB_LABELS;
        for (int i = 0; i < labels.length; i++) {
            final int idx = i;
            Button b = new Button(this);
            b.setText(labels[i]);
            b.setTextSize(12);
            b.setAllCaps(false);
            b.setSingleLine(true);
            b.setEllipsize(android.text.TextUtils.TruncateAt.END);
            b.setMinHeight(dp(48));
            b.setPadding(dp(2), dp(4), dp(2), dp(4));
            b.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) {
                    if (idx == NavLayout.TAB_MORE) openDrawer();
                    else showPage(idx);
                }
            });
            tabButtons.add(b);
            tabs.addView(b, new LinearLayout.LayoutParams(0,
                    ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        }
        root.addView(tabs);
        rootFrame.addView(root);

        drawerOverlay = buildDrawer();
        drawerOverlay.setVisibility(View.GONE);
        rootFrame.addView(drawerOverlay);

        setContentView(rootFrame);
        showPage(NavLayout.PAGE_HOME);
    }

    @Override
    protected void onPause() {
        super.onPause();
        saveDraft();
    }

    @Override
    public void onBackPressed() {
        if (drawerOverlay.getVisibility() == View.VISIBLE) {
            closeDrawer();
            return;
        }
        if (currentTab == NavLayout.PAGE_SETTINGS
                && settingsCategory != null) {
            showSettingsList();
            return;
        }
        if (currentTab != NavLayout.PAGE_PROJECTS) {
            if (currentTab != NavLayout.PAGE_HOME) {
                showPage(NavLayout.PAGE_HOME);
            } else {
                super.onBackPressed();
            }
            return;
        }
        String screen = currentScreen();
        if (NavState.EDITOR.equals(screen)) {
            closeEditorScreen();
            return;
        }
        if (NavState.CLASS_DETAIL.equals(screen)) {
            nav.popDeep();
            showSection(NavState.CODE);
            return;
        }
        if (NavState.FILE_DETAIL.equals(screen)) {
            stopMedia();
            nav.popDeep();
            showSection(NavState.FILES);
            refreshPendingBar();
            return;
        }
        if (NavState.PAGE_DETAIL.equals(screen)) {
            nav.popDeep();
            showSection(NavState.PAGES);
            return;
        }
        if (NavState.CODE.equals(screen) || NavState.PAGES.equals(screen)
                || NavState.FILES.equals(screen)
                || NavState.REPORT.equals(screen)) {
            showSection(NavState.CHAT);
            return;
        }
        if (NavState.CHAT.equals(screen)) {
            if (currentProject != null) {
                goBackFromChat();
            } else {
                saveDraft();
                showProjectsSub(projectsListView);
                refreshProjects();
                refreshWorkspaceBar();
            }
            return;
        }
        super.onBackPressed();
    }

    /** Build heavy pages only on first visit; shell shows instantly. */
    private void ensurePage(int idx) {
        if (idx < 0 || idx >= pages.size() || pageBuilt[idx]) return;
        View built;
        if (idx == NavLayout.PAGE_DEVICE) built = buildInstalledAppsPage();
        else if (idx == NavLayout.PAGE_TOOLS) built = buildToolsPage();
        else if (idx == NavLayout.PAGE_SIGNING) built = buildSigningPage();
        else if (idx == NavLayout.PAGE_SETTINGS) built = buildSettingsPage();
        else if (idx == NavLayout.PAGE_SOURCE) built = buildSourcePage();
        else if (idx == NavLayout.PAGE_LIBS) built = buildLibsPage();
        else return;
        ViewGroup parent = (ViewGroup) pages.get(idx).getParent();
        int at = parent.indexOfChild(pages.get(idx));
        parent.removeViewAt(at);
        built.setVisibility(View.GONE);
        parent.addView(built, at);
        pages.set(idx, built);
        pageBuilt[idx] = true;
        if (idx == NavLayout.PAGE_SIGNING) refreshKeystoreStatus();
    }

    private void showPage(int idx) {
        ensurePage(idx);
        currentTab = idx;
        int highlight = NavLayout.tabForPage(idx);
        for (int i = 0; i < pages.size(); i++) {
            pages.get(i).setVisibility(i == idx ? View.VISIBLE : View.GONE);
        }
        for (int i = 0; i < tabButtons.size(); i++) {
            Button b = tabButtons.get(i);
            if (i == highlight) {
                b.setBackground(rounded(BLUE, 14));
                b.setTextColor(Color.WHITE);
                b.setTypeface(Typeface.DEFAULT_BOLD);
            } else {
                b.setBackground(rounded(Color.TRANSPARENT, 14));
                b.setTextColor(GRAY);
                b.setTypeface(Typeface.DEFAULT);
            }
        }
        if (idx == NavLayout.PAGE_HOME) refreshDashboard();
        if (idx == NavLayout.PAGE_PROJECTS) refreshProjects();
        if (idx == NavLayout.PAGE_DEVICE) loadInstalledApps();
        if (idx == NavLayout.PAGE_SETTINGS) refreshSettingsList();
        if (idx == NavLayout.PAGE_SOURCE) refreshSourcePage();
        if (idx == NavLayout.PAGE_LIBS) refreshLibsPage();
    }

    // ================= Projects list =================
    private View buildProjectsTab() {
        projectsFrame = new FrameLayout(this);
        LinearLayout wrapper = new LinearLayout(this);
        wrapper.setOrientation(LinearLayout.VERTICAL);
        wrapper.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        workspaceBar = buildWorkspaceBar();
        workspaceBar.setVisibility(View.GONE);
        wrapper.addView(workspaceBar);

        LinearLayout col = pageColumn();
        LinearLayout head = row();
        head.setGravity(Gravity.CENTER_VERTICAL);
        TextView headTitle = title("مشاريعي");
        head.addView(headTitle, new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        head.addView(smallBtn("+ ملف APK", new View.OnClickListener() {
            public void onClick(View v) { pickFile(REQ_PICK_APK, "*/*"); }
        }));
        col.addView(head);
        projectsStatus = body("");
        projectsStatus.setVisibility(View.GONE);
        col.addView(projectsStatus);
        projectsCol = new LinearLayout(this);
        projectsCol.setOrientation(LinearLayout.VERTICAL);
        col.addView(projectsCol);
        projectsListView = scroll(col);
        projectsFrame.addView(projectsListView);
        wrapper.addView(projectsFrame, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
        return wrapper;
    }

    /** Persistent project bar: المحادثة | الكود | الملفات | التقرير. */
    private LinearLayout buildWorkspaceBar() {
        LinearLayout bar = row();
        bar.setBackgroundColor(0xFF151922);
        bar.setPadding(dp(8), dp(6), dp(8), dp(6));
        String[][] sections = {
                {NavState.CHAT, "المحادثة"},
                {NavState.CODE, "الكود"},
                {NavState.PAGES, "الصفحات"},
                {NavState.FILES, "الملفات"},
                {NavState.REPORT, "التقرير"}};
        for (final String[] sec : sections) {
            Button b = btn(sec[1], false, new View.OnClickListener() {
                public void onClick(View v) {
                    if (NavState.CHAT.equals(sec[0])) {
                        String cur = currentScreen();
                        if (!NavState.CHAT.equals(cur)) {
                            nav.openChatFrom(cur);
                            chatReturnView = viewForScreen(cur);
                        }
                    }
                    showSection(sec[0]);
                }
            });
            b.setTextSize(13);
            b.setPadding(dp(2), dp(4), dp(2), dp(4));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    0, dp(48), 1f);
            lp.setMargins(dp(3), dp(2), dp(3), dp(2));
            b.setLayoutParams(lp);
            barButtons.add(b);
            bar.addView(b);
        }
        return bar;
    }

    private View viewForScreen(String screen) {
        if (NavState.EDITOR.equals(screen)) return editorView;
        if (NavState.CLASS_DETAIL.equals(screen)) return classDetailView;
        if (NavState.FILE_DETAIL.equals(screen)) return fileDetailView;
        if (NavState.PAGE_DETAIL.equals(screen)) return pageDetailView;
        if (NavState.PAGES.equals(screen)) return pagesView;
        if (NavState.CODE.equals(screen) || NavState.FILES.equals(screen)) {
            return codeView;
        }
        if (NavState.REPORT.equals(screen)) return reportView;
        if (NavState.CHAT.equals(screen)) return workspaceView;
        return projectsListView;
    }

    private String currentScreen() {
        if (editorView != null
                && editorView.getVisibility() == View.VISIBLE) {
            return NavState.EDITOR;
        }
        if (classDetailView != null
                && classDetailView.getVisibility() == View.VISIBLE) {
            return NavState.CLASS_DETAIL;
        }
        if (fileDetailView != null
                && fileDetailView.getVisibility() == View.VISIBLE) {
            return NavState.FILE_DETAIL;
        }
        if (pageDetailView != null
                && pageDetailView.getVisibility() == View.VISIBLE) {
            return NavState.PAGE_DETAIL;
        }
        if (pagesView != null
                && pagesView.getVisibility() == View.VISIBLE) {
            return NavState.PAGES;
        }
        if (codeView != null && codeView.getVisibility() == View.VISIBLE) {
            return classesPane != null
                    && classesPane.getVisibility() == View.VISIBLE
                    ? NavState.CODE : NavState.FILES;
        }
        if (reportView != null
                && reportView.getVisibility() == View.VISIBLE) {
            return NavState.REPORT;
        }
        if (workspaceView != null
                && workspaceView.getVisibility() == View.VISIBLE) {
            return NavState.CHAT;
        }
        return NavState.PROJECTS;
    }

    private ScrollView scrollViewFor(String screen) {
        if (NavState.CHAT.equals(screen)) return chatScroll;
        if (NavState.CODE.equals(screen)) return classScrollView;
        if (NavState.FILES.equals(screen)) return fileScrollView;
        if (NavState.REPORT.equals(screen)) return reportScrollView;
        if (NavState.CLASS_DETAIL.equals(screen)) return classDetailScroll;
        if (NavState.FILE_DETAIL.equals(screen)) return fileDetailScroll;
        if (NavState.PAGES.equals(screen)) return pagesScrollView;
        if (NavState.PAGE_DETAIL.equals(screen)) return pageDetailScroll;
        if (NavState.EDITOR.equals(screen)) return editorScrollView;
        return null;
    }

    private void saveScrollOf(String screen) {
        ScrollView sv = scrollViewFor(screen);
        if (sv != null) nav.saveScroll(screen, sv.getScrollY());
    }

    private void restoreScrollOf(final String screen) {
        final ScrollView sv = scrollViewFor(screen);
        if (sv == null) return;
        final int y = nav.scrollFor(screen);
        sv.post(new Runnable() {
            public void run() { sv.scrollTo(0, y); }
        });
    }

    private void refreshWorkspaceBar() {
        if (workspaceBar == null) return;
        String screen = currentScreen();
        boolean show = currentProject != null
                && !NavState.PROJECTS.equals(screen);
        workspaceBar.setVisibility(show ? View.VISIBLE : View.GONE);
        String active = nav.sectionForScreen(screen);
        String[] order = {NavState.CHAT, NavState.CODE, NavState.PAGES,
                NavState.FILES, NavState.REPORT};
        for (int i = 0; i < barButtons.size() && i < order.length; i++) {
            Button b = barButtons.get(i);
            boolean on = order[i].equals(active);
            b.setBackground(rounded(on ? BLUE : SURFACE2, 14));
            b.setTextColor(on ? Color.WHITE : INK);
            b.setTypeface(on ? Typeface.DEFAULT_BOLD : Typeface.DEFAULT);
        }
    }

    /** Switch workspace section, preserving each section's state. */
    private void showSection(String section) {
        if (currentProject == null) return;
        saveDraft();
        saveScrollOf(currentScreen());
        nav.setSection(section);
        if (NavState.CHAT.equals(section)) {
            if (workspaceView == null) {
                openConversation(currentProject, currentConv);
                return;
            }
            showProjectsSub(workspaceView);
            refreshConnDot();
            restoreScrollOf(NavState.CHAT);
        } else if (NavState.CODE.equals(section)
                || NavState.FILES.equals(section)) {
            if (codeView == null) {
                codeView = buildCodeView();
                projectsFrame.addView(codeView);
            }
            showCodePane(NavState.CODE.equals(section));
            showProjectsSub(codeView);
            loadCodeData();
            restoreScrollOf(section);
        } else if (NavState.PAGES.equals(section)) {
            if (pagesView == null) {
                pagesView = buildPagesView();
                projectsFrame.addView(pagesView);
            }
            showProjectsSub(pagesView);
            loadPagesData(false);
            restoreScrollOf(NavState.PAGES);
        } else if (NavState.REPORT.equals(section)) {
            openReport();
            restoreScrollOf(NavState.REPORT);
        }
        refreshWorkspaceBar();
    }

    /** «💬 اسأل عن هذا»: jump to project chat with context, back returns. */
    private void askAboutCurrent(String chipLabel, String chipContent,
                                 String question) {
        String cur = currentScreen();
        nav.openChatFrom(cur);
        chatReturnView = viewForScreen(cur);
        saveScrollOf(cur);
        askInChat(null, chipLabel, chipContent, question, false);
    }

    private void goBackFromChat() {
        saveDraft();
        String target = nav.backTarget(NavState.CHAT);
        if (!NavState.PROJECTS.equals(target) && chatReturnView != null) {
            nav.consumeChatReturn();
            View back = chatReturnView;
            chatReturnView = null;
            nav.setSection(nav.sectionForScreen(target));
            showProjectsSub(back);
            restoreScrollOf(target);
            refreshWorkspaceBar();
            return;
        }
        nav.clearChatReturn();
        chatReturnView = null;
        showProjectsSub(projectsListView);
        refreshProjects();
        refreshWorkspaceBar();
    }

    private void showProjectsSub(View view) {
        if (projectsListView != null) {
            projectsListView.setVisibility(view == projectsListView ? View.VISIBLE : View.GONE);
        }
        if (workspaceView != null) {
            workspaceView.setVisibility(view == workspaceView ? View.VISIBLE : View.GONE);
        }
        if (codeView != null) {
            codeView.setVisibility(view == codeView ? View.VISIBLE : View.GONE);
        }
        if (reportView != null) {
            reportView.setVisibility(view == reportView ? View.VISIBLE : View.GONE);
        }
        if (classDetailView != null) {
            classDetailView.setVisibility(
                    view == classDetailView ? View.VISIBLE : View.GONE);
        }
        if (fileDetailView != null) {
            fileDetailView.setVisibility(
                    view == fileDetailView ? View.VISIBLE : View.GONE);
        }
        if (editorView != null) {
            editorView.setVisibility(
                    view == editorView ? View.VISIBLE : View.GONE);
        }
        if (pagesView != null) {
            pagesView.setVisibility(
                    view == pagesView ? View.VISIBLE : View.GONE);
        }
        if (pageDetailView != null) {
            pageDetailView.setVisibility(
                    view == pageDetailView ? View.VISIBLE : View.GONE);
        }
        refreshWorkspaceBar();
    }

    private void refreshProjects() {
        refreshDashboard();
        if (projectsCol == null) return;
        List<ProjectDb.Project> projects = db.listProjects();
        List<String> parts = new ArrayList<String>();
        for (ProjectDb.Project p : projects) {
            parts.add(p.id + ":" + p.name + ":" + p.lastOpened + ":"
                    + p.messageCount);
        }
        String sig = PerfCache.signature(parts);
        if (sig.equals(projectsSignature)
                && projectsCol.getChildCount() > 0) {
            return; // unchanged: keep views, no re-parse/rebuild
        }
        projectsSignature = sig;
        projectsCol.removeAllViews();
        if (projects.isEmpty()) {
            LinearLayout empty = card();
            empty.addView(body("لا مشاريع بعد. اختر أول تطبيق APK وابدأ."));
            projectsCol.addView(empty);
            return;
        }
        SimpleDateFormat f = new SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US);
        for (final ProjectDb.Project p : projects) {
            LinearLayout c = card();
            LinearLayout top = row();
            top.setGravity(Gravity.CENTER_VERTICAL);
            ImageView icon = new ImageView(this);
            LinearLayout.LayoutParams iconLp = new LinearLayout.LayoutParams(dp(46), dp(46));
            iconLp.setMargins(dp(4), dp(2), dp(10), dp(2));
            icon.setLayoutParams(iconLp);
            icon.setBackground(rounded(SURFACE2, 12));
            loadIconAsync(icon, "proj:" + p.id, new IconLoader() {
                public Drawable load() { return loadProjectIcon(p); }
            });
            top.addView(icon);
            LinearLayout texts = new LinearLayout(this);
            texts.setOrientation(LinearLayout.VERTICAL);
            TextView name = new TextView(this);
            name.setText(p.name != null && p.name.length() > 0 ? p.name : p.label);
            name.setTextSize(17);
            name.setTypeface(Typeface.DEFAULT_BOLD);
            name.setTextColor(INK);
            texts.addView(name);
            TextView meta = body(p.packageName + "  •  " + p.versionName
                    + " (" + p.versionCode + ")  •  " + humanSize(p.size));
            meta.setTextSize(12);
            texts.addView(meta);
            TextView meta2 = body("آخر فتح: " + f.format(new Date(p.lastOpened))
                    + "  •  رسائل: " + p.messageCount);
            meta2.setTextSize(12);
            texts.addView(meta2);
            top.addView(texts, new LinearLayout.LayoutParams(0,
                    ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
            c.addView(top);
            c.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) { openProject(p.id); }
            });
            c.setOnLongClickListener(new View.OnLongClickListener() {
                public boolean onLongClick(View v) {
                    projectMenu(p);
                    return true;
                }
            });
            projectsCol.addView(c);
        }
    }

    private Drawable loadProjectIcon(ProjectDb.Project p) {
        try {
            File apk = new File(p.apkPath);
            if (!apk.exists()) return null;
            PackageManager pm = getPackageManager();
            PackageInfo pi = pm.getPackageArchiveInfo(apk.getAbsolutePath(), 0);
            if (pi == null) return null;
            pi.applicationInfo.sourceDir = apk.getAbsolutePath();
            pi.applicationInfo.publicSourceDir = apk.getAbsolutePath();
            return pi.applicationInfo.loadIcon(pm);
        } catch (Exception e) {
            return null;
        }
    }

    private interface IconLoader { Drawable load(); }

    /** Cached async icon: placeholder instantly, decode off UI thread. */
    private void loadIconAsync(final ImageView iv, final String key,
                               final IconLoader loader) {
        Drawable cached = iconCache.get(key);
        if (cached != null) {
            iv.setImageDrawable(cached);
            return;
        }
        iv.setTag(key);
        bg.execute(new Runnable() {
            public void run() {
                final Drawable d = loader.load();
                if (d != null) iconCache.put(key, d);
                runOnUiThread(new Runnable() {
                    public void run() {
                        if (d != null && key.equals(iv.getTag())) {
                            iv.setImageDrawable(d);
                        }
                    }
                });
            }
        });
    }

    private void projectMenu(final ProjectDb.Project p) {
        final String[] items = {"فتح المشروع", "إعادة تسمية المشروع", "حذف المشروع"};
        new AlertDialog.Builder(this)
                .setTitle(p.name)
                .setItems(items, (dialog, which) -> {
                    if (which == 0) openProject(p.id);
                    else if (which == 1) renameProjectDialog(p);
                    else deleteProjectDialog(p);
                })
                .show();
    }

    private void renameProjectDialog(final ProjectDb.Project p) {
        final EditText input = input("اسم المشروع", false, false);
        input.setText(p.name);
        new AlertDialog.Builder(this)
                .setTitle("إعادة تسمية المشروع")
                .setView(input)
                .setPositiveButton("حفظ", (d, w) -> {
                    String name = input.getText().toString().trim();
                    if (name.length() > 0) {
                        db.renameProject(p.id, name);
                        refreshProjects();
                    }
                })
                .setNegativeButton("إلغاء", null)
                .show();
    }

    private void deleteProjectDialog(final ProjectDb.Project p) {
        new AlertDialog.Builder(this)
                .setTitle("حذف المشروع؟")
                .setMessage("بينحذف «" + p.name + "» مع نسخة التطبيق المحفوظة وكل محادثاته. ما يتراجع.")
                .setPositiveButton("حذف", (d, w) -> {
                    db.deleteProject(p.id);
                    File dir = new File(getFilesDir(), "projects/" + p.id);
                    deleteRecursive(dir);
                    if (currentProject != null && currentProject.id.equals(p.id)) {
                        currentProject = null;
                        currentConv = null;
                        showProjectsSub(projectsListView);
                    }
                    refreshProjects();
                    toast("حُذف المشروع");
                })
                .setNegativeButton("إلغاء", null)
                .show();
    }

    private void deleteRecursive(File f) {
        if (f == null || !f.exists()) return;
        if (f.isDirectory()) {
            File[] kids = f.listFiles();
            if (kids != null) for (File k : kids) deleteRecursive(k);
        }
        f.delete();
    }

    /** Import a picked APK as a saved project, then open its workspace. */
    private void importProject(final File picked, final String displayName) {
        projectsStatus.setText("جارٍ حفظ المشروع وفحصه…");
        bg.execute(new Runnable() {
            public void run() {
                try {
                    PackageManager pm = getPackageManager();
                    PackageInfo pi = pm.getPackageArchiveInfo(picked.getAbsolutePath(), 0);
                    if (pi == null) {
                        throw new Exception("لم يتعرّف النظام على الملف كتطبيق صالح");
                    }
                    pi.applicationInfo.sourceDir = picked.getAbsolutePath();
                    pi.applicationInfo.publicSourceDir = picked.getAbsolutePath();
                    String label = String.valueOf(pi.applicationInfo.loadLabel(pm));
                    long versionCode = Build.VERSION.SDK_INT >= 28
                            ? pi.getLongVersionCode() : pi.versionCode;
                    String sha = hashFile(picked, "SHA-256");
                    String id = ContextBuilder.projectId(pi.packageName, versionCode, sha);
                    File dir = new File(getFilesDir(), "projects/" + id);
                    if (!dir.exists()) dir.mkdirs();
                    File dest = new File(dir, "app.apk");
                    if (!dest.exists() || dest.length() != picked.length()) {
                        copyFile(picked, dest);
                    }
                    String report = buildReport(dest, displayName);
                    ProjectDb.Project p = new ProjectDb.Project();
                    p.id = id;
                    p.name = label;
                    p.label = label;
                    p.packageName = pi.packageName;
                    p.versionName = pi.versionName == null ? "" : pi.versionName;
                    p.versionCode = versionCode;
                    p.sha256 = sha;
                    p.size = dest.length();
                    p.apkPath = dest.getAbsolutePath();
                    p.report = report;
                    p.condensed = ContextBuilder.condensedReport(report, 4000);
                    long now = System.currentTimeMillis();
                    p.createdAt = now;
                    p.lastOpened = now;
                    db.upsertProject(p);
                    final String pid = id;
                    runOnUiThread(new Runnable() {
                        public void run() {
                            projectsStatus.setText("");
                            refreshProjects();
                            openProject(pid);
                        }
                    });
                } catch (final Exception e) {
                    runOnUiThread(new Runnable() {
                        public void run() {
                            projectsStatus.setText("فشل حفظ المشروع: " + err(e));
                        }
                    });
                }
            }
        });
    }

    private void openProject(String projectId) {
        ProjectDb.Project p = db.getProject(projectId);
        if (p == null) { toast("المشروع غير موجود"); return; }
        db.touchProject(projectId);
        List<ProjectDb.Conversation> convs = db.listConversations(projectId);
        long convId;
        if (convs.isEmpty()) {
            convId = db.createConversation(projectId, "محادثة المشروع",
                    activeProvider(), pModel(activeProvider()));
        } else {
            convId = convs.get(0).id;
        }
        openConversation(p, db.getConversation(convId));
    }

    private void newIdeasChat() {
        long id = db.createConversation(null, "دردشة أفكار",
                activeProvider(), pModel(activeProvider()));
        openConversation(null, db.getConversation(id));
    }

    // ================= Workspace / chat =================
    private void openConversation(ProjectDb.Project project, ProjectDb.Conversation conv) {
        saveDraft();
        currentProject = project;
        currentConv = conv;
        if (currentConv != null && !isProvider(currentConv.provider)) {
            // pre-v1.3 conversation: defaults to Gemini
            currentConv.provider = "gemini";
            currentConv.model = pModel("gemini");
            db.setConversationProvider(currentConv.id, "gemini", currentConv.model);
        }
        String key = (project != null ? project.id : "ideas") + ":"
                + (conv != null ? conv.id : 0);
        boolean sameProject = project != null
                && project.id.equals(nav.projectId());
        if (key.equals(workspaceForKey) && workspaceView != null) {
            // same conversation: keep scroll/draft/chips exactly as left
            showPage(NavLayout.PAGE_PROJECTS);
            nav.setSection(NavState.CHAT);
            showProjectsSub(workspaceView);
            refreshConnDot();
            closeDrawer();
            return;
        }
        if (!sameProject) {
            // switching project (or to ideas): deep screens belong to the
            // old project, reset them; same-project conv switch keeps them
            nav.resetForProject(project != null ? project.id : "");
            chatReturnView = null;
            codeLoadedFor = "";
            detailClass = null;
            detailEntry = null;
            currentFolder = "";
            fileCategory = FileKnowledge.CAT_ALL;
            contentSearchMode = false;
            View[] stale = {codeView, reportView, classDetailView,
                    fileDetailView, editorView, pagesView, pageDetailView};
            for (View v : stale) {
                if (v != null && v.getParent() != null) {
                    ((ViewGroup) v.getParent()).removeView(v);
                }
            }
            codeView = null;
            reportView = null;
            classDetailView = null;
            fileDetailView = null;
            editorView = null;
            pagesView = null;
            pageDetailView = null;
            pagesLoadedFor = "";
            detailPage = null;
            editorDirty = false;
        }
        chips.clear();
        if (workspaceView != null && workspaceView.getParent() != null) {
            ((ViewGroup) workspaceView.getParent()).removeView(workspaceView);
        }
        workspaceView = buildWorkspace();
        workspaceForKey = key;
        projectsFrame.addView(workspaceView);
        showPage(NavLayout.PAGE_PROJECTS);
        nav.setSection(NavState.CHAT);
        showProjectsSub(workspaceView);
        loadChatMessages();
        closeDrawer();
    }

    private View buildWorkspace() {
        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);

        // header
        LinearLayout head = new LinearLayout(this);
        head.setOrientation(LinearLayout.HORIZONTAL);
        head.setGravity(Gravity.CENTER_VERTICAL);
        head.setBackgroundColor(SURFACE);
        head.setPadding(dp(10), dp(8), dp(10), dp(8));
        head.addView(smallBtn("☰", new View.OnClickListener() {
            public void onClick(View v) { openConversationsDrawer(); }
        }));
        LinearLayout texts = new LinearLayout(this);
        texts.setOrientation(LinearLayout.VERTICAL);
        texts.setPadding(dp(8), 0, dp(8), 0);
        TextView name = new TextView(this);
        name.setText(currentProject != null ? currentProject.name
                : (currentConv != null ? currentConv.title : "دردشة أفكار"));
        name.setTextSize(17);
        name.setTypeface(Typeface.DEFAULT_BOLD);
        name.setTextColor(INK);
        name.setMaxLines(1);
        name.setSingleLine(true);
        name.setEllipsize(android.text.TextUtils.TruncateAt.END);
        texts.addView(name);
        LinearLayout subRow = row();
        subRow.setGravity(Gravity.CENTER_VERTICAL);
        wsDot = new TextView(this);
        wsDot.setText("●");
        wsDot.setTextSize(11);
        subRow.addView(wsDot);
        TextView sub = new TextView(this);
        sub.setText(currentProject != null
                ? " " + currentProject.packageName + " • " + currentProject.versionName
                : " أفكار هندسة وبرمجة");
        sub.setTextSize(12);
        sub.setTextColor(GRAY);
        sub.setMaxLines(1);
        sub.setSingleLine(true);
        sub.setEllipsize(android.text.TextUtils.TruncateAt.END);
        subRow.addView(sub, new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        texts.addView(subRow);
        head.addView(texts, new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        head.addView(smallBtn("رجوع", new View.OnClickListener() {
            public void onClick(View v) {
                if (currentProject != null) {
                    goBackFromChat();
                } else {
                    saveDraft();
                    showProjectsSub(projectsListView);
                    refreshProjects();
                    refreshWorkspaceBar();
                }
            }
        }));
        col.addView(head);

        // Provider/model switcher: its OWN full-width row under the header
        // (v1.5 fix — it used to squeeze into a vertical pill in the header).
        LinearLayout providerRow = row();
        providerRow.setGravity(Gravity.CENTER_VERTICAL);
        providerRow.setBackgroundColor(SURFACE);
        providerRow.setPadding(dp(10), dp(2), dp(10), dp(8));
        TextView providerLabel = body("المزود والنموذج:");
        providerLabel.setSingleLine(true);
        providerRow.addView(providerLabel);
        wsProviderBtn = btn("", false, new View.OnClickListener() {
            public void onClick(View v) { quickSwitchDialog(); }
        });
        wsProviderBtn.setTextSize(15);
        wsProviderBtn.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams provLp = new LinearLayout.LayoutParams(
                0, dp(48), 1f);
        provLp.setMargins(dp(6), dp(2), dp(6), dp(2));
        wsProviderBtn.setLayoutParams(provLp);
        providerRow.addView(wsProviderBtn);
        col.addView(providerRow);

        // Project actions: own full-width row, equal weights, never squeezed
        LinearLayout actionsRow = row();
        actionsRow.setBackgroundColor(SURFACE);
        actionsRow.setPadding(dp(10), 0, dp(10), dp(8));
        actionsRow.addView(btn("تصدير المحادثة", false,
                new View.OnClickListener() {
                    public void onClick(View v) { exportConversation(); }
                }), weight1());
        col.addView(actionsRow);

        // messages
        chatScroll = new ScrollView(this);
        chatCol = new LinearLayout(this);
        chatCol.setOrientation(LinearLayout.VERTICAL);
        chatCol.setPadding(dp(12), dp(10), dp(12), dp(10));
        chatScroll.addView(chatCol);
        col.addView(chatScroll, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

        LinearLayout typingRow = row();
        typingRow.setGravity(Gravity.CENTER_VERTICAL);
        typingRow.setPadding(dp(12), 0, dp(12), 0);
        typingView = body("");
        typingView.setPadding(dp(4), dp(2), dp(4), dp(2));
        typingView.setVisibility(View.GONE);
        typingRow.addView(typingView, new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        stopGenBtn = smallBtn("إيقاف التوليد", new View.OnClickListener() {
            public void onClick(View v) { OfflineEngine.get().cancel(); }
        });
        stopGenBtn.setVisibility(View.GONE);
        typingRow.addView(stopGenBtn);
        col.addView(typingRow);

        chatErrorRow = row();
        chatErrorRow.setGravity(Gravity.CENTER_VERTICAL);
        chatErrorRow.setPadding(dp(12), dp(2), dp(12), dp(2));
        chatErrorRow.setVisibility(View.GONE);
        col.addView(chatErrorRow);

        // chips
        HorizontalScrollView chipsScroll = new HorizontalScrollView(this);
        chipsCol = new LinearLayout(this);
        chipsCol.setOrientation(LinearLayout.HORIZONTAL);
        chipsCol.setPadding(dp(10), dp(2), dp(10), dp(2));
        chipsScroll.addView(chipsCol);
        col.addView(chipsScroll);

        // context toggle + input
        if (currentProject != null) {
            LinearLayout toggleRow = row();
            toggleRow.setGravity(Gravity.CENTER_VERTICAL);
            toggleRow.setPadding(dp(14), dp(2), dp(14), 0);
            TextView toggleLabel = body("إرفاق ملخص المشروع مع كل رسالة");
            toggleRow.addView(toggleLabel, new LinearLayout.LayoutParams(0,
                    ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
            contextSwitch = new Switch(this);
            contextSwitch.setChecked(prefs.getBoolean("ctx_toggle", true));
            contextSwitch.setOnCheckedChangeListener((b, checked) -> {
                prefs.edit().putBoolean("ctx_toggle", checked).apply();
                updateContextEstimate();
            });
            toggleRow.addView(contextSwitch);
            col.addView(toggleRow);
        } else {
            contextSwitch = null;
        }

        contextEstimate = body("");
        contextEstimate.setTextSize(12);
        contextEstimate.setPadding(dp(14), dp(2), dp(14), 0);
        col.addView(contextEstimate);

        LinearLayout inputRow = row();
        inputRow.setGravity(Gravity.BOTTOM);
        inputRow.setPadding(dp(10), dp(4), dp(10), dp(10));
        draftInput = input(currentProject != null
                ? "اسأل عن هذا التطبيق…" : "اكتب فكرتك أو سؤالك…", true, false);
        draftInput.setMinLines(1);
        draftInput.setMaxLines(5);
        if (currentConv != null && currentConv.draft != null) {
            draftInput.setText(currentConv.draft);
        }
        draftInput.addTextChangedListener(new TextWatcher() {
            public void beforeTextChanged(CharSequence s, int a, int b, int c) {}
            public void onTextChanged(CharSequence s, int a, int b, int c) {}
            public void afterTextChanged(Editable s) {
                if (currentConv != null) {
                    db.saveDraft(currentConv.id, s.toString());
                }
                updateContextEstimate();
            }
        });
        inputRow.addView(draftInput, new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        Button send = btn("إرسال", true, new View.OnClickListener() {
            public void onClick(View v) { sendChat(); }
        });
        LinearLayout.LayoutParams sendLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        sendLp.setMargins(dp(6), dp(5), 0, dp(5));
        send.setLayoutParams(sendLp);
        inputRow.addView(send);
        col.addView(inputRow);

        refreshConnDot();
        renderChips();
        return col;
    }

    private void saveDraft() {
        if (currentConv != null && draftInput != null) {
            try { db.saveDraft(currentConv.id, draftInput.getText().toString()); }
            catch (Exception ignored) {}
        }
    }

    private void loadChatMessages() {
        chatCol.removeAllViews();
        if (currentConv == null) return;
        List<ProjectDb.Message> messages = db.listMessages(currentConv.id);
        if (messages.isEmpty()) {
            TextView hint = body(currentProject != null
                    ? "محادثة هذا المشروع محفوظة هنا. اسأل عن الكلاسات أو الملفات أو أي خطأ، أو افتح «الكود» واختر كلاسًا واسأل عنه."
                    : "دردشة أفكار للهندسة والبرمجة، محفوظة وتقدر ترجع لها من القائمة الجانبية.");
            hint.setGravity(Gravity.CENTER);
            hint.setPadding(dp(20), dp(30), dp(20), dp(10));
            chatCol.addView(hint);
        }
        for (ProjectDb.Message m : messages) {
            chatCol.addView(messageBubble(m.role, m.text));
            if (!"user".equals(m.role) && m.model != null) {
                TextView note = body("المزود: " + providerName(m.provider)
                        + " • النموذج المستخدم: " + m.model);
                note.setTextSize(12);
                chatCol.addView(note);
            }
        }
        scrollChatToBottom();
    }

    private void scrollChatToBottom() {
        if (chatScroll == null) return;
        chatScroll.post(new Runnable() {
            public void run() { chatScroll.fullScroll(View.FOCUS_DOWN); }
        });
    }

    private View messageBubble(final String role, final String text) {
        boolean user = "user".equals(role);
        LinearLayout wrap = new LinearLayout(this);
        wrap.setOrientation(LinearLayout.VERTICAL);
        wrap.setGravity(user ? Gravity.END : Gravity.START);
        LinearLayout bubble = new LinearLayout(this);
        bubble.setOrientation(LinearLayout.VERTICAL);
        bubble.setBackground(rounded(user ? BLUE : SURFACE, 16));
        bubble.setPadding(dp(12), dp(9), dp(12), dp(9));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.setMargins(user ? dp(40) : dp(4), dp(4), user ? dp(4) : dp(40), dp(4));
        bubble.setLayoutParams(lp);
        addRichText(bubble, text, user);
        bubble.setOnLongClickListener(new View.OnLongClickListener() {
            public boolean onLongClick(View v) {
                copyText(text);
                toast("نُسخت الرسالة");
                return true;
            }
        });
        wrap.addView(bubble);
        return wrap;
    }

    /** Renders text with ``` code blocks (monospace, LTR, copy button). */
    private void addRichText(LinearLayout parent, String text, boolean user) {
        String[] parts = text.split("```", -1);
        for (int i = 0; i < parts.length; i++) {
            String part = parts[i];
            if (i % 2 == 1) {
                // code block; strip optional language line
                String code = part;
                int nl = code.indexOf('\n');
                if (nl > 0 && code.substring(0, nl).trim().matches("[A-Za-z0-9+#._-]{1,20}")) {
                    code = code.substring(nl + 1);
                }
                final String codeText = code.replaceAll("\\s+$", "");
                LinearLayout block = new LinearLayout(this);
                block.setOrientation(LinearLayout.VERTICAL);
                block.setBackground(rounded(0xFF0B0D10, 12));
                block.setPadding(dp(10), dp(8), dp(10), dp(8));
                LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.WRAP_CONTENT);
                blp.setMargins(0, dp(5), 0, dp(5));
                block.setLayoutParams(blp);
                TextView codeView = new TextView(this);
                codeView.setText(codeText);
                codeView.setTextSize(13);
                codeView.setTextColor(0xFFE6EDF3);
                codeView.setTypeface(Typeface.MONOSPACE);
                codeView.setTextIsSelectable(true);
                codeView.setLayoutDirection(View.LAYOUT_DIRECTION_LTR);
                codeView.setGravity(Gravity.START);
                block.addView(codeView);
                Button copy = smallBtn("نسخ الكود", new View.OnClickListener() {
                    public void onClick(View v) { copyText(codeText); toast("نُسخ الكود"); }
                });
                block.addView(copy);
                parent.addView(block);
            } else if (part.trim().length() > 0) {
                TextView tv = new TextView(this);
                tv.setText(part.trim());
                tv.setTextSize(15);
                tv.setTextColor(user ? Color.WHITE : INK);
                tv.setTextIsSelectable(true);
                parent.addView(tv);
            }
        }
    }

    private void renderChips() {
        updateContextEstimate();
        if (chipsCol == null) return;
        chipsCol.removeAllViews();
        for (int i = 0; i < chips.size(); i++) {
            final int idx = i;
            Button chip = smallBtn("✕ " + chips.get(i)[0], new View.OnClickListener() {
                public void onClick(View v) {
                    chips.remove(idx);
                    renderChips();
                }
            });
            chip.setBackground(rounded(0xFF123A5F, 14));
            chip.setTextColor(0xFF9FD0FF);
            chipsCol.addView(chip);
        }
    }

    private void addChip(String label, String content) {
        for (String[] c : chips) if (c[0].equals(label)) return;
        chips.add(new String[]{label, content});
        renderChips();
    }

    /** True if the conversation's provider is ready (key/base present). */
    private boolean providerReady(String provider) {
        if ("local".equals(provider)) return true;
        if ("offline".equals(provider)) return offlineReady();
        if ("custom".equals(provider)) return providerBase(provider) != null;
        return SecureKeyStore.load(this, provider) != null;
    }

    private void promptProviderSetup(String provider) {
        if ("offline".equals(provider)) {
            toast("النموذج الأوفلاين غير منزّل بعد — نزّله يدويًا من قسم "
                    + "«النموذج الأوفلاين» في الإعدادات");
        } else {
            toast("custom".equals(provider)
                    ? "اكتب رابط أساس المزود المخصص من الإعدادات أولًا"
                    : "احفظ مفتاح " + providerName(provider)
                            + " وافحصه من الإعدادات أولًا");
        }
        openSettingsCategory("offline".equals(provider)
                ? "offline" : "providers");
    }

    // ---- offline model helpers ----
    private File modelsDir() {
        return new File(getFilesDir(), "models");
    }

    private OfflineModel.Model selectedOfflineModel() {
        return OfflineModel.byId(prefs.getString("offline_model",
                OfflineModel.QWEN_05B.id));
    }

    private boolean offlineReady() {
        return OfflineModel.isReady(modelsDir(), selectedOfflineModel());
    }

    private boolean anyOfflineReady() {
        for (OfflineModel.Model m : OfflineModel.MODELS) {
            if (OfflineModel.isReady(modelsDir(), m)) return true;
        }
        return false;
    }

    private LocalAssistant.ProjectInfo localProjectInfo() {
        if (currentProject == null) return null;
        LocalAssistant.ProjectInfo info = LocalAssistant.ProjectInfo.of(
                currentProject.name, currentProject.packageName,
                currentProject.versionName, currentProject.versionCode,
                currentProject.size, currentProject.report,
                currentProject.condensed);
        if (dexIndex != null && currentProject.id.equals(codeLoadedFor)) {
            info.classCount = dexIndex.defined.size();
            info.methodCount = dexIndex.totalMethods;
            info.fileCount = entries.size();
        }
        return info;
    }

    private void sendChat() {
        if (sending || currentConv == null) return;
        String prompt = draftInput.getText().toString().trim();
        if (prompt.length() == 0 && chips.isEmpty()) {
            toast("اكتب رسالتك أولًا");
            return;
        }
        if (prompt.length() == 0) prompt = "اشرح لي المرفق";
        if (!providerReady(convProvider())) {
            promptProviderSetup(convProvider());
            return;
        }
        final List<String[]> chipsSnapshot = new ArrayList<String[]>(chips);
        chips.clear();
        renderChips();
        draftInput.setText("");
        db.saveDraft(currentConv.id, "");
        doSend(prompt, chipsSnapshot, false);
    }

    private void doSend(final String prompt, final List<String[]> chipsSnapshot,
                        final boolean alreadySaved) {
        final String provider = convProvider();
        final String key = SecureKeyStore.load(this, provider);
        if (!providerReady(provider)) {
            promptProviderSetup(provider);
            return;
        }
        final long convId = currentConv.id;
        // history before this prompt
        List<GeminiClient.Msg> history = new ArrayList<GeminiClient.Msg>();
        for (ProjectDb.Message m : db.listMessages(convId)) {
            history.add(new GeminiClient.Msg(m.role, m.text));
        }
        if (alreadySaved && !history.isEmpty()
                && "user".equals(history.get(history.size() - 1).role)) {
            history.remove(history.size() - 1);
        }
        history = ContextBuilder.lastHistory(history, 20);

        if (!alreadySaved) {
            boolean first = db.listMessages(convId).isEmpty();
            db.addMessage(convId, "user", prompt);
            if (first && currentConv.title != null
                    && (currentConv.title.equals("محادثة المشروع")
                            || currentConv.title.equals("دردشة أفكار"))) {
                String t = ContextBuilder.conversationTitle(prompt);
                db.renameConversation(convId, t);
                currentConv.title = t;
            }
            chatCol.addView(messageBubble("user", prompt));
            scrollChatToBottom();
        }

        List<String> chipContents = new ArrayList<String>();
        for (String[] c : chipsSnapshot) chipContents.add(c[0] + ":\n" + c[1]);
        boolean includeProject = currentProject != null
                && (contextSwitch == null || contextSwitch.isChecked());
        String system = ContextBuilder.buildSystemPrompt(
                currentProject != null ? currentProject.name : null,
                currentProject != null ? currentProject.packageName : null,
                includeProject ? currentProject.condensed : null,
                chipContents);
        // Fit small free-tier limits: trim oldest history / system tail.
        final ProviderClient.Trimmed trimmed = ProviderClient.trimContext(
                system, history, prompt, providerBudget(provider));
        final String selected = convModel();
        final List<String> available = pModels(provider);
        final String lastWorking = pLast(provider);
        final String base = providerBase(provider);

        sending = true;
        chatErrorRow.setVisibility(View.GONE);
        startTyping();
        if ("local".equals(provider) || "offline".equals(provider)) {
            doSendLocalOffline(provider, prompt, chipsSnapshot, convId,
                    trimmed, history);
            return;
        }
        bg.execute(new Runnable() {
            public void run() {
                try {
                    final String text;
                    final String modelUsed;
                    final String firstTried;
                    if ("gemini".equals(provider)) {
                        GeminiClient.Result r =
                                GeminiClient.generateChatWithFallback(key, selected,
                                        available, lastWorking, trimmed.system,
                                        trimmed.history, trimmed.prompt);
                        text = r.text;
                        modelUsed = r.modelUsed;
                        firstTried = r.firstTried;
                    } else {
                        ProviderClient.Result r =
                                ProviderClient.generateWithFallback(provider,
                                        providerName(provider), base, key, selected,
                                        available, lastWorking, trimmed.system,
                                        trimmed.history, trimmed.prompt);
                        text = r.text;
                        modelUsed = r.modelUsed;
                        firstTried = r.switched() ? r.firstTried : r.requested;
                    }
                    runOnUiThread(new Runnable() {
                        public void run() {
                            sending = false;
                            stopTyping();
                            prefs.edit().putString(prefLast(provider),
                                    modelUsed).apply();
                            setPState(provider, "gen_ok", -1,
                                    "✓ متصل والتوليد يعمل — النموذج المستخدم: "
                                            + modelUsed);
                            db.addMessage(convId, "model", text, provider, modelUsed);
                            if (currentConv != null && currentConv.id == convId) {
                                chatCol.addView(messageBubble("model", text));
                                TextView note = body("المزود: "
                                        + providerName(provider)
                                        + " • النموذج المستخدم: " + modelUsed
                                        + (firstTried != null
                                                && !firstTried.equals(modelUsed)
                                                ? " (تم التبديل تلقائيًا من "
                                                        + firstTried + ")"
                                                : "")
                                        + (trimmed.trimmed
                                                ? " • قُصّ السياق ليناسب حد المزود"
                                                : ""));
                                note.setTextSize(12);
                                chatCol.addView(note);
                                scrollChatToBottom();
                                updateContextEstimate();
                            }
                            refreshSettings();
                        }
                    });
                } catch (final Exception e) {
                    runOnUiThread(new Runnable() {
                        public void run() {
                            sending = false;
                            stopTyping();
                            setPState(provider, "failed", -1,
                                    "✗ فشل التوليد — " + err(e));
                            showChatError(err(e), prompt, chipsSnapshot, provider);
                            refreshSettings();
                        }
                    });
                }
            }
        });
    }

    /** Bundled Arabic knowledge pack (assets/knowledge.pack), lazy. */
    private KnowledgePack knowledge() {
        if (knowledgePack == null && !knowledgePackTried) {
            knowledgePackTried = true;
            try {
                InputStream in = getAssets().open("knowledge.pack");
                knowledgePack = KnowledgePack.load(in);
                in.close();
            } catch (Exception ignored) {
                knowledgePack = null;
            }
        }
        return knowledgePack;
    }

    /** Local assistant (instant) and offline LLM (streaming) sends. */
    private void doSendLocalOffline(final String provider, final String prompt,
                                    final List<String[]> chipsSnapshot,
                                    final long convId,
                                    final ProviderClient.Trimmed trimmed,
                                    final List<GeminiClient.Msg> history) {
        final List<String> chipContents = new ArrayList<String>();
        for (String[] c : chipsSnapshot) chipContents.add(c[0] + ":\n" + c[1]);
        if ("local".equals(provider)) {
            bg.execute(new Runnable() {
                public void run() {
                    // load dex index quietly so counts are available
                    if (currentProject != null && dexIndex == null) {
                        try {
                            dexIndex = DexIndex.parseApk(
                                    new File(currentProject.apkPath));
                            codeLoadedFor = currentProject.id;
                        } catch (Exception ignored) {}
                    }
                    String answer = LocalAssistant.answer(prompt,
                            localProjectInfo(), chipContents);
                    if (answer != null
                            && answer.contains("خارج ما أعرفه")) {
                        KnowledgePack pack = knowledge();
                        if (pack != null) {
                            String fromPack = pack.answer(prompt);
                            if (fromPack != null) answer = fromPack;
                        }
                    }
                    final String text = answer;
                    runOnUiThread(new Runnable() {
                        public void run() {
                            sending = false;
                            stopTyping();
                            db.addMessage(convId, "model", text,
                                    "local", "المساعد المحلي");
                            if (currentConv != null && currentConv.id == convId) {
                                chatCol.addView(messageBubble("model", text));
                                TextView note = body("المزود: المساعد المحلي"
                                        + " • بدون نت وبدون مفتاح");
                                note.setTextSize(12);
                                chatCol.addView(note);
                                scrollChatToBottom();
                                updateContextEstimate();
                            }
                        }
                    });
                }
            });
            return;
        }
        // offline LLM with streaming bubble + stop button
        final OfflineModel.Model model = selectedOfflineModel();
        final File modelFile = OfflineModel.modelFile(modelsDir(), model);
        String systemWithKnowledge = trimmed.system;
        KnowledgePack packForOffline = knowledge();
        if (packForOffline != null) {
            String ctx = packForOffline.contextFor(prompt, 1500);
            if (ctx != null && ctx.length() > 0) {
                systemWithKnowledge = (systemWithKnowledge != null
                        ? systemWithKnowledge : "")
                        + "\nمعرفة موثقة من حزمة المعرفة العربية (استخدمها"
                        + " وأجب بالعربية):\n" + ctx;
            }
        }
        final String offlinePrompt = OfflineModel.buildPrompt(
                systemWithKnowledge, history, prompt,
                OfflineModel.promptBudgetChars(model));
        runOnUiThread(new Runnable() {
            public void run() {
                if (stopGenBtn != null) stopGenBtn.setVisibility(View.VISIBLE);
                if (typingView != null) {
                    typingView.setText("النموذج الأوفلاين يكتب على جهازك…");
                }
                streamTextView = new TextView(MainActivity.this);
                streamTextView.setText("…");
                streamTextView.setTextSize(15);
                streamTextView.setTextColor(INK);
                LinearLayout wrap = new LinearLayout(MainActivity.this);
                wrap.setOrientation(LinearLayout.VERTICAL);
                wrap.setGravity(Gravity.START);
                LinearLayout bubble = new LinearLayout(MainActivity.this);
                bubble.setOrientation(LinearLayout.VERTICAL);
                bubble.setBackground(rounded(SURFACE, 16));
                bubble.setPadding(dp(12), dp(9), dp(12), dp(9));
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.WRAP_CONTENT,
                        ViewGroup.LayoutParams.WRAP_CONTENT);
                lp.setMargins(dp(4), dp(4), dp(40), dp(4));
                bubble.setLayoutParams(lp);
                bubble.addView(streamTextView);
                wrap.addView(bubble);
                if (chatCol != null) chatCol.addView(wrap);
                scrollChatToBottom();
            }
        });
        bg.execute(new Runnable() {
            public void run() {
                OfflineEngine.get().generate(MainActivity.this, model, modelFile,
                        offlinePrompt, new OfflineEngine.Listener() {
                            public void onPartial(final String partial) {
                                runOnUiThread(new Runnable() {
                                    public void run() {
                                        if (streamTextView != null) {
                                            streamTextView.setText(partial);
                                        }
                                        scrollChatToBottom();
                                    }
                                });
                            }
                            public void onDone(final String fullText) {
                                runOnUiThread(new Runnable() {
                                    public void run() {
                                        sending = false;
                                        stopTyping();
                                        if (stopGenBtn != null) {
                                            stopGenBtn.setVisibility(View.GONE);
                                        }
                                        String text = fullText.length() > 0
                                                ? fullText
                                                : "(لم ينتج النموذج ردًا — جرّب سؤالًا أقصر)";
                                        db.addMessage(convId, "model", text,
                                                "offline", model.name);
                                        if (currentConv != null
                                                && currentConv.id == convId) {
                                            loadChatMessages();
                                            updateContextEstimate();
                                        }
                                        streamTextView = null;
                                    }
                                });
                            }
                            public void onError(final String message) {
                                runOnUiThread(new Runnable() {
                                    public void run() {
                                        sending = false;
                                        stopTyping();
                                        if (stopGenBtn != null) {
                                            stopGenBtn.setVisibility(View.GONE);
                                        }
                                        streamTextView = null;
                                        if (currentConv != null
                                                && currentConv.id == convId) {
                                            loadChatMessages();
                                            showChatError(message, prompt,
                                                    chipsSnapshot, provider);
                                        }
                                    }
                                });
                            }
                        });
            }
        });
    }

    /** Ask in chat: optionally switch provider, attach chip, auto-send. */
    private void askInChat(String providerId, String chipLabel,
                           String chipContent, String question,
                           boolean autoSend) {
        if (currentConv == null) {
            toast("افتح محادثة أولًا");
            return;
        }
        if (providerId != null && !providerId.equals(convProvider())) {
            currentConv.provider = providerId;
            currentConv.model = pModel(providerId);
            db.setConversationProvider(currentConv.id, providerId,
                    currentConv.model);
            prefs.edit().putString("active_provider", providerId).apply();
        }
        String from = currentScreen();
        if (!NavState.CHAT.equals(from)
                && !NavState.PROJECTS.equals(from)) {
            nav.openChatFrom(from);
            chatReturnView = viewForScreen(from);
            saveScrollOf(from);
        }
        showProjectsSub(workspaceView);
        showPage(NavLayout.PAGE_PROJECTS);
        if (chipLabel != null && chipContent != null) {
            addChip(chipLabel, chipContent);
        }
        if (draftInput != null) {
            if (autoSend || draftInput.getText().toString().trim()
                    .length() == 0) {
                draftInput.setText(question);
            }
            draftInput.requestFocus();
        }
        refreshConnDot();
        if (autoSend) {
            scrollChatToBottom();
            sendChat();
        }
        refreshWorkspaceBar();
    }

    private void showChatError(String message, final String prompt,
                               final List<String[]> chipsSnapshot,
                               final String provider) {
        chatErrorRow.removeAllViews();
        TextView tv = body("فشل الإرسال: " + message);
        tv.setTextColor(RED);
        tv.setTextIsSelectable(true);
        chatErrorRow.addView(tv, new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        chatErrorRow.addView(smallBtn("إعادة المحاولة", new View.OnClickListener() {
            public void onClick(View v) { doSend(prompt, chipsSnapshot, true); }
        }));
        if ("gemini".equals(provider) && message.contains("الطبقة المجانية")) {
            chatErrorRow.addView(smallBtn("جرّب مزودًا مجانيًا",
                    new View.OnClickListener() {
                        public void onClick(View v) {
                            openSettingsCategory("providers");
                            toast("اختر Groq أو OpenRouter، أنشئ مفتاحًا مجانيًا، "
                                    + "واضغط «فحص كامل»");
                        }
                    }));
        }
        chatErrorRow.addView(smallBtn("إعدادات الاتصال", new View.OnClickListener() {
            public void onClick(View v) { openSettingsCategory("providers"); }
        }));
        chatErrorRow.setVisibility(View.VISIBLE);
        scrollChatToBottom();
    }
    private final Runnable typingRunnable = new Runnable() {
        public void run() {
            if (!sending || typingView == null) return;
            typingStep = (typingStep + 1) % 4;
            StringBuilder dots = new StringBuilder();
            for (int i = 0; i < typingStep; i++) dots.append('.');
            typingView.setText("المساعد يكتب" + dots);
            ui.postDelayed(this, 450);
        }
    };

    private void startTyping() {
        if (typingView == null) return;
        typingView.setVisibility(View.VISIBLE);
        typingView.setText("المساعد يكتب");
        ui.removeCallbacks(typingRunnable);
        ui.postDelayed(typingRunnable, 450);
        scrollChatToBottom();
    }

    private void stopTyping() {
        ui.removeCallbacks(typingRunnable);
        if (typingView != null) typingView.setVisibility(View.GONE);
    }

    // ================= Side drawer =================
    private FrameLayout buildDrawer() {
        FrameLayout overlay = new FrameLayout(this);
        overlay.setBackgroundColor(0xAA000000);
        overlay.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        overlay.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { closeDrawer(); }
        });
        ScrollView panelScroll = new ScrollView(this);
        panelScroll.setBackgroundColor(0xFF151922);
        FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(
                dp(300), ViewGroup.LayoutParams.MATCH_PARENT, Gravity.START);
        panelScroll.setLayoutParams(lp);
        panelScroll.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { /* consume */ }
        });
        drawerCol = new LinearLayout(this);
        drawerCol.setOrientation(LinearLayout.VERTICAL);
        drawerCol.setPadding(dp(14), dp(16), dp(14), dp(20));
        panelScroll.addView(drawerCol);
        overlay.addView(panelScroll);
        return overlay;
    }

    private boolean drawerConversations;

    private void openDrawer() {
        drawerConversations = false;
        rebuildDrawer();
        drawerOverlay.setVisibility(View.VISIBLE);
        drawerOverlay.bringToFront();
    }

    private void openConversationsDrawer() {
        drawerConversations = true;
        rebuildDrawer();
        drawerOverlay.setVisibility(View.VISIBLE);
        drawerOverlay.bringToFront();
    }

    private void closeDrawer() {
        if (drawerOverlay != null) drawerOverlay.setVisibility(View.GONE);
    }

    private String drawerIcon(String id) {
        if ("projects".equals(id)) return "🗂";
        if ("device".equals(id)) return "📱";
        if ("signing".equals(id)) return "🔏";
        if ("conversations".equals(id)) return "💬";
        if ("tools".equals(id)) return "🧰";
        if ("color".equals(id)) return "🎨";
        if ("web".equals(id)) return "🌐";
        if ("activity".equals(id)) return "🎯";
        if ("recipes".equals(id)) return "📚";
        if ("providers".equals(id)) return "🔑";
        if ("offline".equals(id)) return "📴";
        if ("knowledge".equals(id)) return "🧠";
        if ("appearance".equals(id)) return "🎨";
        if ("settings".equals(id)) return "⚙";
        if ("about".equals(id)) return "ℹ";
        if ("source".equals(id)) return "🧩";
        if ("libs".equals(id)) return "⬇";
        return "•";
    }

    /** Compact iOS-style navigation row: icon + label + chevron, 48dp. */
    private View navRow(String icon, String label, String value,
                        View.OnClickListener listener) {
        LinearLayout r = row();
        r.setGravity(Gravity.CENTER_VERTICAL);
        r.setMinimumHeight(dp(48));
        r.setPadding(dp(10), dp(6), dp(10), dp(6));
        r.setBackground(rounded(SURFACE, 14));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.setMargins(0, dp(3), 0, dp(3));
        r.setLayoutParams(lp);
        TextView ic = new TextView(this);
        ic.setText(icon);
        ic.setTextSize(18 * fontScale);
        ic.setPadding(dp(4), 0, dp(10), 0);
        r.addView(ic);
        TextView t = body(label);
        t.setTextColor(INK);
        t.setTextSize(15 * fontScale);
        t.setSingleLine(true);
        t.setEllipsize(android.text.TextUtils.TruncateAt.END);
        r.addView(t, new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        if (value != null && value.length() > 0) {
            TextView v = body(value);
            v.setTextSize(12 * fontScale);
            v.setSingleLine(true);
            v.setEllipsize(android.text.TextUtils.TruncateAt.END);
            r.addView(v);
        }
        TextView chev = body("‹");
        chev.setTextSize(18 * fontScale);
        r.addView(chev);
        if (listener != null) r.setOnClickListener(listener);
        return r;
    }

    private void rebuildDrawer() {
        drawerCol.removeAllViews();
        if (!drawerConversations) {
            drawerCol.addView(title("المزيد"));
            for (String[] group : NavLayout.DRAWER_GROUPS) {
                drawerCol.addView(sectionLabel(group[0]));
                for (int i = 1; i + 1 < group.length; i += 2) {
                    final String id = group[i];
                    drawerCol.addView(navRow(drawerIcon(id), group[i + 1],
                            "", new View.OnClickListener() {
                                public void onClick(View v) {
                                    closeDrawer();
                                    dashboardRoute(id);
                                }
                            }));
                }
            }
            return;
        }
        drawerCol.addView(title("المحادثات"));
        if (currentProject != null) {
            drawerCol.addView(sectionLabel("مشروع: " + currentProject.name));
            drawerCol.addView(btn("محادثة جديدة في المشروع", true,
                    new View.OnClickListener() {
                        public void onClick(View v) {
                            long id = db.createConversation(
                                    currentProject.id, "محادثة المشروع");
                            openConversation(currentProject,
                                    db.getConversation(id));
                        }
                    }));
            for (ProjectDb.Conversation c
                    : db.listConversations(currentProject.id)) {
                drawerCol.addView(conversationRow(currentProject, c));
            }
        }
        List<ProjectDb.Project> projects = db.listProjects();
        if (!projects.isEmpty()) {
            drawerCol.addView(sectionLabel("مشاريعي"));
            for (final ProjectDb.Project p : projects) {
                drawerCol.addView(navRow("🗂", p.name,
                        p.messageCount + " رسالة",
                        new View.OnClickListener() {
                            public void onClick(View v) {
                                closeDrawer();
                                openProject(p.id);
                            }
                        }));
            }
        }
        drawerCol.addView(sectionLabel("دردشة أفكار عامة"));
        drawerCol.addView(btn("دردشة أفكار جديدة", true,
                new View.OnClickListener() {
                    public void onClick(View v) { newIdeasChat(); }
                }));
        for (ProjectDb.Conversation c : db.listConversations(null)) {
            drawerCol.addView(conversationRow(null, c));
        }
    }

    private TextView sectionLabel(String s) {
        TextView tv = body(s);
        tv.setTextColor(INK);
        tv.setTypeface(Typeface.DEFAULT_BOLD);
        tv.setTextSize(15);
        tv.setPadding(0, dp(14), 0, dp(4));
        return tv;
    }

    private View conversationRow(final ProjectDb.Project project,
                                 final ProjectDb.Conversation c) {
        LinearLayout rowCard = card();
        rowCard.setPadding(dp(12), dp(10), dp(12), dp(10));
        boolean active = currentConv != null && currentConv.id == c.id;
        if (active) rowCard.setBackground(rounded(0xFF123A5F, 16));
        TextView t = new TextView(this);
        t.setText(c.title);
        t.setTextSize(15);
        t.setTextColor(INK);
        t.setMaxLines(1);
        rowCard.addView(t);
        SimpleDateFormat f = new SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US);
        TextView meta = body(c.messageCount + " رسالة  •  " + f.format(new Date(c.updatedAt)));
        meta.setTextSize(12);
        rowCard.addView(meta);
        rowCard.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { openConversation(project, c); }
        });
        rowCard.setOnLongClickListener(new View.OnLongClickListener() {
            public boolean onLongClick(View v) {
                conversationMenu(project, c);
                return true;
            }
        });
        return rowCard;
    }

    private void conversationMenu(final ProjectDb.Project project,
                                  final ProjectDb.Conversation c) {
        final String[] items = {"فتح", "إعادة تسمية", "حذف المحادثة"};
        new AlertDialog.Builder(this)
                .setTitle(c.title)
                .setItems(items, (dialog, which) -> {
                    if (which == 0) {
                        openConversation(project, c);
                    } else if (which == 1) {
                        final EditText input = input("اسم المحادثة", false, false);
                        input.setText(c.title);
                        new AlertDialog.Builder(MainActivity.this)
                                .setTitle("إعادة تسمية")
                                .setView(input)
                                .setPositiveButton("حفظ", (d, w) -> {
                                    String name = input.getText().toString().trim();
                                    if (name.length() > 0) {
                                        db.renameConversation(c.id, name);
                                        rebuildDrawer();
                                    }
                                })
                                .setNegativeButton("إلغاء", null)
                                .show();
                    } else {
                        new AlertDialog.Builder(MainActivity.this)
                                .setTitle("حذف المحادثة؟")
                                .setMessage("بينحذف «" + c.title + "» وكل رسائلها.")
                                .setPositiveButton("حذف", (d, w) -> {
                                    db.deleteConversation(c.id);
                                    if (currentConv != null && currentConv.id == c.id) {
                                        currentConv = null;
                                        showProjectsSub(projectsListView);
                                        refreshProjects();
                                    }
                                    rebuildDrawer();
                                })
                                .setNegativeButton("إلغاء", null)
                                .show();
                    }
                })
                .show();
    }

    // ================= Code view =================
    private void openCode() {
        showSection(NavState.CODE);
    }

    private View buildCodeView() {
        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);

        LinearLayout head = new LinearLayout(this);
        head.setOrientation(LinearLayout.HORIZONTAL);
        head.setGravity(Gravity.CENTER_VERTICAL);
        head.setBackgroundColor(SURFACE);
        head.setPadding(dp(10), dp(8), dp(10), dp(8));
        TextView name = new TextView(this);
        name.setText("الكود");
        name.setTextSize(18);
        name.setTypeface(Typeface.DEFAULT_BOLD);
        name.setTextColor(INK);
        head.addView(name, new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        head.addView(smallBtn("💬 المحادثة", new View.OnClickListener() {
            public void onClick(View v) {
                nav.openChatFrom(currentScreen());
                chatReturnView = codeView;
                showSection(NavState.CHAT);
            }
        }));
        col.addView(head);

        LinearLayout seg = row();
        seg.setPadding(dp(12), dp(10), dp(12), dp(2));
        classesTabBtn = btn("الكلاسات فقط", true, new View.OnClickListener() {
            public void onClick(View v) { showCodePane(true); }
        });
        filesTabBtn = btn("الملفات بالكامل", false, new View.OnClickListener() {
            public void onClick(View v) { showCodePane(false); }
        });
        seg.addView(classesTabBtn, weight1());
        seg.addView(filesTabBtn, weight1());
        col.addView(seg);

        // classes pane
        LinearLayout cp = new LinearLayout(this);
        cp.setOrientation(LinearLayout.VERTICAL);
        cp.setPadding(dp(14), dp(4), dp(14), dp(10));
        classStatus = body("جارٍ تحميل الكلاسات…");
        cp.addView(classStatus);
        classSearch = input("ابحث باسم كلاس…", false, false);
        classSearch.addTextChangedListener(simpleWatcher(new Runnable() {
            public void run() { renderClasses(); }
        }));
        cp.addView(classSearch);
        ScrollView classScroll = new ScrollView(this);
        classScrollView = classScroll;
        classList = new LinearLayout(this);
        classList.setOrientation(LinearLayout.VERTICAL);
        classScroll.addView(classList);
        cp.addView(classScroll, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
        classesPane = cp;
        col.addView(cp, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

        // files pane: MT/NP-style in-APK file manager + v1.8 dual pane
        LinearLayout fp = new LinearLayout(this);
        fp.setOrientation(LinearLayout.VERTICAL);
        fp.setPadding(dp(10), dp(4), dp(10), dp(10));

        // dual-pane toolbar (single line, horizontally scrollable)
        HorizontalScrollView dualScroll = new HorizontalScrollView(this);
        LinearLayout dualBar = new LinearLayout(this);
        dualBar.setOrientation(LinearLayout.HORIZONTAL);
        dualBar.setGravity(Gravity.CENTER_VERTICAL);
        dualToggleBtn = smallBtn("⧉ لوحتان", new View.OnClickListener() {
            public void onClick(View v) { toggleDualPane(); }
        });
        dualBar.addView(dualToggleBtn);
        dualBar.addView(smallBtn("⇄ تبديل اللوحتين", new View.OnClickListener() {
            public void onClick(View v) {
                syncPaneAFromLegacy();
                dualPane.swap();
                applyPaneAToLegacy();
                renderFiles();
                toast("بُدّلت اللوحتان");
            }
        }));
        dualBar.addView(smallBtn("مزامنة المجلد", new View.OnClickListener() {
            public void onClick(View v) {
                syncPaneAFromLegacy();
                dualPane.syncOtherToActive();
                applyPaneAToLegacy();
                renderFiles();
                toast("زامنت اللوحة الأخرى إلى مجلد النشطة");
            }
        }));
        dualBar.addView(smallBtn("نسخ للوحة الأخرى", new View.OnClickListener() {
            public void onClick(View v) { copyMoveToOtherPane(false); }
        }));
        dualBar.addView(smallBtn("نقل للوحة الأخرى", new View.OnClickListener() {
            public void onClick(View v) { copyMoveToOtherPane(true); }
        }));
        dualBar.addView(smallBtn("قارن المحددين", new View.OnClickListener() {
            public void onClick(View v) { comparePaneSelections(); }
        }));
        dualScroll.addView(dualBar);
        fp.addView(dualScroll);

        panesContainer = new LinearLayout(this);
        panesContainer.setOrientation(LinearLayout.VERTICAL);
        fp.addView(panesContainer, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

        // ---- pane A (legacy controls) ----
        LinearLayout paneA = new LinearLayout(this);
        paneA.setOrientation(LinearLayout.VERTICAL);
        paneA.setPadding(dp(4), dp(2), dp(4), dp(2));
        paneAHeader = body("اللوحة أ");
        paneAHeader.setTypeface(Typeface.DEFAULT_BOLD);
        paneAHeader.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { setActivePane(0); }
        });
        paneA.addView(paneAHeader);
        fileStatus = body("جارٍ تحميل الملفات…");
        paneA.addView(fileStatus);
        HorizontalScrollView catScroll = new HorizontalScrollView(this);
        categoryRow = new LinearLayout(this);
        categoryRow.setOrientation(LinearLayout.HORIZONTAL);
        catScroll.addView(categoryRow);
        paneA.addView(catScroll);
        LinearLayout searchRow = row();
        searchRow.setGravity(Gravity.CENTER_VERTICAL);
        fileSearch = input("ابحث باسم ملف أو نص داخله…", false, false);
        fileSearch.addTextChangedListener(simpleWatcher(new Runnable() {
            public void run() {
                if (!contentSearchMode) renderFiles();
            }
        }));
        searchRow.addView(fileSearch, new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        searchRow.addView(smallBtn("بحث داخل الملفات",
                new View.OnClickListener() {
                    public void onClick(View v) { runContentSearch(); }
                }));
        paneA.addView(searchRow);
        LinearLayout navRow = row();
        navRow.setGravity(Gravity.CENTER_VERTICAL);
        navRow.addView(smallBtn("⬆ أعلى", new View.OnClickListener() {
            public void onClick(View v) {
                setActivePane(0);
                if (contentSearchMode) {
                    contentSearchMode = false;
                    contentSearchCancel[0] = true;
                } else if (currentFolder.length() > 0) {
                    currentFolder = DualPane.parentFolder(currentFolder);
                }
                renderFiles();
            }
        }));
        breadcrumbView = body("/");
        breadcrumbView.setTextColor(INK);
        breadcrumbView.setTypeface(Typeface.MONOSPACE);
        breadcrumbView.setSingleLine(true);
        breadcrumbView.setEllipsize(android.text.TextUtils.TruncateAt.END);
        navRow.addView(breadcrumbView, new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        navRow.addView(smallBtn("فرز: الاسم", new View.OnClickListener() {
            public void onClick(View v) {
                sortBySize = !sortBySize;
                ((Button) v).setText(sortBySize ? "فرز: الحجم" : "فرز: الاسم");
                renderFiles();
            }
        }));
        navRow.addView(smallBtn("＋ ملف", new View.OnClickListener() {
            public void onClick(View v) { addFileDialog(); }
        }));
        paneA.addView(navRow);
        ScrollView fileScroll = new ScrollView(this);
        fileScrollView = fileScroll;
        fileList = new LinearLayout(this);
        fileList.setOrientation(LinearLayout.VERTICAL);
        fileScroll.addView(fileList);
        paneA.addView(fileScroll, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
        panesContainer.addView(paneA, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

        // ---- pane B ----
        paneBCol = buildPaneB();
        paneBCol.setVisibility(View.GONE);
        panesContainer.addView(paneBCol, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

        pendingBar = row();
        pendingBar.setGravity(Gravity.CENTER_VERTICAL);
        pendingBar.setBackground(rounded(0xFF3A2A10, 12));
        pendingBar.setPadding(dp(10), dp(4), dp(10), dp(4));
        pendingText = body("");
        pendingText.setSingleLine(true);
        pendingText.setEllipsize(android.text.TextUtils.TruncateAt.END);
        pendingText.setTextColor(AMBER);
        pendingBar.addView(pendingText, new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        pendingBar.addView(smallBtn("التغييرات", new View.OnClickListener() {
            public void onClick(View v) { showPendingChanges(); }
        }));
        pendingBar.addView(smallBtn("بناء المعدّل", new View.OnClickListener() {
            public void onClick(View v) { buildModified(false); }
        }));
        pendingBar.setVisibility(View.GONE);
        fp.addView(pendingBar);
        selectedEntryView = body("اضغط ملفًا لفتحه، واضغط مطولًا لخياراته.");
        fp.addView(selectedEntryView);
        filesPane = fp;
        fp.setVisibility(View.GONE);
        col.addView(fp, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
        return col;
    }

    private void showCodePane(boolean classes) {
        classesPane.setVisibility(classes ? View.VISIBLE : View.GONE);
        filesPane.setVisibility(classes ? View.GONE : View.VISIBLE);
        classesTabBtn.setBackground(rounded(classes ? BLUE : SURFACE2, 14));
        classesTabBtn.setTextColor(classes ? Color.WHITE : INK);
        filesTabBtn.setBackground(rounded(classes ? SURFACE2 : BLUE, 14));
        filesTabBtn.setTextColor(classes ? INK : Color.WHITE);
    }

    private PendingChanges pending() {
        if (currentProject == null) return null;
        if (pendingChanges == null
                || !currentProject.id.equals(pendingForProject)) {
            pendingChanges = new PendingChanges(new File(getFilesDir(),
                    "projects/" + currentProject.id + "/changes"));
            pendingForProject = currentProject.id;
        }
        return pendingChanges;
    }

    private void loadCodeData() {
        if (currentProject == null) return;
        pending();
        if (currentProject.id.equals(codeLoadedFor) && dexResult != null) {
            refreshPendingBar();
            return;
        }
        classStatus.setText("جارٍ تحميل الكلاسات…");
        fileStatus.setText("جارٍ تحميل الملفات…");
        classList.removeAllViews();
        fileList.removeAllViews();
        selectedEntry = null;
        selectedEntryView.setText("لم تختر ملفًا.");
        final File apk = new File(currentProject.apkPath);
        final String pid = currentProject.id;
        bg.execute(new Runnable() {
            public void run() {
                try {
                    final List<ZipTools.EntryInfo> list = ZipTools.list(apk);
                    final DexParser.Result dex = DexParser.parseApk(apk);
                    DexIndex.Index index = null;
                    try {
                        index = DexIndex.parseApk(apk);
                    } catch (Exception ignored) {}
                    final DexIndex.Index dexIdx = index;
                    runOnUiThread(new Runnable() {
                        public void run() {
                            entries = list;
                            dexResult = dex;
                            dexIndex = dexIdx;
                            codeLoadedFor = pid;
                            selectedEntry = null;
                            selectedEntryView.setText("لم تختر ملفًا.");
                            renderClasses();
                            renderFiles();
                        }
                    });
                } catch (final Exception e) {
                    runOnUiThread(new Runnable() {
                        public void run() {
                            classStatus.setText("فشل التحميل: " + err(e));
                            fileStatus.setText("فشل التحميل: " + err(e));
                        }
                    });
                }
            }
        });
    }

    private void renderClasses() {
        if (classList == null) return;
        classList.removeAllViews();
        if (dexResult == null) return;
        String q = classSearch.getText().toString().trim().toLowerCase(Locale.US);
        int shown = 0;
        int matched = 0;
        if (dexIndex != null) {
            // defined classes first, then referenced-only
            List<DexIndex.ClassInfo> all = new ArrayList<DexIndex.ClassInfo>();
            all.addAll(dexIndex.defined);
            for (String ref : dexIndex.referenced) {
                DexIndex.ClassInfo ci = dexIndex.get(ref);
                if (ci != null && !ci.defined) all.add(ci);
            }
            for (final DexIndex.ClassInfo ci : all) {
                if (q.length() > 0
                        && !ci.name.toLowerCase(Locale.US).contains(q)) continue;
                matched++;
                if (shown >= 300) continue;
                shown++;
                String subtitle = ci.defined
                        ? ci.methods.size() + " دالة • " + ci.fields.size() + " حقل"
                                + (ci.superclass != null
                                        ? " • يرث " + DexIndex.simpleName(ci.superclass)
                                        : "")
                        : "مرجعي (من النظام/مكتبة)";
                TextView tv = listRow(ci.name + "\n" + subtitle);
                tv.setOnClickListener(new View.OnClickListener() {
                    public void onClick(View v) { openClassDetail(ci); }
                });
                tv.setOnLongClickListener(new View.OnLongClickListener() {
                    public boolean onLongClick(View v) {
                        classMenu(ci.name);
                        return true;
                    }
                });
                classList.addView(tv);
            }
            classStatus.setText("الكلاسات المعرّفة: " + dexIndex.defined.size()
                    + " • الدوال: " + dexIndex.totalMethods
                    + " • في " + dexIndex.dexCount + " ملف DEX"
                    + (q.length() > 0 ? " — مطابق للبحث: " + matched : "")
                    + (matched > shown ? " (يعرض أول " + shown + "، ضيّق البحث)" : "")
                    + " — اضغط أي كلاس لشرحه ودوالّه");
            return;
        }
        for (final String cls : dexResult.classes) {
            if (q.length() > 0 && !cls.toLowerCase(Locale.US).contains(q)) continue;
            matched++;
            if (shown >= 300) continue;
            shown++;
            TextView tv = listRow(cls);
            tv.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) { classMenu(cls); }
            });
            classList.addView(tv);
        }
        classStatus.setText("الكلاسات: " + dexResult.classes.size()
                + " في " + dexResult.dexCount + " ملف DEX"
                + (q.length() > 0 ? " — مطابق للبحث: " + matched : "")
                + (matched > shown ? " (يعرض أول " + shown + "، ضيّق البحث)" : "")
                + " — اضغط كلاسًا لخياراته");
    }

    private void classMenu(final String cls) {
        final String[] items = {"اسأل المساعد عنها", "نسخ الاسم", "عرض نصوص مرتبطة"};
        new AlertDialog.Builder(this)
                .setTitle(cls)
                .setItems(items, (dialog, which) -> {
                    if (which == 0) {
                        List<String> related = ContextBuilder.relatedStrings(
                                cls, dexResult != null ? dexResult.strings : null, 20);
                        StringBuilder content = new StringBuilder();
                        content.append("كلاس: ").append(cls).append('\n');
                        if (!related.isEmpty()) {
                            content.append("نصوص DEX مرتبطة:\n");
                            for (String s : related) content.append("  ").append(s).append('\n');
                        }
                        showProjectsSub(workspaceView);
                        addChip("كلاس: " + shortName(cls), content.toString());
                        if (draftInput.getText().toString().trim().length() == 0) {
                            draftInput.setText("اشرح لي دور هذا الكلاس وكيف أعدّله: " + cls);
                        }
                        draftInput.requestFocus();
                        scrollChatToBottom();
                    } else if (which == 1) {
                        copyText(cls);
                        toast("نُسخ اسم الكلاس");
                    } else {
                        List<String> related = ContextBuilder.relatedStrings(
                                cls, dexResult != null ? dexResult.strings : null, 50);
                        String text = related.isEmpty()
                                ? "لا نصوص مرتبطة وُجدت لهذا الكلاس."
                                : join(related, "\n");
                        ScrollView sv = new ScrollView(MainActivity.this);
                        TextView tv = mono(text);
                        tv.setPadding(dp(16), dp(10), dp(16), dp(10));
                        sv.addView(tv);
                        new AlertDialog.Builder(MainActivity.this)
                                .setTitle("نصوص مرتبطة — " + shortName(cls))
                                .setView(sv)
                                .setPositiveButton("نسخ", (d, w) -> {
                                    copyText(text);
                                    toast("نُسخت النصوص");
                                })
                                .setNegativeButton("إغلاق", null)
                                .show();
                    }
                })
                .show();
    }

    private String shortName(String cls) {
        int dot = cls.lastIndexOf('.');
        return dot >= 0 ? cls.substring(dot + 1) : cls;
    }

    // ================= Class detail / explainer =================
    private void openClassDetail(DexIndex.ClassInfo ci) {
        saveScrollOf(currentScreen());
        detailClass = ci;
        nav.pushDeep(NavState.CLASS_DETAIL);
        if (classDetailView == null) {
            classDetailView = buildClassDetailView();
            projectsFrame.addView(classDetailView);
        }
        renderClassDetail();
        showProjectsSub(classDetailView);
    }

    private View buildClassDetailView() {
        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        LinearLayout head = new LinearLayout(this);
        head.setOrientation(LinearLayout.HORIZONTAL);
        head.setGravity(Gravity.CENTER_VERTICAL);
        head.setBackgroundColor(SURFACE);
        head.setPadding(dp(10), dp(8), dp(10), dp(8));
        TextView name = new TextView(this);
        name.setText("تفاصيل الكلاس");
        name.setTextSize(18);
        name.setTypeface(Typeface.DEFAULT_BOLD);
        name.setTextColor(INK);
        head.addView(name, new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        head.addView(smallBtn("💬 اسأل عن هذا", new View.OnClickListener() {
            public void onClick(View v) {
                if (detailClass != null) {
                    askAboutCurrent("كلاس: " + detailClass.simpleName(),
                            Explainer.classContext(detailClass, 60),
                            "اشرح لي دور هذا الكلاس وكيف أعدّله: "
                                    + detailClass.name);
                }
            }
        }));
        head.addView(smallBtn("رجوع", new View.OnClickListener() {
            public void onClick(View v) {
                nav.popDeep();
                showSection(NavState.CODE);
            }
        }));
        col.addView(head);
        ScrollView sv = new ScrollView(this);
        classDetailScroll = sv;
        classDetailCol = new LinearLayout(this);
        classDetailCol.setOrientation(LinearLayout.VERTICAL);
        classDetailCol.setPadding(dp(14), dp(8), dp(14), dp(18));
        sv.addView(classDetailCol);
        col.addView(sv, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
        return col;
    }

    private void renderClassDetail() {
        final DexIndex.ClassInfo ci = detailClass;
        if (ci == null || classDetailCol == null) return;
        classDetailCol.removeAllViews();

        LinearLayout headCard = card();
        TextView nameView = mono(ci.name);
        nameView.setTextSize(16);
        nameView.setTypeface(Typeface.MONOSPACE, Typeface.BOLD);
        headCard.addView(nameView);
        StringBuilder meta = new StringBuilder();
        if (ci.packageName().length() > 0) {
            meta.append("الحزمة: ").append(ci.packageName()).append('\n');
        }
        if (ci.superclass != null) {
            meta.append("يرث من: ").append(ci.superclass).append('\n');
        }
        if (!ci.interfaces.isEmpty()) {
            meta.append("ينفّذ: ");
            for (int i = 0; i < ci.interfaces.size(); i++) {
                if (i > 0) meta.append("، ");
                meta.append(ci.interfaces.get(i));
            }
            meta.append('\n');
        }
        meta.append(ci.defined
                ? "الحقول: " + ci.fields.size() + " • الدوال: " + ci.methods.size()
                : "كلاس مرجعي (تعريفه خارج هذا التطبيق)");
        headCard.addView(body(meta.toString()));
        LinearLayout actions = row();
        actions.addView(btn("اشرح هذا الكلاس", true, new View.OnClickListener() {
            public void onClick(View v) {
                showExplanation(Explainer.explainClass(ci));
            }
        }), weight1());
        actions.addView(btn("اسأل المزود الحالي", false, new View.OnClickListener() {
            public void onClick(View v) {
                askInChat(null, "كلاس: " + ci.simpleName(),
                        Explainer.classContext(ci, 60),
                        "اشرح لي دور هذا الكلاس وكيف أعدّله: " + ci.name, false);
            }
        }), weight1());
        headCard.addView(actions);
        LinearLayout actions2 = row();
        actions2.addView(btn("نسخ الاسم", false, new View.OnClickListener() {
            public void onClick(View v) {
                copyText(ci.name);
                toast("نُسخ اسم الكلاس");
            }
        }), weight1());
        actions2.addView(btn("نصوص مرتبطة", false, new View.OnClickListener() {
            public void onClick(View v) { showRelatedStrings(ci.name); }
        }), weight1());
        headCard.addView(actions2);
        if (ci.defined) {
            LinearLayout actions3 = row();
            actions3.addView(btn("تحرير Smali", true,
                    new View.OnClickListener() {
                        public void onClick(View v) { openSmaliEditor(ci); }
                    }), weight1());
            actions3.addView(btn("إعادة تسمية الكلاس", false,
                    new View.OnClickListener() {
                        public void onClick(View v) { renameClassDialog(ci); }
                    }), weight1());
            headCard.addView(actions3);
            headCard.addView(btn(compareFirstClass == null
                    ? "قارن Smali مع كلاس آخر (حدّد الأول)"
                    : "قارن Smali مع: " + compareFirstClass,
                    false, new View.OnClickListener() {
                        public void onClick(View v) {
                            compareClassFlow(ci);
                        }
                    }));
        }
        classDetailCol.addView(headCard);

        if (!ci.defined) {
            LinearLayout note = card();
            note.addView(body("هذا الكلاس يُستخدم داخل التطبيق لكن تعريفه في نظام "
                    + "أندرويد أو مكتبة خارجية، فلا توجد قائمة دوال له هنا. "
                    + "اضغط «اشرح هذا الكلاس» لدوره، أو اسأل المزود الحالي."));
            classDetailCol.addView(note);
            return;
        }

        memberSearch = input("ابحث عن دالة أو حقل…", false, false);
        memberSearch.addTextChangedListener(simpleWatcher(new Runnable() {
            public void run() { renderMembers(); }
        }));
        classDetailCol.addView(memberSearch);
        memberList = new LinearLayout(this);
        memberList.setOrientation(LinearLayout.VERTICAL);
        classDetailCol.addView(memberList);
        renderMembers();
    }

    private void renderMembers() {
        final DexIndex.ClassInfo ci = detailClass;
        if (ci == null || memberList == null) return;
        memberList.removeAllViews();
        String q = memberSearch == null ? ""
                : memberSearch.getText().toString().trim().toLowerCase(Locale.US);
        int cap = 300;
        int shown = 0;

        List<DexIndex.FieldInfo> fields = new ArrayList<DexIndex.FieldInfo>();
        for (DexIndex.FieldInfo f : ci.fields) {
            if (q.length() == 0 || f.name.toLowerCase(Locale.US).contains(q)
                    || f.type.toLowerCase(Locale.US).contains(q)) {
                fields.add(f);
            }
        }
        if (!fields.isEmpty()) {
            memberList.addView(sectionLabel("الحقول (" + fields.size() + ")"));
            for (final DexIndex.FieldInfo f : fields) {
                if (shown++ >= cap) break;
                TextView tv = listRow(f.signature()
                        + (f.isStatic ? "  •  static" : ""));
                tv.setOnClickListener(new View.OnClickListener() {
                    public void onClick(View v) { showFieldExplanation(ci, f); }
                });
                memberList.addView(tv);
            }
        }

        shown = 0;
        List<DexIndex.MethodInfo> direct = filterMethods(ci.directMethods(), q);
        if (!direct.isEmpty()) {
            memberList.addView(sectionLabel(
                    "الدوال المباشرة (static/private/بانية) (" + direct.size() + ")"));
            for (final DexIndex.MethodInfo m : direct) {
                if (shown++ >= cap) break;
                memberList.addView(methodRow(ci, m));
            }
            if (direct.size() > cap) {
                memberList.addView(body("يعرض أول " + cap + " — ضيّق البحث"));
            }
        }
        shown = 0;
        List<DexIndex.MethodInfo> virtual = filterMethods(ci.virtualMethods(), q);
        if (!virtual.isEmpty()) {
            memberList.addView(sectionLabel(
                    "الدوال الافتراضية (" + virtual.size() + ")"));
            for (final DexIndex.MethodInfo m : virtual) {
                if (shown++ >= cap) break;
                memberList.addView(methodRow(ci, m));
            }
            if (virtual.size() > cap) {
                memberList.addView(body("يعرض أول " + cap + " — ضيّق البحث"));
            }
        }
        if (fields.isEmpty() && direct.isEmpty() && virtual.isEmpty()) {
            memberList.addView(body(q.length() > 0
                    ? "لا دالة أو حقل مطابق للبحث."
                    : "لا حقول أو دوال معلنة في هذا الكلاس."));
        }
    }

    private List<DexIndex.MethodInfo> filterMethods(
            List<DexIndex.MethodInfo> methods, String q) {
        List<DexIndex.MethodInfo> out = new ArrayList<DexIndex.MethodInfo>();
        for (DexIndex.MethodInfo m : methods) {
            if (q.length() == 0 || m.name.toLowerCase(Locale.US).contains(q)
                    || m.signature().toLowerCase(Locale.US).contains(q)) {
                out.add(m);
            }
        }
        return out;
    }

    private View methodRow(final DexIndex.ClassInfo ci,
                           final DexIndex.MethodInfo m) {
        Explainer.Explanation ex = Explainer.explainMethod(ci, m);
        String label = m.signature()
                + (ex.badge != null ? "\n" + ex.badge : "");
        TextView tv = listRow(label);
        tv.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { showMethodExplanation(ci, m); }
        });
        return tv;
    }

    private void showExplanation(Explainer.Explanation ex) {
        ScrollView sv = new ScrollView(this);
        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setPadding(dp(16), dp(10), dp(16), dp(10));
        if (ex.badge != null) {
            TextView badge = body(ex.badge);
            badge.setTextColor(0xFF9FD0FF);
            badge.setTypeface(Typeface.DEFAULT_BOLD);
            col.addView(badge);
        }
        TextView tv = body(ex.body);
        tv.setTextColor(INK);
        tv.setTextSize(15);
        tv.setTextIsSelectable(true);
        col.addView(tv);
        sv.addView(col);
        new AlertDialog.Builder(this)
                .setTitle(ex.title)
                .setView(sv)
                .setPositiveButton("نسخ الشرح", (d, w) -> {
                    copyText(ex.title + "\n" + ex.body);
                    toast("نُسخ الشرح");
                })
                .setNegativeButton("إغلاق", null)
                .show();
    }

    private void showMethodExplanation(final DexIndex.ClassInfo ci,
                                       final DexIndex.MethodInfo m) {
        final Explainer.Explanation ex = Explainer.explainMethod(ci, m);
        ScrollView sv = new ScrollView(this);
        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setPadding(dp(16), dp(10), dp(16), dp(10));
        if (ex.badge != null) {
            TextView badge = body(ex.badge);
            badge.setTextColor(0xFF9FD0FF);
            badge.setTypeface(Typeface.DEFAULT_BOLD);
            col.addView(badge);
        }
        TextView tv = body(ex.body);
        tv.setTextColor(INK);
        tv.setTextSize(15);
        tv.setTextIsSelectable(true);
        col.addView(tv);
        sv.addView(col);
        final AlertDialog dialog = new AlertDialog.Builder(this)
                .setTitle(m.signature())
                .setView(sv)
                .setNegativeButton("إغلاق", null)
                .create();
        col.addView(btn("نسخ التوقيع", false, new View.OnClickListener() {
            public void onClick(View v) {
                copyText(ci.name + "." + m.signature());
                toast("نُسخ التوقيع");
            }
        }));
        col.addView(btn("من يستدعيها؟", false, new View.OnClickListener() {
            public void onClick(View v) {
                dialog.dismiss();
                showCallers(ci, m);
            }
        }));
        if (!m.isConstructor() && !m.isStaticInit()) {
            col.addView(btn("إعادة تسمية الدالة", false,
                    new View.OnClickListener() {
                        public void onClick(View v) {
                            dialog.dismiss();
                            renameMemberDialog(ci, m.name, true);
                        }
                    }));
        }
        col.addView(btn("اسأل المساعد المحلي", true, new View.OnClickListener() {
            public void onClick(View v) {
                dialog.dismiss();
                askInChat("local", "دالة: " + m.name,
                        Explainer.methodContext(ci, m),
                        "اشرح هذه الدالة", true);
            }
        }));
        col.addView(btn("اسأل المزود الحالي", false, new View.OnClickListener() {
            public void onClick(View v) {
                dialog.dismiss();
                askInChat(null, "دالة: " + m.name,
                        Explainer.methodContext(ci, m),
                        "اشرح لي هذه الدالة وكيف تعدّل سلوكها: "
                                + ci.name + "." + m.signature(), false);
            }
        }));
        dialog.show();
    }

    private void showFieldExplanation(final DexIndex.ClassInfo ci,
                                      final DexIndex.FieldInfo f) {
        final Explainer.Explanation ex = Explainer.explainField(ci, f);
        ScrollView sv = new ScrollView(this);
        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setPadding(dp(16), dp(10), dp(16), dp(10));
        if (ex.badge != null) {
            TextView badge = body(ex.badge);
            badge.setTextColor(0xFF9FD0FF);
            badge.setTypeface(Typeface.DEFAULT_BOLD);
            col.addView(badge);
        }
        TextView tv = body(ex.body);
        tv.setTextColor(INK);
        tv.setTextSize(15);
        tv.setTextIsSelectable(true);
        col.addView(tv);
        sv.addView(col);
        final AlertDialog dialog = new AlertDialog.Builder(this)
                .setTitle(f.signature())
                .setView(sv)
                .setNegativeButton("إغلاق", null)
                .create();
        col.addView(btn("نسخ", false, new View.OnClickListener() {
            public void onClick(View v) {
                copyText(ci.name + "." + f.signature());
                toast("نُسخ");
            }
        }));
        col.addView(btn("إعادة تسمية الحقل", false,
                new View.OnClickListener() {
                    public void onClick(View v) {
                        dialog.dismiss();
                        renameMemberDialog(ci, f.name, false);
                    }
                }));
        col.addView(btn("اسأل المزود الحالي", false, new View.OnClickListener() {
            public void onClick(View v) {
                dialog.dismiss();
                askInChat(null, "حقل: " + f.name,
                        Explainer.fieldContext(ci, f),
                        "اشرح لي هذا الحقل ودوره: " + ci.name + "." + f.signature(),
                        false);
            }
        }));
        dialog.show();
    }

    private void showRelatedStrings(String cls) {
        List<String> related = ContextBuilder.relatedStrings(
                cls, dexResult != null ? dexResult.strings : null, 50);
        String text = related.isEmpty()
                ? "لا نصوص مرتبطة وُجدت لهذا الكلاس."
                : join(related, "\n");
        ScrollView sv = new ScrollView(this);
        TextView tv = mono(text);
        tv.setPadding(dp(16), dp(10), dp(16), dp(10));
        sv.addView(tv);
        new AlertDialog.Builder(this)
                .setTitle("نصوص مرتبطة — " + shortName(cls))
                .setView(sv)
                .setPositiveButton("نسخ", (d, w) -> {
                    copyText(text);
                    toast("نُسخت النصوص");
                })
                .setNegativeButton("إغلاق", null)
                .show();
    }

    private void renderCategories() {
        if (categoryRow == null) return;
        categoryRow.removeAllViews();
        int[] counts = new int[FileKnowledge.CATEGORY_NAMES.length];
        for (ZipTools.EntryInfo e : entries) {
            counts[FileKnowledge.CAT_ALL]++;
            counts[FileKnowledge.categoryOf(e.name)]++;
        }
        for (int i = 0; i < FileKnowledge.CATEGORY_NAMES.length; i++) {
            final int cat = i;
            Button chip = new Button(this);
            chip.setText(FileKnowledge.CATEGORY_NAMES[i] + " " + counts[i]);
            chip.setTextSize(13);
            chip.setAllCaps(false);
            chip.setSingleLine(true);
            chip.setMinHeight(dp(40));
            chip.setPadding(dp(14), dp(6), dp(14), dp(6));
            boolean active = fileCategory == cat;
            chip.setBackground(rounded(active ? BLUE : SURFACE2, 16));
            chip.setTextColor(active ? Color.WHITE : INK);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT);
            lp.setMargins(dp(3), dp(4), dp(3), dp(4));
            chip.setLayoutParams(lp);
            chip.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) {
                    fileCategory = cat;
                    contentSearchMode = false;
                    renderFiles();
                }
            });
            categoryRow.addView(chip);
        }
    }

    private void refreshPendingBar() {
        if (pendingBar == null) return;
        PendingChanges pc = pending();
        if (pc == null || (pc.isEmpty() && pc.trashSize() == 0)) {
            pendingBar.setVisibility(View.GONE);
            return;
        }
        pendingBar.setVisibility(View.VISIBLE);
        pendingText.setText(pc.isEmpty()
                ? "🗑 في سلة المحذوفات: " + pc.trashSize()
                        + " — اضغط للاستعادة"
                : "تغييرات معلقة: " + pc.size()
                        + (pc.trashSize() > 0
                                ? " • 🗑 " + pc.trashSize() : "")
                        + " — الأصلي لا يُمس");
    }

    /** Effective entries: originals minus deleted, plus pending adds. */
    private List<ZipTools.EntryInfo> effectiveEntries() {
        List<ZipTools.EntryInfo> out = new ArrayList<ZipTools.EntryInfo>();
        PendingChanges pc = pending();
        java.util.Set<String> names = new java.util.HashSet<String>();
        for (ZipTools.EntryInfo e : entries) {
            if (pc != null && pc.isDeleted(e.name)) continue;
            out.add(e);
            names.add(e.name);
        }
        if (pc != null) {
            for (PendingChanges.Change c : pc.list()) {
                if (PendingChanges.ADD.equals(c.kind)
                        && !names.contains(c.name)) {
                    ZipTools.EntryInfo e = new ZipTools.EntryInfo();
                    e.name = c.name;
                    byte[] data = pc.pendingData(c.name);
                    e.size = data != null ? data.length : 0;
                    e.compressedSize = e.size;
                    e.method = java.util.zip.ZipEntry.DEFLATED;
                    out.add(e);
                }
            }
        }
        return out;
    }

    private void renderFiles() {
        if (fileList == null) return;
        renderCategories();
        refreshPendingBar();
        if (contentSearchMode) return; // results already rendered
        fileList.removeAllViews();
        String q = fileSearch.getText().toString().trim()
                .toLowerCase(Locale.US);
        List<ZipTools.EntryInfo> all = effectiveEntries();
        PendingChanges pc = pending();
        boolean flat = q.length() > 0
                || fileCategory != FileKnowledge.CAT_ALL;
        if (breadcrumbView != null) {
            breadcrumbView.setText(flat
                    ? (q.length() > 0 ? "نتائج البحث بالاسم"
                            : FileKnowledge.CATEGORY_NAMES[fileCategory])
                    : "/" + currentFolder);
        }
        int shown = 0;
        int matched = 0;
        if (flat) {
            List<ZipTools.EntryInfo> filtered =
                    new ArrayList<ZipTools.EntryInfo>();
            for (ZipTools.EntryInfo e : all) {
                if (fileCategory != FileKnowledge.CAT_ALL
                        && FileKnowledge.categoryOf(e.name) != fileCategory) {
                    continue;
                }
                if (q.length() > 0
                        && !e.name.toLowerCase(Locale.US).contains(q)) continue;
                filtered.add(e);
            }
            sortEntries(filtered);
            for (ZipTools.EntryInfo e : filtered) {
                matched++;
                if (shown >= 300) continue;
                shown++;
                fileList.addView(fileRow(e, pc, true));
            }
        } else {
            // folder navigation: folders first, then files in this folder
            java.util.Map<String, int[]> folders =
                    new java.util.TreeMap<String, int[]>();
            List<ZipTools.EntryInfo> files =
                    new ArrayList<ZipTools.EntryInfo>();
            for (ZipTools.EntryInfo e : all) {
                if (!e.name.startsWith(currentFolder)) continue;
                String rest = e.name.substring(currentFolder.length());
                int slash = rest.indexOf('/');
                if (slash >= 0) {
                    String folder = rest.substring(0, slash + 1);
                    int[] agg = folders.get(folder);
                    if (agg == null) {
                        agg = new int[]{0, 0};
                        folders.put(folder, agg);
                    }
                    agg[0]++;
                    agg[1] += (int) Math.min(Integer.MAX_VALUE, e.size);
                } else if (rest.length() > 0) {
                    files.add(e);
                }
            }
            for (final java.util.Map.Entry<String, int[]> f
                    : folders.entrySet()) {
                matched++;
                if (shown >= 300) continue;
                shown++;
                TextView tv = listRow("📁 " + f.getKey()
                        + "  •  " + f.getValue()[0] + " ملفًا • "
                        + humanSize(f.getValue()[1]));
                tv.setOnClickListener(new View.OnClickListener() {
                    public void onClick(View v) {
                        currentFolder = currentFolder + f.getKey();
                        renderFiles();
                    }
                });
                fileList.addView(tv);
            }
            sortEntries(files);
            for (ZipTools.EntryInfo e : files) {
                matched++;
                if (shown >= 300) continue;
                shown++;
                fileList.addView(fileRow(e, pc, false));
            }
        }
        fileStatus.setText("الملفات: " + all.size()
                + (flat ? " — مطابق: " + matched : "")
                + (matched > shown
                        ? " (يعرض أول " + shown + "، ضيّق البحث)" : ""));
        if (dualPane.dual) {
            syncPaneAFromLegacy();
            renderPaneB();
        }
        refreshPaneHeaders();
    }

    private void sortEntries(List<ZipTools.EntryInfo> list) {
        java.util.Collections.sort(list,
                new java.util.Comparator<ZipTools.EntryInfo>() {
                    public int compare(ZipTools.EntryInfo a,
                                       ZipTools.EntryInfo b) {
                        if (sortBySize) {
                            return Long.compare(b.size, a.size);
                        }
                        return a.name.compareToIgnoreCase(b.name);
                    }
                });
    }

    private View fileRow(final ZipTools.EntryInfo e, PendingChanges pc,
                         boolean showPath) {
        String display = showPath ? e.name
                : e.name.substring(currentFolder.length());
        String badge = "";
        if (pc != null && pc.isModified(e.name)) badge = "  •  معدّل ✎";
        TextView tv = listRow(categoryIcon(e.name) + " " + display
                + "  •  " + humanSize(e.size)
                + (e.method == java.util.zip.ZipEntry.STORED ? "  •  STORED" : "")
                + badge);
        if (e.name.equals(selectedEntry)) {
            tv.setBackground(rounded(0xFF123A5F, 10));
        }
        tv.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                setActivePane(0);
                if (dualPane.dual && !e.name.equals(selectedEntry)) {
                    selectedEntry = e.name;
                    dualPane.a.selected = e.name;
                    selectedEntryView.setText("المحدد (أ): " + e.name
                            + " — اضغطه مجددًا لفتحه");
                    renderFiles();
                    return;
                }
                selectedEntry = e.name;
                dualPane.a.selected = e.name;
                openFileDetail(e.name);
            }
        });
        tv.setOnLongClickListener(new View.OnLongClickListener() {
            public boolean onLongClick(View v) {
                setActivePane(0);
                selectedEntry = e.name;
                dualPane.a.selected = e.name;
                fileMenu(e.name);
                return true;
            }
        });
        return tv;
    }

    private String categoryIcon(String name) {
        switch (FileKnowledge.categoryOf(name)) {
            case FileKnowledge.CAT_IMAGE: return "🖼";
            case FileKnowledge.CAT_AUDIO: return "🎵";
            case FileKnowledge.CAT_VIDEO: return "🎬";
            case FileKnowledge.CAT_TEXT: return "📄";
            case FileKnowledge.CAT_DEX: return "⚙";
            case FileKnowledge.CAT_NATIVE: return "🧩";
            case FileKnowledge.CAT_FONT: return "🔤";
            default: return "📦";
        }
    }

    private void runContentSearch() {
        final String q = fileSearch.getText().toString().trim();
        if (q.length() == 0) {
            toast("اكتب نصًا للبحث داخل الملفات");
            return;
        }
        if (currentProject == null) return;
        contentSearchMode = true;
        contentSearchCancel = new boolean[]{false};
        final boolean[] cancel = contentSearchCancel;
        fileList.removeAllViews();
        fileStatus.setText("جارٍ البحث داخل الملفات عن «" + q + "»…");
        if (breadcrumbView != null) {
            breadcrumbView.setText("بحث داخل الملفات");
        }
        final File apk = new File(currentProject.apkPath);
        final List<String> dexStrings = dexResult != null
                ? dexResult.strings : null;
        bg.execute(new Runnable() {
            public void run() {
                try {
                    final List<SearchTools.Match> matches =
                            SearchTools.searchContent(apk, q, dexStrings, 100,
                                    new SearchTools.CancelFlag() {
                                        public boolean cancelled() {
                                            return cancel[0];
                                        }
                                    });
                    runOnUiThread(new Runnable() {
                        public void run() {
                            if (!contentSearchMode) return;
                            fileList.removeAllViews();
                            fileStatus.setText("نتائج البحث داخل الملفات عن «"
                                    + q + "»: " + matches.size() + " ملفًا"
                                    + (matches.size() >= 100
                                            ? " (الحد الأقصى)" : ""));
                            if (matches.isEmpty()) {
                                fileList.addView(body(
                                        "لا نتائج. جرّب نصًا آخر أو ابحث بالاسم."));
                            }
                            for (final SearchTools.Match m : matches) {
                                TextView tv = listRow(m.entryName
                                        + "  •  " + m.occurrences + " مرة\n"
                                        + m.snippet);
                                tv.setOnClickListener(
                                        new View.OnClickListener() {
                                            public void onClick(View v) {
                                                if (!"نصوص DEX".equals(
                                                        m.entryName)) {
                                                    selectedEntry = m.entryName;
                                                    openFileDetail(m.entryName);
                                                } else {
                                                    toast("النص داخل كود DEX — "
                                                            + "ابحث عن الكلاس من "
                                                            + "«الكلاسات فقط»");
                                                }
                                            }
                                        });
                                fileList.addView(tv);
                            }
                            fileList.addView(btn("إغلاق نتائج البحث", false,
                                    new View.OnClickListener() {
                                        public void onClick(View v) {
                                            contentSearchMode = false;
                                            renderFiles();
                                        }
                                    }));
                        }
                    });
                } catch (final Exception e) {
                    runOnUiThread(new Runnable() {
                        public void run() {
                            fileStatus.setText("فشل البحث: " + err(e));
                        }
                    });
                }
            }
        });
    }

    private void addFileDialog() {
        final EditText input = input("مسار الملف الجديد داخل APK — مثال: "
                + (currentFolder.length() > 0 ? currentFolder : "assets/")
                + "note.txt", false, false);
        input.setText(currentFolder);
        input.setLayoutDirection(View.LAYOUT_DIRECTION_LTR);
        new AlertDialog.Builder(this)
                .setTitle("إضافة ملف جديد")
                .setView(input)
                .setPositiveButton("اختيار الملف", (d, w) -> {
                    String path = input.getText().toString().trim();
                    if (path.length() == 0 || path.endsWith("/")) {
                        toast("اكتب مسارًا كاملًا باسم الملف");
                        return;
                    }
                    pendingAddPath = path;
                    pickFile(REQ_ADD_FILE, "*/*");
                })
                .setNegativeButton("إلغاء", null)
                .show();
    }

    private String pendingAddPath;

    private void showPendingChanges() {
        final PendingChanges pc = pending();
        if (pc == null || (pc.isEmpty() && pc.trashSize() == 0)) {
            toast("لا تغييرات معلقة");
            return;
        }
        if (pc.isEmpty()) {
            showRecycleBin();
            return;
        }
        ScrollView sv = new ScrollView(this);
        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setPadding(dp(14), dp(8), dp(14), dp(8));
        sv.addView(col);
        final AlertDialog dialog = new AlertDialog.Builder(this)
                .setTitle("التغييرات المعلقة (" + pc.size() + ")")
                .setView(sv)
                .setNegativeButton("إغلاق", null)
                .create();
        List<PendingChanges.Change> list = pc.list();
        for (int i = 0; i < list.size(); i++) {
            final int idx = i;
            LinearLayout row = row();
            row.setGravity(Gravity.CENTER_VERTICAL);
            TextView tv = body(list.get(i).describe());
            tv.setTextColor(INK);
            row.addView(tv, new LinearLayout.LayoutParams(0,
                    ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
            row.addView(smallBtn("تراجع", new View.OnClickListener() {
                public void onClick(View v) {
                    pc.removeAt(idx);
                    dialog.dismiss();
                    renderFiles();
                    toast("تُراجع عنه — موجود في سلة المحذوفات");
                }
            }));
            col.addView(row);
        }
        col.addView(btn("بناء APK المعدّل (بدون توقيع)", true,
                new View.OnClickListener() {
                    public void onClick(View v) {
                        dialog.dismiss();
                        buildModified(false);
                    }
                }));
        col.addView(btn("بناء + توقيع بمفتاحي + حفظ", false,
                new View.OnClickListener() {
                    public void onClick(View v) {
                        dialog.dismiss();
                        buildModified(true);
                    }
                }));
        col.addView(btn("🗑 سلة المحذوفات (" + pc.trashSize() + ")", false,
                new View.OnClickListener() {
                    public void onClick(View v) {
                        dialog.dismiss();
                        showRecycleBin();
                    }
                }));
        col.addView(btn("مسح كل التغييرات (إلى السلة)", false,
                new View.OnClickListener() {
                    public void onClick(View v) {
                        new AlertDialog.Builder(MainActivity.this)
                                .setTitle("مسح كل التغييرات؟")
                                .setMessage("تنتقل كل التعديلات المعلقة إلى سلة المحذوفات ويمكن استعادتها.")
                                .setPositiveButton("مسح", (d, w) -> {
                                    pc.clear();
                                    dialog.dismiss();
                                    renderFiles();
                                })
                                .setNegativeButton("إلغاء", null)
                                .show();
                    }
                }));
        col.addView(body("تنبيه: النسخة المعدّلة تحتاج إعادة توقيع، وتوقيعها "
                + "مختلف عن الأصلية فلن تُثبّت فوقها، وبعض التطبيقات تتحقق "
                + "من توقيعها. لتطبيقاتك أو ما هو مصرح لك به فقط. "
                + "الأصلي يبقى كما هو."));
        dialog.show();
    }

    /** Builds modified APK applying pending changes; optionally signs. */
    private void buildModified(final boolean signAfter) {
        final PendingChanges pc = pending();
        if (currentProject == null || pc == null || pc.isEmpty()) {
            toast("لا تغييرات معلقة للبناء");
            return;
        }
        final File apk = new File(currentProject.apkPath);
        fileStatus.setText("جارٍ بناء APK المعدّل…");
        bg.execute(new Runnable() {
            public void run() {
                try {
                    File outDir = new File(getFilesDir(),
                            "projects/" + currentProject.id);
                    final File modified = new File(outDir, "modified-unsigned.apk");
                    ZipTools.rebuildWithChanges(apk, pc.replacementsMap(),
                            pc.deletionsSet(), pc.renamesMap(), modified);
                    pendingRebuilt = modified;
                    runOnUiThread(new Runnable() {
                        public void run() {
                            fileStatus.setText("تم بناء المعدّل ("
                                    + humanSize(modified.length())
                                    + ") بدون توقيع");
                            if (signAfter) {
                                signModifiedFlow(modified);
                            } else {
                                new AlertDialog.Builder(MainActivity.this)
                                        .setTitle("تم بناء APK المعدّل")
                                        .setMessage("الحجم: "
                                                + humanSize(modified.length())
                                                + " (" + modified.length()
                                                + " بايت)\nبدون توقيع — لازم "
                                                + "توقّعه بمفتاحك قبل التثبيت، "
                                                + "ولن يُثبّت فوق الأصلي لاختلاف "
                                                + "التوقيع.")
                                        .setPositiveButton("حفظ الملف", (d, w) ->
                                                createDocument(REQ_SAVE_REBUILT,
                                                        "modified-unsigned.apk",
                                                        "application/vnd.android.package-archive"))
                                        .setNeutralButton("توقيع الآن", (d, w) ->
                                                signModifiedFlow(modified))
                                        .setNegativeButton("لاحقًا", null)
                                        .show();
                            }
                        }
                    });
                } catch (final Exception e) {
                    runOnUiThread(new Runnable() {
                        public void run() {
                            fileStatus.setText("فشل البناء: " + err(e));
                        }
                    });
                }
            }
        });
    }

    private void signModifiedFlow(File modified) {
        if (!keystoreFile().exists()) {
            toast("أنشئ أو استورد مخزن مفاتيح من تبويب التوقيع أولًا");
            showPage(NavLayout.PAGE_SIGNING);
            return;
        }
        apkToSign = modified;
        toast("أدخل الاسم المستعار وكلمة المرور واضغط «توقيع وحفظ»");
        showPage(NavLayout.PAGE_SIGNING);
        if (signStatus != null) {
            signStatus.setText("APK المعدّل جاهز للتوقيع: "
                    + modified.getName() + " (" + humanSize(modified.length())
                    + "). أدخل الاسم المستعار وكلمة المرور ثم «توقيع وحفظ».");
        }
    }


    // ================= File detail / editor =================
    private void openFileDetail(String entry) {
        saveScrollOf(currentScreen());
        detailEntry = entry;
        nav.pushDeep(NavState.FILE_DETAIL);
        selectedEntry = entry;
        if (fileDetailView == null) {
            fileDetailView = buildFileDetailView();
            projectsFrame.addView(fileDetailView);
        }
        showProjectsSub(fileDetailView);
        renderFileDetail();
    }

    private View buildFileDetailView() {
        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        LinearLayout head = new LinearLayout(this);
        head.setOrientation(LinearLayout.HORIZONTAL);
        head.setGravity(Gravity.CENTER_VERTICAL);
        head.setBackgroundColor(SURFACE);
        head.setPadding(dp(10), dp(8), dp(10), dp(8));
        TextView name = new TextView(this);
        name.setText("ملف داخل APK");
        name.setTextSize(18);
        name.setTypeface(Typeface.DEFAULT_BOLD);
        name.setTextColor(INK);
        head.addView(name, new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        head.addView(smallBtn("💬 اسأل عن هذا", new View.OnClickListener() {
            public void onClick(View v) {
                if (detailEntry != null) {
                    askAboutCurrent("ملف: " + detailEntry,
                            "ملف: " + detailEntry + "\n"
                                    + FileKnowledge.explain(detailEntry),
                            "اشرح لي دور هذا الملف وهل تعديله آمن: "
                                    + detailEntry);
                }
            }
        }));
        head.addView(smallBtn("رجوع", new View.OnClickListener() {
            public void onClick(View v) {
                stopMedia();
                nav.popDeep();
                showSection(NavState.FILES);
                refreshPendingBar();
            }
        }));
        col.addView(head);
        ScrollView sv = new ScrollView(this);
        fileDetailScroll = sv;
        fileDetailCol = new LinearLayout(this);
        fileDetailCol.setOrientation(LinearLayout.VERTICAL);
        fileDetailCol.setPadding(dp(14), dp(8), dp(14), dp(18));
        sv.addView(fileDetailCol);
        col.addView(sv, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
        return col;
    }

    private ZipTools.EntryInfo findEntry(String name) {
        for (ZipTools.EntryInfo e : effectiveEntries()) {
            if (e.name.equals(name)) return e;
        }
        return null;
    }

    private void renderFileDetail() {
        final String entry = detailEntry;
        if (entry == null || fileDetailCol == null || currentProject == null) {
            return;
        }
        stopMedia();
        fileDetailCol.removeAllViews();
        ZipTools.EntryInfo info = findEntry(entry);
        PendingChanges pc = pending();

        LinearLayout headCard = card();
        TextView nameView = mono(entry);
        nameView.setTextSize(15);
        nameView.setTypeface(Typeface.MONOSPACE, Typeface.BOLD);
        headCard.addView(nameView);
        headCard.addView(body((info != null
                ? humanSize(info.size) + " • مضغوط " + humanSize(info.compressedSize)
                        + " • " + (info.method == java.util.zip.ZipEntry.STORED
                                ? "STORED" : "DEFLATED")
                : "")
                + (pc != null && pc.isModified(entry) ? " • معدّل ✎ (معلّق)" : "")));
        LinearLayout actions = row();
        actions.addView(btn("اشرح", true, new View.OnClickListener() {
            public void onClick(View v) { showFileExplanation(entry); }
        }), weight1());
        actions.addView(btn("اسأل المزود", false, new View.OnClickListener() {
            public void onClick(View v) {
                askInChat(null, "ملف: " + entry,
                        "ملف: " + entry + "\n" + FileKnowledge.explain(entry),
                        "اشرح لي دور هذا الملف داخل التطبيق وهل تعديله آمن: "
                                + entry, false);
            }
        }), weight1());
        actions.addView(btn("استخراج", false, new View.OnClickListener() {
            public void onClick(View v) {
                selectedEntry = entry;
                String base = entry;
                int slash = base.lastIndexOf('/');
                if (slash >= 0) base = base.substring(slash + 1);
                createDocument(REQ_EXTRACT, base, "application/octet-stream");
            }
        }), weight1());
        headCard.addView(actions);
        LinearLayout actions2 = row();
        actions2.addView(btn("استبدال بملف", true, new View.OnClickListener() {
            public void onClick(View v) { confirmReplace(entry); }
        }), weight1());
        actions2.addView(btn("إعادة تسمية", false, new View.OnClickListener() {
            public void onClick(View v) { renameEntryDialog(entry); }
        }), weight1());
        actions2.addView(btn("حذف", false, new View.OnClickListener() {
            public void onClick(View v) { confirmDeleteEntry(entry); }
        }), weight1());
        headCard.addView(actions2);
        LinearLayout actions3 = row();
        actions3.addView(btn("خصائص", false, new View.OnClickListener() {
            public void onClick(View v) { showEntryProperties(entry); }
        }), weight1());
        actions3.addView(btn("نسخ المسار", false, new View.OnClickListener() {
            public void onClick(View v) {
                copyText(entry);
                toast("نُسخ المسار");
            }
        }), weight1());
        headCard.addView(actions3);
        fileDetailCol.addView(headCard);

        TextView loading = body("جارٍ تحميل محتوى الملف…");
        fileDetailCol.addView(loading);
        final File apk = new File(currentProject.apkPath);
        bg.execute(new Runnable() {
            public void run() {
                try {
                    final byte[] data = entryBytes(apk, entry);
                    runOnUiThread(new Runnable() {
                        public void run() {
                            if (!entry.equals(detailEntry)) return;
                            fileDetailCol.removeView(loading);
                            renderFileContent(entry, data);
                        }
                    });
                } catch (final Exception e) {
                    runOnUiThread(new Runnable() {
                        public void run() {
                            loading.setText("فشل تحميل الملف: " + err(e));
                            loading.setTextColor(RED);
                        }
                    });
                }
            }
        });
    }

    private void renderFileContent(final String entry, final byte[] data) {
        LinearLayout card = card();
        if (FileKnowledge.isImage(entry)) {
            Bitmap bmp = BitmapFactory.decodeByteArray(data, 0, data.length);
            if (bmp != null) {
                card.addView(body("صورة " + bmp.getWidth() + "×" + bmp.getHeight()
                        + " • " + humanSize(data.length)));
                ImageView iv = new ImageView(this);
                iv.setImageBitmap(bmp);
                iv.setAdjustViewBounds(true);
                iv.setMaxHeight(dp(420));
                iv.setBackground(rounded(SURFACE2, 12));
                card.addView(iv);
                if (NinePatch.isNinePatchName(entry)) {
                    card.addView(btn("🩹 محرر Nine-patch (علامات التمدد)",
                            true, new View.OnClickListener() {
                                public void onClick(View v) {
                                    openNinePatchEditor(entry, data);
                                }
                            }));
                }
            } else {
                card.addView(body("تعذّرت معاينة الصورة (صيغة غير مدعومة للعرض). "
                        + "تقدر تستخرجها أو تستبدلها."));
            }
        } else if (FileKnowledge.isAudio(entry)) {
            card.addView(body("ملف صوتي • " + humanSize(data.length)));
            audioTime = body("0:00 / 0:00");
            card.addView(audioTime);
            audioSeek = new SeekBar(this);
            card.addView(audioSeek);
            audioPlayBtn = btn("▶ تشغيل", true, new View.OnClickListener() {
                public void onClick(View v) { toggleAudio(entry, data); }
            });
            card.addView(audioPlayBtn);
        } else if (FileKnowledge.isVideo(entry)) {
            card.addView(body("ملف فيديو • " + humanSize(data.length)));
            try {
                File tmp = writeCache(entry, data);
                final VideoView vv = new VideoView(this);
                vv.setVideoPath(tmp.getAbsolutePath());
                LinearLayout.LayoutParams vlp = new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT, dp(260));
                vv.setLayoutParams(vlp);
                MediaController mc = new MediaController(this);
                mc.setAnchorView(vv);
                vv.setMediaController(mc);
                card.addView(vv);
                card.addView(btn("▶ تشغيل الفيديو", true,
                        new View.OnClickListener() {
                            public void onClick(View v) { vv.start(); }
                        }));
            } catch (Exception e) {
                card.addView(body("تعذّرت المعاينة: " + err(e)
                        + " — استخرج الملف لتشغيله خارجيًا."));
            }
        } else if (AxmlParser.looksLikeAxml(data)) {
            try {
                final String xml = AxmlParser.decode(data);
                card.addView(body("XML ثنائي مفكوك. تقدر تحرّر قيمه مباشرة"
                        + " (نص/عدد/bool/لون/مرجع) والحفظ يذهب للتغييرات"
                        + " المعلقة ولا يمس الأصلي."));
                final EditText search = input("ابحث داخل XML…", false, false);
                card.addView(search);
                final TextView countView = body("");
                card.addView(countView);
                final TextView xmlView = highlightedView(
                        xml.length() > 60000
                                ? xml.substring(0, 60000)
                                        + "\n… (مقصوص للعرض)" : xml, "xml");
                card.addView(xmlView);
                search.addTextChangedListener(simpleWatcher(new Runnable() {
                    public void run() {
                        String q = search.getText().toString();
                        if (q.length() == 0) {
                            countView.setText("");
                            return;
                        }
                        int count = 0;
                        int pos = 0;
                        String low = xml.toLowerCase(Locale.US);
                        String ql = q.toLowerCase(Locale.US);
                        while ((pos = low.indexOf(ql, pos)) >= 0) {
                            count++;
                            pos += ql.length();
                        }
                        countView.setText("وجدت " + count + " مرة");
                    }
                }));
                LinearLayout axmlRow = row();
                axmlRow.addView(btn("تحرير قيم XML", true,
                        new View.OnClickListener() {
                            public void onClick(View v) {
                                openAxmlAttrEditor(entry, data);
                            }
                        }), weight1());
                if (entry.equals("AndroidManifest.xml")) {
                    axmlRow.addView(btn("محرر المانيفست الموجّه", false,
                            new View.OnClickListener() {
                                public void onClick(View v) {
                                    openManifestEditor(data);
                                }
                            }), weight1());
                }
                card.addView(axmlRow);
                card.addView(btn("نسخ XML المفكوك", false,
                        new View.OnClickListener() {
                            public void onClick(View v) {
                                copyText(xml);
                                toast("نُسخ XML");
                            }
                        }));
            } catch (Exception e) {
                card.addView(body("فشل فك XML الثنائي: " + err(e)));
                addHexSection(card, entry, data);
            }
        } else if (entry.matches("classes[0-9]*\\.dex")) {
            card.addView(body("ملف كود DEX • " + humanSize(data.length)
                    + " — حرّر كلاسًا بعينه من «الكلاسات فقط» ← الكلاس"
                    + " ← تحرير Smali، أو استخدم الأدوات هنا."));
            card.addView(btn("عرض Smali كامل (بحث)", true,
                    new View.OnClickListener() {
                        public void onClick(View v) {
                            openDexSmaliView(entry, data);
                        }
                    }));
            card.addView(btn("📂 فكّ dex إلى مجلد smali (مثل MT)", true,
                    new View.OnClickListener() {
                        public void onClick(View v) {
                            openDexUnpack(entry, data);
                        }
                    }));
            LinearLayout dexTools = row();
            dexTools.addView(btn("معلومات وتحقق dex", false,
                    new View.OnClickListener() {
                        public void onClick(View v) {
                            dexValidateDialog(entry);
                        }
                    }), weight1());
            dexTools.addView(btn("جدول النصوص", false,
                    new View.OnClickListener() {
                        public void onClick(View v) {
                            dexStringTableDialog(entry);
                        }
                    }), weight1());
            card.addView(dexTools);
            card.addView(btn("بحث واستبدال نص داخل dex", false,
                    new View.OnClickListener() {
                        public void onClick(View v) {
                            dexStringReplaceDialog(entry, data);
                        }
                    }));
            addHexSection(card, entry, data);
        } else if (entry.equals("resources.arsc")) {
            card.addView(body("جدول الموارد • " + humanSize(data.length)
                    + " — نصوص وألوان وقيم التطبيق، مع بحث برقم المورد."));
            card.addView(btn("محرر الموارد (نصوص/ألوان/قيم)", true,
                    new View.OnClickListener() {
                        public void onClick(View v) {
                            openArscEditor(entry, data);
                        }
                    }));
            addHexSection(card, entry, data);
        } else if (SqlTools.looksLikeSqlite(data)
                || entry.endsWith(".db") || entry.endsWith(".sqlite")
                || entry.endsWith(".sqlite3")) {
            card.addView(body("قاعدة بيانات SQLite • "
                    + humanSize(data.length)
                    + " — جداول وصفوف واستعلام SQL وتحرير."));
            card.addView(btn("🗄 فتح عارض/محرر SQLite", true,
                    new View.OnClickListener() {
                        public void onClick(View v) {
                            openSqliteEntry(entry, data);
                        }
                    }));
            addHexSection(card, entry, data);
        } else if (entry.toLowerCase(Locale.US).endsWith(".pdf")) {
            card.addView(body("ملف PDF • " + humanSize(data.length)));
            card.addView(btn("📕 فتح عارض PDF", true,
                    new View.OnClickListener() {
                        public void onClick(View v) {
                            openPdfViewer(entry, data);
                        }
                    }));
        } else if (entry.toLowerCase(Locale.US).endsWith(".svg")) {
            card.addView(body("رسم SVG • " + humanSize(data.length)
                    + " — عارض أساسي للأشكال والمسارات."));
            card.addView(btn("🎨 فتح عارض SVG", true,
                    new View.OnClickListener() {
                        public void onClick(View v) {
                            openSvgViewer(entry, data);
                        }
                    }));
        } else if (entry.toLowerCase(Locale.US).endsWith(".so")
                || (data.length > 4 && data[0] == 0x7f
                        && data[1] == 'E' && data[2] == 'L'
                        && data[3] == 'F')) {
            card.addView(body("مكتبة أصلية ELF • " + humanSize(data.length)
                    + " — أقسام ورموز ونصوص وتفكيك ARM64 أساسي."));
            card.addView(btn("🧩 فتح عارض ELF", true,
                    new View.OnClickListener() {
                        public void onClick(View v) {
                            openElfViewer(entry, data);
                        }
                    }));
            addHexSection(card, entry, data);
        } else if (FileKnowledge.isTextLike(entry) || looksTextual(data)) {
            final String text;
            try {
                text = new String(data, "UTF-8");
            } catch (Exception e) {
                card.addView(body("تعذّرت قراءة النص"));
                fileDetailCol.addView(card);
                return;
            }
            int lines = text.split("\n", -1).length;
            card.addView(body("محرر نصوص • " + lines + " سطرًا • "
                    + humanSize(data.length)
                    + " — الحفظ يضيفه للتغييرات المعلقة ولا يمس الأصلي"));
            final EditText editor = input("نص الملف…", true, false);
            editor.setText(text.length() > 200000
                    ? text.substring(0, 200000) : text);
            editor.setTypeface(Typeface.MONOSPACE);
            editor.setTextSize(13);
            editor.setLayoutDirection(View.LAYOUT_DIRECTION_LTR);
            editor.setGravity(Gravity.TOP | Gravity.START);
            editor.setMinLines(12);
            card.addView(wrapCodeEditor(editor,
                    Syntax.detect(entry, text), body("")));
            final EditText findInput = input("بحث داخل الملف…", false, false);
            final EditText replaceInput = input("استبدال بـ…", false, false);
            card.addView(findInput);
            card.addView(replaceInput);
            LinearLayout editRow = row();
            editRow.addView(btn("بحث واستبدال الكل", false,
                    new View.OnClickListener() {
                        public void onClick(View v) {
                            String find = findInput.getText().toString();
                            if (find.length() == 0) {
                                toast("اكتب نص البحث");
                                return;
                            }
                            String current = editor.getText().toString();
                            int count = 0;
                            int pos = 0;
                            while ((pos = current.indexOf(find, pos)) >= 0) {
                                count++;
                                pos += find.length();
                            }
                            editor.setText(current.replace(find,
                                    replaceInput.getText().toString()));
                            toast("استُبدل " + count + " مرة — اضغط حفظ لتثبيته");
                        }
                    }), weight1());
            editRow.addView(btn("حفظ التحرير", true,
                    new View.OnClickListener() {
                        public void onClick(View v) {
                            try {
                                byte[] edited = editor.getText().toString()
                                        .getBytes("UTF-8");
                                pending().putReplace(entry, edited, false);
                                toast("حُفظ في التغييرات المعلقة — ابنِ المعدّل "
                                        + "من «الملفات بالكامل»");
                                renderFileDetail();
                            } catch (Exception e) {
                                toast("فشل الحفظ: " + err(e));
                            }
                        }
                    }), weight1());
            card.addView(editRow);
        } else {
            card.addView(body("ملف ثنائي • " + humanSize(data.length)));
            addHexSection(card, entry, data);
        }
        fileDetailCol.addView(card);
    }

    private boolean looksTextual(byte[] data) {
        if (data.length == 0) return true;
        int sample = Math.min(data.length, 4096);
        int printable = 0;
        for (int i = 0; i < sample; i++) {
            int b = data[i] & 0xff;
            if (b == 0) return false;
            if (b >= 32 || b == '\n' || b == '\r' || b == '\t' || b >= 128) {
                printable++;
            }
        }
        return printable * 100 / sample > 90;
    }

    private void addHexSection(LinearLayout card, final String entry,
                               final byte[] data) {
        card.addView(body("ست عشري (Hex) — فحص وبحث وتحرير بايتات مع"
                + " تراجع، والحفظ يذهب للتغييرات المعلقة."));
        final EditText search = input("ابحث نصًا أو Hex مثل de ad be ef…",
                false, false);
        card.addView(search);
        final TextView result = body("");
        card.addView(result);
        card.addView(btn("بحث في البايتات", false, new View.OnClickListener() {
            public void onClick(View v) {
                int at = SearchTools.findInBytes(data,
                        search.getText().toString());
                result.setText(at >= 0
                        ? "وجدته عند الإزاحة " + at + " (0x"
                                + Integer.toHexString(at) + ")"
                        : "غير موجود في هذا الملف");
            }
        }));
        card.addView(btn("محرر Hex (تعديل/إدراج/حذف/تراجع)", true,
                new View.OnClickListener() {
                    public void onClick(View v) {
                        openHexEditor(entry, data);
                    }
                }));
        TextView hex = mono(SearchTools.hexDump(data, 16384));
        hex.setTextSize(11);
        hex.setLayoutDirection(View.LAYOUT_DIRECTION_LTR);
        card.addView(hex);
    }

    private File writeCache(String entry, byte[] data) throws Exception {
        String base = entry;
        int slash = base.lastIndexOf('/');
        if (slash >= 0) base = base.substring(slash + 1);
        File tmp = new File(getCacheDir(), "preview-" + base);
        FileOutputStream out = new FileOutputStream(tmp);
        out.write(data);
        out.close();
        return tmp;
    }

    private void toggleAudio(String entry, byte[] data) {
        try {
            if (mediaPlayer != null && mediaPlayer.isPlaying()) {
                mediaPlayer.pause();
                if (audioPlayBtn != null) audioPlayBtn.setText("▶ تشغيل");
                return;
            }
            if (mediaPlayer == null) {
                File tmp = writeCache(entry, data);
                mediaPlayer = new android.media.MediaPlayer();
                mediaPlayer.setDataSource(tmp.getAbsolutePath());
                mediaPlayer.prepare();
                if (audioSeek != null) {
                    audioSeek.setMax(mediaPlayer.getDuration());
                    audioSeek.setOnSeekBarChangeListener(
                            new SeekBar.OnSeekBarChangeListener() {
                                public void onProgressChanged(SeekBar sb,
                                                              int progress,
                                                              boolean fromUser) {
                                    if (fromUser && mediaPlayer != null) {
                                        mediaPlayer.seekTo(progress);
                                    }
                                }
                                public void onStartTrackingTouch(SeekBar sb) {}
                                public void onStopTrackingTouch(SeekBar sb) {}
                            });
                }
                mediaPlayer.setOnCompletionListener(
                        new android.media.MediaPlayer.OnCompletionListener() {
                            public void onCompletion(
                                    android.media.MediaPlayer mp) {
                                if (audioPlayBtn != null) {
                                    audioPlayBtn.setText("▶ تشغيل");
                                }
                            }
                        });
            }
            mediaPlayer.start();
            if (audioPlayBtn != null) audioPlayBtn.setText("⏸ إيقاف مؤقت");
            updateAudioProgress();
        } catch (Exception e) {
            toast("تعذّر تشغيل الصوت: " + err(e));
        }
    }

    private void updateAudioProgress() {
        mediaHandler.postDelayed(new Runnable() {
            public void run() {
                if (mediaPlayer == null) return;
                try {
                    int pos = mediaPlayer.getCurrentPosition();
                    int dur = mediaPlayer.getDuration();
                    if (audioSeek != null) audioSeek.setProgress(pos);
                    if (audioTime != null) {
                        audioTime.setText(formatTime(pos) + " / "
                                + formatTime(dur));
                    }
                    if (mediaPlayer.isPlaying()) updateAudioProgress();
                } catch (Exception ignored) {}
            }
        }, 400);
    }

    private String formatTime(int millis) {
        int sec = Math.max(0, millis / 1000);
        return (sec / 60) + ":" + String.format(Locale.US, "%02d", sec % 60);
    }

    private void stopMedia() {
        if (mediaPlayer != null) {
            try {
                mediaPlayer.stop();
                mediaPlayer.release();
            } catch (Exception ignored) {}
            mediaPlayer = null;
        }
    }

    private void showFileExplanation(String entry) {
        ScrollView sv = new ScrollView(this);
        TextView tv = body(FileKnowledge.explain(entry));
        tv.setTextColor(INK);
        tv.setTextSize(15);
        tv.setPadding(dp(16), dp(10), dp(16), dp(10));
        tv.setTextIsSelectable(true);
        sv.addView(tv);
        new AlertDialog.Builder(this)
                .setTitle(entry)
                .setView(sv)
                .setPositiveButton("اسأل المساعد المحلي", (d, w) ->
                        askInChat("local", "ملف: " + entry,
                                "ملف: " + entry, "اشرح هذا الملف", true))
                .setNegativeButton("إغلاق", null)
                .show();
    }

    private void confirmReplace(final String entry) {
        selectedEntry = entry;
        if (isAdvancedEntry(entry)) {
            new AlertDialog.Builder(this)
                    .setTitle("ملف متقدم")
                    .setMessage("استبدال " + entry + " قد يكسر التطبيق. "
                            + "التغيير ينحفظ معلّقًا والأصلي لا يُمس، والناتج "
                            + "يحتاج إعادة توقيع بمفتاحك. تكمل؟")
                    .setPositiveButton("أكمل", (d, w) ->
                            pickFile(REQ_REPLACE_ENTRY, "*/*"))
                    .setNegativeButton("إلغاء", null)
                    .show();
        } else {
            pickFile(REQ_REPLACE_ENTRY, "*/*");
        }
    }

    private void confirmDeleteEntry(final String entry) {
        new AlertDialog.Builder(this)
                .setTitle("حذف " + entry + "؟")
                .setMessage("الحذف ينحفظ في التغييرات المعلقة والأصلي لا يُمس. "
                        + "حذف ملفات مهمة قد يكسر التطبيق بعد البناء.")
                .setPositiveButton("حذف", (d, w) -> {
                    pending().putDelete(entry);
                    toast("حُذف في التغييرات المعلقة");
                    stopMedia();
                    showProjectsSub(codeView);
                    renderFiles();
                })
                .setNegativeButton("إلغاء", null)
                .show();
    }

    private void renameEntryDialog(final String entry) {
        final EditText input = input("المسار الجديد", false, false);
        input.setText(entry);
        input.setLayoutDirection(View.LAYOUT_DIRECTION_LTR);
        new AlertDialog.Builder(this)
                .setTitle("إعادة تسمية ملف")
                .setView(input)
                .setPositiveButton("حفظ", (d, w) -> {
                    String newName = input.getText().toString().trim();
                    if (newName.length() == 0 || newName.equals(entry)) return;
                    pending().putRename(entry, newName);
                    detailEntry = newName;
                    selectedEntry = newName;
                    toast("حُفظت إعادة التسمية في التغييرات المعلقة");
                    renderFileDetail();
                })
                .setNegativeButton("إلغاء", null)
                .show();
    }

    private void showEntryProperties(final String entry) {
        final ZipTools.EntryInfo info = findEntry(entry);
        if (currentProject == null) return;
        final File apk = new File(currentProject.apkPath);
        bg.execute(new Runnable() {
            public void run() {
                String sha = "";
                try {
                    byte[] data = entryBytes(apk, entry);
                    sha = TextTools.toHex(java.security.MessageDigest
                            .getInstance("SHA-256").digest(data));
                } catch (Exception ignored) {}
                final String text = "المسار: " + entry + "\n"
                        + "النوع: " + FileKnowledge.CATEGORY_NAMES[
                                FileKnowledge.categoryOf(entry)] + "\n"
                        + (info != null
                                ? "الحجم: " + info.size + " بايت ("
                                        + humanSize(info.size) + ")\n"
                                        + "المضغوط: " + info.compressedSize
                                        + " بايت\n"
                                        + "الطريقة: " + (info.method
                                                == java.util.zip.ZipEntry.STORED
                                                ? "STORED" : "DEFLATED") + "\n"
                                        + "CRC: " + Long.toHexString(info.crc)
                                        + "\n"
                                : "")
                        + "SHA-256: " + sha;
                runOnUiThread(new Runnable() {
                    public void run() {
                        ScrollView sv = new ScrollView(MainActivity.this);
                        TextView tv = mono(text);
                        tv.setPadding(dp(16), dp(10), dp(16), dp(10));
                        sv.addView(tv);
                        new AlertDialog.Builder(MainActivity.this)
                                .setTitle("خصائص الملف")
                                .setView(sv)
                                .setPositiveButton("نسخ", (d, w) -> {
                                    copyText(text);
                                    toast("نُسخت الخصائص");
                                })
                                .setNegativeButton("إغلاق", null)
                                .show();
                    }
                });
            }
        });
    }

    private void fileMenu(final String entry) {
        final String[] items = {"فتح", "اشرح", "استخراج", "استبدال بملف",
                "إعادة تسمية", "حذف", "خصائص", "نسخ المسار",
                compareFirstEntry == null
                        ? "قارن مع… (حدّد الأول)"
                        : "قارن مع المحدد: " + compareFirstEntry};
        new AlertDialog.Builder(this)
                .setTitle(entry)
                .setItems(items, (dialog, which) -> {
                    selectedEntry = entry;
                    switch (which) {
                        case 0: openFileDetail(entry); break;
                        case 1: showFileExplanation(entry); break;
                        case 2: {
                            String base = entry;
                            int slash = base.lastIndexOf('/');
                            if (slash >= 0) base = base.substring(slash + 1);
                            createDocument(REQ_EXTRACT, base,
                                    "application/octet-stream");
                            break;
                        }
                        case 3: confirmReplace(entry); break;
                        case 4: renameEntryDialog(entry); break;
                        case 5: confirmDeleteEntry(entry); break;
                        case 6: showEntryProperties(entry); break;
                        case 7:
                            copyText(entry);
                            toast("نُسخ المسار");
                            break;
                        case 8: compareWithFlow(entry); break;
                    }
                })
                .show();
    }

    private TextView listRow(String text) {
        TextView tv = new TextView(this);
        tv.setText(text);
        tv.setTextSize(13);
        tv.setTextColor(INK);
        tv.setTypeface(Typeface.MONOSPACE);
        tv.setPadding(dp(10), dp(9), dp(10), dp(9));
        tv.setBackground(rounded(SURFACE, 10));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.setMargins(0, dp(3), 0, dp(3));
        tv.setLayoutParams(lp);
        return tv;
    }

    private boolean isAdvancedEntry(String name) {
        return name.equals("AndroidManifest.xml") || name.equals("resources.arsc")
                || name.matches("classes[0-9]*\\.dex");
    }

    // ================= v1.5 deep editors =================
    private View editorView;
    private View editorReturn;
    private String editorTitle = "";

    private interface TextSave {
        void save(String text) throws Exception;
    }

    private LinearLayout openEditorScreen(String title, View returnTo) {
        saveScrollOf(currentScreen());
        editorTitle = title;
        editorReturn = returnTo;
        editorDirty = false;
        currentEditorText = null;
        nav.pushDeep(NavState.EDITOR);
        nav.setEditorReturn(returnTo == classDetailView
                ? NavState.CLASS_DETAIL
                : returnTo == fileDetailView ? NavState.FILE_DETAIL
                        : NavState.FILES);
        if (editorView != null) projectsFrame.removeView(editorView);
        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        LinearLayout head = new LinearLayout(this);
        head.setOrientation(LinearLayout.HORIZONTAL);
        head.setGravity(Gravity.CENTER_VERTICAL);
        head.setBackgroundColor(SURFACE);
        head.setPadding(dp(10), dp(8), dp(10), dp(8));
        TextView name = new TextView(this);
        name.setText(title);
        name.setTextSize(17);
        name.setTypeface(Typeface.DEFAULT_BOLD);
        name.setTextColor(INK);
        head.addView(name, new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        head.addView(smallBtn("💬 اسأل عن هذا", new View.OnClickListener() {
            public void onClick(View v) {
                String snippet = currentEditorText != null
                        ? currentEditorText.getText().toString() : "";
                if (snippet.length() > 2000) {
                    snippet = snippet.substring(0, 2000) + "\n…";
                }
                askAboutCurrent(editorTitle,
                        editorTitle + (snippet.length() > 0
                                ? "\n" + snippet : ""),
                        "اشرح لي هذا وساعدني أعدّله بأمان: " + editorTitle);
            }
        }));
        head.addView(smallBtn("رجوع", new View.OnClickListener() {
            public void onClick(View v) { closeEditorScreen(); }
        }));
        col.addView(head);
        ScrollView sv = new ScrollView(this);
        editorScrollView = sv;
        LinearLayout bodyCol = new LinearLayout(this);
        bodyCol.setOrientation(LinearLayout.VERTICAL);
        bodyCol.setPadding(dp(14), dp(8), dp(14), dp(18));
        sv.addView(bodyCol);
        col.addView(sv, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
        editorView = col;
        projectsFrame.addView(editorView);
        showProjectsSub(editorView);
        return bodyCol;
    }

    private void closeEditorScreen() {
        if (editorDirty) {
            new AlertDialog.Builder(this)
                    .setTitle("تعديلات غير محفوظة")
                    .setMessage("عندك تعديلات لم تُحفظ في «" + editorTitle
                            + "». الرجوع سيتجاهلها.")
                    .setPositiveButton("تجاهل والرجوع", (d, w) -> {
                        editorDirty = false;
                        doCloseEditorScreen();
                    })
                    .setNegativeButton("البقاء والتحرير", null)
                    .show();
            return;
        }
        doCloseEditorScreen();
    }

    private void doCloseEditorScreen() {
        nav.popDeep();
        if (editorReturn != null) {
            showProjectsSub(editorReturn);
            restoreScrollOf(nav.editorReturn());
        } else {
            showSection(NavState.FILES);
        }
        refreshWorkspaceBar();
    }

    private void errorDialog(String title, Exception e) {
        new AlertDialog.Builder(this)
                .setTitle(title)
                .setMessage(err(e))
                .setPositiveButton("حسنًا", null)
                .show();
    }

    private void textDialog(String title, String text) {
        ScrollView sv = new ScrollView(this);
        TextView tv = mono(text);
        tv.setTextSize(12);
        tv.setPadding(dp(16), dp(10), dp(16), dp(10));
        tv.setTextIsSelectable(true);
        sv.addView(tv);
        new AlertDialog.Builder(this)
                .setTitle(title)
                .setView(sv)
                .setPositiveButton("نسخ", (d, w) -> {
                    copyText(text);
                    toast("نُسخ");
                })
                .setNegativeButton("إغلاق", null)
                .show();
    }

    /** Full-screen text editor with find/replace, dirty marker, save. */
    private void openTextEditor(String title, String initial,
                                final TextSave saver, View returnTo) {
        LinearLayout col = openEditorScreen(title, returnTo);
        final TextView dirty = body("الحفظ يضيف التعديل للتغييرات المعلقة "
                + "ولا يمس الأصلي. الناتج يحتاج إعادة توقيع بمفتاحك.");
        col.addView(dirty);
        final EditText editor = input("النص…", true, false);
        currentEditorText = editor;
        editor.setText(initial);
        editor.setTypeface(Typeface.MONOSPACE);
        editor.setTextSize(12);
        editor.setLayoutDirection(View.LAYOUT_DIRECTION_LTR);
        editor.setGravity(Gravity.TOP | Gravity.START);
        editor.setMinLines(18);
        editor.addTextChangedListener(simpleWatcher(new Runnable() {
            public void run() {
                editorDirty = true;
                dirty.setText("✎ تعديلات غير محفوظة — اضغط «حفظ التحرير»");
                dirty.setTextColor(AMBER);
            }
        }));
        col.addView(wrapCodeEditor(editor,
                Syntax.detect(title, initial), dirty));
        editorDirty = false;
        dirty.setText("الحفظ يضيف التعديل للتغييرات المعلقة "
                + "ولا يمس الأصلي. الناتج يحتاج إعادة توقيع بمفتاحك.");
        dirty.setTextColor(GRAY);
        final EditText findInput = input("بحث داخل النص…", false, false);
        final EditText replaceInput = input("استبدال بـ…", false, false);
        findInput.setLayoutDirection(View.LAYOUT_DIRECTION_LTR);
        replaceInput.setLayoutDirection(View.LAYOUT_DIRECTION_LTR);
        col.addView(findInput);
        col.addView(replaceInput);
        LinearLayout rowBtns = row();
        rowBtns.addView(btn("بحث واستبدال الكل", false,
                new View.OnClickListener() {
                    public void onClick(View v) {
                        String find = findInput.getText().toString();
                        if (find.length() == 0) {
                            toast("اكتب نص البحث");
                            return;
                        }
                        String current = editor.getText().toString();
                        int count = 0;
                        int pos = 0;
                        while ((pos = current.indexOf(find, pos)) >= 0) {
                            count++;
                            pos += find.length();
                        }
                        editor.setText(current.replace(find,
                                replaceInput.getText().toString()));
                        toast("استُبدل " + count + " مرة");
                    }
                }), weight1());
        rowBtns.addView(btn("حفظ التحرير", true,
                new View.OnClickListener() {
                    public void onClick(View v) {
                        final String text = editor.getText().toString();
                        dirty.setText("جارٍ الحفظ والتحقق…");
                        bg.execute(new Runnable() {
                            public void run() {
                                try {
                                    saver.save(text);
                                    runOnUiThread(new Runnable() {
                                        public void run() {
                                            editorDirty = false;
                                            toast("حُفظ في التغييرات المعلقة"
                                                    + " — ابنِ المعدّل من"
                                                    + " «الملفات بالكامل»");
                                            closeEditorScreen();
                                            refreshPendingBar();
                                        }
                                    });
                                } catch (final Exception e) {
                                    runOnUiThread(new Runnable() {
                                        public void run() {
                                            dirty.setText("فشل الحفظ — "
                                                    + "لم يُحفظ شيء");
                                            dirty.setTextColor(RED);
                                            errorDialog("فشل الحفظ", e);
                                        }
                                    });
                                }
                            }
                        });
                    }
                }), weight1());
        col.addView(rowBtns);
        col.addView(btn("تجاهل التعديلات والرجوع", false,
                new View.OnClickListener() {
                    public void onClick(View v) { closeEditorScreen(); }
                }));
    }

    private List<String> dexEntries() {
        List<String> out = new ArrayList<String>();
        for (ZipTools.EntryInfo e : effectiveEntries()) {
            if (e.name.matches("classes[0-9]*\\.dex")) out.add(e.name);
        }
        java.util.Collections.sort(out);
        return out;
    }

    private List<byte[]> allDexBytes() throws Exception {
        List<byte[]> out = new ArrayList<byte[]>();
        File apk = new File(currentProject.apkPath);
        for (String name : dexEntries()) out.add(entryBytes(apk, name));
        return out;
    }


    // ================= v1.6 rename anything =================

    private void applyDexRename(List<String> names,
                                RenameTools.Result result, String note) {
        int changed = 0;
        for (int i = 0; i < names.size() && i < result.dexes.size(); i++) {
            // unchanged dexes come back as the original reference
            pending().putReplace(names.get(i), result.dexes.get(i), false,
                    note);
            changed++;
        }
        refreshPendingBar();
        return;
    }

    /** Update manifest component names / authorities after a rename. */
    private int updateManifestRefs(String oldDotted, String newDotted,
                                   String oldPkg, String newPkg)
            throws Exception {
        File apk = new File(currentProject.apkPath);
        byte[] manifest = entryBytes(apk, "AndroidManifest.xml");
        byte[] cur = manifest;
        int count = 0;
        // loop because ordinals stay stable across value edits
        List<AxmlEditor.Attr> attrs = AxmlEditor.listAttrs(cur);
        for (AxmlEditor.Attr a : attrs) {
            String v = a.value == null ? "" : a.value;
            String nv = null;
            if (oldDotted != null && "name".equals(a.name)
                    && (a.element.equals("activity")
                            || a.element.equals("activity-alias")
                            || a.element.equals("service")
                            || a.element.equals("receiver")
                            || a.element.equals("provider")
                            || a.element.equals("application"))) {
                String resolved = v.startsWith(".")
                        ? (oldPkg != null ? oldPkg : "") + v
                        : v.indexOf('.') < 0 && oldPkg != null
                                ? oldPkg + "." + v : v;
                if (resolved.equals(oldDotted)) nv = newDotted;
            }
            if (nv == null && oldPkg != null && newPkg != null
                    && "package".equals(a.name)
                    && a.element.equals("manifest")
                    && v.equals(oldPkg)) {
                nv = newPkg;
            }
            if (nv == null && oldPkg != null && newPkg != null
                    && "authorities".equals(a.name)
                    && v.startsWith(oldPkg)) {
                nv = newPkg + v.substring(oldPkg.length());
            }
            if (nv == null && oldPkg != null && newPkg != null
                    && "name".equals(a.name)
                    && v.startsWith(oldPkg + ".")) {
                // component under renamed package (package-rename flow)
                nv = newPkg + v.substring(oldPkg.length());
            }
            if (nv != null && !nv.equals(v)) {
                cur = AxmlEditor.setAttr(cur, a.ordinal, nv);
                count++;
            }
        }
        if (count > 0) {
            pending().putReplace("AndroidManifest.xml", cur, false,
                    "إعادة تسمية (مانيفست)");
        }
        return count;
    }

    /** Update class="..." attributes in layout AXML after class rename. */
    private int updateLayoutClassAttrs(String oldDotted, String newDotted)
            throws Exception {
        File apk = new File(currentProject.apkPath);
        int count = 0;
        for (ZipTools.EntryInfo e : effectiveEntries()) {
            if (!e.name.startsWith("res/layout") || !e.name.endsWith(".xml")) {
                continue;
            }
            byte[] data = entryBytes(apk, e.name);
            if (!AxmlParser.looksLikeAxml(data)) continue;
            byte[] cur = data;
            int local = 0;
            for (AxmlEditor.Attr a : AxmlEditor.listAttrs(cur)) {
                if ("class".equals(a.name) && oldDotted.equals(a.value)) {
                    cur = AxmlEditor.setAttr(cur, a.ordinal, newDotted);
                    local++;
                }
            }
            if (local > 0) {
                pending().putReplace(e.name, cur, false,
                        "إعادة تسمية (تخطيط)");
                count += local;
            }
        }
        return count;
    }

    private void renameClassDialog(final DexIndex.ClassInfo ci) {
        final EditText input = input("الاسم الجديد الكامل", false, false);
        input.setText(ci.name);
        input.setLayoutDirection(View.LAYOUT_DIRECTION_LTR);
        new AlertDialog.Builder(this)
                .setTitle("إعادة تسمية الكلاس")
                .setMessage("يحدّث كل المراجع في ملفات DEX والمانيفست"
                        + " وسمات class في التخطيطات، ويُحفظ معلّقًا."
                        + " المراجع النصية (Reflection) لا تُحدّث"
                        + " وسنعرضها لك قبل التنفيذ. لتطبيقاتك أو المصرح"
                        + " لك بها فقط.")
                .setView(input)
                .setPositiveButton("معاينة الأثر", (d, w) -> {
                    final String newName = input.getText().toString().trim();
                    String err = RenameTools.validateClassName(newName);
                    if (err != null) { toast(err); return; }
                    if (newName.equals(ci.name)) return;
                    toast("جارٍ حساب الأثر…");
                    bg.execute(new Runnable() {
                        public void run() {
                            try {
                                List<byte[]> dexes = allDexBytes();
                                final RenameTools.Impact impact =
                                        RenameTools.classImpact(dexes,
                                                ci.descriptor);
                                runOnUiThread(new Runnable() {
                                    public void run() {
                                        confirmRenameClass(ci, newName,
                                                impact);
                                    }
                                });
                            } catch (final Exception e) {
                                runOnUiThread(new Runnable() {
                                    public void run() {
                                        errorDialog("تعذّرت المعاينة", e);
                                    }
                                });
                            }
                        }
                    });
                })
                .setNegativeButton("إلغاء", null)
                .show();
    }

    private void confirmRenameClass(final DexIndex.ClassInfo ci,
                                    final String newName,
                                    RenameTools.Impact impact) {
        StringBuilder sb = new StringBuilder();
        sb.append(ci.name).append("\n← ").append(newName).append("\n\n");
        sb.append(impact.summaryArabic());
        if (!impact.stringWarnings.isEmpty()) {
            sb.append("\n\n⚠ نصوص تذكر الاسم القديم (Reflection محتمل،"
                    + " لن تُحدّث تلقائيًا):");
            for (String w : impact.stringWarnings) {
                sb.append("\n• ").append(w);
            }
        }
        sb.append("\n\nبعدها: «بناء المعدّل» ← توقيع بمفتاحك. التوقيع"
                + " سيختلف عن الأصلي.");
        ScrollView sv = new ScrollView(this);
        TextView tv = body(sb.toString());
        tv.setTextColor(INK);
        tv.setPadding(dp(18), dp(8), dp(18), dp(8));
        sv.addView(tv);
        new AlertDialog.Builder(this)
                .setTitle("تأكيد إعادة تسمية الكلاس")
                .setView(sv)
                .setPositiveButton("تنفيذ وحفظ معلّقًا", (d, w) -> {
                    bg.execute(new Runnable() {
                        public void run() {
                            try {
                                List<String> names = dexEntries();
                                RenameTools.Result r =
                                        RenameTools.renameClass(
                                                allDexBytes(), ci.descriptor,
                                                RenameTools.toDescriptor(
                                                        newName));
                                applyDexRename(names, r,
                                        "إعادة تسمية كلاس");
                                String pkg = ci.packageName();
                                int m = updateManifestRefs(ci.name, newName,
                                        pkg, null);
                                int l = updateLayoutClassAttrs(ci.name,
                                        newName);
                                codeLoadedFor = "";
                                runOnUiThread(new Runnable() {
                                    public void run() {
                                        toast("أُعيدت تسمية الكلاس معلّقًا"
                                                + " (مانيفست: " + m
                                                + "، تخطيطات: " + l
                                                + ") — ابنِ المعدّل ووقّعه");
                                        showSection(NavState.CODE);
                                    }
                                });
                            } catch (final Exception e) {
                                runOnUiThread(new Runnable() {
                                    public void run() {
                                        errorDialog("فشلت إعادة التسمية", e);
                                    }
                                });
                            }
                        }
                    });
                })
                .setNegativeButton("إلغاء", null)
                .show();
    }

    private void renameMemberDialog(final DexIndex.ClassInfo ci,
                                    final String oldName,
                                    final boolean method) {
        final EditText input = input("الاسم الجديد", false, false);
        input.setText(oldName);
        input.setLayoutDirection(View.LAYOUT_DIRECTION_LTR);
        new AlertDialog.Builder(this)
                .setTitle(method ? "إعادة تسمية الدالة" : "إعادة تسمية الحقل")
                .setMessage("يحدّث التعريف وكل المراجع في DEX"
                        + (method ? " وتعريفات التجاوز (override) في"
                                + " الكلاسات الفرعية الموجودة هنا" : "")
                        + "، ويُحفظ معلّقًا. المراجع النصية/Reflection"
                        + " لا تُحدّث.")
                .setView(input)
                .setPositiveButton("تنفيذ", (d, w) -> {
                    final String newName = input.getText().toString().trim();
                    String err = RenameTools.validateMemberName(newName,
                            method);
                    if (err != null) { toast(err); return; }
                    if (newName.equals(oldName)) return;
                    bg.execute(new Runnable() {
                        public void run() {
                            try {
                                List<String> names = dexEntries();
                                RenameTools.Result r = method
                                        ? RenameTools.renameMethod(
                                                allDexBytes(), ci.descriptor,
                                                oldName, newName)
                                        : RenameTools.renameField(
                                                allDexBytes(), ci.descriptor,
                                                oldName, newName);
                                applyDexRename(names, r, method
                                        ? "إعادة تسمية دالة"
                                        : "إعادة تسمية حقل");
                                codeLoadedFor = "";
                                runOnUiThread(new Runnable() {
                                    public void run() {
                                        toast("أُعيدت التسمية معلّقًا — "
                                                + r.impact.summaryArabic());
                                        showSection(NavState.CODE);
                                    }
                                });
                            } catch (final Exception e) {
                                runOnUiThread(new Runnable() {
                                    public void run() {
                                        errorDialog("فشلت إعادة التسمية", e);
                                    }
                                });
                            }
                        }
                    });
                })
                .setNegativeButton("إلغاء", null)
                .show();
    }

    private void renamePackageDialog() {
        if (currentProject == null) return;
        final String oldPkg = currentProject.packageName;
        final EditText input = input("الحزمة الجديدة", false, false);
        input.setText(oldPkg);
        input.setLayoutDirection(View.LAYOUT_DIRECTION_LTR);
        new AlertDialog.Builder(this)
                .setTitle("إعادة تسمية الحزمة (استنساخ تطبيقك)")
                .setMessage("⚠ هوية جديدة كليًا: يُثبّت بجانب الأصلي ولا"
                        + " يشاركه البيانات، ويحتاج توقيعك، وقد تنكسر"
                        + " خدمات مرتبطة بالحزمة (خرائط/إشعارات/تراخيص)."
                        + " يحدّث: حزمة المانيفست، سلطات providers،"
                        + " أسماء المكونات، وكلاسات الحزمة نفسها في DEX"
                        + " (لا الحزم الفرعية). اسم الحزمة داخل"
                        + " resources.arsc يبقى كما هو وقد تحتاج بعض"
                        + " التطبيقات تعديله يدويًا. لتطبيقك أنت فقط.")
                .setView(input)
                .setPositiveButton("تنفيذ وحفظ معلّقًا", (d, w) -> {
                    final String newPkg = input.getText().toString().trim();
                    String err = RenameTools.validateClassName(
                            newPkg + ".X");
                    if (err != null || newPkg.indexOf('.') < 0) {
                        toast("اسم حزمة غير صالح (مثال com.example.app)");
                        return;
                    }
                    if (newPkg.equals(oldPkg)) return;
                    bg.execute(new Runnable() {
                        public void run() {
                            try {
                                List<String> names = dexEntries();
                                RenameTools.Result r =
                                        RenameTools.renamePackage(
                                                allDexBytes(), oldPkg,
                                                newPkg);
                                applyDexRename(names, r,
                                        "إعادة تسمية الحزمة");
                                int m = updateManifestRefs(null, null,
                                        oldPkg, newPkg);
                                codeLoadedFor = "";
                                runOnUiThread(new Runnable() {
                                    public void run() {
                                        toast("أُعيدت تسمية الحزمة معلّقًا"
                                                + " (كلاسات: "
                                                + r.impact.definedCount
                                                + "، مانيفست: " + m
                                                + ") — ابنِ المعدّل ووقّعه"
                                                + " بمفتاحك");
                                        refreshPendingBar();
                                    }
                                });
                            } catch (final Exception e) {
                                runOnUiThread(new Runnable() {
                                    public void run() {
                                        errorDialog("فشلت إعادة تسمية"
                                                + " الحزمة", e);
                                    }
                                });
                            }
                        }
                    });
                })
                .setNegativeButton("إلغاء", null)
                .show();
    }

    // ---- Smali ----
    private void openSmaliEditor(final DexIndex.ClassInfo ci) {
        if (currentProject == null) return;
        toast("جارٍ فك Smali للكلاس…");
        final File apk = new File(currentProject.apkPath);
        bg.execute(new Runnable() {
            public void run() {
                try {
                    String foundEntry = null;
                    byte[] foundDex = null;
                    String smali = null;
                    for (String name : dexEntries()) {
                        byte[] dex = entryBytes(apk, name);
                        try {
                            smali = SmaliTools.disassembleClass(dex,
                                    ci.descriptor);
                            foundEntry = name;
                            foundDex = dex;
                            break;
                        } catch (Exception notHere) {
                            // try next dex
                        }
                    }
                    if (smali == null) {
                        throw new java.io.IOException(
                                "لم أجد تعريف الكلاس في أي ملف dex");
                    }
                    final String dexEntry = foundEntry;
                    final byte[] dexBytes = foundDex;
                    final String text = smali;
                    runOnUiThread(new Runnable() {
                        public void run() {
                            openTextEditor("تحرير Smali — " + ci.simpleName()
                                            + " (" + dexEntry + ")",
                                    text, new TextSave() {
                                        public void save(String edited)
                                                throws Exception {
                                            byte[] newDex = SmaliTools
                                                    .assembleClassIntoDex(
                                                            dexBytes, edited);
                                            pending().putReplace(dexEntry,
                                                    newDex, false,
                                                    "تحرير Smali");
                                        }
                                    }, classDetailView);
                        }
                    });
                } catch (final Exception e) {
                    runOnUiThread(new Runnable() {
                        public void run() {
                            errorDialog("تعذّر فتح Smali", e);
                        }
                    });
                }
            }
        });
    }

    private void openDexSmaliView(final String entry, final byte[] data) {
        toast("جارٍ فك Smali لملف dex كامل… قد يأخذ وقتًا");
        bg.execute(new Runnable() {
            public void run() {
                try {
                    final String text = SmaliTools.disassembleDex(data,
                            400000);
                    runOnUiThread(new Runnable() {
                        public void run() {
                            openTextEditor("Smali — " + entry
                                            + " (عرض؛ حرّر كلاسًا من"
                                            + " «الكلاسات فقط» للحفظ)",
                                    text, new TextSave() {
                                        public void save(String t)
                                                throws Exception {
                                            throw new java.io.IOException(
                                                    "عرض dex الكامل للقراءة"
                                                    + " والبحث فقط. لتحرير"
                                                    + " وحفظ كلاس: الكود ←"
                                                    + " الكلاسات فقط ← الكلاس"
                                                    + " ← تحرير Smali");
                                        }
                                    }, fileDetailView);
                        }
                    });
                } catch (final Exception e) {
                    runOnUiThread(new Runnable() {
                        public void run() {
                            errorDialog("تعذّر فك dex", e);
                        }
                    });
                }
            }
        });
    }

    private void dexStringReplaceDialog(final String entry,
                                        final byte[] data) {
        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setPadding(dp(16), dp(8), dp(16), dp(8));
        col.addView(body("يبحث عن نص ثابت داخل " + entry
                + " ويستبدله في كل مواضعه (أي طول). لتطبيقاتك أو المصرح"
                + " لك بها فقط."));
        final EditText find = input("النص الحالي بالضبط…", false, false);
        final EditText replace = input("النص الجديد…", false, false);
        col.addView(find);
        col.addView(replace);
        new AlertDialog.Builder(this)
                .setTitle("بحث واستبدال نص في dex")
                .setView(col)
                .setPositiveButton("استبدال", (d, w) -> {
                    final String f = find.getText().toString();
                    final String r = replace.getText().toString();
                    if (f.length() == 0) {
                        toast("اكتب النص الحالي");
                        return;
                    }
                    bg.execute(new Runnable() {
                        public void run() {
                            try {
                                SmaliTools.StringReplaceResult res =
                                        SmaliTools.replaceDexString(data, f, r);
                                if (res.occurrences == 0) {
                                    runOnUiThread(new Runnable() {
                                        public void run() {
                                            toast("النص غير موجود في "
                                                    + entry);
                                        }
                                    });
                                    return;
                                }
                                pending().putReplace(entry, res.dex, false,
                                        "استبدال نص dex");
                                final int n = res.occurrences;
                                runOnUiThread(new Runnable() {
                                    public void run() {
                                        toast("استُبدل " + n + " موضعًا"
                                                + " وحُفظ معلّقًا");
                                        refreshPendingBar();
                                        renderFileDetail();
                                    }
                                });
                            } catch (final Exception e) {
                                runOnUiThread(new Runnable() {
                                    public void run() {
                                        errorDialog("فشل الاستبدال", e);
                                    }
                                });
                            }
                        }
                    });
                })
                .setNegativeButton("إلغاء", null)
                .show();
    }

    private void showCallers(final DexIndex.ClassInfo ci,
                             final DexIndex.MethodInfo m) {
        toast("جارٍ البحث عن المستدعين…");
        bg.execute(new Runnable() {
            public void run() {
                try {
                    List<String> callers = SmaliTools.findCallers(
                            allDexBytes(), ci.descriptor, m.name);
                    final String text = callers.isEmpty()
                            ? "لا استدعاء مباشر وُجد داخل التطبيق (قد يُستدعى"
                                    + " من النظام أو بالانعكاس reflection)."
                            : join(callers, "\n");
                    runOnUiThread(new Runnable() {
                        public void run() {
                            textDialog("من يستدعي " + m.name + "؟", text);
                        }
                    });
                } catch (final Exception e) {
                    runOnUiThread(new Runnable() {
                        public void run() {
                            errorDialog("فشل بحث المستدعين", e);
                        }
                    });
                }
            }
        });
    }

    // ---- AXML / manifest ----
    private void openAxmlAttrEditor(final String entry, final byte[] data) {
        bg.execute(new Runnable() {
            public void run() {
                try {
                    final List<AxmlEditor.Attr> attrs =
                            AxmlEditor.listAttrs(data);
                    runOnUiThread(new Runnable() {
                        public void run() {
                            renderAxmlAttrEditor(entry, data, attrs);
                        }
                    });
                } catch (final Exception e) {
                    runOnUiThread(new Runnable() {
                        public void run() {
                            errorDialog("تعذّر قراءة XML الثنائي", e);
                        }
                    });
                }
            }
        });
    }

    private void renderAxmlAttrEditor(final String entry, final byte[] data,
                                      final List<AxmlEditor.Attr> attrs) {
        LinearLayout col = openEditorScreen("تحرير قيم XML — " + entry,
                fileDetailView);
        col.addView(body("اضغط أي قيمة قابلة للتحرير لتغييرها. الحفظ يضيف"
                + " التعديل للتغييرات المعلقة ولا يمس الأصلي."));
        final EditText search = input("ابحث بعنصر أو سمة أو قيمة…",
                false, false);
        col.addView(search);
        final LinearLayout list = new LinearLayout(this);
        list.setOrientation(LinearLayout.VERTICAL);
        col.addView(list);
        final Runnable render = new Runnable() {
            public void run() {
                list.removeAllViews();
                String q = search.getText().toString().trim()
                        .toLowerCase(Locale.US);
                int shown = 0;
                for (final AxmlEditor.Attr a : attrs) {
                    String line = "<" + a.element + "> " + a.name + " = "
                            + a.value + "  (" + a.typeName + ")";
                    if (q.length() > 0 && !line.toLowerCase(Locale.US)
                            .contains(q)) continue;
                    if (++shown > 300) {
                        list.addView(body("يعرض أول 300 — ضيّق البحث"));
                        break;
                    }
                    TextView tv = listRow(line
                            + (a.editable ? "  ✎" : "  (عرض فقط)"));
                    if (a.editable) {
                        tv.setOnClickListener(new View.OnClickListener() {
                            public void onClick(View v) {
                                editAttrDialog(entry, data, a);
                            }
                        });
                    }
                    list.addView(tv);
                }
                if (shown == 0) list.addView(body("لا نتائج مطابقة."));
            }
        };
        search.addTextChangedListener(simpleWatcher(render));
        render.run();
    }

    private void editAttrDialog(final String entry, final byte[] data,
                                final AxmlEditor.Attr a) {
        final EditText input = input("القيمة الجديدة (" + a.typeName + ")",
                false, false);
        input.setText(a.value);
        input.setLayoutDirection(View.LAYOUT_DIRECTION_LTR);
        new AlertDialog.Builder(this)
                .setTitle(a.element + " / " + a.name)
                .setView(input)
                .setPositiveButton("حفظ", (d, w) -> {
                    final String value = input.getText().toString();
                    bg.execute(new Runnable() {
                        public void run() {
                            try {
                                byte[] edited = AxmlEditor.setAttr(data,
                                        a.ordinal, value);
                                // verify round-trip before saving
                                AxmlParser.decode(edited);
                                pending().putReplace(entry, edited, false,
                                        "تحرير AXML");
                                runOnUiThread(new Runnable() {
                                    public void run() {
                                        toast("حُفظت القيمة معلّقة");
                                        refreshPendingBar();
                                        openAxmlAttrEditor(entry, edited);
                                    }
                                });
                            } catch (final Exception e) {
                                runOnUiThread(new Runnable() {
                                    public void run() {
                                        errorDialog("قيمة غير صالحة", e);
                                    }
                                });
                            }
                        }
                    });
                })
                .setNegativeButton("إلغاء", null)
                .show();
    }

    private static final String[] KNOWN_PERMISSIONS = {
            "android.permission.INTERNET",
            "android.permission.ACCESS_NETWORK_STATE",
            "android.permission.CAMERA",
            "android.permission.RECORD_AUDIO",
            "android.permission.ACCESS_FINE_LOCATION",
            "android.permission.ACCESS_COARSE_LOCATION",
            "android.permission.READ_EXTERNAL_STORAGE",
            "android.permission.WRITE_EXTERNAL_STORAGE",
            "android.permission.POST_NOTIFICATIONS",
            "android.permission.VIBRATE",
            "android.permission.WAKE_LOCK",
            "android.permission.FOREGROUND_SERVICE",
            "android.permission.BLUETOOTH",
            "android.permission.NFC",
            "android.permission.READ_CONTACTS",
            "android.permission.SEND_SMS"};

    private void openManifestEditor(final byte[] data) {
        bg.execute(new Runnable() {
            public void run() {
                try {
                    final AxmlEditor.ManifestInfo info =
                            AxmlEditor.manifestInfo(data);
                    runOnUiThread(new Runnable() {
                        public void run() {
                            renderManifestEditor(data, info);
                        }
                    });
                } catch (final Exception e) {
                    runOnUiThread(new Runnable() {
                        public void run() {
                            errorDialog("تعذّر قراءة المانيفست", e);
                        }
                    });
                }
            }
        });
    }

    private EditText labeledField(LinearLayout col, String label,
                                 String value) {
        col.addView(body(label));
        EditText et = input(label, false, false);
        et.setText(value != null ? value : "");
        et.setLayoutDirection(View.LAYOUT_DIRECTION_LTR);
        col.addView(et);
        return et;
    }

    private void renderManifestEditor(final byte[] data,
                                      final AxmlEditor.ManifestInfo info) {
        LinearLayout col = openEditorScreen("محرر المانيفست الموجّه",
                fileDetailView);
        col.addView(body("لتطبيقك أو المصرح لك به فقط. تغيير الحزمة أو حذف"
                + " صلاحية قد يكسر التطبيق، والناتج يُوقّع بمفتاحك فلا"
                + " يُثبّت فوق الأصلي. كل حفظ يذهب للتغييرات المعلقة."));
        final EditText pkg = labeledField(col, "الحزمة (package)",
                info.packageName);
        final EditText versionName = labeledField(col, "اسم الإصدار",
                info.versionName);
        final EditText versionCode = labeledField(col, "رقم الإصدار",
                String.valueOf(info.versionCode));
        final EditText minSdk = labeledField(col, "minSdk",
                String.valueOf(info.minSdk));
        final EditText targetSdk = labeledField(col, "targetSdk",
                String.valueOf(info.targetSdk));
        final EditText label = labeledField(col,
                "اسم التطبيق (إن كان نصًا لا مرجع مورد)", info.label);
        if (info.icon != null) {
            col.addView(body("الأيقونة: " + info.icon
                    + " — لتبديلها استبدل ملف الصورة نفسه من الملفات."));
        }
        if (info.mainActivity != null) {
            col.addView(body("النشاط الرئيسي: " + info.mainActivity));
        }
        final Switch debuggable = new Switch(this);
        debuggable.setText("debuggable (قابل للتنقيح)");
        debuggable.setTextColor(INK);
        debuggable.setChecked(info.debuggable);
        col.addView(debuggable);
        final Switch allowBackup = new Switch(this);
        allowBackup.setText("allowBackup (السماح بالنسخ الاحتياطي)");
        allowBackup.setTextColor(INK);
        allowBackup.setChecked(info.allowBackup);
        col.addView(allowBackup);
        col.addView(btn("حفظ حقول المانيفست", true,
                new View.OnClickListener() {
                    public void onClick(View v) {
                        bg.execute(new Runnable() {
                            public void run() {
                                try {
                                    byte[] cur = data;
                                    cur = applyManifestField(cur, "package",
                                            pkg.getText().toString().trim(),
                                            info.packageName);
                                    cur = applyManifestField(cur,
                                            "versionName",
                                            versionName.getText().toString(),
                                            info.versionName);
                                    cur = applyManifestField(cur,
                                            "versionCode",
                                            versionCode.getText().toString()
                                                    .trim(),
                                            String.valueOf(info.versionCode));
                                    cur = applyManifestField(cur, "minSdk",
                                            minSdk.getText().toString().trim(),
                                            String.valueOf(info.minSdk));
                                    cur = applyManifestField(cur, "targetSdk",
                                            targetSdk.getText().toString()
                                                    .trim(),
                                            String.valueOf(info.targetSdk));
                                    if (info.label != null
                                            && !info.label.startsWith("@")) {
                                        cur = applyManifestField(cur, "label",
                                                label.getText().toString(),
                                                info.label);
                                    }
                                    if (debuggable.isChecked()
                                            != info.debuggable
                                            || !info.hasDebuggable) {
                                        cur = AxmlEditor.setManifestField(cur,
                                                "debuggable",
                                                String.valueOf(debuggable
                                                        .isChecked()));
                                    }
                                    if (allowBackup.isChecked()
                                            != info.allowBackup
                                            || !info.hasAllowBackup) {
                                        cur = AxmlEditor.setManifestField(cur,
                                                "allowBackup",
                                                String.valueOf(allowBackup
                                                        .isChecked()));
                                    }
                                    AxmlParser.decode(cur);
                                    pending().putReplace(
                                            "AndroidManifest.xml", cur, false,
                                            "تحرير المانيفست");
                                    final byte[] saved = cur;
                                    runOnUiThread(new Runnable() {
                                        public void run() {
                                            toast("حُفظ المانيفست معلّقًا");
                                            refreshPendingBar();
                                            openManifestEditor(saved);
                                        }
                                    });
                                } catch (final Exception e) {
                                    runOnUiThread(new Runnable() {
                                        public void run() {
                                            errorDialog("فشل حفظ المانيفست",
                                                    e);
                                        }
                                    });
                                }
                            }
                        });
                    }
                }));
        col.addView(sectionLabel("الصلاحيات (" + info.permissions.size()
                + ")"));
        for (final String perm : info.permissions) {
            LinearLayout r = row();
            r.setGravity(Gravity.CENTER_VERTICAL);
            TextView tv = mono(perm);
            tv.setTextSize(12);
            r.addView(tv, new LinearLayout.LayoutParams(0,
                    ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
            r.addView(smallBtn("حذف", new View.OnClickListener() {
                public void onClick(View v) {
                    new AlertDialog.Builder(MainActivity.this)
                            .setTitle("حذف صلاحية؟")
                            .setMessage(perm + "\nحذف صلاحية يستخدمها"
                                    + " التطبيق قد يسبب أعطالًا.")
                            .setPositiveButton("حذف", (d, w) -> {
                                bg.execute(new Runnable() {
                                    public void run() {
                                        try {
                                            byte[] edited = AxmlEditor
                                                    .removePermission(data,
                                                            perm);
                                            pending().putReplace(
                                                    "AndroidManifest.xml",
                                                    edited, false,
                                                    "تحرير المانيفست");
                                            runOnUiThread(new Runnable() {
                                                public void run() {
                                                    toast("حُذفت الصلاحية"
                                                            + " معلّقًا");
                                                    refreshPendingBar();
                                                    openManifestEditor(edited);
                                                }
                                            });
                                        } catch (final Exception e) {
                                            runOnUiThread(new Runnable() {
                                                public void run() {
                                                    errorDialog("فشل الحذف",
                                                            e);
                                                }
                                            });
                                        }
                                    }
                                });
                            })
                            .setNegativeButton("إلغاء", null)
                            .show();
                }
            }));
            col.addView(r);
        }
        col.addView(btn("＋ إضافة صلاحية", false,
                new View.OnClickListener() {
                    public void onClick(View v) {
                        final String[] items = new String[
                                KNOWN_PERMISSIONS.length + 1];
                        System.arraycopy(KNOWN_PERMISSIONS, 0, items, 0,
                                KNOWN_PERMISSIONS.length);
                        items[items.length - 1] = "صلاحية مخصصة…";
                        new AlertDialog.Builder(MainActivity.this)
                                .setTitle("إضافة صلاحية")
                                .setItems(items, (d, which) -> {
                                    if (which < KNOWN_PERMISSIONS.length) {
                                        addPermissionFlow(data,
                                                KNOWN_PERMISSIONS[which]);
                                    } else {
                                        final EditText custom = input(
                                                "android.permission.…",
                                                false, false);
                                        custom.setLayoutDirection(
                                                View.LAYOUT_DIRECTION_LTR);
                                        new AlertDialog.Builder(
                                                MainActivity.this)
                                                .setTitle("صلاحية مخصصة")
                                                .setView(custom)
                                                .setPositiveButton("إضافة",
                                                        (dd, ww) ->
                                                                addPermissionFlow(
                                                                        data,
                                                                        custom.getText()
                                                                                .toString()
                                                                                .trim()))
                                                .setNegativeButton("إلغاء",
                                                        null)
                                                .show();
                                    }
                                })
                                .show();
                    }
                }));
    }

    private byte[] applyManifestField(byte[] cur, String field, String value,
                                      String oldValue) throws Exception {
        if (value == null || value.length() == 0) return cur;
        if (oldValue != null && oldValue.equals(value)) return cur;
        return AxmlEditor.setManifestField(cur, field, value);
    }

    private void addPermissionFlow(final byte[] data, final String perm) {
        if (perm == null || perm.length() == 0) return;
        bg.execute(new Runnable() {
            public void run() {
                try {
                    byte[] edited = AxmlEditor.addPermission(data, perm);
                    pending().putReplace("AndroidManifest.xml", edited,
                            false, "تحرير المانيفست");
                    runOnUiThread(new Runnable() {
                        public void run() {
                            toast("أُضيفت الصلاحية معلّقًا");
                            refreshPendingBar();
                            openManifestEditor(edited);
                        }
                    });
                } catch (final Exception e) {
                    runOnUiThread(new Runnable() {
                        public void run() {
                            errorDialog("فشل إضافة الصلاحية", e);
                        }
                    });
                }
            }
        });
    }

    // ---- resources.arsc ----
    private void openArscEditor(final String entry, final byte[] data) {
        bg.execute(new Runnable() {
            public void run() {
                try {
                    final List<ArscEditor.Entry> entries =
                            ArscEditor.listEntries(data);
                    runOnUiThread(new Runnable() {
                        public void run() {
                            renderArscEditor(entry, data, entries);
                        }
                    });
                } catch (final Exception e) {
                    runOnUiThread(new Runnable() {
                        public void run() {
                            errorDialog("تعذّر قراءة resources.arsc", e);
                        }
                    });
                }
            }
        });
    }

    private void renderArscEditor(final String entry, final byte[] data,
                                  final List<ArscEditor.Entry> entries) {
        LinearLayout col = openEditorScreen("محرر الموارد resources.arsc",
                fileDetailView);
        col.addView(body(entries.size() + " موردًا. اضغط قيمة قابلة للتحرير"
                + " (نص/لون/bool/عدد/مرجع) لتغييرها — مفيد للترجمة وتغيير"
                + " النصوص والألوان. القيم المركبة (styles/arrays) للعرض"
                + " فقط حفاظًا على سلامة البنية."));
        LinearLayout idRow = row();
        final EditText idInput = input("رقم مورد مثل 0x7f0a0001", false,
                false);
        idInput.setLayoutDirection(View.LAYOUT_DIRECTION_LTR);
        idRow.addView(idInput, new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        idRow.addView(smallBtn("بحث بالرقم", new View.OnClickListener() {
            public void onClick(View v) {
                String s = idInput.getText().toString().trim();
                try {
                    int id = (int) Long.parseLong(
                            s.startsWith("0x") || s.startsWith("0X")
                                    ? s.substring(2) : s, 16);
                    ArscEditor.Entry found =
                            ArscEditor.findByResourceId(data, id);
                    textDialog("المورد " + s, found == null
                            ? "غير موجود في هذا التطبيق"
                            : found.resourceId + "  " + found.typeName + "/"
                                    + found.key + " (" + found.config + ")\n"
                                    + found.value);
                } catch (Exception e) {
                    toast("رقم مورد غير صالح");
                }
            }
        }));
        col.addView(idRow);
        final EditText search = input("ابحث باسم مورد أو قيمة أو نوع…",
                false, false);
        col.addView(search);
        final LinearLayout list = new LinearLayout(this);
        list.setOrientation(LinearLayout.VERTICAL);
        col.addView(list);
        final Runnable render = new Runnable() {
            public void run() {
                list.removeAllViews();
                String q = search.getText().toString().trim()
                        .toLowerCase(Locale.US);
                int shown = 0;
                for (final ArscEditor.Entry en : entries) {
                    String line = en.resourceId + " " + en.typeName + "/"
                            + en.key + " (" + en.config + ") = " + en.value;
                    if (q.length() > 0 && !line.toLowerCase(Locale.US)
                            .contains(q)) continue;
                    if (++shown > 300) {
                        list.addView(body("يعرض أول 300 — ضيّق البحث"));
                        break;
                    }
                    TextView tv = listRow(line + (en.editable ? "  ✎"
                            : en.complex ? "  (مركّب، عرض فقط)"
                                    : "  (عرض فقط)"));
                    if (en.editable) {
                        tv.setOnClickListener(new View.OnClickListener() {
                            public void onClick(View v) {
                                editArscDialog(entry, data, en);
                            }
                        });
                    }
                    list.addView(tv);
                }
                if (shown == 0) list.addView(body("لا موارد مطابقة."));
            }
        };
        search.addTextChangedListener(simpleWatcher(render));
        render.run();
    }

    private void editArscDialog(final String entry, final byte[] data,
                                final ArscEditor.Entry en) {
        final EditText input = input("القيمة الجديدة", true, false);
        input.setText(en.value);
        new AlertDialog.Builder(this)
                .setTitle(en.typeName + "/" + en.key + " (" + en.config
                        + ")")
                .setView(input)
                .setPositiveButton("حفظ", (d, w) -> {
                    final String value = input.getText().toString();
                    bg.execute(new Runnable() {
                        public void run() {
                            try {
                                byte[] edited = ArscEditor.setEntryValue(
                                        data, en.ordinal, value);
                                // verify by re-listing
                                ArscEditor.listEntries(edited);
                                pending().putReplace(entry, edited, false,
                                        "تحرير arsc");
                                runOnUiThread(new Runnable() {
                                    public void run() {
                                        toast("حُفظ المورد معلّقًا");
                                        refreshPendingBar();
                                        openArscEditor(entry, edited);
                                    }
                                });
                            } catch (final Exception e) {
                                runOnUiThread(new Runnable() {
                                    public void run() {
                                        errorDialog("قيمة غير صالحة", e);
                                    }
                                });
                            }
                        }
                    });
                })
                .setNegativeButton("إلغاء", null)
                .show();
    }

    // ---- Hex editor ----
    private void openHexEditor(final String entry, byte[] data) {
        if (data.length > 16 * 1024 * 1024) {
            toast("الملف أكبر من 16MB — محرر Hex لا يفتحه حفاظًا على"
                    + " الذاكرة. استخرجه وحرّره خارجيًا ثم استبدله.");
            return;
        }
        final HexDoc doc = new HexDoc(data);
        LinearLayout col = openEditorScreen("محرر Hex — " + entry,
                fileDetailView);
        final TextView status = body("");
        col.addView(status);
        LinearLayout gotoRow = row();
        final EditText gotoInput = input("إزاحة (عشري أو 0x…)", false,
                false);
        gotoInput.setLayoutDirection(View.LAYOUT_DIRECTION_LTR);
        gotoRow.addView(gotoInput, new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        final TextView dump = mono("");
        dump.setTextSize(11);
        dump.setLayoutDirection(View.LAYOUT_DIRECTION_LTR);
        final int[] offset = {0};
        final Runnable refresh = new Runnable() {
            public void run() {
                status.setText("الحجم " + doc.size() + " بايت"
                        + (doc.isDirty() ? " • ✎ تعديلات غير محفوظة" : "")
                        + " • يعرض من الإزاحة " + offset[0]);
                dump.setText(doc.dump(offset[0], 4096));
            }
        };
        gotoRow.addView(smallBtn("قفز", new View.OnClickListener() {
            public void onClick(View v) {
                try {
                    String s = gotoInput.getText().toString().trim();
                    int off = s.startsWith("0x") || s.startsWith("0X")
                            ? Integer.parseInt(s.substring(2), 16)
                            : Integer.parseInt(s);
                    offset[0] = Math.max(0, Math.min(off,
                            Math.max(0, doc.size() - 1)));
                    refresh.run();
                } catch (Exception e) {
                    toast("إزاحة غير صالحة");
                }
            }
        }));
        col.addView(gotoRow);
        LinearLayout navRow = row();
        navRow.addView(btn("◀ السابق", false, new View.OnClickListener() {
            public void onClick(View v) {
                offset[0] = Math.max(0, offset[0] - 4096);
                refresh.run();
            }
        }), weight1());
        navRow.addView(btn("التالي ▶", false, new View.OnClickListener() {
            public void onClick(View v) {
                offset[0] = Math.min(Math.max(0, doc.size() - 1),
                        offset[0] + 4096);
                refresh.run();
            }
        }), weight1());
        col.addView(navRow);
        col.addView(dump);
        final EditText search = input("ابحث نصًا أو Hex مثل de ad be ef…",
                false, false);
        search.setLayoutDirection(View.LAYOUT_DIRECTION_LTR);
        col.addView(search);
        col.addView(btn("بحث في البايتات", false,
                new View.OnClickListener() {
                    public void onClick(View v) {
                        String q = search.getText().toString().trim();
                        int at = doc.searchHex(q, 0);
                        if (at < 0) at = doc.searchText(q, 0);
                        if (at >= 0) {
                            offset[0] = at;
                            refresh.run();
                            toast("وجدته عند الإزاحة " + at + " (0x"
                                    + Integer.toHexString(at) + ")");
                        } else {
                            toast("غير موجود");
                        }
                    }
                }));
        LinearLayout editRow = row();
        editRow.addView(btn("تعديل بايت", false,
                new View.OnClickListener() {
                    public void onClick(View v) {
                        hexEditDialog("تعديل بايت", "إزاحة", "قيمة Hex"
                                + " (بايت واحد مثل ff)", new String[0],
                                new HexOp() {
                                    public void apply(int off, String val)
                                            throws Exception {
                                        doc.setByte(off, parseHexByte(val));
                                    }
                                }, refresh);
                    }
                }), weight1());
        editRow.addView(btn("إدراج بايتات", false,
                new View.OnClickListener() {
                    public void onClick(View v) {
                        hexEditDialog("إدراج بايتات", "إزاحة الإدراج",
                                "بايتات Hex مثل de ad be ef", new String[0],
                                new HexOp() {
                                    public void apply(int off, String val)
                                            throws Exception {
                                        doc.insert(off, parseHexBytes(val));
                                    }
                                }, refresh);
                    }
                }), weight1());
        editRow.addView(btn("حذف نطاق", false,
                new View.OnClickListener() {
                    public void onClick(View v) {
                        hexEditDialog("حذف نطاق", "إزاحة البداية",
                                "عدد البايتات", new String[0],
                                new HexOp() {
                                    public void apply(int off, String val)
                                            throws Exception {
                                        doc.delete(off,
                                                Integer.parseInt(val.trim()));
                                    }
                                }, refresh);
                    }
                }), weight1());
        col.addView(editRow);
        LinearLayout saveRow = row();
        saveRow.addView(btn("تراجع", false, new View.OnClickListener() {
            public void onClick(View v) {
                if (doc.undo()) refresh.run();
                else toast("لا شيء للتراجع عنه");
            }
        }), weight1());
        saveRow.addView(btn("حفظ التحرير", true,
                new View.OnClickListener() {
                    public void onClick(View v) {
                        pending().putReplace(entry, doc.data(), false,
                                "تحرير Hex");
                        toast("حُفظ في التغييرات المعلقة");
                        refreshPendingBar();
                        closeEditorScreen();
                        renderFileDetail();
                    }
                }), weight1());
        col.addView(saveRow);
        refresh.run();
    }

    private interface HexOp {
        void apply(int offset, String value) throws Exception;
    }

    private void hexEditDialog(String title, String offLabel,
                               String valLabel, String[] unused,
                               final HexOp op, final Runnable refresh) {
        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setPadding(dp(16), dp(8), dp(16), dp(8));
        final EditText off = input(offLabel + " (عشري أو 0x…)", false,
                false);
        final EditText val = input(valLabel, false, false);
        off.setLayoutDirection(View.LAYOUT_DIRECTION_LTR);
        val.setLayoutDirection(View.LAYOUT_DIRECTION_LTR);
        col.addView(off);
        col.addView(val);
        new AlertDialog.Builder(this)
                .setTitle(title)
                .setView(col)
                .setPositiveButton("تطبيق", (d, w) -> {
                    try {
                        String s = off.getText().toString().trim();
                        int offset = s.startsWith("0x") || s.startsWith("0X")
                                ? Integer.parseInt(s.substring(2), 16)
                                : Integer.parseInt(s);
                        op.apply(offset, val.getText().toString());
                        refresh.run();
                    } catch (Exception e) {
                        errorDialog("عملية غير صالحة", e);
                    }
                })
                .setNegativeButton("إلغاء", null)
                .show();
    }

    private static int parseHexByte(String s) throws Exception {
        String t = s.trim().replace("0x", "").replace("0X", "");
        int v = Integer.parseInt(t, 16);
        if (v < 0 || v > 255) {
            throw new java.io.IOException("القيمة يجب أن تكون بايتًا"
                    + " واحدًا 00–ff");
        }
        return v;
    }

    private static byte[] parseHexBytes(String s) throws Exception {
        String t = s.trim().replaceAll("\\s+", "")
                .replace("0x", "").replace("0X", "");
        if (t.length() == 0 || t.length() % 2 != 0) {
            throw new java.io.IOException("بايتات Hex غير صالحة");
        }
        byte[] out = new byte[t.length() / 2];
        for (int i = 0; i < out.length; i++) {
            out[i] = (byte) Integer.parseInt(
                    t.substring(i * 2, i * 2 + 2), 16);
        }
        return out;
    }

    // ---- Compare projects ----
    private void compareWithProjectDialog() {
        if (currentProject == null) return;
        final List<ProjectDb.Project> projects = db.listProjects();
        List<String> names = new ArrayList<String>();
        final List<ProjectDb.Project> others =
                new ArrayList<ProjectDb.Project>();
        for (ProjectDb.Project p : projects) {
            if (!p.id.equals(currentProject.id)) {
                others.add(p);
                names.add(p.label + " (" + p.packageName + " "
                        + p.versionName + ")");
            }
        }
        if (others.isEmpty()) {
            toast("لا مشروع آخر للمقارنة — أضف تطبيقًا ثانيًا أولًا");
            return;
        }
        new AlertDialog.Builder(this)
                .setTitle("قارن «" + currentProject.label + "» مع…")
                .setItems(names.toArray(new String[0]), (d, which) -> {
                    final ProjectDb.Project other = others.get(which);
                    toast("جارٍ المقارنة…");
                    bg.execute(new Runnable() {
                        public void run() {
                            try {
                                final String text = ApkCompare.compare(
                                        new File(currentProject.apkPath),
                                        new File(other.apkPath));
                                runOnUiThread(new Runnable() {
                                    public void run() {
                                        textDialog("مقارنة: "
                                                + currentProject.label
                                                + " × " + other.label, text);
                                    }
                                });
                            } catch (final Exception e) {
                                runOnUiThread(new Runnable() {
                                    public void run() {
                                        errorDialog("فشلت المقارنة", e);
                                    }
                                });
                            }
                        }
                    });
                })
                .show();
    }

    // ================= Report view =================
    private void openReport() {
        if (currentProject == null) return;
        saveDraft();
        if (reportView == null) {
            reportView = buildReportView();
            projectsFrame.addView(reportView);
        }
        reportTitle.setText("تقرير: " + currentProject.name);
        if (!currentProject.report.equals(reportMono.getText().toString())) {
            reportMono.setText(currentProject.report);
        }
        nav.setSection(NavState.REPORT);
        showProjectsSub(reportView);
    }

    private View buildReportView() {
        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        LinearLayout head = new LinearLayout(this);
        head.setOrientation(LinearLayout.HORIZONTAL);
        head.setGravity(Gravity.CENTER_VERTICAL);
        head.setBackgroundColor(SURFACE);
        head.setPadding(dp(10), dp(8), dp(10), dp(8));
        reportTitle = new TextView(this);
        reportTitle.setTextSize(17);
        reportTitle.setTypeface(Typeface.DEFAULT_BOLD);
        reportTitle.setTextColor(INK);
        reportTitle.setMaxLines(1);
        head.addView(reportTitle, new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        head.addView(smallBtn("💬 المحادثة", new View.OnClickListener() {
            public void onClick(View v) {
                nav.openChatFrom(NavState.REPORT);
                chatReturnView = reportView;
                showSection(NavState.CHAT);
            }
        }));
        col.addView(head);

        LinearLayout actions = row();
        actions.setPadding(dp(12), dp(8), dp(12), 0);
        actions.addView(btn("مشاركة", false, new View.OnClickListener() {
            public void onClick(View v) {
                if (currentProject == null) return;
                Intent i = new Intent(Intent.ACTION_SEND);
                i.setType("text/plain");
                i.putExtra(Intent.EXTRA_TEXT, currentProject.report);
                startActivity(Intent.createChooser(i, "مشاركة التقرير"));
            }
        }), weight1());
        actions.addView(btn("حفظ", false, new View.OnClickListener() {
            public void onClick(View v) {
                createDocument(REQ_SAVE_REPORT, "apklab-report.txt", "text/plain");
            }
        }), weight1());
        actions.addView(btn("إرفاق بالمحادثة", true, new View.OnClickListener() {
            public void onClick(View v) {
                if (currentProject == null) return;
                showProjectsSub(workspaceView);
                addChip("تقرير الفحص", currentProject.condensed);
                toast("أُرفق التقرير. اكتب سؤالك وأرسل");
                scrollChatToBottom();
            }
        }), weight1());
        col.addView(actions);
        LinearLayout actions2 = row();
        actions2.setPadding(dp(12), 0, dp(12), 0);
        actions2.addView(btn("اشرح الصلاحيات", true, new View.OnClickListener() {
            public void onClick(View v) {
                if (currentProject == null) return;
                List<String> perms = LocalAssistant.reportPermissions(
                        currentProject.report);
                StringBuilder sb = new StringBuilder();
                if (perms.isEmpty()) {
                    sb.append("لا صلاحيات معلنة في هذا التطبيق.");
                } else {
                    for (String perm : perms) {
                        sb.append(LocalAssistant.explainPermission(perm))
                                .append("\n\n");
                    }
                }
                ScrollView sv2 = new ScrollView(MainActivity.this);
                TextView tv = body(sb.toString().trim());
                tv.setTextColor(INK);
                tv.setTextSize(15);
                tv.setPadding(dp(16), dp(10), dp(16), dp(10));
                tv.setTextIsSelectable(true);
                sv2.addView(tv);
                new AlertDialog.Builder(MainActivity.this)
                        .setTitle("صلاحيات " + currentProject.name)
                        .setView(sv2)
                        .setPositiveButton("اسأل المساعد المحلي", (d, w) ->
                                askInChat("local", null, null,
                                        "ما صلاحيات التطبيق؟", true))
                        .setNegativeButton("إغلاق", null)
                        .show();
            }
        }), weight1());
        actions2.addView(btn("لخّص المشروع", false, new View.OnClickListener() {
            public void onClick(View v) {
                askInChat("local", null, null, "لخّص المشروع", true);
            }
        }), weight1());
        actions2.addView(btn("قارن بمشروع آخر", false,
                new View.OnClickListener() {
                    public void onClick(View v) {
                        compareWithProjectDialog();
                    }
                }), weight1());
        col.addView(actions2);
        LinearLayout actions3 = row();
        actions3.setPadding(dp(12), 0, dp(12), 0);
        actions3.addView(btn("إعادة تسمية الحزمة (استنساخ)", false,
                new View.OnClickListener() {
                    public void onClick(View v) { renamePackageDialog(); }
                }), weight1());
        actions3.addView(btn("التغييرات المعلقة وبناء المعدّل", false,
                new View.OnClickListener() {
                    public void onClick(View v) {
                        showSection(NavState.FILES);
                        showPendingChanges();
                    }
                }), weight1());
        col.addView(actions3);
        LinearLayout actions4 = row();
        actions4.setPadding(dp(12), 0, dp(12), 0);
        actions4.addView(btn("🔍 فحص شامل أوفلاين", true,
                new View.OnClickListener() {
                    public void onClick(View v) { openAudit(); }
                }), weight1());
        actions4.addView(btn("📚 مكتبة الوصفات", false,
                new View.OnClickListener() {
                    public void onClick(View v) { openRecipes(); }
                }), weight1());
        col.addView(actions4);
        LinearLayout actions5 = row();
        actions5.setPadding(dp(12), 0, dp(12), 0);
        actions5.addView(btn("الصفحات والمعاينة البصرية", true,
                new View.OnClickListener() {
                    public void onClick(View v) {
                        showSection(NavState.PAGES);
                    }
                }), weight1());
        actions5.addView(btn("توليد سورس قريب (أوفلاين)", false,
                new View.OnClickListener() {
                    public void onClick(View v) { sourceGenDialog(); }
                }), weight1());
        col.addView(actions5);

        ScrollView sv = new ScrollView(this);
        reportScrollView = sv;
        reportMono = mono("");
        reportMono.setPadding(dp(16), dp(10), dp(16), dp(20));
        sv.addView(reportMono);
        col.addView(sv, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
        return col;
    }

    // ================= Settings / AI providers =================
    // Providers: Gemini (native), Groq + OpenRouter + custom (OpenAI-compatible).
    // Connection states per provider: "none" | "list_ok" (key works,
    // generation unverified) | "gen_ok" (generation verified) | "failed".
    private static final String[][] PROVIDERS = {
            {"gemini", "Gemini", "",
                    "المفتاح من aistudio.google.com ثم قسم API keys. لو ظهرت رسالة «الطبقة المجانية غير متاحة» فالمشكلة في مشروع المفتاح، وجرّب Groq أو OpenRouter المجانيين تحت.",
                    "https://aistudio.google.com/api-keys", "الصق مفتاح Gemini API هنا"},
            {"groq", "Groq", "https://api.groq.com/openai/v1",
                    "خطة مجانية بحدود يومية. أنشئ مفتاحًا من console.groq.com/keys والصقه هنا. Default (تلقائي) يختار أقوى نموذج مجاني متاح ويبدّل عند الرفض.",
                    "https://console.groq.com/keys", "الصق مفتاح Groq هنا (gsk_…)"},
            {"openrouter", "OpenRouter", "https://openrouter.ai/api/v1",
                    "نماذج مجانية كثيرة. أنشئ مفتاحًا من openrouter.ai/settings/keys. Default (تلقائي) يستخدم النماذج المجانية فقط ولا يلمس رصيدك؛ النماذج المدفوعة اختيار يدوي فقط.",
                    "https://openrouter.ai/settings/keys", "الصق مفتاح OpenRouter هنا (sk-or-…)"},
            {"custom", "مزود مخصص", "",
                    "أي بوابة متوافقة مع OpenAI (مثل Agent.ai أو بوابة محلية): اكتب رابط الأساس https والمفتاح إن وجد، وDefault (تلقائي) يجلب النماذج من {base}/models.",
                    "", "مفتاح API (اختياري لبعض البوابات)"},
    };

    private static final class ProviderUi {
        EditText keyInput;
        EditText baseInput;
        EditText modelInput;
        TextView dot;
        TextView keyStatus;
        TextView connStatus;
        TextView modelStatus;
        ProgressBar progress;
        Button activeBtn;
    }

    private final java.util.Map<String, ProviderUi> providerUis =
            new java.util.HashMap<String, ProviderUi>();
    private LinearLayout providerOverviewCol;

    // All providers incl. local/offline (remote key cards use PROVIDERS).
    private static final String[][] ALL_PROVIDERS = {
            {"local", "المساعد المحلي"},
            {"offline", "النموذج الأوفلاين"},
            {"gemini", "Gemini"},
            {"groq", "Groq"},
            {"openrouter", "OpenRouter"},
            {"custom", "مزود مخصص"},
    };

    private static String providerName(String id) {
        for (String[] p : ALL_PROVIDERS) if (p[0].equals(id)) return p[1];
        return id == null ? "Gemini" : id;
    }

    private static boolean isProvider(String id) {
        if (id == null) return false;
        for (String[] p : ALL_PROVIDERS) if (p[0].equals(id)) return true;
        return false;
    }

    private static boolean isRemoteProvider(String id) {
        for (String[] p : PROVIDERS) if (p[0].equals(id)) return true;
        return false;
    }

    private String providerBase(String id) {
        if ("custom".equals(id)) {
            return ProviderClient.normalizeBaseUrl(
                    prefs.getString("custom_base", ""));
        }
        for (String[] p : PROVIDERS) if (p[0].equals(id)) return p[2];
        return "";
    }

    /** Character budget for system+history+prompt (free-tier friendly). */
    private static int providerBudget(String id) {
        if ("groq".equals(id)) return 24000;
        if ("openrouter".equals(id) || "custom".equals(id)) return 60000;
        if ("offline".equals(id)) return 8000;
        return 240000; // gemini/local: effectively untrimmed
    }

    private String activeProvider() {
        String a = prefs.getString("active_provider", "gemini");
        if (!isProvider(a)) a = "gemini";
        // Free default: when Gemini has no working key (none saved, or
        // generation already failed e.g. free-tier/billing 403) and a
        // free provider key exists, prefer Groq then OpenRouter. An
        // explicit working Gemini choice is never overridden.
        if ("gemini".equals(a) && !"gen_ok".equals(pState("gemini"))) {
            if (pHasKey("groq")) return "groq";
            if (pHasKey("openrouter")) return "openrouter";
        }
        return a;
    }

    private String convProvider() {
        if (currentConv != null && isProvider(currentConv.provider)) {
            return currentConv.provider;
        }
        return activeProvider();
    }

    private String convModel() {
        if (currentConv != null && currentConv.model != null
                && currentConv.model.trim().length() > 0) {
            return currentConv.model.trim();
        }
        return pModel(convProvider());
    }

    // Per-provider preference keys; Gemini keeps its v1.2 keys.
    private static String prefModel(String id) {
        return "gemini".equals(id) ? "gemini_model" : id + "_model";
    }
    private static String prefModels(String id) {
        return "gemini".equals(id) ? "gemini_models" : id + "_models";
    }
    private static String prefLast(String id) {
        return "gemini".equals(id) ? "gemini_last_working" : id + "_last_working";
    }
    private static String prefState(String id) {
        return "gemini".equals(id) ? "conn_state" : id + "_conn_state";
    }
    private static String prefTime(String id) {
        return "gemini".equals(id) ? "conn_time" : id + "_conn_time";
    }
    private static String prefMsg(String id) {
        return "gemini".equals(id) ? "conn_msg" : id + "_conn_msg";
    }
    private static String prefCount(String id) {
        return "gemini".equals(id) ? "conn_models" : id + "_conn_models";
    }

    private String pModel(String id) {
        if ("local".equals(id)) return "المساعد المحلي";
        if ("offline".equals(id)) return selectedOfflineModel().id;
        String stored = prefs.getString(prefModel(id), ProviderClient.DEFAULT_AUTO);
        if ("gemini".equals(id)) return GeminiClient.migrateModelPref(stored);
        return stored == null || stored.trim().length() == 0
                ? ProviderClient.DEFAULT_AUTO : stored.trim();
    }

    private List<String> pModels(String id) {
        List<String> out = new ArrayList<String>();
        String saved = prefs.getString(prefModels(id), "");
        if (saved.length() > 0) {
            for (String m : saved.split("\n")) {
                if (m.trim().length() > 0) out.add(m.trim());
            }
        }
        return out;
    }

    private String pLast(String id) {
        return prefs.getString(prefLast(id), null);
    }

    private String pState(String id) {
        return prefs.getString(prefState(id), "none");
    }

    private boolean pHasKey(String id) {
        if ("local".equals(id)) return true;
        if ("offline".equals(id)) return offlineReady();
        if ("custom".equals(id)) return providerBase(id) != null;
        return SecureKeyStore.hasKey(this, id);
    }

    private void setPState(String id, String state, int modelCount, String message) {
        SharedPreferences.Editor ed = prefs.edit();
        ed.putString(prefState(id), state);
        ed.putLong(prefTime(id), System.currentTimeMillis());
        if (modelCount >= 0) ed.putInt(prefCount(id), modelCount);
        if (message != null) ed.putString(prefMsg(id), message);
        if ("gemini".equals(id)) {
            ed.putBoolean("conn_ok", "gen_ok".equals(state) || "list_ok".equals(state));
        }
        ed.apply();
        refreshConnDot();
    }

    /** Model that will be tried first for a provider, or null if unknown. */
    private String pResolved(String id) {
        return pResolved(id, pModel(id));
    }

    private String pResolved(String id, String selected) {
        if ("local".equals(id)) return "يعمل فورًا بدون نت";
        if ("offline".equals(id)) {
            return offlineReady() ? selectedOfflineModel().name
                    : "غير منزّل بعد";
        }
        List<String> c = "gemini".equals(id)
                ? GeminiClient.candidatesFor(selected, pModels(id), pLast(id))
                : ProviderClient.candidatesFor(id, selected, pModels(id), pLast(id));
        return c.isEmpty() ? null : c.get(0);
    }

    private void migratePrefsV12() {
        SharedPreferences.Editor ed = prefs.edit();
        String stored = prefs.getString("gemini_model", null);
        String migrated = GeminiClient.migrateModelPref(stored);
        if (!migrated.equals(stored)) ed.putString("gemini_model", migrated);
        if (!prefs.contains("conn_state")) {
            if (!prefs.contains("conn_ok")) {
                ed.putString("conn_state", "none");
            } else if (!prefs.getBoolean("conn_ok", false)) {
                ed.putString("conn_state", "failed");
            } else {
                String msg = prefs.getString("conn_msg", "");
                ed.putString("conn_state",
                        msg.contains("رد على الفحص الكامل")
                                || msg.contains("التوليد يعمل") ? "gen_ok" : "list_ok");
            }
        }
        if (!prefs.contains("active_provider")) {
            ed.putString("active_provider", "gemini");
        }
        ed.apply();
    }

    private int stateColor(String id) {
        if ("local".equals(id)) return GREEN;
        if ("offline".equals(id)) return offlineReady() ? GREEN : GRAY;
        if (!pHasKey(id)) return GRAY;
        String s = pState(id);
        if ("gen_ok".equals(s)) return GREEN;
        if ("failed".equals(s)) return RED;
        return AMBER;
    }

    private String stateLabel(String id) {
        if ("local".equals(id)) return "جاهز دائمًا، بدون نت ومفتاح";
        if ("offline".equals(id)) {
            return offlineReady()
                    ? "جاهز: " + selectedOfflineModel().name
                    : "غير منزّل — نزّله يدويًا من قسمه في الإعدادات";
        }
        if (!pHasKey(id)) {
            return "custom".equals(id) ? "لا رابط أساس بعد" : "لا مفتاح بعد";
        }
        String s = pState(id);
        if ("gen_ok".equals(s)) return "متصل والتوليد يعمل";
        if ("list_ok".equals(s)) return "المفتاح يعمل، التوليد لم يُتحقق";
        if ("failed".equals(s)) return "فشل آخر فحص";
        return "لم يُفحص بعد";
    }


    // ================= v1.6 offline audit + recipes =================

    private void openAudit() {
        if (currentProject == null) {
            toast("افتح مشروعًا أولًا ثم افحصه من تقريره");
            return;
        }
        final LinearLayout col = openEditorScreen("🔍 فحص شامل أوفلاين",
                reportView);
        col.addView(body("فحص محلي فوري بدون نت وبدون مفتاح: صلاحيات،"
                + " مكونات مُصدّرة، أعلام المانيفست، مكتبات، DEX،"
                + " أكبر الملفات، والتوقيع."));
        final TextView status = body("جارٍ الفحص…");
        col.addView(status);
        final LinearLayout results = new LinearLayout(this);
        results.setOrientation(LinearLayout.VERTICAL);
        col.addView(results);
        final File apk = new File(currentProject.apkPath);
        final String appName = currentProject.name;
        bg.execute(new Runnable() {
            public void run() {
                try {
                    byte[] manifest = null;
                    try {
                        manifest = entryBytes(apk, "AndroidManifest.xml");
                    } catch (Exception ignored) {}
                    List<Audit.EntrySize> sizes =
                            new ArrayList<Audit.EntrySize>();
                    for (ZipTools.EntryInfo e : ZipTools.list(apk)) {
                        sizes.add(new Audit.EntrySize(e.name, e.size));
                    }
                    int classCount = dexIndex != null
                            ? dexIndex.defined.size() : -1;
                    String cert = currentProject.sha256 != null
                            ? "بصمة ملف APK SHA-256: "
                                    + currentProject.sha256
                            : "";
                    final List<Audit.Finding> findings = Audit.audit(
                            manifest, sizes, classCount, cert, 2026);
                    final String report = Audit.reportArabic(appName,
                            findings);
                    runOnUiThread(new Runnable() {
                        public void run() {
                            status.setText("اكتمل الفحص — "
                                    + findings.size() + " نتيجة، مرتبة"
                                    + " من الأهم.");
                            LinearLayout rowBtns = row();
                            rowBtns.addView(btn("مشاركة التقرير", false,
                                    new View.OnClickListener() {
                                        public void onClick(View v) {
                                            Intent i = new Intent(
                                                    Intent.ACTION_SEND);
                                            i.setType("text/plain");
                                            i.putExtra(Intent.EXTRA_TEXT,
                                                    report);
                                            startActivity(Intent
                                                    .createChooser(i,
                                                            "مشاركة الفحص"));
                                        }
                                    }), weight1());
                            rowBtns.addView(btn("نسخ التقرير", false,
                                    new View.OnClickListener() {
                                        public void onClick(View v) {
                                            copyText(report);
                                            toast("نُسخ تقرير الفحص");
                                        }
                                    }), weight1());
                            results.addView(rowBtns);
                            int[] colors = {RED, AMBER, 0xFFFFD60A,
                                    GRAY};
                            for (final Audit.Finding f : findings) {
                                LinearLayout c = card();
                                TextView head = body("["
                                        + Audit.SEV_NAMES[f.severity]
                                        + "] " + f.title);
                                head.setTextColor(colors[f.severity]);
                                head.setTypeface(Typeface.DEFAULT_BOLD);
                                head.setTextSize(15);
                                c.addView(head);
                                TextView detail = body(f.detail);
                                detail.setTextColor(INK);
                                c.addView(detail);
                                c.addView(smallBtn("💬 اسأل عن هذا",
                                        new View.OnClickListener() {
                                            public void onClick(View v) {
                                                askAboutCurrent(
                                                        "فحص: " + f.title,
                                                        f.title + "\n"
                                                                + f.detail,
                                                        "اشرح نتيجة"
                                                                + " الفحص هذه"
                                                                + " وكيف"
                                                                + " أعالجها: "
                                                                + f.title);
                                            }
                                        }));
                                results.addView(c);
                            }
                        }
                    });
                } catch (final Exception e) {
                    runOnUiThread(new Runnable() {
                        public void run() {
                            status.setText("فشل الفحص: " + err(e));
                            status.setTextColor(RED);
                        }
                    });
                }
            }
        });
    }

    private void openRecipes() {
        View back = currentProject != null && reportView != null
                && reportView.getVisibility() == View.VISIBLE
                ? reportView : projectsListView;
        // recipes live in projects frame; from other tabs jump there first
        if (currentTab != NavLayout.PAGE_PROJECTS) showPage(NavLayout.PAGE_PROJECTS);
        final LinearLayout col = openEditorScreen("📚 مكتبة الوصفات",
                back);
        col.addView(body("وصفات عربية جاهزة تعمل أوفلاين بالكامل:"
                + " أنماط Smali، مانيفست، Gradle، ADB، أخطاء، موارد."
                + " ابحث واضغط أي وصفة لنسخها."));
        final EditText search = input("ابحث في الوصفات…", false, false);
        col.addView(search);
        final LinearLayout list = new LinearLayout(this);
        list.setOrientation(LinearLayout.VERTICAL);
        col.addView(list);
        final Runnable render = new Runnable() {
            public void run() {
                list.removeAllViews();
                String q = search.getText().toString();
                List<Recipes.Recipe> found = Recipes.search(q);
                if (found.isEmpty()) {
                    list.addView(body("لا وصفات مطابقة — جرّب كلمة"
                            + " مثل smali أو adb أو 403."));
                    return;
                }
                String lastCat = null;
                for (final Recipes.Recipe r : found) {
                    if (!r.category.equals(lastCat)) {
                        lastCat = r.category;
                        list.addView(sectionHeader(r.category));
                    }
                    LinearLayout c = card();
                    TextView t = body(r.title);
                    t.setTextColor(INK);
                    t.setTypeface(Typeface.DEFAULT_BOLD);
                    t.setTextSize(15);
                    c.addView(t);
                    TextView b = mono(r.body);
                    b.setTextSize(12);
                    c.addView(b);
                    c.addView(smallBtn("نسخ الوصفة",
                            new View.OnClickListener() {
                                public void onClick(View v) {
                                    copyText(r.title + "\n" + r.body);
                                    toast("نُسخت الوصفة");
                                }
                            }));
                    list.addView(c);
                }
            }
        };
        search.addTextChangedListener(simpleWatcher(render));
        render.run();
    }

    private TextView sectionHeader(String text) {
        TextView tv = new TextView(this);
        tv.setText(text);
        tv.setTextSize(15);
        tv.setTypeface(Typeface.DEFAULT_BOLD);
        tv.setTextColor(0xFF9FD0FF);
        tv.setPadding(dp(4), dp(14), dp(4), dp(2));
        return tv;
    }

    // ================= Settings: categories -> sub-pages (v1.9) =================

    private View buildSettingsPage() {
        settingsFrame = new FrameLayout(this);
        settingsListCol = pageColumn();
        settingsListView = scroll(settingsListCol);
        settingsFrame.addView(settingsListView);
        refreshSettingsList();
        return settingsFrame;
    }

    private String settingsIcon(String id) {
        if ("appearance".equals(id)) return "🎨";
        if ("providers".equals(id)) return "🔑";
        if ("offline".equals(id)) return "📴";
        if ("editor".equals(id)) return "✏";
        if ("storage".equals(id)) return "🗄";
        return "ℹ";
    }

    private String settingsValue(String id) {
        if ("appearance".equals(id)) {
            return AppTheme.ACCENT_NAMES[AppTheme.clampAccent(
                    prefs.getInt("theme_accent", 0))] + " • "
                    + AppTheme.BG_NAMES[AppTheme.clampBg(
                    prefs.getInt("theme_bg", 0))];
        }
        if ("providers".equals(id)) {
            return providerName(prefs.getString("active_provider", "local"));
        }
        if ("offline".equals(id)) {
            return anyOfflineReady() ? "جاهز ✓" : "غير منزّل";
        }
        if ("editor".equals(id)) {
            return syntaxOn ? "التلوين يعمل" : "التلوين متوقف";
        }
        if ("storage".equals(id)) {
            return db.listProjects().size() + " مشروع";
        }
        return "1.9";
    }

    private void refreshSettingsList() {
        if (settingsListCol == null) return;
        settingsListCol.removeAllViews();
        settingsListCol.addView(title("الإعدادات"));
        for (String[] c : NavLayout.SETTINGS_CATEGORIES) {
            final String id = c[0];
            settingsListCol.addView(navRow(settingsIcon(id), c[1],
                    settingsValue(id), new View.OnClickListener() {
                        public void onClick(View v) {
                            openSettingsCategory(id);
                        }
                    }));
        }
    }

    private void showSettingsList() {
        settingsCategory = null;
        if (settingsFrame != null) {
            for (int i = settingsFrame.getChildCount() - 1; i >= 0; i--) {
                View child = settingsFrame.getChildAt(i);
                if (child != settingsListView) {
                    settingsFrame.removeView(child);
                }
            }
            settingsListView.setVisibility(View.VISIBLE);
        }
        refreshSettingsList();
    }

    private void openSettingsCategory(String id) {
        showPage(NavLayout.PAGE_SETTINGS);
        settingsCategory = id;
        LinearLayout col = pageColumn();
        LinearLayout head = row();
        head.setGravity(Gravity.CENTER_VERTICAL);
        head.addView(smallBtn("› رجوع", new View.OnClickListener() {
            public void onClick(View v) { showSettingsList(); }
        }));
        String label = id;
        for (String[] c : NavLayout.SETTINGS_CATEGORIES) {
            if (c[0].equals(id)) label = c[1];
        }
        TextView t = title(label);
        head.addView(t, new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        col.addView(head);

        if ("appearance".equals(id)) {
            col.addView(buildAppearanceCard());
        } else if ("providers".equals(id)) {
            // The ONE place API keys/providers are configured.
            LinearLayout overview = card();
            overview.addView(body("مفاتيحك محفوظة مشفّرة على جهازك فقط."
                    + " كل محادثة تتذكر مزودها ونموذجها، والتبديل السريع"
                    + " من رأس المحادثة."));
            providerOverviewCol = new LinearLayout(this);
            providerOverviewCol.setOrientation(LinearLayout.VERTICAL);
            overview.addView(providerOverviewCol);
            col.addView(overview);
            for (final String[] p : PROVIDERS) {
                boolean open = p[0].equals(expandedProvider);
                col.addView(navRow(open ? "▾" : "🔑", p[1],
                        open ? "مفتوح" : stateLabel(p[0]),
                        new View.OnClickListener() {
                            public void onClick(View v) {
                                expandedProvider = p[0].equals(
                                        expandedProvider) ? null : p[0];
                                openSettingsCategory("providers");
                            }
                        }));
                if (open) col.addView(buildProviderCard(p));
            }
        } else if ("offline".equals(id)) {
            col.addView(buildLocalOfflineSection());
        } else if ("editor".equals(id)) {
            LinearLayout c = card();
            final Button syntaxBtn = btn(syntaxOn
                    ? "🎨 تلوين الصياغة: يعمل" : "🎨 تلوين الصياغة: متوقف",
                    syntaxOn, null);
            syntaxBtn.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) {
                    syntaxOn = !syntaxOn;
                    prefs.edit().putBoolean("syntax_on", syntaxOn).apply();
                    syntaxBtn.setText(syntaxOn
                            ? "🎨 تلوين الصياغة: يعمل"
                            : "🎨 تلوين الصياغة: متوقف");
                }
            });
            c.addView(syntaxBtn);
            c.addView(body("يطبّق على محررات Smali وXML وJSON والنصوص،"
                    + " مع أرقام الأسطر. الملفات الضخمة تُعرض بدون تلوين"
                    + " تلقائيًا."));
            col.addView(c);
            col.addView(navRow("🎨", "حجم الخط والمظهر",
                    settingsValue("appearance"),
                    new View.OnClickListener() {
                        public void onClick(View v) {
                            openSettingsCategory("appearance");
                        }
                    }));
        } else if ("storage".equals(id)) {
            LinearLayout c = card();
            c.addView(body("المشاريع المحفوظة: "
                    + db.listProjects().size()));
            final TextView sizes = body("جارٍ حساب الأحجام…");
            c.addView(sizes);
            bg.execute(new Runnable() {
                public void run() {
                    final String text = "النماذج الأوفلاين: "
                            + humanSize(dirSize(modelsDir()))
                            + "\nذاكرة مؤقتة: "
                            + humanSize(dirSize(getCacheDir()));
                    runOnUiThread(new Runnable() {
                        public void run() { sizes.setText(text); }
                    });
                }
            });
            c.addView(body("بياناتك ومفاتيحك تبقى عند التحديث فوق"
                    + " النسخة السابقة بدون حذف التطبيق."));
            col.addView(c);
            col.addView(navRow("🗑", "سلة محذوفات التغييرات",
                    currentProject != null ? currentProject.name : "افتح مشروعًا أولًا",
                    new View.OnClickListener() {
                        public void onClick(View v) {
                            if (currentProject == null) {
                                toast("افتح مشروعًا أولًا — السلة لكل مشروع");
                                return;
                            }
                            showPage(NavLayout.PAGE_PROJECTS);
                            showRecycleBin();
                        }
                    }));
        } else { // about
            LinearLayout about = card();
            about.addView(title("عن مختبر APK 2.0"));
            about.addView(body("مشاريع لكل تطبيق بمحادثة خاصة، مساعد محلي"
                    + " فوري ونموذج أوفلاين على الجهاز، صفحات ومعاينة"
                    + " بصرية، تحرير عميق (Smali/XML/موارد/Hex)،"
                    + " تطبيقات الجهاز، أدوات وتوقيع بمفتاحك."
                    + " لتطبيقاتك أو ما هو مصرح لك به."));
            about.addView(body("التنقّل: الرئيسية للأفعال الأربعة،"
                    + " و«المزيد» ☰ لكل شي ثاني مرتّب بمجموعات،"
                    + " والإعدادات فئات تفتح صفحات فرعية."));
            col.addView(about);
            col.addView(developerCreditsCard());
        }

        View sub = scroll(col);
        for (int i = settingsFrame.getChildCount() - 1; i >= 0; i--) {
            View child = settingsFrame.getChildAt(i);
            if (child != settingsListView) settingsFrame.removeView(child);
        }
        settingsListView.setVisibility(View.GONE);
        settingsFrame.addView(sub);
        if ("providers".equals(id) || "offline".equals(id)) {
            refreshSettings();
        }
    }


    // ---------- Developer credits (معلوماتي) ----------
    private void openExternalLink(String url) {
        try {
            startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(url)));
        } catch (Exception e) {
            toast("ما لقينا تطبيقًا يفتح الرابط الآن");
        }
    }

    private LinearLayout contactCard(int icon, String label,
            String username, final String url) {
        LinearLayout c = row();
        c.setGravity(Gravity.CENTER_VERTICAL);
        c.setBackground(rounded(SURFACE, 18));
        c.setPadding(dp(12), dp(10), dp(12), dp(10));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.setMargins(0, dp(3), 0, dp(3));
        c.setLayoutParams(lp);
        c.setClickable(true);
        ImageView iv = new ImageView(this);
        iv.setImageResource(icon);
        iv.setLayoutParams(new LinearLayout.LayoutParams(dp(42), dp(42)));
        c.addView(iv);
        LinearLayout mid = new LinearLayout(this);
        mid.setOrientation(LinearLayout.VERTICAL);
        mid.setPadding(dp(12), 0, dp(6), 0);
        mid.setLayoutParams(new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1));
        if (username == null) {
            TextView name = body(label);
            name.setTextSize(17 * fontScale);
            name.setTextColor(INK);
            name.setTypeface(Typeface.DEFAULT_BOLD);
            mid.addView(name);
        } else {
            mid.addView(body(label));
            TextView u = body(username);
            u.setTextSize(17 * fontScale);
            u.setTextColor(INK);
            u.setTypeface(Typeface.DEFAULT_BOLD);
            u.setTextDirection(View.TEXT_DIRECTION_LTR);
            u.setSingleLine(true);
            mid.addView(u);
        }
        c.addView(mid);
        TextView open = body("فتح ‹");
        open.setTextColor(BLUE);
        c.addView(open);
        c.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { openExternalLink(url); }
        });
        return c;
    }

    private LinearLayout contactTile(int icon, String label,
            final String url) {
        LinearLayout c = new LinearLayout(this);
        c.setOrientation(LinearLayout.VERTICAL);
        c.setGravity(Gravity.CENTER_HORIZONTAL);
        c.setBackground(rounded(SURFACE, 18));
        c.setPadding(dp(6), dp(10), dp(6), dp(10));
        c.setClickable(true);
        ImageView iv = new ImageView(this);
        iv.setImageResource(icon);
        iv.setLayoutParams(new LinearLayout.LayoutParams(dp(40), dp(40)));
        c.addView(iv);
        TextView n = body(label);
        n.setGravity(Gravity.CENTER);
        n.setSingleLine(true);
        n.setTextColor(INK);
        c.addView(n);
        c.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { openExternalLink(url); }
        });
        return c;
    }

    private LinearLayout developerCreditsCard() {
        LinearLayout wrap = new LinearLayout(this);
        wrap.setOrientation(LinearLayout.VERTICAL);
        wrap.addView(title("معلوماتي"));
        wrap.addView(body("Dev Mishari"));
        wrap.addView(contactCard(R.drawable.ic_social_whatsapp,
                "واتساب", null, "https://wa.me/967784419191"));
        wrap.addView(contactCard(R.drawable.ic_social_telegram,
                "تيليغرام", "@TheLoneSpider", "https://t.me/TheLoneSpider"));
        wrap.addView(contactCard(R.drawable.ic_social_instagram,
                "إنستغرام", "@dev_mishari",
                "https://www.instagram.com/dev_mishari"));
        LinearLayout tiles = row();
        String[][] spec = {
            {String.valueOf(R.drawable.ic_social_youtube), "يوتيوب",
             "https://www.youtube.com/@thelonespiderdev"},
            {String.valueOf(R.drawable.ic_social_telegram), "قناة تيليغرام",
             "https://t.me/TheLoneSpiderDev"},
            {String.valueOf(R.drawable.ic_social_github), "GitHub",
             "https://github.com/devmishari2007/ApkLab"}};
        for (int i = 0; i < spec.length; i++) {
            LinearLayout tile = contactTile(
                    Integer.parseInt(spec[i][0]), spec[i][1], spec[i][2]);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0,
                    ViewGroup.LayoutParams.WRAP_CONTENT, 1);
            lp.setMargins(i == 0 ? 0 : dp(4), dp(3),
                    i == spec.length - 1 ? 0 : dp(4), dp(3));
            tile.setLayoutParams(lp);
            tiles.addView(tile);
        }
        wrap.addView(tiles);
        TextView copy = body("© "
                + java.util.Calendar.getInstance().get(
                        java.util.Calendar.YEAR) + " Dev Mishari");
        copy.setGravity(Gravity.CENTER);
        wrap.addView(copy);
        return wrap;
    }

    private long dirSize(File f) {
        if (f == null || !f.exists()) return 0;
        if (f.isFile()) return f.length();
        long total = 0;
        File[] kids = f.listFiles();
        if (kids != null) for (File k : kids) total += dirSize(k);
        return total;
    }

    // ================= Local + offline section =================
    private View buildLocalOfflineSection() {
        LinearLayout card = card();
        card.addView(title("الذكاء المحلي والأوفلاين"));

        LinearLayout localRow = row();
        localRow.setGravity(Gravity.CENTER_VERTICAL);
        TextView localDot = new TextView(this);
        localDot.setText("● ");
        localDot.setTextColor(GREEN);
        localRow.addView(localDot);
        TextView localTitle = body("المساعد المحلي — جاهز دائمًا");
        localTitle.setTextColor(INK);
        localTitle.setTypeface(Typeface.DEFAULT_BOLD);
        localTitle.setTextSize(16);
        localRow.addView(localTitle, new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        localRow.addView(smallBtn("اجعله النشط", new View.OnClickListener() {
            public void onClick(View v) {
                prefs.edit().putString("active_provider", "local").apply();
                if (currentConv != null) {
                    currentConv.provider = "local";
                    currentConv.model = pModel("local");
                    db.setConversationProvider(currentConv.id, "local",
                            currentConv.model);
                }
                refreshSettings();
                refreshConnDot();
                toast("المزود النشط: المساعد المحلي");
            }
        }));
        card.addView(localRow);
        TextView packTitle = body("حزمة المعرفة العربية — مدمجة ومضغوطة");
        packTitle.setTextColor(INK);
        packTitle.setTypeface(Typeface.DEFAULT_BOLD);
        packTitle.setTextSize(16);
        packTitle.setPadding(0, dp(12), 0, dp(2));
        card.addView(packTitle);
        final TextView packBody = body("جارٍ قراءة الحزمة…");
        card.addView(packBody);
        bg.execute(new Runnable() {
            public void run() {
                final KnowledgePack packInfo = knowledge();
                runOnUiThread(new Runnable() {
                    public void run() {
                        packBody.setText(packInfo == null
                                ? "تعذّرت قراءة الحزمة."
                                : "الإصدار " + KnowledgePack.VERSION
                                        + " • " + packInfo.size()
                                        + " موضوعًا • الحجم المضغوط "
                                        + humanSize(packInfo
                                                .compressedBytes())
                                        + " (الأصل "
                                        + humanSize(packInfo.rawBytes())
                                        + "). تغذّي المساعد المحلي"
                                        + " والنموذج الأوفلاين. مدمجة"
                                        + " بالكامل — لا تنزيل لها.");
                    }
                });
            }
        });
        card.addView(body("يشرح مشروعك وصلاحياته وكلاساته ودوالّه والأخطاء المشهورة "
                + "فورًا، بدون نت وبدون مفتاح وبدون تنزيل. اختره من زر المزود "
                + "أعلى أي محادثة."));

        TextView offTitle = body("النموذج الأوفلاين — ذكاء حقيقي على جهازك");
        offTitle.setTextColor(INK);
        offTitle.setTypeface(Typeface.DEFAULT_BOLD);
        offTitle.setTextSize(16);
        offTitle.setPadding(0, dp(12), 0, dp(2));
        card.addView(offTitle);
        card.addView(body("لا ينزّل تلقائيًا أبدًا. اختر نموذجًا واضغط «تنزيل» بنفسك "
                + "مرة واحدة، وبعدها يعمل بدون نت وبدون مفتاح. يُفضّل التنزيل على واي فاي."));
        if (!OfflineModel.isArm64(Build.SUPPORTED_ABIS)) {
            TextView warn = body("تنبيه: جهازك ليس arm64-v8a، ومحرك النموذج الأوفلاين "
                    + "المدمج يحتاج معالج arm64، فقد لا يعمل على هذا الجهاز. "
                    + "المساعد المحلي والمزودون السحابيون يعملون عادي.");
            warn.setTextColor(AMBER);
            card.addView(warn);
        }
        offlineCol = new LinearLayout(this);
        offlineCol.setOrientation(LinearLayout.VERTICAL);
        card.addView(offlineCol);
        return card;
    }

    private long freeSpaceBytes() {
        try {
            android.os.StatFs sf = new android.os.StatFs(
                    getFilesDir().getAbsolutePath());
            return sf.getAvailableBytes();
        } catch (Exception e) {
            return -1;
        }
    }

    private void refreshOfflineSection() {
        if (offlineCol == null) return;
        // don't rebuild while a download is running (progress views live here)
        if (downloadingModelId != null) return;
        offlineCol.removeAllViews();
        modelStatusViews.clear();
        modelProgressViews.clear();
        long free = freeSpaceBytes();
        TextView freeView = body("المساحة الحرة على الجهاز: "
                + (free >= 0 ? humanSize(free) : "غير معروفة"));
        offlineCol.addView(freeView);
        for (final OfflineModel.Model m : OfflineModel.MODELS) {
            LinearLayout box = new LinearLayout(this);
            box.setOrientation(LinearLayout.VERTICAL);
            box.setBackground(rounded(SURFACE2, 14));
            box.setPadding(dp(12), dp(10), dp(12), dp(10));
            LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT);
            blp.setMargins(0, dp(5), 0, dp(5));
            box.setLayoutParams(blp);

            boolean ready = OfflineModel.isReady(modelsDir(), m);
            long partial = OfflineModel.downloadedBytes(modelsDir(), m);
            boolean selected = m.id.equals(selectedOfflineModel().id);

            LinearLayout head = row();
            head.setGravity(Gravity.CENTER_VERTICAL);
            TextView dot = new TextView(this);
            dot.setText("● ");
            dot.setTextColor(ready ? GREEN : GRAY);
            head.addView(dot);
            TextView name = body(m.name + (selected && ready ? "  •  المستخدم حاليًا" : ""));
            name.setTextColor(INK);
            name.setTypeface(Typeface.DEFAULT_BOLD);
            name.setTextSize(15);
            head.addView(name, new LinearLayout.LayoutParams(0,
                    ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
            box.addView(head);
            box.addView(body(m.description));
            box.addView(body("الحجم بالضبط: " + humanSize(m.sizeBytes)
                    + " (" + m.sizeBytes + " بايت)"));

            TextView status = body("");
            modelStatusViews.put(m.id, status);
            box.addView(status);
            ProgressBar progress = new ProgressBar(this, null,
                    android.R.attr.progressBarStyleHorizontal);
            progress.setMax(1000);
            progress.setVisibility(View.GONE);
            modelProgressViews.put(m.id, progress);
            box.addView(progress);

            LinearLayout actions = row();
            if (ready) {
                status.setText("الحالة: جاهز ويعمل بدون نت ✓");
                status.setTextColor(GREEN);
                if (!selected) {
                    actions.addView(btn("استخدم هذا النموذج", true,
                            new View.OnClickListener() {
                                public void onClick(View v) {
                                    setProviderModel("offline", m.id);
                                    refreshSettings();
                                    toast("النموذج الأوفلاين: " + m.name);
                                }
                            }), weight1());
                } else {
                    actions.addView(btn("اجعله مزود المحادثة", true,
                            new View.OnClickListener() {
                                public void onClick(View v) {
                                    prefs.edit().putString("active_provider",
                                            "offline").apply();
                                    if (currentConv != null) {
                                        currentConv.provider = "offline";
                                        currentConv.model = m.id;
                                        db.setConversationProvider(currentConv.id,
                                                "offline", m.id);
                                    }
                                    refreshSettings();
                                    refreshConnDot();
                                    toast("المزود النشط: النموذج الأوفلاين");
                                }
                            }), weight1());
                }
                actions.addView(btn("حذف النموذج", false,
                        new View.OnClickListener() {
                            public void onClick(View v) {
                                new AlertDialog.Builder(MainActivity.this)
                                        .setTitle("حذف " + m.name + "؟")
                                        .setMessage("بينحذف النموذج من الجهاز وتتحرر "
                                                + humanSize(m.sizeBytes)
                                                + ". تقدر تنزّله من جديد متى ما بغيت.")
                                        .setPositiveButton("حذف", (d, w) -> {
                                            OfflineEngine.get().release();
                                            OfflineModel.delete(modelsDir(), m);
                                            refreshSettings();
                                            toast("حُذف النموذج");
                                        })
                                        .setNegativeButton("إلغاء", null)
                                        .show();
                            }
                        }), weight1());
            } else if (partial > 0) {
                status.setText("الحالة: تنزيل غير مكتمل — نزل "
                        + humanSize(partial) + " من " + humanSize(m.sizeBytes));
                status.setTextColor(AMBER);
                progress.setVisibility(View.VISIBLE);
                progress.setProgress((int) (partial * 1000 / m.sizeBytes));
                actions.addView(btn("استئناف التنزيل", true,
                        new View.OnClickListener() {
                            public void onClick(View v) {
                                confirmDownload(m);
                            }
                        }), weight1());
                actions.addView(btn("حذف الجزئي", false,
                        new View.OnClickListener() {
                            public void onClick(View v) {
                                OfflineModel.delete(modelsDir(), m);
                                refreshSettings();
                            }
                        }), weight1());
            } else {
                status.setText("الحالة: غير منزّل");
                status.setTextColor(GRAY);
                actions.addView(btn("تنزيل النموذج", true,
                        new View.OnClickListener() {
                            public void onClick(View v) {
                                confirmDownload(m);
                            }
                        }), weight1());
            }
            box.addView(actions);
            offlineCol.addView(box);
        }
    }

    private void confirmDownload(final OfflineModel.Model m) {
        if (downloadingModelId != null) {
            toast("فيه تنزيل جارٍ — انتظر أو ألغه أولًا");
            return;
        }
        long free = freeSpaceBytes();
        long remaining = m.sizeBytes
                - OfflineModel.downloadedBytes(modelsDir(), m);
        if (free >= 0 && free < remaining + 50L * 1024 * 1024) {
            new AlertDialog.Builder(this)
                    .setTitle("مساحة غير كافية")
                    .setMessage("النموذج يحتاج " + humanSize(remaining)
                            + " إضافية، والحرة عندك " + humanSize(free)
                            + ". حرّر مساحة أولًا.")
                    .setPositiveButton("حسنًا", null)
                    .show();
            return;
        }
        new AlertDialog.Builder(this)
                .setTitle("تنزيل " + m.name + "؟")
                .setMessage("بينزّل " + humanSize(remaining) + " ("
                        + remaining + " بايت) من Hugging Face إلى ذاكرة التطبيق. "
                        + "يُفضّل واي فاي. تقدر تلغي أو تستأنف لاحقًا، "
                        + "وبعد الاكتمال يعمل بدون نت.")
                .setPositiveButton("ابدأ التنزيل", (d, w) -> startDownload(m))
                .setNegativeButton("إلغاء", null)
                .show();
    }

    private void startDownload(final OfflineModel.Model m) {
        downloadingModelId = m.id;
        downloadCancel = new boolean[]{false};
        final boolean[] cancel = downloadCancel;
        final TextView status = modelStatusViews.get(m.id);
        final ProgressBar progress = modelProgressViews.get(m.id);
        if (progress != null) progress.setVisibility(View.VISIBLE);
        if (status != null) {
            status.setText("جارٍ التنزيل…");
            status.setTextColor(AMBER);
        }
        // cancel button appended under the model box
        if (offlineCol != null) {
            Button cancelBtn = btn("إلغاء التنزيل", false,
                    new View.OnClickListener() {
                        public void onClick(View v) {
                            cancel[0] = true;
                            toast("جارٍ إلغاء التنزيل…");
                        }
                    });
            cancelBtn.setTag("download_cancel");
            offlineCol.addView(cancelBtn);
        }
        bg.execute(new Runnable() {
            public void run() {
                try {
                    OfflineModel.download(m, modelsDir(),
                            new OfflineModel.Progress() {
                                public void onProgress(final long done,
                                                       final long total) {
                                    runOnUiThread(new Runnable() {
                                        public void run() {
                                            if (progress != null) {
                                                progress.setProgress(
                                                        (int) (done * 1000 / total));
                                            }
                                            if (status != null) {
                                                status.setText("جارٍ التنزيل: "
                                                        + humanSize(done) + " من "
                                                        + humanSize(total) + " ("
                                                        + (done * 100 / total) + "٪)");
                                            }
                                        }
                                    });
                                }
                            }, cancel);
                    runOnUiThread(new Runnable() {
                        public void run() {
                            downloadingModelId = null;
                            setProviderModel("offline", m.id);
                            toast("اكتمل تنزيل " + m.name
                                    + " — صار جاهزًا بدون نت ✓");
                            refreshSettings();
                            refreshConnDot();
                        }
                    });
                } catch (final Exception e) {
                    runOnUiThread(new Runnable() {
                        public void run() {
                            downloadingModelId = null;
                            if (e instanceof OfflineModel.Cancelled) {
                                toast("أُلغي التنزيل — تقدر تستأنف لاحقًا من حيث وقف");
                            } else {
                                toast(err(e));
                            }
                            refreshSettings();
                        }
                    });
                }
            }
        });
    }

    private View buildProviderCard(final String[] p) {
        final String id = p[0];
        final ProviderUi ui = new ProviderUi();
        providerUis.put(id, ui);

        LinearLayout card = card();
        LinearLayout headRow = row();
        headRow.setGravity(Gravity.CENTER_VERTICAL);
        ui.dot = new TextView(this);
        ui.dot.setText("● ");
        ui.dot.setTextSize(13);
        headRow.addView(ui.dot);
        TextView t = title(p[1]);
        headRow.addView(t, new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        ui.activeBtn = smallBtn("اجعله النشط", new View.OnClickListener() {
            public void onClick(View v) {
                prefs.edit().putString("active_provider", id).apply();
                if (currentConv != null) {
                    currentConv.provider = id;
                    currentConv.model = pModel(id);
                    db.setConversationProvider(currentConv.id, id, currentConv.model);
                }
                refreshSettings();
                refreshConnDot();
                toast("المزود النشط: " + p[1]);
            }
        });
        headRow.addView(ui.activeBtn);
        card.addView(headRow);
        card.addView(body(p[3]));
        if (p[4].length() > 0) {
            final String link = p[4];
            card.addView(btn("فتح صفحة إنشاء المفتاح", false,
                    new View.OnClickListener() {
                        public void onClick(View v) { openLink(link); }
                    }));
        }
        if ("custom".equals(id)) {
            ui.baseInput = input("رابط الأساس: https://api.example.com/v1",
                    false, false);
            ui.baseInput.setText(prefs.getString("custom_base", ""));
            ui.baseInput.setLayoutDirection(View.LAYOUT_DIRECTION_LTR);
            card.addView(ui.baseInput);
            card.addView(btn("حفظ رابط الأساس", false, new View.OnClickListener() {
                public void onClick(View v) {
                    if (saveCustomBase()) toast("حُفظ رابط الأساس");
                    refreshSettings();
                }
            }));
        }
        ui.keyStatus = body("");
        card.addView(ui.keyStatus);
        ui.keyInput = input(p[5], false, true);
        card.addView(ui.keyInput);
        LinearLayout keyRow = row();
        keyRow.addView(btn("حفظ المفتاح", true, new View.OnClickListener() {
            public void onClick(View v) { saveProviderKey(id, true); }
        }), weight1());
        keyRow.addView(btn("حذف المفتاح", false, new View.OnClickListener() {
            public void onClick(View v) {
                new AlertDialog.Builder(MainActivity.this)
                        .setTitle("حذف مفتاح " + p[1] + "؟")
                        .setMessage("بينحذف المفتاح من الجهاز، وهذا المزود ما بيشتغل لين تحفظ مفتاحًا جديدًا.")
                        .setPositiveButton("حذف", (d, w) -> {
                            SecureKeyStore.delete(MainActivity.this, id);
                            prefs.edit().remove(prefState(id)).remove(prefTime(id))
                                    .remove(prefCount(id)).remove(prefMsg(id))
                                    .remove(prefModels(id)).remove(prefLast(id))
                                    .apply();
                            refreshSettings();
                            refreshConnDot();
                            toast("حُذف المفتاح");
                        })
                        .setNegativeButton("إلغاء", null)
                        .show();
            }
        }), weight1());
        card.addView(keyRow);

        ui.progress = new ProgressBar(this);
        ui.progress.setVisibility(View.GONE);
        card.addView(ui.progress);
        ui.connStatus = body("");
        ui.connStatus.setTextSize(15);
        card.addView(ui.connStatus);
        LinearLayout checkRow = row();
        checkRow.addView(btn("فحص الاتصال", true, new View.OnClickListener() {
            public void onClick(View v) { checkProvider(id, false); }
        }), weight1());
        checkRow.addView(btn("فحص كامل", false, new View.OnClickListener() {
            public void onClick(View v) { checkProvider(id, true); }
        }), weight1());
        card.addView(checkRow);
        card.addView(body("«فحص الاتصال» يجلب قائمة النماذج فقط. «فحص كامل» يرسل طلب توليد صغيرًا فعليًا وهو الذي يجعل الحالة خضراء."));

        card.addView(btn("Default (تلقائي) — موصى به", true,
                new View.OnClickListener() {
                    public void onClick(View v) {
                        setProviderModel(id, ProviderClient.DEFAULT_AUTO);
                        if (ui.modelInput != null) ui.modelInput.setText("");
                        refreshSettings();
                        toast("نموذج " + p[1] + ": Default (تلقائي)");
                    }
                }));
        ui.modelInput = input("أو اكتب نموذجًا يدويًا…", false, false);
        if (!ProviderClient.isAuto(pModel(id))) {
            ui.modelInput.setText(pModel(id));
        }
        card.addView(ui.modelInput);
        ui.modelStatus = body("");
        card.addView(ui.modelStatus);
        LinearLayout modelRow = row();
        modelRow.addView(btn("اختيار من النماذج المتاحة", false,
                new View.OnClickListener() {
                    public void onClick(View v) { modelPicker(id); }
                }), weight1());
        modelRow.addView(btn("حفظ النموذج اليدوي", false, new View.OnClickListener() {
            public void onClick(View v) {
                if (saveManualModel(id)) toast("حُفظ النموذج اليدوي");
                refreshSettings();
            }
        }), weight1());
        card.addView(modelRow);
        return card;
    }

    private void openLink(String url) {
        try {
            startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(url)));
        } catch (Exception e) {
            copyText(url);
            toast("نُسخ الرابط: " + url);
        }
    }

    private void setProviderModel(String id, String model) {
        if ("local".equals(id)) return;
        if ("offline".equals(id)) {
            prefs.edit().putString("offline_model", model).apply();
        } else {
            prefs.edit().putString(prefModel(id), model).apply();
        }
        if (currentConv != null && id.equals(convProvider())) {
            currentConv.model = model;
            db.setConversationProvider(currentConv.id, id, model);
        }
        refreshConnDot();
    }

    private boolean saveCustomBase() {
        ProviderUi ui = providerUis.get("custom");
        if (ui == null || ui.baseInput == null) return providerBase("custom") != null;
        String raw = ui.baseInput.getText().toString().trim();
        if (raw.length() == 0) {
            return providerBase("custom") != null;
        }
        String normalized = ProviderClient.normalizeBaseUrl(raw);
        if (normalized == null) {
            toast(ProviderClient.baseUrlError(raw));
            return false;
        }
        if (!normalized.equals(prefs.getString("custom_base", ""))) {
            prefs.edit().putString("custom_base", normalized)
                    .remove(prefState("custom")).remove(prefModels("custom"))
                    .remove(prefLast("custom")).remove(prefMsg("custom"))
                    .remove(prefTime("custom")).apply();
        }
        ui.baseInput.setText(normalized);
        return true;
    }

    private boolean saveProviderKey(String id, boolean toastIt) {
        ProviderUi ui = providerUis.get(id);
        if ("custom".equals(id) && !saveCustomBase()) return false;
        String k = ui != null && ui.keyInput != null
                ? ui.keyInput.getText().toString().trim() : "";
        if (k.length() == 0) {
            // custom key is optional; others need a saved key
            return "custom".equals(id) ? providerBase(id) != null
                    : SecureKeyStore.hasKey(this, id);
        }
        if (k.length() < 8) {
            toast("المفتاح قصير جدًا");
            return false;
        }
        try {
            SecureKeyStore.save(this, id, k);
            if (ui != null && ui.keyInput != null) ui.keyInput.setText("");
            // A new key has not proven anything yet: reset honest status.
            prefs.edit().putString(prefState(id), "none")
                    .remove(prefTime(id)).remove(prefCount(id))
                    .remove(prefMsg(id)).remove(prefModels(id))
                    .remove(prefLast(id)).apply();
            refreshSettings();
            if (toastIt) toast("حُفظ المفتاح مشفّرًا. الآن اضغط «فحص كامل»");
            return true;
        } catch (Exception e) {
            toast("فشل الحفظ: " + err(e));
            return false;
        }
    }

    private boolean saveManualModel(String id) {
        ProviderUi ui = providerUis.get(id);
        if (ui == null || ui.modelInput == null) return false;
        String m = ui.modelInput.getText().toString().trim();
        if (m.length() == 0 || ProviderClient.DEFAULT_AUTO.equals(m)) return false;
        setProviderModel(id, m);
        return true;
    }

    private void checkProvider(final String id, final boolean full) {
        if (!saveProviderKey(id, false)) {
            if ("custom".equals(id)) {
                ProviderUi ui = providerUis.get(id);
                String raw = ui != null && ui.baseInput != null
                        ? ui.baseInput.getText().toString() : "";
                toast(ProviderClient.baseUrlError(raw));
            } else {
                toast("احفظ مفتاح " + providerName(id) + " أولًا");
            }
            return;
        }
        final String key = SecureKeyStore.load(this, id);
        if (key == null && !"custom".equals(id)) {
            toast("احفظ مفتاح " + providerName(id) + " أولًا");
            return;
        }
        saveManualModel(id);
        final String base = providerBase(id);
        final String selected = pModel(id);
        final String lastWorking = pLast(id);
        final ProviderUi ui = providerUis.get(id);
        if (ui != null) {
            ui.progress.setVisibility(View.VISIBLE);
            ui.connStatus.setText(full
                    ? "جارٍ جلب النماذج ثم تجربة توليد صغيرة…"
                    : "جارٍ جلب قائمة النماذج…");
            ui.connStatus.setTextColor(GRAY);
        }
        bg.execute(new Runnable() {
            public void run() {
                final List<String> models;
                try {
                    models = "gemini".equals(id)
                            ? GeminiClient.checkConnection(key)
                            : ProviderClient.listModels(providerName(id), base, key);
                } catch (final Exception e) {
                    runOnUiThread(new Runnable() {
                        public void run() {
                            if (ui != null) ui.progress.setVisibility(View.GONE);
                            setPState(id, "failed", -1,
                                    "✗ فشل جلب النماذج — " + err(e));
                            refreshSettings();
                        }
                    });
                    return;
                }
                prefs.edit().putString(prefModels(id), join(models, "\n")).apply();
                if (!full) {
                    runOnUiThread(new Runnable() {
                        public void run() {
                            if (ui != null) ui.progress.setVisibility(View.GONE);
                            String resolved = pResolved(id);
                            String msg = "المفتاح يعمل ووصلت " + models.size()
                                    + " نموذجًا، لكن التوليد لم يُتحقق بعد. "
                                    + "اضغط «فحص كامل» للتأكد أن النموذج يرد فعلًا"
                                    + (resolved != null
                                            ? "\nDefault (تلقائي) → سيُستخدم: " + resolved
                                            : "");
                            setPState(id, "list_ok", models.size(), msg);
                            refreshSettings();
                        }
                    });
                    return;
                }
                try {
                    final String modelUsed;
                    final String firstTried;
                    final String reply;
                    if ("gemini".equals(id)) {
                        GeminiClient.Result r =
                                GeminiClient.ping(key, selected, models, lastWorking);
                        modelUsed = r.modelUsed;
                        firstTried = r.firstTried;
                        reply = r.text;
                    } else {
                        ProviderClient.Result r = ProviderClient.ping(id,
                                providerName(id), base, key, selected, models,
                                lastWorking);
                        modelUsed = r.modelUsed;
                        firstTried = r.switched() ? r.firstTried : r.requested;
                        reply = r.text;
                    }
                    runOnUiThread(new Runnable() {
                        public void run() {
                            if (ui != null) ui.progress.setVisibility(View.GONE);
                            prefs.edit().putString(prefLast(id), modelUsed).apply();
                            String msg = "✓ متصل والتوليد يعمل — النموذج المستخدم: "
                                    + modelUsed
                                    + (firstTried != null && !firstTried.equals(modelUsed)
                                            ? " (تم التبديل تلقائيًا من " + firstTried + ")"
                                            : "")
                                    + "، ورد النموذج: " + reply.trim();
                            setPState(id, "gen_ok", models.size(), msg);
                            refreshSettings();
                        }
                    });
                } catch (final Exception e) {
                    runOnUiThread(new Runnable() {
                        public void run() {
                            if (ui != null) ui.progress.setVisibility(View.GONE);
                            setPState(id, "failed", models.size(),
                                    "✗ المفتاح وصل للنماذج (" + models.size()
                                            + ") لكن التوليد فشل — " + err(e));
                            refreshSettings();
                        }
                    });
                }
            }
        });
    }

    private void refreshConnDot() {
        String id = convProvider();
        if (wsDot != null) {
            wsDot.setTextColor(stateColor(id));
        }
        if (wsProviderBtn != null) {
            String selected = convModel();
            String resolved = ProviderClient.isAuto(selected)
                    ? pResolved(id, selected) : selected;
            if ("offline".equals(id)) {
                resolved = OfflineModel.byId(selected).name
                        + (offlineReady() ? "" : " (غير منزّل)");
            }
            wsProviderBtn.setText(providerName(id) + " • "
                    + (resolved != null ? resolved
                            : ProviderClient.isAuto(selected)
                                    ? "Default (تلقائي)" : selected)
                    + " ▾");
        }
        updateContextEstimate();
    }

    private void refreshSettings() {
        if (providerOverviewCol == null) return;
        providerOverviewCol.removeAllViews();
        String active = activeProvider();
        for (String[] p : ALL_PROVIDERS) {
            final String id = p[0];
            LinearLayout row = row();
            row.setGravity(Gravity.CENTER_VERTICAL);
            TextView dot = new TextView(this);
            dot.setText("● ");
            dot.setTextColor(stateColor(id));
            row.addView(dot);
            TextView label = body(p[1] + " — " + stateLabel(id)
                    + (id.equals(active) ? "  •  النشط" : ""));
            if (id.equals(active)) label.setTypeface(Typeface.DEFAULT_BOLD);
            label.setSingleLine(true);
            label.setEllipsize(android.text.TextUtils.TruncateAt.END);
            row.addView(label, new LinearLayout.LayoutParams(0,
                    ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
            if (!id.equals(active)) {
                row.addView(smallBtn("تفعيل", new View.OnClickListener() {
                    public void onClick(View v) {
                        if ("offline".equals(id) && !offlineReady()) {
                            toast("نزّل النموذج الأوفلاين يدويًا من قسمه تحت أولًا");
                            return;
                        }
                        prefs.edit().putString("active_provider", id).apply();
                        if (currentConv != null) {
                            currentConv.provider = id;
                            currentConv.model = pModel(id);
                            db.setConversationProvider(currentConv.id, id,
                                    currentConv.model);
                        }
                        refreshSettings();
                        refreshConnDot();
                    }
                }));
            }
            providerOverviewCol.addView(row);
        }
        for (String[] p : PROVIDERS) {
            String id = p[0];
            ProviderUi ui = providerUis.get(id);
            if (ui == null) continue;
            ui.dot.setTextColor(stateColor(id));
            ui.activeBtn.setText(id.equals(active) ? "النشط ✓" : "اجعله النشط");
            boolean has = SecureKeyStore.hasKey(this, id);
            if ("custom".equals(id)) {
                ui.keyStatus.setText(providerBase(id) != null
                        ? "رابط الأساس: " + providerBase(id)
                                + (has ? " — والمفتاح محفوظ مشفّرًا." : " — بدون مفتاح.")
                        : "اكتب رابط الأساس أولًا، والمفتاح اختياري حسب البوابة.");
            } else {
                ui.keyStatus.setText(has
                        ? "المفتاح محفوظ مشفّرًا على الجهاز."
                        : "لا يوجد مفتاح بعد. أنشئه من صفحة المزود والصقه هنا.");
            }
            if (!pHasKey(id)) {
                ui.connStatus.setText("custom".equals(id)
                        ? "الحالة: اكتب رابط الأساس ثم اضغط «فحص كامل»."
                        : "الحالة: لا مفتاح — احفظ مفتاحك ثم اضغط «فحص كامل».");
                ui.connStatus.setTextColor(GRAY);
            } else if ("none".equals(pState(id))) {
                ui.connStatus.setText("الحالة: محفوظ لكنه لم يُفحص بعد. اضغط «فحص كامل» للتأكد أن التوليد يعمل.");
                ui.connStatus.setTextColor(AMBER);
            } else {
                long time = prefs.getLong(prefTime(id), 0);
                SimpleDateFormat f = new SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US);
                String msg = prefs.getString(prefMsg(id), "");
                ui.connStatus.setText("الحالة: " + msg
                        + (time > 0 ? "\nآخر فحص: " + f.format(new Date(time)) : ""));
                ui.connStatus.setTextColor(stateColor(id));
            }
            List<String> saved = pModels(id);
            String resolved = pResolved(id);
            if (ProviderClient.isAuto(pModel(id))) {
                ui.modelStatus.setText(resolved != null
                        ? "Default (تلقائي) → سيُستخدم: " + resolved
                                + " (من " + saved.size() + " نموذجًا من آخر فحص، "
                                + "وإذا رُفض جرّبنا البديل التالي تلقائيًا)"
                        : "Default (تلقائي): سيُختار أفضل نموذج يعمل بعد أول فحص.");
            } else {
                ui.modelStatus.setText("النموذج اليدوي: " + pModel(id)
                        + ("openrouter".equals(id)
                                && !ProviderClient.isFreeOpenRouter(pModel(id))
                                ? " — قد يستهلك رصيدًا" : "")
                        + " — إذا رُفض جرّبنا البدائل التالية تلقائيًا.");
            }
        }
        refreshOfflineSection();
        refreshConnDot();
    }

    private void modelPicker(final String id) {
        final List<String> ranked = "gemini".equals(id)
                ? GeminiClient.rankModels(pModels(id))
                : ProviderClient.pickerModels(id, pModels(id));
        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setPadding(dp(14), dp(8), dp(14), dp(8));
        final EditText search = input("ابحث عن نموذج…", false, false);
        col.addView(search);
        ScrollView sv = new ScrollView(this);
        final LinearLayout list = new LinearLayout(this);
        list.setOrientation(LinearLayout.VERTICAL);
        sv.addView(list);
        col.addView(sv, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(360)));
        final AlertDialog dialog = new AlertDialog.Builder(this)
                .setTitle("اختر نموذج " + providerName(id))
                .setView(col)
                .setNegativeButton("إلغاء", null)
                .create();
        Runnable render = new Runnable() {
            public void run() {
                list.removeAllViews();
                String q = search.getText().toString().trim().toLowerCase(Locale.US);
                if (q.length() == 0 || "default".contains(q)
                        || "تلقائي".contains(q)) {
                    Button auto = btn("Default (تلقائي) — موصى به", true,
                            new View.OnClickListener() {
                                public void onClick(View v) {
                                    setProviderModel(id, ProviderClient.DEFAULT_AUTO);
                                    ProviderUi ui = providerUis.get(id);
                                    if (ui != null && ui.modelInput != null) {
                                        ui.modelInput.setText("");
                                    }
                                    refreshSettings();
                                    dialog.dismiss();
                                    toast("النموذج: Default (تلقائي)");
                                }
                            });
                    auto.setGravity(Gravity.START | Gravity.CENTER_VERTICAL);
                    list.addView(auto);
                }
                int shown = 0;
                for (final String m : ranked) {
                    if (q.length() > 0 && !m.toLowerCase(Locale.US).contains(q)) continue;
                    if (shown++ >= 120) break;
                    String tag = "";
                    if ("openrouter".equals(id)) {
                        tag = ProviderClient.isFreeOpenRouter(m)
                                ? "  •  مجاني" : "  •  قد يستهلك رصيدًا";
                    }
                    Button b = btn(m + tag, false, new View.OnClickListener() {
                        public void onClick(View v) {
                            setProviderModel(id, m);
                            ProviderUi ui = providerUis.get(id);
                            if (ui != null && ui.modelInput != null) {
                                ui.modelInput.setText(m);
                            }
                            refreshSettings();
                            dialog.dismiss();
                            toast("النموذج: " + m);
                        }
                    });
                    b.setGravity(Gravity.START | Gravity.CENTER_VERTICAL);
                    list.addView(b);
                }
                if (ranked.isEmpty()) {
                    list.addView(body("لا نماذج محفوظة بعد. افحص الاتصال لجلبها، أو اترك Default (تلقائي)."));
                } else if (shown == 0 && q.length() > 0) {
                    list.addView(body("لا نموذج مطابق."));
                }
            }
        };
        search.addTextChangedListener(simpleWatcher(render));
        render.run();
        dialog.show();
    }

    /** Quick provider+model switch for the current conversation. */
    private void quickSwitchDialog() {
        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setPadding(dp(14), dp(8), dp(14), dp(8));
        final AlertDialog dialog = new AlertDialog.Builder(this)
                .setTitle("مزود هذه المحادثة")
                .setView(col)
                .setNegativeButton("إلغاء", null)
                .create();
        for (String[] p : ALL_PROVIDERS) {
            final String id = p[0];
            String resolved = pResolved(id);
            Button b = btn((id.equals(convProvider()) ? "✓ " : "")
                    + p[1] + " — " + stateLabel(id)
                    + (resolved != null ? "\n" + resolved : ""), false,
                    new View.OnClickListener() {
                        public void onClick(View v) {
                            if ("offline".equals(id) && !offlineReady()) {
                                dialog.dismiss();
                                openSettingsCategory("providers");
                                toast("نزّل النموذج الأوفلاين يدويًا من قسم "
                                        + "«النموذج الأوفلاين» أولًا");
                                return;
                            }
                            prefs.edit().putString("active_provider", id).apply();
                            if (currentConv != null) {
                                currentConv.provider = id;
                                currentConv.model = pModel(id);
                                db.setConversationProvider(currentConv.id, id,
                                        currentConv.model);
                            }
                            dialog.dismiss();
                            refreshSettings();
                            refreshConnDot();
                            if (isRemoteProvider(id) || "offline".equals(id)) {
                                modelSwitchDialog(id);
                            }
                        }
                    });
            b.setGravity(Gravity.START | Gravity.CENTER_VERTICAL);
            col.addView(b);
        }
        col.addView(btn("إعدادات المزودين والمفاتيح", false,
                new View.OnClickListener() {
                    public void onClick(View v) {
                        dialog.dismiss();
                        openSettingsCategory("providers");
                    }
                }));
        dialog.show();
    }

    private void modelSwitchDialog(final String id) {
        if ("offline".equals(id)) {
            LinearLayout col = new LinearLayout(this);
            col.setOrientation(LinearLayout.VERTICAL);
            col.setPadding(dp(14), dp(8), dp(14), dp(8));
            final AlertDialog dialog = new AlertDialog.Builder(this)
                    .setTitle("النموذج الأوفلاين لهذه المحادثة")
                    .setView(col)
                    .setNegativeButton("إبقاء الحالي", null)
                    .create();
            for (final OfflineModel.Model m : OfflineModel.MODELS) {
                boolean ready = OfflineModel.isReady(modelsDir(), m);
                Button b = btn((m.id.equals(selectedOfflineModel().id) ? "✓ " : "")
                        + m.name + (ready ? " — جاهز" : " — غير منزّل"),
                        ready, new View.OnClickListener() {
                            public void onClick(View v) {
                                if (!OfflineModel.isReady(modelsDir(), m)) {
                                    dialog.dismiss();
                                    openSettingsCategory("providers");
                                    toast("نزّل " + m.name + " يدويًا من قسم "
                                            + "«النموذج الأوفلاين»");
                                    return;
                                }
                                setProviderModel("offline", m.id);
                                refreshSettings();
                                dialog.dismiss();
                            }
                        });
                b.setGravity(Gravity.START | Gravity.CENTER_VERTICAL);
                col.addView(b);
            }
            dialog.show();
            return;
        }
        final List<String> ranked = "gemini".equals(id)
                ? GeminiClient.rankModels(pModels(id))
                : ProviderClient.pickerModels(id, pModels(id));
        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setPadding(dp(14), dp(8), dp(14), dp(8));
        ScrollView sv = new ScrollView(this);
        LinearLayout list = new LinearLayout(this);
        list.setOrientation(LinearLayout.VERTICAL);
        sv.addView(list);
        col.addView(sv, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(360)));
        final AlertDialog dialog = new AlertDialog.Builder(this)
                .setTitle("نموذج " + providerName(id) + " لهذه المحادثة")
                .setView(col)
                .setNegativeButton("إبقاء الحالي", null)
                .create();
        Button auto = btn("Default (تلقائي) — موصى به", true,
                new View.OnClickListener() {
                    public void onClick(View v) {
                        setProviderModel(id, ProviderClient.DEFAULT_AUTO);
                        refreshSettings();
                        dialog.dismiss();
                    }
                });
        auto.setGravity(Gravity.START | Gravity.CENTER_VERTICAL);
        list.addView(auto);
        int shown = 0;
        for (final String m : ranked) {
            if (shown++ >= 60) break;
            String tag = "";
            if ("openrouter".equals(id)) {
                tag = ProviderClient.isFreeOpenRouter(m)
                        ? "  •  مجاني" : "  •  قد يستهلك رصيدًا";
            }
            Button b = btn(m + tag, false, new View.OnClickListener() {
                public void onClick(View v) {
                    setProviderModel(id, m);
                    refreshSettings();
                    dialog.dismiss();
                }
            });
            b.setGravity(Gravity.START | Gravity.CENTER_VERTICAL);
            list.addView(b);
        }
        if (ranked.isEmpty()) {
            list.addView(body("لا نماذج محفوظة بعد — Default (تلقائي) بيجلبها عند أول إرسال أو فحص."));
        }
        dialog.show();
    }

    private void exportConversation() {
        if (currentConv == null) return;
        StringBuilder sb = new StringBuilder();
        sb.append(currentProject != null ? currentProject.name : currentConv.title);
        if (currentProject != null) {
            sb.append(" (").append(currentProject.packageName).append(')');
        }
        sb.append("\nالمزود: ").append(providerName(convProvider()))
                .append(" • النموذج: ").append(convModel()).append("\n\n");
        for (ProjectDb.Message m : db.listMessages(currentConv.id)) {
            sb.append("user".equals(m.role) ? "أنا: " : "المساعد");
            if (!"user".equals(m.role) && m.model != null) {
                sb.append(" (").append(providerName(m.provider))
                        .append(" • ").append(m.model).append(')');
            }
            sb.append(":\n").append(m.text).append("\n\n");
        }
        Intent send = new Intent(Intent.ACTION_SEND);
        send.setType("text/plain");
        send.putExtra(Intent.EXTRA_SUBJECT,
                currentConv.title != null ? currentConv.title : "محادثة مختبر APK");
        send.putExtra(Intent.EXTRA_TEXT, sb.toString());
        startActivity(Intent.createChooser(send, "تصدير المحادثة"));
    }

    private void updateContextEstimate() {
        if (contextEstimate == null || currentConv == null) return;
        int chars = 0;
        if (currentProject != null && currentProject.condensed != null
                && (contextSwitch == null || contextSwitch.isChecked())) {
            chars += currentProject.condensed.length();
        }
        for (String[] c : chips) chars += c[1].length();
        try {
            List<ProjectDb.Message> msgs = db.listMessages(currentConv.id);
            int from = Math.max(0, msgs.size() - 20);
            for (int i = from; i < msgs.size(); i++) {
                if (msgs.get(i).text != null) chars += msgs.get(i).text.length();
            }
        } catch (Exception ignored) {}
        if (draftInput != null) chars += draftInput.getText().length();
        int budget = providerBudget(convProvider());
        long tokens = Math.round(chars / 3.5);
        if (chars > budget) {
            contextEstimate.setText("السياق ~" + tokens + " توكن — أكبر من حد "
                    + providerName(convProvider()) + " المريح، وبنقصّ الأقدم تلقائيًا عند الإرسال");
            contextEstimate.setTextColor(AMBER);
        } else {
            contextEstimate.setText("السياق ~" + tokens + " توكن");
            contextEstimate.setTextColor(GRAY);
        }
    }
    // ================= Tools page =================
    private View buildToolsPage() {
        LinearLayout col = pageColumn();
        col.addView(title("الأدوات"));
        toolsSearch = input("ابحث في الأدوات…", false, false);
        col.addView(toolsSearch);
        HorizontalScrollView hsv = new HorizontalScrollView(this);
        LinearLayout chipRow = new LinearLayout(this);
        chipRow.setOrientation(LinearLayout.HORIZONTAL);
        for (String cat : NavLayout.TOOL_CATEGORIES) {
            final String c = cat;
            Button chip = smallBtn(c, new View.OnClickListener() {
                public void onClick(View v) {
                    toolsCategory = c;
                    renderToolsList();
                }
            });
            chipRow.addView(chip);
        }
        hsv.addView(chipRow);
        col.addView(hsv);

        // Work area for the selected text tool (key/IV only for AES).
        LinearLayout work = card();
        toolOpLabel = body("العملية: Base64 تشفير");
        toolOpLabel.setTextColor(INK);
        toolOpLabel.setTypeface(Typeface.DEFAULT_BOLD);
        work.addView(toolOpLabel);
        toolInput = input("النص هنا…", true, false);
        work.addView(toolInput);
        toolKey = input("مفتاح AES (Hex أو Base64 أو نص 16/24/32 بايت)",
                false, false);
        toolKey.setVisibility(View.GONE);
        work.addView(toolKey);
        toolIv = input("IV / Nonce (لـ AES فقط)", false, false);
        toolIv.setVisibility(View.GONE);
        work.addView(toolIv);
        work.addView(btn("تنفيذ", true, new View.OnClickListener() {
            public void onClick(View v) { runTool(); }
        }));
        toolOutput = mono("");
        work.addView(toolOutput);
        LinearLayout row = row();
        row.addView(btn("نسخ الناتج", false, new View.OnClickListener() {
            public void onClick(View v) {
                copyText(toolOutput.getText().toString());
                toast("نُسخ");
            }
        }), weight1());
        row.addView(btn("الناتج كمدخل", false, new View.OnClickListener() {
            public void onClick(View v) {
                toolInput.setText(toolOutput.getText().toString());
            }
        }), weight1());
        work.addView(row);
        col.addView(work);

        toolsListCol = new LinearLayout(this);
        toolsListCol.setOrientation(LinearLayout.VERTICAL);
        col.addView(toolsListCol);
        toolsSearch.addTextChangedListener(simpleWatcher(new Runnable() {
            public void run() { renderToolsList(); }
        }));
        renderToolsList();
        return scroll(col);
    }

    private void renderToolsList() {
        if (toolsListCol == null) return;
        toolsListCol.removeAllViews();
        String q = toolsSearch != null
                ? toolsSearch.getText().toString() : "";
        java.util.List<String[]> found =
                NavLayout.searchTools(q, toolsCategory);
        if (found.isEmpty()) {
            toolsListCol.addView(body("لا أدوات مطابقة."));
            return;
        }
        String lastCat = null;
        for (final String[] t : found) {
            if (!t[2].equals(lastCat)) {
                lastCat = t[2];
                toolsListCol.addView(sectionLabel(t[2]));
            }
            boolean selected = t[0].equals(toolOp);
            toolsListCol.addView(navRow(selected ? "✓" : "•", t[1],
                    selected ? "مختارة" : "",
                    new View.OnClickListener() {
                        public void onClick(View v) { selectTool(t); }
                    }));
        }
    }

    private void selectTool(String[] t) {
        String id = t[0];
        if ("sqlite".equals(id)) {
            pickFile(REQ_PICK_DB, "*/*");
            return;
        }
        if ("color".equals(id)) {
            openColorConverter(0xFF0A84FF, null);
            return;
        }
        if ("activity".equals(id)) {
            showPage(NavLayout.PAGE_PROJECTS);
            openCurrentActivity();
            return;
        }
        if ("web".equals(id)) {
            showPage(NavLayout.PAGE_PROJECTS);
            openWebTool();
            return;
        }
        if ("recipes".equals(id)) {
            openRecipes();
            return;
        }
        toolOp = id;
        toolOpLabel.setText("العملية: " + t[1]);
        boolean aes = NavLayout.toolNeedsKeyIv(id);
        toolKey.setVisibility(aes ? View.VISIBLE : View.GONE);
        toolIv.setVisibility(aes ? View.VISIBLE : View.GONE);
        renderToolsList();
        toolInput.requestFocus();
    }

    private void runTool() {
        final String in = toolInput.getText().toString();
        final String key = toolKey.getText().toString();
        final String iv = toolIv.getText().toString();
        final String op = toolOp;
        bg.execute(new Runnable() {
            public void run() {
                try {
                    final String out;
                    if (op.equals("b64enc")) out = TextTools.base64Encode(in);
                    else if (op.equals("b64dec")) out = TextTools.base64Decode(in);
                    else if (op.equals("hexenc")) out = TextTools.hexEncode(in);
                    else if (op.equals("hexdec")) out = TextTools.hexDecode(in);
                    else if (op.equals("urlenc")) out = TextTools.urlEncode(in);
                    else if (op.equals("urldec")) out = TextTools.urlDecode(in);
                    else if (op.equals("json")) out = TextTools.jsonFormat(in);
                    else if (op.equals("xml")) out = TextTools.xmlFormat(in);
                    else if (op.equals("jwt")) out = TextTools.jwtDecode(in);
                    else if (op.equals("sha256")) out = TextTools.hash("SHA-256", in);
                    else if (op.equals("md5")) out = TextTools.hash("MD5", in);
                    else if (op.equals("aescbcenc")) out = TextTools.aesCrypt(true, false, in, key, iv);
                    else if (op.equals("aescbcdec")) out = TextTools.aesCrypt(false, false, in, key, iv);
                    else if (op.equals("aesgcmenc")) out = TextTools.aesCrypt(true, true, in, key, iv);
                    else if (op.equals("aesgcmdec")) out = TextTools.aesCrypt(false, true, in, key, iv);
                    else out = "";
                    runOnUiThread(new Runnable() {
                        public void run() { toolOutput.setText(out); }
                    });
                } catch (final Exception e) {
                    runOnUiThread(new Runnable() {
                        public void run() { toolOutput.setText("خطأ: " + err(e)); }
                    });
                }
            }
        });
    }

    // ================= v1.8 dual pane =================

    private LinearLayout buildPaneB() {
        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setPadding(dp(4), dp(2), dp(4), dp(2));
        paneBHeader = body("اللوحة ب");
        paneBHeader.setTypeface(Typeface.DEFAULT_BOLD);
        paneBHeader.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { setActivePane(1); }
        });
        col.addView(paneBHeader);
        paneBStatus = body("");
        col.addView(paneBStatus);
        HorizontalScrollView catScroll = new HorizontalScrollView(this);
        paneBCategoryRow = new LinearLayout(this);
        paneBCategoryRow.setOrientation(LinearLayout.HORIZONTAL);
        catScroll.addView(paneBCategoryRow);
        col.addView(catScroll);
        paneBSearch = input("ابحث في اللوحة ب…", false, false);
        paneBSearch.addTextChangedListener(simpleWatcher(new Runnable() {
            public void run() {
                dualPane.b.search = paneBSearch.getText().toString();
                renderPaneB();
            }
        }));
        col.addView(paneBSearch);
        LinearLayout navRow = row();
        navRow.setGravity(Gravity.CENTER_VERTICAL);
        navRow.addView(smallBtn("⬆ أعلى", new View.OnClickListener() {
            public void onClick(View v) {
                setActivePane(1);
                dualPane.b.folder = DualPane.parentFolder(dualPane.b.folder);
                renderPaneB();
            }
        }));
        paneBBreadcrumb = body("/");
        paneBBreadcrumb.setTextColor(INK);
        paneBBreadcrumb.setTypeface(Typeface.MONOSPACE);
        paneBBreadcrumb.setSingleLine(true);
        paneBBreadcrumb.setEllipsize(android.text.TextUtils.TruncateAt.END);
        navRow.addView(paneBBreadcrumb, new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        col.addView(navRow);
        paneBScroll = new ScrollView(this);
        paneBList = new LinearLayout(this);
        paneBList.setOrientation(LinearLayout.VERTICAL);
        paneBScroll.addView(paneBList);
        col.addView(paneBScroll, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
        return col;
    }

    private void syncPaneAFromLegacy() {
        dualPane.a.folder = currentFolder;
        dualPane.a.category = fileCategory;
        dualPane.a.search = fileSearch != null
                ? fileSearch.getText().toString() : "";
        dualPane.a.selected = selectedEntry;
        dualPane.a.scroll = fileScrollView != null
                ? fileScrollView.getScrollY() : 0;
        dualPane.b.scroll = paneBScroll != null ? paneBScroll.getScrollY() : 0;
    }

    private void applyPaneAToLegacy() {
        currentFolder = dualPane.a.folder;
        fileCategory = dualPane.a.category;
        selectedEntry = dualPane.a.selected;
        if (fileSearch != null
                && !fileSearch.getText().toString().equals(dualPane.a.search)) {
            fileSearch.setText(dualPane.a.search);
        }
        if (paneBSearch != null
                && !paneBSearch.getText().toString().equals(dualPane.b.search)) {
            paneBSearch.setText(dualPane.b.search);
        }
    }

    private void setActivePane(int idx) {
        dualPane.active = idx;
        refreshPaneHeaders();
    }

    private void refreshPaneHeaders() {
        if (paneAHeader != null) {
            boolean a = dualPane.active == 0;
            paneAHeader.setText((a ? "● " : "○ ") + "اللوحة أ"
                    + (dualPane.dual ? "" : " (لوحة واحدة)"));
            paneAHeader.setTextColor(a ? 0xFF9FD0FF : GRAY);
            paneAHeader.setBackground(rounded(a ? 0xFF123A5F : SURFACE, 8));
        }
        if (paneBHeader != null) {
            boolean b = dualPane.active == 1;
            paneBHeader.setText((b ? "● " : "○ ") + "اللوحة ب");
            paneBHeader.setTextColor(b ? 0xFF9FD0FF : GRAY);
            paneBHeader.setBackground(rounded(b ? 0xFF123A5F : SURFACE, 8));
        }
        if (dualToggleBtn != null) {
            dualToggleBtn.setText(dualPane.dual ? "⧉ لوحة واحدة" : "⧉ لوحتان");
        }
    }

    private void toggleDualPane() {
        syncPaneAFromLegacy();
        dualPane.dual = !dualPane.dual;
        if (dualPane.dual) {
            // start pane B where A is, so copy/compare make sense
            dualPane.b.folder = dualPane.a.folder;
            dualPane.b.category = dualPane.a.category;
        } else {
            dualPane.active = 0;
        }
        applyDualOrientation();
        paneBCol.setVisibility(dualPane.dual ? View.VISIBLE : View.GONE);
        refreshPaneHeaders();
        renderFiles();
    }

    private void applyDualOrientation() {
        if (panesContainer == null) return;
        android.util.DisplayMetrics dm = getResources().getDisplayMetrics();
        boolean landscape = dm.widthPixels > dm.heightPixels;
        panesContainer.setOrientation(landscape
                ? LinearLayout.HORIZONTAL : LinearLayout.VERTICAL);
        for (int i = 0; i < panesContainer.getChildCount(); i++) {
            View child = panesContainer.getChildAt(i);
            child.setLayoutParams(landscape
                    ? new LinearLayout.LayoutParams(0,
                            ViewGroup.LayoutParams.MATCH_PARENT, 1f)
                    : new LinearLayout.LayoutParams(
                            ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
        }
    }

    @Override
    public void onConfigurationChanged(
            android.content.res.Configuration newConfig) {
        super.onConfigurationChanged(newConfig);
        applyDualOrientation();
    }

    private void renderPaneBCategories() {
        if (paneBCategoryRow == null) return;
        paneBCategoryRow.removeAllViews();
        int[] counts = new int[FileKnowledge.CATEGORY_NAMES.length];
        for (ZipTools.EntryInfo e : entries) {
            counts[FileKnowledge.CAT_ALL]++;
            counts[FileKnowledge.categoryOf(e.name)]++;
        }
        for (int i = 0; i < FileKnowledge.CATEGORY_NAMES.length; i++) {
            final int cat = i;
            Button chip = new Button(this);
            chip.setText(FileKnowledge.CATEGORY_NAMES[i] + " " + counts[i]);
            chip.setTextSize(13);
            chip.setAllCaps(false);
            chip.setSingleLine(true);
            chip.setMinHeight(dp(40));
            chip.setPadding(dp(14), dp(6), dp(14), dp(6));
            boolean active = dualPane.b.category == cat;
            chip.setBackground(rounded(active ? BLUE : SURFACE2, 16));
            chip.setTextColor(active ? Color.WHITE : INK);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT);
            lp.setMargins(dp(3), dp(4), dp(3), dp(4));
            chip.setLayoutParams(lp);
            chip.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) {
                    setActivePane(1);
                    dualPane.b.category = cat;
                    renderPaneB();
                }
            });
            paneBCategoryRow.addView(chip);
        }
    }

    private void renderPaneB() {
        if (paneBList == null || !dualPane.dual) return;
        renderPaneBCategories();
        paneBList.removeAllViews();
        DualPane.Pane p = dualPane.b;
        String q = p.search == null ? ""
                : p.search.trim().toLowerCase(Locale.US);
        List<ZipTools.EntryInfo> all = effectiveEntries();
        PendingChanges pc = pending();
        boolean flat = q.length() > 0
                || p.category != FileKnowledge.CAT_ALL;
        paneBBreadcrumb.setText(flat
                ? (q.length() > 0 ? "نتائج البحث"
                        : FileKnowledge.CATEGORY_NAMES[p.category])
                : "/" + p.folder);
        int shown = 0;
        int matched = 0;
        if (flat) {
            List<ZipTools.EntryInfo> filtered =
                    new ArrayList<ZipTools.EntryInfo>();
            for (ZipTools.EntryInfo e : all) {
                if (p.category != FileKnowledge.CAT_ALL
                        && FileKnowledge.categoryOf(e.name) != p.category) {
                    continue;
                }
                if (q.length() > 0
                        && !e.name.toLowerCase(Locale.US).contains(q)) continue;
                filtered.add(e);
            }
            sortEntries(filtered);
            for (ZipTools.EntryInfo e : filtered) {
                matched++;
                if (shown >= 300) continue;
                shown++;
                paneBList.addView(paneBRow(e, pc, true));
            }
        } else {
            java.util.Map<String, int[]> folders =
                    new java.util.TreeMap<String, int[]>();
            List<ZipTools.EntryInfo> files =
                    new ArrayList<ZipTools.EntryInfo>();
            for (ZipTools.EntryInfo e : all) {
                if (!e.name.startsWith(p.folder)) continue;
                String rest = e.name.substring(p.folder.length());
                int slash = rest.indexOf('/');
                if (slash >= 0) {
                    String folder = rest.substring(0, slash + 1);
                    int[] agg = folders.get(folder);
                    if (agg == null) {
                        agg = new int[]{0, 0};
                        folders.put(folder, agg);
                    }
                    agg[0]++;
                    agg[1] += (int) Math.min(Integer.MAX_VALUE, e.size);
                } else if (rest.length() > 0) {
                    files.add(e);
                }
            }
            for (final java.util.Map.Entry<String, int[]> f
                    : folders.entrySet()) {
                matched++;
                if (shown >= 300) continue;
                shown++;
                TextView tv = listRow("📁 " + f.getKey()
                        + "  •  " + f.getValue()[0] + " ملفًا • "
                        + humanSize(f.getValue()[1]));
                tv.setOnClickListener(new View.OnClickListener() {
                    public void onClick(View v) {
                        setActivePane(1);
                        dualPane.b.folder = dualPane.b.folder + f.getKey();
                        renderPaneB();
                    }
                });
                paneBList.addView(tv);
            }
            sortEntries(files);
            for (ZipTools.EntryInfo e : files) {
                matched++;
                if (shown >= 300) continue;
                shown++;
                paneBList.addView(paneBRow(e, pc, false));
            }
        }
        paneBStatus.setText("الملفات: " + all.size()
                + (flat ? " — مطابق: " + matched : "")
                + (matched > shown ? " (أول " + shown + ")" : ""));
        final int scrollY = p.scroll;
        if (scrollY > 0) {
            paneBScroll.post(new Runnable() {
                public void run() { paneBScroll.scrollTo(0, scrollY); }
            });
        }
        refreshPaneHeaders();
    }

    private View paneBRow(final ZipTools.EntryInfo e, PendingChanges pc,
                          boolean showPath) {
        String display = showPath ? e.name
                : e.name.substring(dualPane.b.folder.length());
        String badge = pc != null && pc.isModified(e.name) ? "  •  معدّل ✎" : "";
        TextView tv = listRow(categoryIcon(e.name) + " " + display
                + "  •  " + humanSize(e.size) + badge);
        if (e.name.equals(dualPane.b.selected)) {
            tv.setBackground(rounded(0xFF123A5F, 10));
        }
        tv.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                setActivePane(1);
                boolean again = e.name.equals(dualPane.b.selected);
                dualPane.b.selected = e.name;
                selectedEntry = e.name;
                selectedEntryView.setText("المحدد (ب): " + e.name
                        + " — اضغطه مجددًا لفتحه");
                if (again) {
                    openFileDetail(e.name);
                } else {
                    renderPaneB();
                }
            }
        });
        tv.setOnLongClickListener(new View.OnLongClickListener() {
            public boolean onLongClick(View v) {
                setActivePane(1);
                dualPane.b.selected = e.name;
                selectedEntry = e.name;
                fileMenu(e.name);
                return true;
            }
        });
        return tv;
    }

    /** Copy/move selected entry of active pane into other pane folder. */
    private void copyMoveToOtherPane(final boolean move) {
        if (!dualPane.dual) {
            toast("فعّل اللوحتين أولًا بزر «⧉ لوحتان»");
            return;
        }
        syncPaneAFromLegacy();
        final String src = dualPane.activePane().selected;
        if (src == null) {
            toast("حدّد ملفًا في اللوحة النشطة أولًا (اضغطه)");
            return;
        }
        final String dest = dualPane.targetPathFor(src);
        if (dest.equals(src)) {
            toast("الهدف نفس المصدر — غيّر مجلد اللوحة الأخرى");
            return;
        }
        if (currentProject == null) return;
        final File apk = new File(currentProject.apkPath);
        new AlertDialog.Builder(this)
                .setTitle(move ? "نقل للوحة الأخرى" : "نسخ للوحة الأخرى")
                .setMessage(src + "\n←\n" + dest
                        + "\n\nيُحفظ في التغييرات المعلقة والأصلي لا يُمس.")
                .setPositiveButton(move ? "نقل" : "نسخ", (d, w) -> {
                    bg.execute(new Runnable() {
                        public void run() {
                            try {
                                byte[] data = entryBytes(apk, src);
                                PendingChanges pc = pending();
                                boolean exists = findEntry(dest) != null;
                                pc.putReplace(dest, data, !exists,
                                        move ? "نقل بين اللوحتين"
                                                : "نسخ بين اللوحتين");
                                if (move) pc.putDelete(src);
                                runOnUiThread(new Runnable() {
                                    public void run() {
                                        toast((move ? "نُقل" : "نُسخ")
                                                + " إلى " + dest
                                                + " (معلّق)");
                                        renderFiles();
                                    }
                                });
                            } catch (final Exception e) {
                                runOnUiThread(new Runnable() {
                                    public void run() {
                                        errorDialog("فشلت العملية", e);
                                    }
                                });
                            }
                        }
                    });
                })
                .setNegativeButton("إلغاء", null)
                .show();
    }

    private void comparePaneSelections() {
        if (!dualPane.dual) {
            toast("فعّل اللوحتين أولًا");
            return;
        }
        syncPaneAFromLegacy();
        String a = dualPane.a.selected;
        String b = dualPane.b.selected;
        if (a == null || b == null) {
            toast("حدّد ملفًا في كل لوحة أولًا");
            return;
        }
        compareTwoEntries(a, b);
    }

    // ================= v1.8 syntax highlighting =================

    private int syntaxColor(int kind) {
        switch (kind) {
            case Syntax.KEYWORD: return 0xFFFF7AB2;
            case Syntax.STRING: return 0xFFFFD479;
            case Syntax.NUMBER: return 0xFFB5CEA8;
            case Syntax.COMMENT: return 0xFF7A8699;
            case Syntax.TYPE: return 0xFF4EC9B0;
            case Syntax.DIRECTIVE: return 0xFFC586C0;
            case Syntax.ANNOTATION: return 0xFFDCDCAA;
            case Syntax.TAG: return 0xFF569CD6;
            case Syntax.ATTR: return 0xFF9CDCFE;
            default: return INK;
        }
    }

    private CharSequence highlighted(String text, String lang) {
        if (!syntaxOn || text == null || text.length() > 300000) {
            return text;
        }
        SpannableStringBuilder sb = new SpannableStringBuilder(text);
        for (Syntax.Span sp : Syntax.tokenize(text, lang)) {
            if (sp.start < 0 || sp.end > text.length()
                    || sp.start >= sp.end) continue;
            sb.setSpan(new ForegroundColorSpan(syntaxColor(sp.kind)),
                    sp.start, sp.end, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        }
        return sb;
    }

    private String lineNumbersText(String text) {
        int lines = 1;
        for (int i = 0; i < text.length(); i++) {
            if (text.charAt(i) == '\n') lines++;
        }
        StringBuilder sb = new StringBuilder();
        for (int i = 1; i <= lines; i++) {
            if (i > 1) sb.append('\n');
            sb.append(i);
        }
        return sb.toString();
    }

    /**
     * Wraps an editor with line-number gutter + syntax toggle.
     * Re-highlighting is debounced and capped for huge files.
     */
    private View wrapCodeEditor(final EditText editor, final String lang,
                                final TextView note) {
        LinearLayout wrap = new LinearLayout(this);
        wrap.setOrientation(LinearLayout.VERTICAL);
        LinearLayout bar = row();
        final Button toggle = smallBtn(syntaxOn ? "🎨 تلوين: يعمل"
                : "🎨 تلوين: متوقف", null);
        toggle.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                syntaxOn = !syntaxOn;
                prefs.edit().putBoolean("syntax_on", syntaxOn).apply();
                toggle.setText(syntaxOn ? "🎨 تلوين: يعمل" : "🎨 تلوين: متوقف");
                applyEditorSyntax(editor, lang, note);
            }
        });
        bar.addView(toggle);
        bar.addView(body("  لغة: " + lang));
        wrap.addView(bar);
        LinearLayout codeRow = new LinearLayout(this);
        codeRow.setOrientation(LinearLayout.HORIZONTAL);
        codeRow.setLayoutDirection(View.LAYOUT_DIRECTION_LTR);
        final TextView gutter = new TextView(this);
        gutter.setTypeface(Typeface.MONOSPACE);
        gutter.setTextSize(12);
        gutter.setTextColor(GRAY);
        gutter.setGravity(Gravity.TOP | Gravity.END);
        gutter.setPadding(dp(4), dp(10), dp(6), dp(10));
        gutter.setText(lineNumbersText(editor.getText().toString()));
        codeRow.addView(gutter);
        codeRow.addView(editor, new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        wrap.addView(codeRow);
        final boolean[] applying = {false};
        final Runnable[] pendingHighlight = new Runnable[1];
        editor.addTextChangedListener(new TextWatcher() {
            public void beforeTextChanged(CharSequence s, int a, int b,
                                          int c) {}
            public void onTextChanged(CharSequence s, int a, int b, int c) {}
            public void afterTextChanged(Editable s) {
                gutter.setText(lineNumbersText(s.toString()));
                if (applying[0] || !syntaxOn) return;
                if (pendingHighlight[0] != null) {
                    ui.removeCallbacks(pendingHighlight[0]);
                }
                pendingHighlight[0] = new Runnable() {
                    public void run() {
                        applying[0] = true;
                        applyEditorSyntax(editor, lang, note);
                        applying[0] = false;
                    }
                };
                ui.postDelayed(pendingHighlight[0], 600);
            }
        });
        applyEditorSyntax(editor, lang, note);
        return wrap;
    }

    private void applyEditorSyntax(EditText editor, String lang,
                                   TextView note) {
        String text = editor.getText().toString();
        if (text.length() > 300000) {
            if (note != null) {
                note.setText("ملف كبير (" + text.length()
                        + " حرف) — التلوين متوقف للأداء");
            }
            return;
        }
        int sel = editor.getSelectionStart();
        editor.setText(highlighted(text, lang));
        if (sel >= 0 && sel <= text.length()) {
            try { editor.setSelection(sel); } catch (Exception ignored) {}
        }
    }

    private TextView highlightedView(String text, String lang) {
        TextView tv = mono("");
        tv.setText(highlighted(text, lang));
        tv.setTextSize(12);
        tv.setLayoutDirection(View.LAYOUT_DIRECTION_LTR);
        tv.setTextIsSelectable(true);
        return tv;
    }

    // ================= v1.8 diff / compare =================

    private void showTextDiff(String title, String nameA, String textA,
                              String nameB, String textB) {
        LinearLayout col = openEditorScreen(title, fileDetailView);
        final List<DiffTools.Line> lines = DiffTools.diffLines(textA, textB);
        int[] counts = DiffTools.counts(lines);
        col.addView(body("أ: " + nameA + "\nب: " + nameB
                + "\nمضاف في ب: " + counts[0] + " • محذوف من أ: "
                + counts[1] + " • مشترك: " + counts[2]));
        final LinearLayout diffCol = new LinearLayout(this);
        diffCol.setOrientation(LinearLayout.VERTICAL);
        final boolean[] sideBySide = {false};
        final Runnable render = new Runnable() {
            public void run() {
                diffCol.removeAllViews();
                int shown = 0;
                for (DiffTools.Line ln : lines) {
                    if (shown++ >= 2000) {
                        diffCol.addView(body("… يعرض أول 2000 سطر"));
                        break;
                    }
                    if (sideBySide[0]) {
                        LinearLayout r = new LinearLayout(MainActivity.this);
                        r.setOrientation(LinearLayout.HORIZONTAL);
                        r.setLayoutDirection(View.LAYOUT_DIRECTION_LTR);
                        TextView left = mono(ln.kind == 1 ? ""
                                : ln.oldNo + " " + ln.text);
                        left.setTextSize(11);
                        TextView right = mono(ln.kind == 2 ? ""
                                : ln.newNo + " " + ln.text);
                        right.setTextSize(11);
                        if (ln.kind == 2) {
                            left.setBackgroundColor(0xFF4A1620);
                        }
                        if (ln.kind == 1) {
                            right.setBackgroundColor(0xFF12351F);
                        }
                        r.addView(left, new LinearLayout.LayoutParams(0,
                                ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
                        r.addView(right, new LinearLayout.LayoutParams(0,
                                ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
                        diffCol.addView(r);
                    } else {
                        String prefix = ln.kind == 1 ? "+ "
                                : ln.kind == 2 ? "- " : "  ";
                        TextView tv = mono(prefix + ln.text);
                        tv.setTextSize(11);
                        tv.setLayoutDirection(View.LAYOUT_DIRECTION_LTR);
                        if (ln.kind == 1) tv.setBackgroundColor(0xFF12351F);
                        if (ln.kind == 2) tv.setBackgroundColor(0xFF4A1620);
                        diffCol.addView(tv);
                    }
                }
            }
        };
        LinearLayout bar = row();
        bar.addView(btn("موحّد", true, new View.OnClickListener() {
            public void onClick(View v) {
                sideBySide[0] = false;
                render.run();
            }
        }), weight1());
        bar.addView(btn("جنبًا لجنب", false, new View.OnClickListener() {
            public void onClick(View v) {
                sideBySide[0] = true;
                render.run();
            }
        }), weight1());
        col.addView(bar);
        col.addView(diffCol);
        render.run();
    }

    private void compareTwoEntries(final String a, final String b) {
        if (currentProject == null) return;
        final File apk = new File(currentProject.apkPath);
        bg.execute(new Runnable() {
            public void run() {
                try {
                    final byte[] da = entryBytes(apk, a);
                    final byte[] db = entryBytes(apk, b);
                    runOnUiThread(new Runnable() {
                        public void run() {
                            boolean aDex = a.matches("classes[0-9]*\\.dex");
                            boolean bDex = b.matches("classes[0-9]*\\.dex");
                            if (aDex && bDex) {
                                compareDexBytes(a, da, b, db);
                                return;
                            }
                            if (looksTextual(da) && looksTextual(db)
                                    && da.length < 500000
                                    && db.length < 500000) {
                                try {
                                    showTextDiff("مقارنة ملفين", a,
                                            new String(da, "UTF-8"), b,
                                            new String(db, "UTF-8"));
                                    return;
                                } catch (Exception ignored) {}
                            }
                            textDialog("مقارنة ملفين",
                                    a + "\n" + b + "\n\n"
                                            + DiffTools.summarizeBytes(da, db));
                        }
                    });
                } catch (final Exception e) {
                    runOnUiThread(new Runnable() {
                        public void run() { errorDialog("فشلت المقارنة", e); }
                    });
                }
            }
        });
    }

    private void compareDexBytes(final String a, final byte[] da,
                                 final String b, final byte[] db) {
        bg.execute(new Runnable() {
            public void run() {
                try {
                    DexParser.Result ia = DexParser.parseDexBytes(da);
                    DexParser.Result ib = DexParser.parseDexBytes(db);
                    java.util.Set<String> ca =
                            new java.util.HashSet<String>(ia.classes);
                    java.util.Set<String> cb =
                            new java.util.HashSet<String>(ib.classes);
                    StringBuilder sb = new StringBuilder();
                    sb.append(a).append(": كلاسات ").append(ca.size())
                            .append(" • نصوص ").append(ia.strings.size())
                            .append(" • ").append(humanSize(da.length))
                            .append('\n');
                    sb.append(b).append(": كلاسات ").append(cb.size())
                            .append(" • نصوص ").append(ib.strings.size())
                            .append(" • ").append(humanSize(db.length))
                            .append("\n\n");
                    sb.append(DiffTools.summarizeBytes(da, db)).append("\n\n");
                    sb.append("كلاسات مضافة/محذوفة (+ في ب، - من أ):\n");
                    List<String> diff = DiffTools.setDiff(ca, cb);
                    if (diff.isEmpty()) sb.append("لا فرق في أسماء الكلاسات\n");
                    for (String d : diff) sb.append(d).append('\n');
                    final String text = sb.toString();
                    runOnUiThread(new Runnable() {
                        public void run() {
                            textDialog("مقارنة DEX", text);
                        }
                    });
                } catch (final Exception e) {
                    runOnUiThread(new Runnable() {
                        public void run() { errorDialog("فشلت مقارنة DEX", e); }
                    });
                }
            }
        });
    }

    /** Long-press «قارن مع…»: first pick marks, second pick compares. */
    private void compareWithFlow(final String entry) {
        if (compareFirstEntry == null) {
            compareFirstEntry = entry;
            toast("حُدّد الأول للمقارنة: " + entry
                    + " — اضغط مطولًا على الثاني واختر «قارن مع…»");
            return;
        }
        String first = compareFirstEntry;
        compareFirstEntry = null;
        if (first.equals(entry)) {
            toast("اختر ملفًا مختلفًا للمقارنة");
            return;
        }
        compareTwoEntries(first, entry);
    }

    private void compareClassFlow(final DexIndex.ClassInfo ci) {
        if (compareFirstClass == null) {
            compareFirstClass = ci.name;
            toast("حُدّد الكلاس الأول: " + ci.simpleName()
                    + " — افتح كلاسًا ثانيًا واضغط «قارن Smali»");
            return;
        }
        final String first = compareFirstClass;
        compareFirstClass = null;
        if (first.equals(ci.name)) {
            toast("اختر كلاسًا مختلفًا");
            return;
        }
        if (currentProject == null) return;
        final File apk = new File(currentProject.apkPath);
        bg.execute(new Runnable() {
            public void run() {
                try {
                    String sa = null;
                    String sb = null;
                    for (String name : dexEntries()) {
                        byte[] dex = entryBytes(apk, name);
                        if (sa == null) {
                            try {
                                sa = SmaliTools.disassembleClass(dex, first);
                            } catch (Exception ignored) {}
                        }
                        if (sb == null) {
                            try {
                                sb = SmaliTools.disassembleClass(dex, ci.name);
                            } catch (Exception ignored) {}
                        }
                    }
                    if (sa == null || sb == null) {
                        throw new Exception("تعذّر فك أحد الكلاسين");
                    }
                    final String fa = sa;
                    final String fb = sb;
                    runOnUiThread(new Runnable() {
                        public void run() {
                            showTextDiff("مقارنة Smali", first, fa,
                                    ci.name, fb);
                        }
                    });
                } catch (final Exception e) {
                    runOnUiThread(new Runnable() {
                        public void run() { errorDialog("فشلت المقارنة", e); }
                    });
                }
            }
        });
    }

    // ================= v1.8 recycle bin =================

    private void showRecycleBin() {
        final PendingChanges pc = pending();
        if (pc == null) return;
        LinearLayout col = openEditorScreen("🗑 سلة المحذوفات", filesPane);
        final LinearLayout listCol = new LinearLayout(this);
        listCol.setOrientation(LinearLayout.VERTICAL);
        col.addView(body("التغييرات التي تراجعت عنها أو مسحتها تبقى هنا"
                + " حتى تستعيدها أو تحذفها نهائيًا."));
        col.addView(listCol);
        final Runnable[] renderRef = new Runnable[1];
        renderRef[0] = new Runnable() {
            public void run() {
                listCol.removeAllViews();
                List<PendingChanges.Change> trash = pc.trashList();
                if (trash.isEmpty()) {
                    listCol.addView(body("السلة فارغة."));
                    return;
                }
                for (int i = 0; i < trash.size(); i++) {
                    final int idx = i;
                    LinearLayout r = row();
                    r.setGravity(Gravity.CENTER_VERTICAL);
                    TextView tv = body(trash.get(i).describe());
                    tv.setTextColor(INK);
                    r.addView(tv, new LinearLayout.LayoutParams(0,
                            ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
                    r.addView(smallBtn("استعادة", new View.OnClickListener() {
                        public void onClick(View v) {
                            pc.restoreTrashAt(idx);
                            toast("استُعيد إلى التغييرات المعلقة");
                            renderRef[0].run();
                            refreshPendingBar();
                        }
                    }));
                    r.addView(smallBtn("حذف نهائي", new View.OnClickListener() {
                        public void onClick(View v) {
                            pc.purgeTrashAt(idx);
                            renderRef[0].run();
                        }
                    }));
                    listCol.addView(r);
                }
                listCol.addView(btn("إفراغ السلة نهائيًا", false,
                        new View.OnClickListener() {
                            public void onClick(View v) {
                                new AlertDialog.Builder(MainActivity.this)
                                        .setTitle("إفراغ السلة؟")
                                        .setMessage("حذف نهائي لا رجعة فيه.")
                                        .setPositiveButton("إفراغ",
                                                (d, w) -> {
                                                    pc.clearTrash();
                                                    renderRef[0].run();
                                                })
                                        .setNegativeButton("إلغاء", null)
                                        .show();
                            }
                        }));
            }
        };
        renderRef[0].run();
    }


    // ================= v1.8 SQLite viewer/editor =================

    private void closeOpenDb() {
        if (openDb != null) {
            try { openDb.close(); } catch (Exception ignored) {}
            openDb = null;
        }
        if (pdfRenderer != null) {
            try { pdfRenderer.close(); } catch (Exception ignored) {}
            pdfRenderer = null;
        }
        if (pdfFd != null) {
            try { pdfFd.close(); } catch (Exception ignored) {}
            pdfFd = null;
        }
    }

    private void openSqliteEntry(final String entry, final byte[] data) {
        bg.execute(new Runnable() {
            public void run() {
                try {
                    File tmp = writeCache(entry, data);
                    runOnUiThread(new Runnable() {
                        public void run() {
                            openSqliteFile(tmp, entry, entry);
                        }
                    });
                } catch (final Exception e) {
                    runOnUiThread(new Runnable() {
                        public void run() { errorDialog("فتح قاعدة البيانات", e); }
                    });
                }
            }
        });
    }

    private void openSqliteFile(File file, String title, String entryOrNull) {
        closeOpenDb();
        try {
            openDb = android.database.sqlite.SQLiteDatabase.openDatabase(
                    file.getAbsolutePath(), null,
                    android.database.sqlite.SQLiteDatabase.OPEN_READWRITE);
        } catch (Exception e) {
            try {
                openDb = android.database.sqlite.SQLiteDatabase.openDatabase(
                        file.getAbsolutePath(), null,
                        android.database.sqlite.SQLiteDatabase.OPEN_READONLY);
                toast("فُتحت للقراءة فقط: " + err(e));
            } catch (Exception e2) {
                errorDialog("تعذّر فتح قاعدة البيانات", e2);
                return;
            }
        }
        openDbCacheFile = file;
        openDbEntry = entryOrNull;
        openDbFromApk = entryOrNull != null;
        LinearLayout col = openEditorScreen("🗄 " + title, fileDetailView);
        col.addView(body("قاعدة SQLite — جداول وبنية وصفوف قابلة للتحرير."
                + (openDbFromApk
                        ? " الحفظ يذهب للتغييرات المعلقة ولا يمس الأصلي."
                        : " ملف خارجي: احفظ نسخة بعد التحرير.")));
        final LinearLayout tablesCol = new LinearLayout(this);
        tablesCol.setOrientation(LinearLayout.VERTICAL);
        col.addView(tablesCol);
        renderDbTables(tablesCol);
        // SQL box
        LinearLayout sqlCard = card();
        sqlCard.addView(title("استعلام SQL"));
        final EditText sqlInput = input(
                "SELECT * FROM table LIMIT 20", true, false);
        sqlInput.setLayoutDirection(View.LAYOUT_DIRECTION_LTR);
        sqlInput.setTypeface(Typeface.MONOSPACE);
        sqlCard.addView(sqlInput);
        final CheckBox writeToggle = new CheckBox(this);
        writeToggle.setText("السماح بكتابة SQL (INSERT/UPDATE/DELETE…)");
        writeToggle.setTextColor(INK);
        sqlCard.addView(writeToggle);
        final TextView sqlResult = mono("");
        sqlResult.setTextSize(12);
        sqlResult.setLayoutDirection(View.LAYOUT_DIRECTION_LTR);
        sqlResult.setTextIsSelectable(true);
        sqlCard.addView(btn("تنفيذ", true, new View.OnClickListener() {
            public void onClick(View v) {
                runSqlBox(sqlInput.getText().toString(),
                        writeToggle.isChecked(), sqlResult,
                        new Runnable() {
                            public void run() { renderDbTables(tablesCol); }
                        });
            }
        }));
        sqlCard.addView(sqlResult);
        col.addView(sqlCard);
        if (openDbFromApk) {
            col.addView(btn("حفظ القاعدة في التغييرات المعلقة", true,
                    new View.OnClickListener() {
                        public void onClick(View v) { saveDbToPending(); }
                    }));
        } else {
            col.addView(btn("حفظ نسخة من القاعدة…", true,
                    new View.OnClickListener() {
                        public void onClick(View v) {
                            pendingDbFile = openDbCacheFile;
                            createDocument(REQ_SAVE_DB,
                                    openDbCacheFile.getName(),
                                    "application/octet-stream");
                        }
                    }));
        }
    }

    private void renderDbTables(final LinearLayout tablesCol) {
        tablesCol.removeAllViews();
        if (openDb == null) return;
        try {
            android.database.Cursor c = openDb.rawQuery(
                    "SELECT type, name, sql FROM sqlite_master"
                            + " WHERE name NOT LIKE 'sqlite_%'"
                            + " ORDER BY type, name", null);
            int count = 0;
            while (c.moveToNext()) {
                count++;
                final String type = c.getString(0);
                final String name = c.getString(1);
                final String sql = c.getString(2);
                long rows = -1;
                if ("table".equals(type)) {
                    try {
                        android.database.Cursor rc = openDb.rawQuery(
                                "SELECT COUNT(*) FROM "
                                        + SqlTools.quoteIdent(name), null);
                        if (rc.moveToFirst()) rows = rc.getLong(0);
                        rc.close();
                    } catch (Exception ignored) {}
                }
                TextView tv = listRow(("table".equals(type) ? "🗂 " : "👁 ")
                        + name + "  •  " + type
                        + (rows >= 0 ? "  •  " + rows + " صف" : ""));
                tv.setOnClickListener(new View.OnClickListener() {
                    public void onClick(View v) {
                        openDbTable(name, sql);
                    }
                });
                tablesCol.addView(tv);
            }
            c.close();
            if (count == 0) {
                tablesCol.addView(body("لا جداول في هذه القاعدة."));
            }
        } catch (Exception e) {
            tablesCol.addView(body("فشل قراءة الجداول: " + err(e)));
        }
    }

    private void openDbTable(final String table, final String createSql) {
        if (openDb == null) return;
        LinearLayout col = openEditorScreen("جدول: " + table, editorView);
        if (createSql != null) {
            TextView schema = mono(createSql);
            schema.setTextSize(11);
            schema.setLayoutDirection(View.LAYOUT_DIRECTION_LTR);
            schema.setTextIsSelectable(true);
            col.addView(schema);
        }
        // columns + pk
        final List<String> cols = new ArrayList<String>();
        final List<String> colTypes = new ArrayList<String>();
        String pkCol = null;
        try {
            android.database.Cursor c = openDb.rawQuery(
                    "PRAGMA table_info(" + SqlTools.quoteIdent(table) + ")",
                    null);
            while (c.moveToNext()) {
                cols.add(c.getString(1));
                colTypes.add(c.getString(2));
                if (c.getInt(5) > 0) pkCol = c.getString(1);
            }
            c.close();
        } catch (Exception e) {
            col.addView(body("فشل قراءة البنية: " + err(e)));
            return;
        }
        final String pk = pkCol;
        final EditText search = input("ابحث في الصفوف…", false, false);
        col.addView(search);
        final LinearLayout rowsCol = new LinearLayout(this);
        rowsCol.setOrientation(LinearLayout.VERTICAL);
        col.addView(rowsCol);
        final int[] page = {0};
        final int pageSize = 50;
        final Runnable[] renderRef = new Runnable[1];
        renderRef[0] = new Runnable() {
            public void run() {
                rowsCol.removeAllViews();
                String q = search.getText().toString().trim();
                StringBuilder sql = new StringBuilder("SELECT rowid, * FROM ")
                        .append(SqlTools.quoteIdent(table));
                List<String> args = new ArrayList<String>();
                if (q.length() > 0 && !cols.isEmpty()) {
                    sql.append(" WHERE ");
                    for (int i = 0; i < cols.size(); i++) {
                        if (i > 0) sql.append(" OR ");
                        sql.append("CAST(")
                                .append(SqlTools.quoteIdent(cols.get(i)))
                                .append(" AS TEXT) LIKE ?");
                        args.add("%" + q + "%");
                    }
                }
                sql.append(" LIMIT ").append(pageSize)
                        .append(" OFFSET ").append(page[0] * pageSize);
                try {
                    android.database.Cursor c = openDb.rawQuery(
                            sql.toString(),
                            args.toArray(new String[0]));
                    int shown = 0;
                    while (c.moveToNext()) {
                        shown++;
                        final long rowid = c.getLong(0);
                        final List<String> values =
                                new ArrayList<String>();
                        StringBuilder label = new StringBuilder();
                        label.append("#").append(rowid);
                        for (int i = 0; i < cols.size(); i++) {
                            String val = c.isNull(i + 1) ? null
                                    : c.getString(i + 1);
                            values.add(val);
                            label.append("  •  ").append(cols.get(i))
                                    .append("=")
                                    .append(val == null ? "NULL"
                                            : val.length() > 40
                                                    ? val.substring(0, 40) + "…"
                                                    : val);
                        }
                        TextView tv = listRow(label.toString());
                        tv.setOnClickListener(new View.OnClickListener() {
                            public void onClick(View v) {
                                editDbRow(table, cols, pk, rowid, values,
                                        renderRef[0]);
                            }
                        });
                        rowsCol.addView(tv);
                    }
                    c.close();
                    if (shown == 0) {
                        rowsCol.addView(body("لا صفوف في هذه الصفحة."));
                    }
                    LinearLayout pager = row();
                    pager.addView(btn("‹ السابق", false,
                            new View.OnClickListener() {
                                public void onClick(View v) {
                                    if (page[0] > 0) page[0]--;
                                    renderRef[0].run();
                                }
                            }), weight1());
                    pager.addView(body("صفحة " + (page[0] + 1)));
                    pager.addView(btn("التالي ›", false,
                            new View.OnClickListener() {
                                public void onClick(View v) {
                                    page[0]++;
                                    renderRef[0].run();
                                }
                            }), weight1());
                    rowsCol.addView(pager);
                } catch (Exception e) {
                    rowsCol.addView(body("فشل قراءة الصفوف: " + err(e)));
                }
            }
        };
        search.addTextChangedListener(simpleWatcher(new Runnable() {
            public void run() {
                page[0] = 0;
                renderRef[0].run();
            }
        }));
        LinearLayout actions = row();
        actions.addView(btn("＋ صف جديد", true, new View.OnClickListener() {
            public void onClick(View v) {
                List<String> empty = new ArrayList<String>();
                for (int i = 0; i < cols.size(); i++) empty.add(null);
                editDbRow(table, cols, pk, -1, empty, renderRef[0]);
            }
        }), weight1());
        actions.addView(btn("تصدير CSV", false, new View.OnClickListener() {
            public void onClick(View v) { exportTableCsv(table, cols); }
        }), weight1());
        col.addView(actions);
        renderRef[0].run();
    }

    private void editDbRow(final String table, final List<String> cols,
                           final String pk, final long rowid,
                           final List<String> values,
                           final Runnable after) {
        ScrollView sv = new ScrollView(this);
        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setPadding(dp(16), dp(10), dp(16), dp(10));
        sv.addView(col);
        final List<EditText> inputs = new ArrayList<EditText>();
        for (int i = 0; i < cols.size(); i++) {
            col.addView(body(cols.get(i)
                    + (cols.get(i).equals(pk) ? " (مفتاح)" : "")));
            EditText in = input("NULL إن تُرك فارغًا مع التفعيل أسفل…",
                    false, false);
            in.setText(values.get(i) == null ? "" : values.get(i));
            in.setLayoutDirection(View.LAYOUT_DIRECTION_LTR);
            inputs.add(in);
            col.addView(in);
        }
        final CheckBox emptyAsNull = new CheckBox(this);
        emptyAsNull.setText("الحقول الفارغة = NULL");
        emptyAsNull.setTextColor(INK);
        emptyAsNull.setChecked(true);
        col.addView(emptyAsNull);
        AlertDialog.Builder b = new AlertDialog.Builder(this)
                .setTitle(rowid < 0 ? "صف جديد في " + table
                        : "تحرير صف #" + rowid)
                .setView(sv)
                .setPositiveButton("حفظ", (d, w) -> {
                    try {
                        List<String> vals = new ArrayList<String>();
                        for (EditText in : inputs) {
                            String t = in.getText().toString();
                            vals.add(t.length() == 0
                                    && emptyAsNull.isChecked() ? null : t);
                        }
                        if (rowid < 0) {
                            openDb.execSQL(SqlTools.buildInsert(table, cols),
                                    vals.toArray());
                            toast("أُضيف الصف");
                        } else {
                            for (int i = 0; i < cols.size(); i++) {
                                String old = values.get(i);
                                String neu = vals.get(i);
                                if (old == null ? neu == null
                                        : old.equals(neu)) continue;
                                openDb.execSQL(SqlTools.buildUpdate(
                                                table, cols.get(i),
                                                pk != null ? pk : "rowid",
                                                false),
                                        new Object[]{neu, rowid});
                            }
                            toast("حُفظ الصف");
                        }
                        after.run();
                    } catch (Exception e) {
                        errorDialog("فشل الحفظ", e);
                    }
                })
                .setNegativeButton("إلغاء", null);
        if (rowid >= 0) {
            b.setNeutralButton("حذف الصف", (d, w) -> {
                new AlertDialog.Builder(this)
                        .setTitle("حذف الصف #" + rowid + "؟")
                        .setPositiveButton("حذف", (d2, w2) -> {
                            try {
                                openDb.execSQL(SqlTools.buildDelete(table,
                                                pk != null ? pk : "rowid"),
                                        new Object[]{rowid});
                                toast("حُذف الصف");
                                after.run();
                            } catch (Exception e) {
                                errorDialog("فشل الحذف", e);
                            }
                        })
                        .setNegativeButton("إلغاء", null)
                        .show();
            });
        }
        b.show();
    }

    private void exportTableCsv(final String table,
                                final List<String> cols) {
        bg.execute(new Runnable() {
            public void run() {
                try {
                    List<List<String>> rows =
                            new ArrayList<List<String>>();
                    android.database.Cursor c = openDb.rawQuery(
                            "SELECT * FROM " + SqlTools.quoteIdent(table),
                            null);
                    while (c.moveToNext()) {
                        List<String> row = new ArrayList<String>();
                        for (int i = 0; i < cols.size(); i++) {
                            row.add(c.isNull(i) ? null : c.getString(i));
                        }
                        rows.add(row);
                        if (rows.size() >= 100000) break;
                    }
                    c.close();
                    pendingCsvBytes = SqlTools.toCsv(cols, rows)
                            .getBytes("UTF-8");
                    runOnUiThread(new Runnable() {
                        public void run() {
                            createDocument(REQ_SAVE_CSV,
                                    table + ".csv", "text/csv");
                        }
                    });
                } catch (final Exception e) {
                    runOnUiThread(new Runnable() {
                        public void run() { errorDialog("فشل التصدير", e); }
                    });
                }
            }
        });
    }

    private void runSqlBox(final String sql, boolean allowWrite,
                           final TextView result, final Runnable after) {
        if (openDb == null || sql.trim().length() == 0) return;
        String lowSql = sql.trim().toLowerCase(Locale.US);
        boolean mutatingPragma = lowSql.startsWith("pragma")
                && lowSql.contains("=");
        if ((!SqlTools.isReadOnlySql(sql) || mutatingPragma)
                && !allowWrite) {
            result.setText("استعلام كتابة — فعّل «السماح بكتابة SQL» أولًا.");
            result.setTextColor(AMBER);
            return;
        }
        Runnable exec = new Runnable() {
            public void run() {
                bg.execute(new Runnable() {
                    public void run() {
                        try {
                            if (SqlTools.isReadOnlySql(sql)
                                    && !mutatingPragma) {
                                android.database.Cursor c =
                                        openDb.rawQuery(sql, null);
                                StringBuilder sb = new StringBuilder();
                                for (int i = 0; i < c.getColumnCount(); i++) {
                                    if (i > 0) sb.append(" | ");
                                    sb.append(c.getColumnName(i));
                                }
                                sb.append('\n');
                                int n = 0;
                                while (c.moveToNext() && n < 200) {
                                    n++;
                                    for (int i = 0;
                                         i < c.getColumnCount(); i++) {
                                        if (i > 0) sb.append(" | ");
                                        sb.append(c.isNull(i) ? "NULL"
                                                : c.getString(i));
                                    }
                                    sb.append('\n');
                                }
                                c.close();
                                sb.append("— ").append(n).append(" صف");
                                final String text = sb.toString();
                                runOnUiThread(new Runnable() {
                                    public void run() {
                                        result.setTextColor(INK);
                                        result.setText(text);
                                    }
                                });
                            } else {
                                openDb.execSQL(sql);
                                runOnUiThread(new Runnable() {
                                    public void run() {
                                        result.setTextColor(GREEN);
                                        result.setText("نُفّذ بنجاح.");
                                        after.run();
                                    }
                                });
                            }
                        } catch (final Exception e) {
                            runOnUiThread(new Runnable() {
                                public void run() {
                                    result.setTextColor(RED);
                                    result.setText("خطأ SQL: " + err(e));
                                }
                            });
                        }
                    }
                });
            }
        };
        if (!SqlTools.isReadOnlySql(sql) || mutatingPragma) {
            new AlertDialog.Builder(this)
                    .setTitle("تنفيذ كتابة SQL؟")
                    .setMessage(sql)
                    .setPositiveButton("تنفيذ", (d, w) -> exec.run())
                    .setNegativeButton("إلغاء", null)
                    .show();
        } else {
            exec.run();
        }
    }

    private void saveDbToPending() {
        if (openDb == null || openDbCacheFile == null
                || openDbEntry == null) return;
        final String entry = openDbEntry;
        final File file = openDbCacheFile;
        bg.execute(new Runnable() {
            public void run() {
                try {
                    // checkpoint WAL into main file before reading bytes
                    try {
                        android.database.Cursor c = openDb.rawQuery(
                                "PRAGMA wal_checkpoint(FULL)", null);
                        c.moveToFirst();
                        c.close();
                    } catch (Exception ignored) {}
                    byte[] data = DexParser.readAll(
                            new FileInputStream(file));
                    pending().putReplace(entry, data, false,
                            "تحرير SQLite");
                    runOnUiThread(new Runnable() {
                        public void run() {
                            toast("حُفظت القاعدة في التغييرات المعلقة");
                            refreshPendingBar();
                        }
                    });
                } catch (final Exception e) {
                    runOnUiThread(new Runnable() {
                        public void run() { errorDialog("فشل الحفظ", e); }
                    });
                }
            }
        });
    }

    // ================= v1.8 PDF / SVG / NinePatch / ELF =================

    private void openPdfViewer(final String entry, final byte[] data) {
        LinearLayout col = openEditorScreen("📕 " + entry, fileDetailView);
        try {
            File tmp = writeCache(entry, data);
            closeOpenDb();
            pdfFd = ParcelFileDescriptor.open(tmp,
                    ParcelFileDescriptor.MODE_READ_ONLY);
            pdfRenderer = new PdfRenderer(pdfFd);
        } catch (Exception e) {
            col.addView(body("تعذّر فتح PDF: " + err(e)));
            return;
        }
        final int[] page = {0};
        final float[] zoom = {1f};
        final ImageView iv = new ImageView(this);
        iv.setAdjustViewBounds(true);
        iv.setBackgroundColor(Color.WHITE);
        final TextView label = body("");
        final Runnable render = new Runnable() {
            public void run() {
                if (pdfRenderer == null) return;
                int count = pdfRenderer.getPageCount();
                page[0] = Math.max(0, Math.min(page[0], count - 1));
                PdfRenderer.Page p = pdfRenderer.openPage(page[0]);
                int w = Math.max(200, (int) (p.getWidth() * 2 * zoom[0]));
                int h = Math.max(200, (int) (p.getHeight() * 2 * zoom[0]));
                w = Math.min(w, 2400);
                h = Math.min(h, 3400);
                Bitmap bmp = Bitmap.createBitmap(w, h,
                        Bitmap.Config.ARGB_8888);
                bmp.eraseColor(Color.WHITE);
                p.render(bmp, null, null,
                        PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY);
                p.close();
                iv.setImageBitmap(bmp);
                label.setText("صفحة " + (page[0] + 1) + " من " + count
                        + " • تكبير ×" + zoom[0]);
            }
        };
        LinearLayout bar = row();
        bar.addView(btn("‹ السابق", false, new View.OnClickListener() {
            public void onClick(View v) { page[0]--; render.run(); }
        }), weight1());
        bar.addView(btn("التالي ›", false, new View.OnClickListener() {
            public void onClick(View v) { page[0]++; render.run(); }
        }), weight1());
        bar.addView(btn("＋ تكبير", false, new View.OnClickListener() {
            public void onClick(View v) {
                zoom[0] = Math.min(3f, zoom[0] + 0.5f);
                render.run();
            }
        }), weight1());
        bar.addView(btn("－ تصغير", false, new View.OnClickListener() {
            public void onClick(View v) {
                zoom[0] = Math.max(0.5f, zoom[0] - 0.5f);
                render.run();
            }
        }), weight1());
        col.addView(label);
        col.addView(bar);
        col.addView(iv);
        render.run();
    }

    private void openSvgViewer(final String entry, final byte[] data) {
        LinearLayout col = openEditorScreen("🎨 " + entry, fileDetailView);
        final String svg;
        try {
            svg = new String(data, "UTF-8");
        } catch (Exception e) {
            col.addView(body("تعذّرت قراءة SVG"));
            return;
        }
        final SvgDoc.Doc doc = SvgDoc.parse(svg);
        col.addView(body("عارض SVG أساسي — أشكال ومسارات ونصوص تقريبية."
                + (doc.unsupported.isEmpty() ? ""
                        : "\nعناصر غير مدعومة: " + join(doc.unsupported, "، "))));
        final View canvas = new View(this) {
            @Override
            protected void onDraw(Canvas c) {
                super.onDraw(c);
                c.drawColor(0xFFFFFFFF);
                float vw = doc.viewW > 0 ? doc.viewW : 100;
                float vh = doc.viewH > 0 ? doc.viewH : 100;
                float scale = Math.min(getWidth() / vw, getHeight() / vh);
                Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
                for (SvgDoc.Shape sh : doc.shapes) {
                    drawSvgShape(c, paint, sh, scale);
                }
            }
        };
        canvas.setLayoutParams(new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(380)));
        col.addView(canvas);
        col.addView(btn("تحرير نص SVG", false, new View.OnClickListener() {
            public void onClick(View v) {
                openTextEditor("تحرير " + entry, svg,
                        new TextSave() {
                            public void save(String text) throws Exception {
                                pending().putReplace(entry,
                                        text.getBytes("UTF-8"), false,
                                        "تحرير SVG");
                            }
                        }, editorView);
            }
        }));
    }

    private void drawSvgShape(Canvas c, Paint paint, SvgDoc.Shape sh,
                              float scale) {
        paint.reset();
        paint.setAntiAlias(true);
        if ("text".equals(sh.kind)) {
            paint.setColor(sh.fill != 0 ? sh.fill : Color.BLACK);
            paint.setTextSize(Math.max(8f,
                    (sh.textSize > 0 ? sh.textSize : 14) * scale));
            if (sh.text != null) {
                c.drawText(sh.text, sh.x * scale, sh.y * scale, paint);
            }
            return;
        }
        Path path = new Path();
        if ("rect".equals(sh.kind)) {
            path.addRect(new RectF(sh.x * scale, sh.y * scale,
                    (sh.x + sh.w) * scale, (sh.y + sh.h) * scale),
                    Path.Direction.CW);
        } else if ("circle".equals(sh.kind)) {
            path.addCircle(sh.x * scale, sh.y * scale, sh.r * scale,
                    Path.Direction.CW);
        } else if ("ellipse".equals(sh.kind)) {
            path.addOval(new RectF((sh.x - sh.rx) * scale,
                    (sh.y - sh.ry) * scale, (sh.x + sh.rx) * scale,
                    (sh.y + sh.ry) * scale), Path.Direction.CW);
        } else if (sh.pts != null && sh.pts.length >= 4) {
            path.moveTo(sh.pts[0] * scale, sh.pts[1] * scale);
            for (int i = 2; i + 1 < sh.pts.length; i += 2) {
                path.lineTo(sh.pts[i] * scale, sh.pts[i + 1] * scale);
            }
            if ("polygon".equals(sh.kind) || "path".equals(sh.kind)) {
                path.close();
            }
        } else {
            return;
        }
        if (sh.fill != 0) {
            paint.setStyle(Paint.Style.FILL);
            paint.setColor(sh.fill);
            c.drawPath(path, paint);
        }
        if (sh.stroke != 0) {
            paint.setStyle(Paint.Style.STROKE);
            paint.setColor(sh.stroke);
            paint.setStrokeWidth(Math.max(1f, sh.strokeWidth * scale));
            c.drawPath(path, paint);
        }
        if (sh.fill == 0 && sh.stroke == 0
                && !"line".equals(sh.kind) && !"polyline".equals(sh.kind)) {
            paint.setStyle(Paint.Style.FILL);
            paint.setColor(Color.BLACK);
            c.drawPath(path, paint);
        }
    }

    private void openNinePatchEditor(final String entry,
                                     final byte[] data) {
        LinearLayout col = openEditorScreen("🩹 " + entry, fileDetailView);
        Bitmap orig = BitmapFactory.decodeByteArray(data, 0, data.length);
        if (orig == null) {
            col.addView(body("تعذّرت قراءة الصورة."));
            return;
        }
        final int w = orig.getWidth();
        final int h = orig.getHeight();
        final int[] px = new int[w * h];
        orig.getPixels(px, 0, w, 0, 0, w, h);
        col.addView(body("Nine-patch " + w + "×" + h
                + " — اضغط حواف الصورة لتبديل علامات التمدد (أعلى/يسار)"
                + " والمحتوى (يمين/أسفل). الأسود = علامة."));
        final ImageView iv = new ImageView(this);
        iv.setAdjustViewBounds(true);
        iv.setBackground(rounded(SURFACE2, 12));
        iv.setMinimumHeight(dp(260));
        final Runnable refresh = new Runnable() {
            public void run() {
                Bitmap bmp = Bitmap.createBitmap(px, w, h,
                        Bitmap.Config.ARGB_8888);
                // upscale nearest for visibility
                int scale = Math.max(1, 480 / Math.max(w, h));
                Bitmap big = Bitmap.createScaledBitmap(bmp, w * scale,
                        h * scale, false);
                iv.setImageBitmap(big);
            }
        };
        iv.setOnTouchListener(new View.OnTouchListener() {
            public boolean onTouch(View v, android.view.MotionEvent ev) {
                if (ev.getAction() != android.view.MotionEvent.ACTION_DOWN) {
                    return true;
                }
                float fx = ev.getX() / Math.max(1, v.getWidth());
                float fy = ev.getY() / Math.max(1, v.getHeight());
                int ix = Math.min(w - 1, Math.max(0, (int) (fx * w)));
                int iy = Math.min(h - 1, Math.max(0, (int) (fy * h)));
                // nearest edge decides guide
                float dTop = fy, dBottom = 1 - fy, dLeft = fx,
                        dRight = 1 - fx;
                float min = Math.min(Math.min(dTop, dBottom),
                        Math.min(dLeft, dRight));
                // guide indices exclude corners: index = pixel - 1
                if (min == dTop && ix > 0 && ix < w - 1) {
                    boolean on = NinePatch.topGuides(px, w, h)[ix - 1];
                    NinePatch.setGuide(px, w, h, "top", ix - 1, !on);
                } else if (min == dBottom && ix > 0 && ix < w - 1) {
                    boolean on = NinePatch.bottomGuides(px, w, h)[ix - 1];
                    NinePatch.setGuide(px, w, h, "bottom", ix - 1, !on);
                } else if (min == dLeft && iy > 0 && iy < h - 1) {
                    boolean on = NinePatch.leftGuides(px, w, h)[iy - 1];
                    NinePatch.setGuide(px, w, h, "left", iy - 1, !on);
                } else if (iy > 0 && iy < h - 1) {
                    boolean on = NinePatch.rightGuides(px, w, h)[iy - 1];
                    NinePatch.setGuide(px, w, h, "right", iy - 1, !on);
                }
                editorDirty = true;
                refresh.run();
                return true;
            }
        });
        col.addView(iv);
        final TextView ranges = body("");
        final Runnable showRanges = new Runnable() {
            public void run() {
                ranges.setText("تمدد أفقي: "
                        + rangesText(NinePatch.stretchRanges(
                                NinePatch.topGuides(px, w, h)))
                        + "\nتمدد عمودي: "
                        + rangesText(NinePatch.stretchRanges(
                                NinePatch.leftGuides(px, w, h))));
            }
        };
        col.addView(ranges);
        // stretched previews at multiple sizes
        LinearLayout previews = row();
        for (final int pw : new int[]{120, 220, 320}) {
            final ImageView pv = new ImageView(this);
            pv.setLayoutParams(new LinearLayout.LayoutParams(dp(pw / 2),
                    dp(70)));
            pv.setScaleType(ImageView.ScaleType.FIT_XY);
            pv.setBackground(rounded(SURFACE2, 8));
            previews.addView(pv);
            // set after refresh below via tag
            pv.setTag(pw);
        }
        col.addView(body("معاينة ممدودة بأحجام مختلفة (تقريبية):"));
        col.addView(previews);
        final Runnable refreshAll = new Runnable() {
            public void run() {
                refresh.run();
                showRanges.run();
                Bitmap bmp = Bitmap.createBitmap(px, w, h,
                        Bitmap.Config.ARGB_8888);
                for (int i = 0; i < previews.getChildCount(); i++) {
                    ((ImageView) previews.getChildAt(i)).setImageBitmap(bmp);
                }
            }
        };
        // rewire touch to refreshAll
        col.addView(btn("حفظ العلامات في التغييرات المعلقة", true,
                new View.OnClickListener() {
                    public void onClick(View v) {
                        Bitmap bmp = Bitmap.createBitmap(px, w, h,
                                Bitmap.Config.ARGB_8888);
                        java.io.ByteArrayOutputStream out =
                                new java.io.ByteArrayOutputStream();
                        bmp.compress(Bitmap.CompressFormat.PNG, 100, out);
                        pending().putReplace(entry, out.toByteArray(),
                                false, "تحرير Nine-patch");
                        editorDirty = false;
                        toast("حُفظ في التغييرات المعلقة");
                        refreshPendingBar();
                    }
                }));
        refreshAll.run();
        // periodic sync of previews after touches
        iv.postDelayed(new Runnable() {
            public void run() {
                refreshAll.run();
                iv.postDelayed(this, 800);
            }
        }, 800);
    }

    private String rangesText(List<int[]> ranges) {
        if (ranges.isEmpty()) return "لا علامات";
        StringBuilder sb = new StringBuilder();
        for (int[] r : ranges) {
            if (sb.length() > 0) sb.append("، ");
            sb.append(r[0] + 1).append("–").append(r[1]);
        }
        return sb.toString();
    }

    private void openElfViewer(final String entry, final byte[] data) {
        LinearLayout col = openEditorScreen("🧩 " + entry, fileDetailView);
        final ElfTools.Elf elf;
        try {
            elf = ElfTools.parse(data);
        } catch (Exception e) {
            col.addView(body("ليس ملف ELF صالحًا: " + err(e)));
            addHexSection(col, entry, data);
            return;
        }
        col.addView(body(elf.describeArabic()
                + "\nمفكك ARM64 أساسي للفحص فقط — لا باتش ولا تجاوز حماية."));
        final EditText search = input("ابحث في الأقسام/الرموز/النصوص…",
                false, false);
        col.addView(search);
        final LinearLayout listCol = new LinearLayout(this);
        listCol.setOrientation(LinearLayout.VERTICAL);
        col.addView(listCol);
        final Runnable render = new Runnable() {
            public void run() {
                listCol.removeAllViews();
                String q = search.getText().toString().trim()
                        .toLowerCase(Locale.US);
                listCol.addView(sectionLabel("الأقسام ("
                        + elf.sections.size() + ")"));
                for (final ElfTools.Section s : elf.sections) {
                    if (q.length() > 0
                            && !s.name.toLowerCase(Locale.US).contains(q)) {
                        continue;
                    }
                    TextView tv = listRow(s.name + "  •  "
                            + humanSize(s.size) + "  •  إزاحة 0x"
                            + Long.toHexString(s.offset));
                    tv.setOnClickListener(new View.OnClickListener() {
                        public void onClick(View v) {
                            openElfSection(entry, data, elf, s);
                        }
                    });
                    listCol.addView(tv);
                }
                listCol.addView(sectionLabel("الرموز ("
                        + elf.symbols.size() + ")"));
                int shown = 0;
                for (ElfTools.Symbol sym : elf.symbols) {
                    if (q.length() > 0
                            && !sym.name.toLowerCase(Locale.US).contains(q)) {
                        continue;
                    }
                    if (shown++ >= 300) break;
                    listCol.addView(listRow(sym.name + "  •  0x"
                            + Long.toHexString(sym.value)
                            + "  •  " + humanSize(sym.size)));
                }
                listCol.addView(sectionLabel("نصوص ("
                        + elf.strings.size() + ")"));
                shown = 0;
                for (String str : elf.strings) {
                    if (q.length() > 0
                            && !str.toLowerCase(Locale.US).contains(q)) {
                        continue;
                    }
                    if (shown++ >= 200) break;
                    listCol.addView(listRow(str));
                }
            }
        };
        search.addTextChangedListener(simpleWatcher(render));
        render.run();
    }

    private void openElfSection(final String entry, final byte[] data,
                                final ElfTools.Elf elf,
                                final ElfTools.Section s) {
        LinearLayout col = openEditorScreen("قسم " + s.name, editorView);
        col.addView(body("إزاحة 0x" + Long.toHexString(s.offset)
                + " • حجم " + humanSize(s.size)
                + " • عنوان 0x" + Long.toHexString(s.addr)));
        boolean code = s.name.equals(".text")
                || (s.flags & 0x4) != 0;
        if (code && elf.machine == 183) {
            col.addView(body("تفكيك ARM64 أساسي (أول 500 تعليمة):"));
            final EditText gotoInput = input("قفز لإزاحة داخل القسم (عشري)…",
                    false, false);
            gotoInput.setInputType(InputType.TYPE_CLASS_NUMBER);
            col.addView(gotoInput);
            final TextView dis = mono("");
            dis.setTextSize(11);
            dis.setLayoutDirection(View.LAYOUT_DIRECTION_LTR);
            dis.setTextIsSelectable(true);
            col.addView(btn("تفكيك من الإزاحة", true,
                    new View.OnClickListener() {
                        public void onClick(View v) {
                            int off = 0;
                            try {
                                off = Integer.parseInt(
                                        gotoInput.getText().toString()
                                                .trim());
                            } catch (Exception ignored) {}
                            List<String> lines = ElfTools.disasmRange(
                                    data, (int) s.offset + off, 500,
                                    s.addr + off);
                            dis.setText(join(lines, "\n"));
                        }
                    }));
            col.addView(dis);
            List<String> lines = ElfTools.disasmRange(data,
                    (int) s.offset, 500, s.addr);
            dis.setText(join(lines, "\n"));
        } else if (code) {
            col.addView(body("قسم كود لمعمارية "
                    + ElfTools.machineName(elf.machine)
                    + " — التفكيك الأساسي عندنا ARM64 فقط."));
        }
        int len = (int) Math.min(s.size, 16384);
        if (s.offset + len <= data.length && len > 0) {
            byte[] slice = new byte[len];
            System.arraycopy(data, (int) s.offset, slice, 0, len);
            TextView hex = mono(SearchTools.hexDump(slice, 16384));
            hex.setTextSize(11);
            hex.setLayoutDirection(View.LAYOUT_DIRECTION_LTR);
            col.addView(hex);
        }
    }


    // ================= v1.8 installed apps =================

    private LinearLayout installedCol;
    private EditText installedSearch;
    private TextView installedStatus;
    private LinearLayout installedFilterRow;
    private List<InstalledApps.AppInfo> installedApps =
            new ArrayList<InstalledApps.AppInfo>();
    private boolean installedLoaded = false;
    private int installedFilter = InstalledApps.FILTER_ALL;
    private int installedSort = InstalledApps.SORT_NAME;
    private final java.util.Set<String> installedSelected =
            new java.util.LinkedHashSet<String>();

    private View buildInstalledAppsPage() {
        LinearLayout col = pageColumn();
        LinearLayout head = card();
        head.addView(title("تطبيقات الجهاز"));
        head.addView(body(InstalledApps.visibilityNote(
                Build.VERSION.SDK_INT, 0).replace("(0)", "")));
        LinearLayout row = row();
        row.addView(btn("اختر APK يدويًا", false,
                new View.OnClickListener() {
                    public void onClick(View v) {
                        pickFile(REQ_PICK_APK, "*/*");
                    }
                }), weight1());
        row.addView(btn("تحديث القائمة", false,
                new View.OnClickListener() {
                    public void onClick(View v) {
                        installedLoaded = false;
                        loadInstalledApps();
                    }
                }), weight1());
        head.addView(row);
        installedSearch = input("ابحث باسم التطبيق أو الحزمة…", false, false);
        installedSearch.addTextChangedListener(simpleWatcher(new Runnable() {
            public void run() {
                ui.removeCallbacks(installedSearchRun);
                ui.postDelayed(installedSearchRun, 180);
            }
        }));
        head.addView(installedSearch);
        HorizontalScrollView fScroll = new HorizontalScrollView(this);
        installedFilterRow = new LinearLayout(this);
        installedFilterRow.setOrientation(LinearLayout.HORIZONTAL);
        fScroll.addView(installedFilterRow);
        head.addView(fScroll);
        LinearLayout sortRow = row();
        sortRow.addView(smallBtn("فرز: الاسم", new View.OnClickListener() {
            public void onClick(View v) {
                installedSort = (installedSort + 1)
                        % InstalledApps.SORT_NAMES.length;
                ((Button) v).setText("فرز: "
                        + InstalledApps.SORT_NAMES[installedSort]);
                installedShown = PerfCache.PAGE_SIZE;
                renderInstalledApps();
            }
        }));
        sortRow.addView(smallBtn("استخراج المحدد", new View.OnClickListener() {
            public void onClick(View v) { extractSelectedInstalled(); }
        }));
        sortRow.addView(smallBtn("مشاركة المحدد", new View.OnClickListener() {
            public void onClick(View v) { shareSelectedInstalled(); }
        }));
        head.addView(sortRow);
        installedStatus = body("جارٍ قراءة التطبيقات…");
        head.addView(installedStatus);
        col.addView(head);
        installedCol = new LinearLayout(this);
        installedCol.setOrientation(LinearLayout.VERTICAL);
        col.addView(installedCol);
        return scroll(col);
    }

    private void loadInstalledApps() {
        if (installedLoaded && !PerfCache.shouldRescan(installedLoadedAt,
                System.currentTimeMillis(), PerfCache.INSTALLED_TTL_MS)) {
            if (installedCol != null
                    && installedCol.getChildCount() == 0) {
                renderInstalledApps();
            }
            return; // cached list + views kept; no rescan/rebuild
        }
        installedStatus.setText("جارٍ قراءة التطبيقات المثبتة…");
        bg.execute(new Runnable() {
            public void run() {
                final List<InstalledApps.AppInfo> out =
                        new ArrayList<InstalledApps.AppInfo>();
                try {
                    PackageManager pm = getPackageManager();
                    List<PackageInfo> pkgs = pm.getInstalledPackages(0);
                    for (PackageInfo pi : pkgs) {
                        if (pi.applicationInfo == null) continue;
                        InstalledApps.AppInfo a =
                                new InstalledApps.AppInfo();
                        a.pkg = pi.packageName;
                        CharSequence label = pm.getApplicationLabel(
                                pi.applicationInfo);
                        a.label = label != null ? label.toString() : a.pkg;
                        a.versionName = pi.versionName != null
                                ? pi.versionName : "";
                        a.versionCode = Build.VERSION.SDK_INT >= 28
                                ? pi.getLongVersionCode() : pi.versionCode;
                        a.firstInstall = pi.firstInstallTime;
                        a.lastUpdate = pi.lastUpdateTime;
                        a.system = (pi.applicationInfo.flags
                                & android.content.pm.ApplicationInfo
                                        .FLAG_SYSTEM) != 0;
                        a.sourceDir = pi.applicationInfo.sourceDir;
                        long size = 0;
                        if (a.sourceDir != null) {
                            size += new File(a.sourceDir).length();
                        }
                        if (pi.applicationInfo.splitSourceDirs != null) {
                            for (String sp
                                    : pi.applicationInfo.splitSourceDirs) {
                                a.splitDirs.add(sp);
                                size += new File(sp).length();
                            }
                        }
                        a.sizeBytes = size;
                        out.add(a);
                    }
                } catch (Exception ignored) {}
                runOnUiThread(new Runnable() {
                    public void run() {
                        installedApps = out;
                        installedLoaded = true;
                        installedLoadedAt = System.currentTimeMillis();
                        installedShown = PerfCache.PAGE_SIZE;
                        renderInstalledApps();
                    }
                });
            }
        });
    }

    private void renderInstalledFilters() {
        if (installedFilterRow == null) return;
        installedFilterRow.removeAllViews();
        for (int i = 0; i < InstalledApps.FILTER_NAMES.length; i++) {
            final int f = i;
            Button chip = new Button(this);
            chip.setText(InstalledApps.FILTER_NAMES[i]);
            chip.setTextSize(13);
            chip.setAllCaps(false);
            chip.setSingleLine(true);
            chip.setMinHeight(dp(40));
            chip.setPadding(dp(14), dp(6), dp(14), dp(6));
            boolean active = installedFilter == f;
            chip.setBackground(rounded(active ? BLUE : SURFACE2, 16));
            chip.setTextColor(active ? Color.WHITE : INK);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT);
            lp.setMargins(dp(3), dp(4), dp(3), dp(4));
            chip.setLayoutParams(lp);
            chip.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) {
                    installedFilter = f;
                    installedShown = PerfCache.PAGE_SIZE;
                    renderInstalledApps();
                }
            });
            installedFilterRow.addView(chip);
        }
    }

    private void renderInstalledApps() {
        if (installedCol == null) return;
        renderInstalledFilters();
        installedCol.removeAllViews();
        String q = installedSearch != null
                ? installedSearch.getText().toString() : "";
        List<InstalledApps.AppInfo> list = InstalledApps.filterSort(
                installedApps, q, installedFilter, installedSort,
                System.currentTimeMillis());
        long selSize = 0;
        for (InstalledApps.AppInfo a : installedApps) {
            if (installedSelected.contains(a.pkg)) selSize += a.sizeBytes;
        }
        installedStatus.setText("التطبيقات: " + list.size()
                + " من " + installedApps.size()
                + (installedSelected.isEmpty() ? ""
                        : " • محدد: " + installedSelected.size()
                                + " (" + humanSize(selSize) + ")")
                + "\nاضغط تطبيقًا لخياراته، واضغط مطولًا للتحديد المتعدد.");
        SimpleDateFormat df = new SimpleDateFormat("yyyy-MM-dd",
                Locale.US);
        List<InstalledApps.AppInfo> window =
                PerfCache.page(list, installedShown);
        for (final InstalledApps.AppInfo a : window) {
            LinearLayout r = new LinearLayout(this);
            r.setOrientation(LinearLayout.HORIZONTAL);
            r.setGravity(Gravity.CENTER_VERTICAL);
            r.setBackground(rounded(installedSelected.contains(a.pkg)
                    ? 0xFF123A5F : SURFACE, 10));
            r.setPadding(dp(10), dp(8), dp(10), dp(8));
            LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT);
            rlp.setMargins(0, dp(3), 0, dp(3));
            r.setLayoutParams(rlp);
            ImageView iv = new ImageView(this);
            iv.setLayoutParams(new LinearLayout.LayoutParams(dp(42), dp(42)));
            iv.setBackground(rounded(SURFACE2, 10));
            loadIconAsync(iv, "app:" + a.pkg, new IconLoader() {
                public Drawable load() {
                    try {
                        return getPackageManager()
                                .getApplicationIcon(a.pkg);
                    } catch (Exception e) {
                        return null;
                    }
                }
            });
            r.addView(iv);
            TextView tv = new TextView(this);
            tv.setText(a.label + "\n" + a.pkg
                    + "\nإصدار " + a.versionName + " (" + a.versionCode + ")"
                    + " • " + humanSize(a.sizeBytes)
                    + " • " + InstalledApps.badge(a)
                    + "\nثُبّت " + df.format(new Date(a.firstInstall))
                    + " • حُدّث " + df.format(new Date(a.lastUpdate)));
            tv.setTextSize(13);
            tv.setTextColor(INK);
            tv.setPadding(dp(10), 0, dp(6), 0);
            r.addView(tv, new LinearLayout.LayoutParams(0,
                    ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
            r.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) {
                    if (!installedSelected.isEmpty()) {
                        toggleInstalledSelected(a);
                    } else {
                        installedAppMenu(a);
                    }
                }
            });
            r.setOnLongClickListener(new View.OnLongClickListener() {
                public boolean onLongClick(View v) {
                    toggleInstalledSelected(a);
                    return true;
                }
            });
            installedCol.addView(r);
        }
        if (PerfCache.hasMore(list.size(), window.size())) {
            installedCol.addView(btn("عرض المزيد ("
                    + (list.size() - window.size()) + " متبقٍ)", false,
                    new View.OnClickListener() {
                        public void onClick(View v) {
                            installedShown += PerfCache.PAGE_SIZE;
                            renderInstalledApps();
                        }
                    }));
        }
        if (list.isEmpty()) {
            installedCol.addView(body("لا تطبيقات مطابقة. جرّب فلترًا آخر"
                    + " أو «اختر APK يدويًا»."));
        }
    }

    private void toggleInstalledSelected(InstalledApps.AppInfo a) {
        if (installedSelected.contains(a.pkg)) {
            installedSelected.remove(a.pkg);
        } else {
            installedSelected.add(a.pkg);
        }
        renderInstalledApps();
    }

    private List<InstalledApps.AppInfo> selectedInstalledApps() {
        List<InstalledApps.AppInfo> out =
                new ArrayList<InstalledApps.AppInfo>();
        for (InstalledApps.AppInfo a : installedApps) {
            if (installedSelected.contains(a.pkg)) out.add(a);
        }
        return out;
    }

    private void installedAppMenu(final InstalledApps.AppInfo a) {
        final String[] items = {
                "فتح كمشروع (كل الأدوات)",
                "استخراج APK" + (a.isSplit() ? " + التقسيمات ZIP" : ""),
                "مشاركة APK",
                "معلومات التطبيق",
                "🔍 فحص شامل أوفلاين",
                "مقارنة مع مشروع",
                "تشغيل التطبيق",
                "إعدادات التطبيق",
                "إلغاء التثبيت",
                "نسخ اسم الحزمة",
                "💬 اسأل عن هذا التطبيق"};
        new AlertDialog.Builder(this)
                .setTitle(a.label + " — " + a.pkg)
                .setItems(items, (dialog, which) -> {
                    switch (which) {
                        case 0: openInstalledAsProject(a); break;
                        case 1: extractInstalled(a); break;
                        case 2: shareInstalled(a); break;
                        case 3: installedAppInfo(a); break;
                        case 4: auditInstalled(a); break;
                        case 5: compareInstalledWithProject(a); break;
                        case 6: launchInstalled(a); break;
                        case 7: {
                            Intent i = new Intent(
                                    android.provider.Settings
                                            .ACTION_APPLICATION_DETAILS_SETTINGS,
                                    Uri.parse("package:" + a.pkg));
                            try { startActivity(i); }
                            catch (Exception e) { toast(err(e)); }
                            break;
                        }
                        case 8: {
                            new AlertDialog.Builder(this)
                                    .setTitle("إلغاء تثبيت " + a.label + "؟")
                                    .setMessage("سيفتح تأكيد النظام."
                                            + " بيانات التطبيق ستحذف.")
                                    .setPositiveButton("إلغاء التثبيت",
                                            (d, w) -> {
                                                Intent i = new Intent(
                                                        Intent.ACTION_DELETE,
                                                        Uri.parse("package:"
                                                                + a.pkg));
                                                try { startActivity(i); }
                                                catch (Exception e) {
                                                    toast(err(e));
                                                }
                                            })
                                    .setNegativeButton("تراجع", null)
                                    .show();
                            break;
                        }
                        case 9:
                            copyText(a.pkg);
                            toast("نُسخ اسم الحزمة");
                            break;
                        case 10:
                            showPage(NavLayout.PAGE_PROJECTS);
                            newIdeasChat();
                            addChip("تطبيق: " + a.label,
                                    installedContext(a));
                            if (draftInput != null) {
                                draftInput.setText("حدثني عن هذا التطبيق"
                                        + " وكيف أفحصه وأعدّله: " + a.pkg);
                            }
                            break;
                    }
                })
                .show();
    }

    private String installedContext(InstalledApps.AppInfo a) {
        return "تطبيق مثبت: " + a.label + "\nالحزمة: " + a.pkg
                + "\nالإصدار: " + a.versionName + " (" + a.versionCode + ")"
                + "\nالحجم: " + humanSize(a.sizeBytes)
                + "\nالنوع: " + InstalledApps.badge(a)
                + (a.isSplit()
                        ? "\nملفات مقسمة: " + (a.splitCount() + 1)
                                + " (المشروع يفتح الأساسي)"
                        : "");
    }

    private void openInstalledAsProject(final InstalledApps.AppInfo a) {
        if (a.sourceDir == null) {
            toast("لا مسار APK لهذا التطبيق");
            return;
        }
        if (a.isSplit()) {
            toast("تطبيق مقسّم: المشروع يفتح APK الأساسي،"
                    + " والاستخراج يشمل كل التقسيمات");
        }
        showPage(NavLayout.PAGE_PROJECTS);
        importProject(new File(a.sourceDir),
                a.label + "-" + a.versionName + ".apk");
    }

    private File bundleInstalled(InstalledApps.AppInfo a) throws Exception {
        if (!a.isSplit()) return new File(a.sourceDir);
        File out = new File(getCacheDir(),
                InstalledApps.bundleName(a));
        java.util.zip.ZipOutputStream zos =
                new java.util.zip.ZipOutputStream(
                        new FileOutputStream(out));
        addFileToZip(zos, new File(a.sourceDir), "base.apk");
        for (int i = 0; i < a.splitDirs.size(); i++) {
            addFileToZip(zos, new File(a.splitDirs.get(i)),
                    InstalledApps.splitEntryName(a.splitDirs.get(i), i));
        }
        zos.close();
        return out;
    }

    private void addFileToZip(java.util.zip.ZipOutputStream zos,
                              File f, String name) throws Exception {
        zos.putNextEntry(new java.util.zip.ZipEntry(name));
        InputStream in = new FileInputStream(f);
        byte[] buf = new byte[65536];
        int n;
        while ((n = in.read(buf)) > 0) zos.write(buf, 0, n);
        in.close();
        zos.closeEntry();
    }

    private File pendingExtractFile;
    private String pendingExtractName;

    private void extractInstalled(final InstalledApps.AppInfo a) {
        bg.execute(new Runnable() {
            public void run() {
                try {
                    pendingExtractFile = bundleInstalled(a);
                    pendingExtractName = InstalledApps.bundleName(a);
                    runOnUiThread(new Runnable() {
                        public void run() {
                            createDocument(REQ_SAVE_DB,
                                    pendingExtractName,
                                    "application/octet-stream");
                        }
                    });
                } catch (final Exception e) {
                    runOnUiThread(new Runnable() {
                        public void run() { errorDialog("فشل الاستخراج", e); }
                    });
                }
            }
        });
    }

    private void extractSelectedInstalled() {
        final List<InstalledApps.AppInfo> sel = selectedInstalledApps();
        if (sel.isEmpty()) {
            toast("حدّد تطبيقات بالضغط المطول أولًا");
            return;
        }
        bg.execute(new Runnable() {
            public void run() {
                try {
                    File out = new File(getCacheDir(),
                            "installed-apps-" + sel.size() + ".zip");
                    java.util.zip.ZipOutputStream zos =
                            new java.util.zip.ZipOutputStream(
                                    new FileOutputStream(out));
                    for (InstalledApps.AppInfo a : sel) {
                        File bundle = bundleInstalled(a);
                        addFileToZip(zos, bundle,
                                InstalledApps.bundleName(a));
                    }
                    zos.close();
                    pendingExtractFile = out;
                    pendingExtractName = out.getName();
                    runOnUiThread(new Runnable() {
                        public void run() {
                            createDocument(REQ_SAVE_DB,
                                    pendingExtractName, "application/zip");
                        }
                    });
                } catch (final Exception e) {
                    runOnUiThread(new Runnable() {
                        public void run() { errorDialog("فشل الاستخراج", e); }
                    });
                }
            }
        });
    }

    private void shareInstalled(final InstalledApps.AppInfo a) {
        bg.execute(new Runnable() {
            public void run() {
                try {
                    File bundle = bundleInstalled(a);
                    // copy into cache with shareable name
                    File share = new File(getCacheDir(),
                            InstalledApps.bundleName(a));
                    if (!share.getAbsolutePath().equals(
                            bundle.getAbsolutePath())) {
                        copyFile(bundle, share);
                    }
                    final Uri uri = androidxFileUri(share);
                    runOnUiThread(new Runnable() {
                        public void run() {
                            Intent i = new Intent(Intent.ACTION_SEND);
                            i.setType("application/octet-stream");
                            i.putExtra(Intent.EXTRA_STREAM, uri);
                            i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
                            try {
                                startActivity(Intent.createChooser(i,
                                        "مشاركة " + a.label));
                            } catch (Exception e) {
                                toast("تعذّرت المشاركة: " + err(e));
                            }
                        }
                    });
                } catch (final Exception e) {
                    runOnUiThread(new Runnable() {
                        public void run() { errorDialog("فشلت المشاركة", e); }
                    });
                }
            }
        });
    }

    private void shareSelectedInstalled() {
        List<InstalledApps.AppInfo> sel = selectedInstalledApps();
        if (sel.isEmpty()) {
            toast("حدّد تطبيقات بالضغط المطول أولًا");
            return;
        }
        if (sel.size() == 1) {
            shareInstalled(sel.get(0));
            return;
        }
        // multiple: bundle zip then share
        extractSelectedInstalled();
        toast("جهّزت حزمة ZIP — احفظها ثم شاركها من مدير ملفاتك");
    }

    /** content:// uri via our own ShareProvider (cache files only). */
    private Uri androidxFileUri(File f) {
        return new Uri.Builder()
                .scheme("content")
                .authority("com.defha.apklab.share")
                .appendPath(f.getName())
                .build();
    }


    private void launchInstalled(InstalledApps.AppInfo a) {
        Intent i = getPackageManager()
                .getLaunchIntentForPackage(a.pkg);
        if (i == null) {
            toast("لا نشاط تشغيل لهذا التطبيق");
            return;
        }
        try { startActivity(i); } catch (Exception e) { toast(err(e)); }
    }

    private void installedAppInfo(final InstalledApps.AppInfo a) {
        bg.execute(new Runnable() {
            public void run() {
                String text;
                try {
                    text = buildReport(new File(a.sourceDir),
                            a.label + ".apk");
                } catch (Exception e) {
                    text = installedContext(a) + "\nفشل التقرير: " + err(e);
                }
                // data/cache sizes if available (own stats need usage
                // access; StorageStatsManager works for own app only
                // without permission, so report APK size honestly)
                final String out = text + "\n\nحجم APK الكلي (مع التقسيمات): "
                        + humanSize(a.sizeBytes)
                        + "\nحجم البيانات/الكاش: يحتاج صلاحية إحصاءات"
                        + " الاستخدام — راجع إعدادات التطبيق.";
                runOnUiThread(new Runnable() {
                    public void run() {
                        textDialog("معلومات " + a.label, out);
                    }
                });
            }
        });
    }

    private void auditInstalled(final InstalledApps.AppInfo a) {
        bg.execute(new Runnable() {
            public void run() {
                try {
                    File apk = new File(a.sourceDir);
                    byte[] manifest = ZipTools.readEntry(apk,
                            "AndroidManifest.xml");
                    List<ZipTools.EntryInfo> list = ZipTools.list(apk);
                    List<Audit.EntrySize> sizes =
                            new ArrayList<Audit.EntrySize>();
                    for (ZipTools.EntryInfo e : list) {
                        sizes.add(new Audit.EntrySize(e.name, e.size));
                    }
                    DexParser.Result dex = DexParser.parseApk(apk);
                    List<Audit.Finding> findings = Audit.audit(manifest,
                            sizes, dex.classes.size(), "", 2026);
                    final String report = Audit.reportArabic(a.label,
                            findings);
                    runOnUiThread(new Runnable() {
                        public void run() {
                            textDialog("فحص " + a.label, report);
                        }
                    });
                } catch (final Exception e) {
                    runOnUiThread(new Runnable() {
                        public void run() { errorDialog("فشل الفحص", e); }
                    });
                }
            }
        });
    }

    private void compareInstalledWithProject(
            final InstalledApps.AppInfo a) {
        final List<ProjectDb.Project> projects = db.listProjects();
        if (projects.isEmpty()) {
            toast("لا مشاريع بعد — افتح تطبيقًا كمشروع أولًا");
            return;
        }
        String[] names = new String[projects.size()];
        for (int i = 0; i < projects.size(); i++) {
            names[i] = projects.get(i).label + " — "
                    + projects.get(i).packageName;
        }
        new AlertDialog.Builder(this)
                .setTitle("قارن " + a.label + " مع مشروع")
                .setItems(names, (d, which) -> {
                    final ProjectDb.Project p = projects.get(which);
                    bg.execute(new Runnable() {
                        public void run() {
                            try {
                                final String text = ApkCompare.compare(
                                        new File(a.sourceDir),
                                        new File(p.apkPath));
                                runOnUiThread(new Runnable() {
                                    public void run() {
                                        textDialog("مقارنة", text);
                                    }
                                });
                            } catch (final Exception e) {
                                runOnUiThread(new Runnable() {
                                    public void run() {
                                        errorDialog("فشلت المقارنة", e);
                                    }
                                });
                            }
                        }
                    });
                })
                .show();
    }



    // ================= v1.8 dashboard / color / theme / activity / web =================

    private LinearLayout dashboardRecentCol;
    private TextView dashboardStatus;
    private float fontScale = 1.0f;

    private View dashCard(final String id, String icon, String label,
                          String sub) {
        LinearLayout c = new LinearLayout(this);
        c.setOrientation(LinearLayout.VERTICAL);
        c.setBackground(rounded(SURFACE, 18));
        c.setPadding(dp(16), dp(16), dp(16), dp(16));
        c.setMinimumHeight(dp(96));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        lp.setMargins(dp(4), dp(4), dp(4), dp(4));
        c.setLayoutParams(lp);
        TextView ic = new TextView(this);
        ic.setText(icon);
        ic.setTextSize(26 * fontScale);
        c.addView(ic);
        TextView t = new TextView(this);
        t.setText(label);
        t.setTextSize(16 * fontScale);
        t.setTypeface(Typeface.DEFAULT_BOLD);
        t.setTextColor(INK);
        t.setSingleLine(true);
        t.setEllipsize(android.text.TextUtils.TruncateAt.END);
        c.addView(t);
        TextView s2 = body(sub);
        s2.setSingleLine(true);
        s2.setEllipsize(android.text.TextUtils.TruncateAt.END);
        c.addView(s2);
        c.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { dashboardRoute(id); }
        });
        return c;
    }

    private void dashboardRoute(String id) {
        if ("apk".equals(id)) {
            pickFile(REQ_PICK_APK, "*/*");
        } else if ("device".equals(id) || "installed".equals(id)) {
            showPage(NavLayout.PAGE_DEVICE);
        } else if ("projects".equals(id)) {
            showPage(NavLayout.PAGE_PROJECTS);
        } else if ("ideas".equals(id)) {
            newIdeasChat();
        } else if ("tools".equals(id)) {
            showPage(NavLayout.PAGE_TOOLS);
        } else if ("signing".equals(id)) {
            showPage(NavLayout.PAGE_SIGNING);
        } else if ("settings".equals(id)) {
            showSettingsList();
            showPage(NavLayout.PAGE_SETTINGS);
        } else if ("activity".equals(id)) {
            showPage(NavLayout.PAGE_PROJECTS);
            openCurrentActivity();
        } else if ("web".equals(id)) {
            showPage(NavLayout.PAGE_PROJECTS);
            openWebTool();
        } else if ("color".equals(id)) {
            openColorConverter(0xFF0A84FF, null);
        } else if ("recipes".equals(id)) {
            openRecipes();
        } else if ("providers".equals(id)) {
            openSettingsCategory("providers");
        } else if ("offline".equals(id)) {
            openSettingsCategory("offline");
        } else if ("appearance".equals(id)) {
            openSettingsCategory("appearance");
        } else if ("about".equals(id)) {
            openSettingsCategory("about");
        } else if ("knowledge".equals(id)) {
            openSettingsCategory("offline");
        } else if ("source".equals(id)) {
            showPage(NavLayout.PAGE_SOURCE);
        } else if ("libs".equals(id)) {
            showPage(NavLayout.PAGE_LIBS);
        } else if ("conversations".equals(id)) {
            openConversationsDrawer();
        }
    }

    /** v1.9 home: status line + 4 actions + recent (max 3). Nothing else. */
    private View buildHomePage() {
        LinearLayout col = pageColumn();
        col.setPadding(dp(14), dp(10), dp(14), dp(18));
        TextView greet = title("أهلًا defha");
        greet.setTextSize(22 * fontScale);
        col.addView(greet);
        dashboardStatus = body("");
        dashboardStatus.setSingleLine(true);
        dashboardStatus.setEllipsize(
                android.text.TextUtils.TruncateAt.END);
        col.addView(dashboardStatus);
        String[][] cards = {
                {"apk", "📦", "ملف APK", "اختر ملفًا كمشروع"},
                {"device", "📱", "تطبيقات الجهاز", "المثبتة على جوالك"},
                {"projects", "🗂", "مشاريعي", "المحفوظة هنا"},
                {"ideas", "💬", "محادثة الأفكار", "اسأل وخطّط"}};
        for (int i = 0; i < cards.length; i += 2) {
            LinearLayout r = row();
            r.addView(dashCard(cards[i][0], cards[i][1], cards[i][2],
                    cards[i][3]));
            r.addView(dashCard(cards[i + 1][0], cards[i + 1][1],
                    cards[i + 1][2], cards[i + 1][3]));
            col.addView(r);
        }
        col.addView(sectionLabel("أكمل من حيث وقفت"));
        dashboardRecentCol = new LinearLayout(this);
        dashboardRecentCol.setOrientation(LinearLayout.VERTICAL);
        col.addView(dashboardRecentCol);
        refreshDashboard();
        return scroll(col);
    }

    private void refreshDashboard() {
        if (dashboardStatus != null) {
            String active = prefs.getString("active_provider", "local");
            dashboardStatus.setText("● " + providerName(active)
                    + "  •  المحلي جاهز"
                    + "  •  الأوفلاين: "
                    + (anyOfflineReady() ? "جاهز ✓" : "غير منزّل"));
        }
        if (dashboardRecentCol == null) return;
        List<ProjectDb.Project> projects = db.listProjects();
        List<String> parts = new ArrayList<String>();
        int sigN = Math.min(NavLayout.HOME_RECENT_LIMIT, projects.size());
        for (int i = 0; i < sigN; i++) {
            ProjectDb.Project p = projects.get(i);
            parts.add(p.id + ":" + p.name + ":" + p.messageCount);
        }
        parts.add("total:" + projects.size());
        String sig = PerfCache.signature(parts);
        if (sig.equals(dashboardSignature)
                && dashboardRecentCol.getChildCount() > 0) return;
        dashboardSignature = sig;
        dashboardRecentCol.removeAllViews();
        if (projects.isEmpty()) {
            dashboardRecentCol.addView(body(
                    "لا مشاريع بعد — ابدأ من «ملف APK» أو «تطبيقات الجهاز»."));
            return;
        }
        int n = Math.min(NavLayout.HOME_RECENT_LIMIT, projects.size());
        for (int i = 0; i < n; i++) {
            final ProjectDb.Project p = projects.get(i);
            LinearLayout c = card();
            c.setPadding(dp(14), dp(10), dp(14), dp(10));
            TextView t = body(p.name != null && p.name.length() > 0
                    ? p.name : p.label);
            t.setTextColor(INK);
            t.setTypeface(Typeface.DEFAULT_BOLD);
            t.setTextSize(15 * fontScale);
            t.setSingleLine(true);
            t.setEllipsize(android.text.TextUtils.TruncateAt.END);
            c.addView(t);
            TextView meta = body(p.packageName + "  •  "
                    + p.messageCount + " رسالة");
            meta.setTextSize(12 * fontScale);
            meta.setSingleLine(true);
            meta.setEllipsize(android.text.TextUtils.TruncateAt.END);
            c.addView(meta);
            c.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) { openProject(p.id); }
            });
            dashboardRecentCol.addView(c);
        }
        if (projects.size() > n) {
            dashboardRecentCol.addView(smallBtn("كل المشاريع ‹",
                    new View.OnClickListener() {
                        public void onClick(View v) {
                            showPage(NavLayout.PAGE_PROJECTS);
                        }
                    }));
        }
    }

    // ---- color converter ----

    private interface ColorPicked {
        void picked(int argb);
    }

    private void openColorConverter(int initial, final ColorPicked cb) {
        ScrollView sv = new ScrollView(this);
        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setPadding(dp(16), dp(10), dp(16), dp(10));
        sv.addView(col);
        final int[] color = {initial};
        final View preview = new View(this);
        preview.setLayoutParams(new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(72)));
        col.addView(preview);
        final TextView info = body("");
        info.setTextColor(INK);
        col.addView(info);
        final EditText hexInput = input("#AARRGGBB", false, false);
        hexInput.setLayoutDirection(View.LAYOUT_DIRECTION_LTR);
        hexInput.setTypeface(Typeface.MONOSPACE);
        col.addView(hexInput);
        final EditText intInput = input("Integer ARGB", false, false);
        intInput.setLayoutDirection(View.LAYOUT_DIRECTION_LTR);
        intInput.setTypeface(Typeface.MONOSPACE);
        col.addView(intInput);
        final SeekBar[] bars = new SeekBar[4];
        final TextView[] barLabels = new TextView[4];
        String[] names = {"A الشفافية", "R الأحمر", "G الأخضر", "B الأزرق"};
        final boolean[] updating = {false};
        final Runnable refresh = new Runnable() {
            public void run() {
                preview.setBackground(rounded(color[0], 14));
                info.setText(Colors.describeArabic(color[0]));
                if (!updating[0]) {
                    updating[0] = true;
                    hexInput.setText(Colors.toHex(color[0]));
                    intInput.setText(String.valueOf(color[0]));
                    int[] ch = {Colors.alpha(color[0]), Colors.red(color[0]),
                            Colors.green(color[0]), Colors.blue(color[0])};
                    for (int i = 0; i < 4; i++) {
                        bars[i].setProgress(ch[i]);
                        barLabels[i].setText(names[i] + ": " + ch[i]);
                    }
                    updating[0] = false;
                }
            }
        };
        for (int i = 0; i < 4; i++) {
            final int idx = i;
            barLabels[i] = body(names[i]);
            col.addView(barLabels[i]);
            bars[i] = new SeekBar(this);
            bars[i].setMax(255);
            bars[i].setOnSeekBarChangeListener(
                    new SeekBar.OnSeekBarChangeListener() {
                        public void onProgressChanged(SeekBar sb,
                                                      int progress,
                                                      boolean fromUser) {
                            if (!fromUser || updating[0]) return;
                            int[] ch = {Colors.alpha(color[0]),
                                    Colors.red(color[0]),
                                    Colors.green(color[0]),
                                    Colors.blue(color[0])};
                            ch[idx] = progress;
                            color[0] = Colors.argb(ch[0], ch[1], ch[2],
                                    ch[3]);
                            refresh.run();
                        }
                        public void onStartTrackingTouch(SeekBar sb) {}
                        public void onStopTrackingTouch(SeekBar sb) {}
                    });
            col.addView(bars[i]);
        }
        LinearLayout applyRow = row();
        applyRow.addView(btn("من HEX", false, new View.OnClickListener() {
            public void onClick(View v) {
                try {
                    color[0] = Colors.parse(hexInput.getText().toString());
                    refresh.run();
                } catch (Exception e) {
                    toast("HEX غير صالح — مثال #FF0A84FF");
                }
            }
        }), weight1());
        applyRow.addView(btn("من Integer", false, new View.OnClickListener() {
            public void onClick(View v) {
                try {
                    color[0] = Colors.parse(intInput.getText().toString());
                    refresh.run();
                } catch (Exception e) {
                    toast("رقم غير صالح");
                }
            }
        }), weight1());
        col.addView(applyRow);
        // palette picker
        col.addView(sectionLabel("لوحة سريعة"));
        LinearLayout palette = row();
        int[] quick = {0xFF0A84FF, 0xFF30D158, 0xFFFF453A, 0xFFFF9F0A,
                0xFFBF5AF2, 0xFFFF375F, 0xFFFFFFFF, 0xFF000000};
        for (final int qc : quick) {
            View sw = new View(this);
            sw.setBackground(rounded(qc, 10));
            sw.setLayoutParams(new LinearLayout.LayoutParams(0, dp(40), 1f));
            sw.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) {
                    color[0] = qc;
                    refresh.run();
                }
            });
            palette.addView(sw);
        }
        col.addView(palette);
        LinearLayout copyRow = row();
        copyRow.addView(btn("نسخ HEX", false, new View.OnClickListener() {
            public void onClick(View v) {
                copyText(Colors.toHex(color[0]));
                toast("نُسخ " + Colors.toHex(color[0]));
            }
        }), weight1());
        copyRow.addView(btn("نسخ Integer", false, new View.OnClickListener() {
            public void onClick(View v) {
                copyText(String.valueOf(color[0]));
                toast("نُسخ " + color[0]);
            }
        }), weight1());
        col.addView(copyRow);
        refresh.run();
        AlertDialog.Builder b = new AlertDialog.Builder(this)
                .setTitle("🎨 محول الألوان")
                .setView(sv)
                .setNegativeButton("إغلاق", null);
        if (cb != null) {
            b.setPositiveButton("استخدام هذا اللون", (d, w) ->
                    cb.picked(color[0]));
        }
        b.show();
    }

    // ---- theme / appearance ----

    private void applyThemeFromPrefs() {
        int accent = AppTheme.clampAccent(prefs.getInt("theme_accent", 0));
        int bg = AppTheme.clampBg(prefs.getInt("theme_bg", 0));
        int font = AppTheme.clampFont(prefs.getInt("theme_font", 1));
        BLUE = AppTheme.ACCENTS[accent];
        BG = AppTheme.BG_SHADES[bg][0];
        SURFACE = AppTheme.BG_SHADES[bg][1];
        SURFACE2 = AppTheme.BG_SHADES[bg][2];
        INK = AppTheme.BG_SHADES[bg][3];
        GRAY = AppTheme.BG_SHADES[bg][4];
        fontScale = AppTheme.FONT_SCALES[font];
    }

    private View buildAppearanceCard() {
        LinearLayout card = card();
        card.addView(title("🎨 المظهر"));
        card.addView(body("لون مميز وخلفية وحجم خط — تُحفظ وتطبّق فورًا"
                + " (قد تحتاج الشاشات المفتوحة إعادة فتح لتتلون كلها)."));
        card.addView(sectionLabel("اللون المميز"));
        LinearLayout accents = row();
        for (int i = 0; i < AppTheme.ACCENTS.length; i++) {
            final int idx = i;
            View sw = new View(this);
            sw.setBackground(rounded(AppTheme.ACCENTS[i], 12));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0,
                    dp(44), 1f);
            lp.setMargins(dp(2), dp(2), dp(2), dp(2));
            sw.setLayoutParams(lp);
            sw.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) {
                    prefs.edit().putInt("theme_accent", idx).apply();
                    applyThemeFromPrefs();
                    toast("اللون المميز: " + AppTheme.ACCENT_NAMES[idx]
                            + " — أعد فتح الشاشة لتراه في كل مكان");
                    recreate();
                }
            });
            accents.addView(sw);
        }
        card.addView(accents);
        card.addView(sectionLabel("الخلفية"));
        LinearLayout bgRow = row();
        for (int i = 0; i < AppTheme.BG_NAMES.length; i++) {
            final int idx = i;
            Button chip = smallBtn(AppTheme.BG_NAMES[i],
                    new View.OnClickListener() {
                        public void onClick(View v) {
                            prefs.edit().putInt("theme_bg", idx).apply();
                            applyThemeFromPrefs();
                            recreate();
                        }
                    });
            bgRow.addView(chip);
        }
        HorizontalScrollView bgScroll = new HorizontalScrollView(this);
        bgScroll.addView(bgRow);
        card.addView(bgScroll);
        card.addView(sectionLabel("حجم الخط"));
        LinearLayout fontRow = row();
        for (int i = 0; i < AppTheme.FONT_NAMES.length; i++) {
            final int idx = i;
            fontRow.addView(smallBtn(AppTheme.FONT_NAMES[i],
                    new View.OnClickListener() {
                        public void onClick(View v) {
                            prefs.edit().putInt("theme_font", idx).apply();
                            applyThemeFromPrefs();
                            recreate();
                        }
                    }));
        }
        card.addView(fontRow);
        return card;
    }

    // ---- current activity (UsageStats, optional) ----

    private boolean hasUsageAccess() {
        try {
            android.app.AppOpsManager ops = (android.app.AppOpsManager)
                    getSystemService(Context.APP_OPS_SERVICE);
            int mode = ops.checkOpNoThrow(
                    android.app.AppOpsManager.OPSTR_GET_USAGE_STATS,
                    android.os.Process.myUid(), getPackageName());
            return AppTheme.usageAccessGranted(mode);
        } catch (Exception e) {
            return false;
        }
    }

    private void openCurrentActivity() {
        LinearLayout col = openEditorScreen("🎯 النشاط الحالي", filesPane);
        boolean granted = hasUsageAccess();
        col.addView(body(AppTheme.usageAccessNote(granted)));
        if (!granted) {
            col.addView(btn("فتح إعدادات الوصول للاستخدام", true,
                    new View.OnClickListener() {
                        public void onClick(View v) {
                            try {
                                startActivity(new Intent(
                                        android.provider.Settings
                                                .ACTION_USAGE_ACCESS_SETTINGS));
                            } catch (Exception e) {
                                toast(err(e));
                            }
                        }
                    }));
            col.addView(body("فعّل «مختبر APK» هناك ثم ارجع واضغط"
                    + " «النشاط الحالي» مجددًا. بدون هذا الإذن لا نستطيع"
                    + " معرفة التطبيق الأمامي — ولا نطلب بدائل متطفلة."));
            return;
        }
        final TextView result = body("جارٍ القراءة…");
        result.setTextColor(INK);
        col.addView(result);
        final LinearLayout actions = new LinearLayout(this);
        actions.setOrientation(LinearLayout.VERTICAL);
        col.addView(actions);
        bg.execute(new Runnable() {
            public void run() {
                String pkg = null;
                try {
                    android.app.usage.UsageStatsManager usm =
                            (android.app.usage.UsageStatsManager)
                                    getSystemService(
                                            Context.USAGE_STATS_SERVICE);
                    long now = System.currentTimeMillis();
                    List<android.app.usage.UsageStats> stats =
                            usm.queryUsageStats(
                                    android.app.usage.UsageStatsManager
                                            .INTERVAL_DAILY,
                                    now - 3600_000, now);
                    long latest = 0;
                    for (android.app.usage.UsageStats s : stats) {
                        if (s.getLastTimeUsed() > latest
                                && !getPackageName().equals(
                                        s.getPackageName())) {
                            latest = s.getLastTimeUsed();
                            pkg = s.getPackageName();
                        }
                    }
                } catch (Exception ignored) {}
                final String found = pkg;
                runOnUiThread(new Runnable() {
                    public void run() {
                        if (found == null) {
                            result.setText("لا تطبيق أمامي حديث ظهر في"
                                    + " إحصاءات الاستخدام. افتح تطبيقًا"
                                    + " ثم ارجع.");
                            return;
                        }
                        String label = found;
                        try {
                            PackageManager pm = getPackageManager();
                            label = pm.getApplicationLabel(pm
                                    .getApplicationInfo(found, 0))
                                    .toString();
                        } catch (Exception ignored) {}
                        result.setText("آخر تطبيق أمامي: " + label
                                + "\nالحزمة: " + found
                                + "\n(النظام يعطي الحزمة لا اسم الشاشة"
                                + " الداخلية — هذا حدّ الصلاحية.)");
                        actions.addView(btn("فتح كمشروع", true,
                                new View.OnClickListener() {
                                    public void onClick(View v) {
                                        try {
                                            PackageInfo pi =
                                                    getPackageManager()
                                                            .getPackageInfo(
                                                                    found, 0);
                                            InstalledApps.AppInfo a =
                                                    new InstalledApps
                                                            .AppInfo();
                                            a.pkg = found;
                                            a.label = found;
                                            a.versionName =
                                                    pi.versionName;
                                            a.sourceDir = pi
                                                    .applicationInfo
                                                    .sourceDir;
                                            if (pi.applicationInfo
                                                    .splitSourceDirs
                                                    != null) {
                                                for (String sp : pi
                                                        .applicationInfo
                                                        .splitSourceDirs) {
                                                    a.splitDirs.add(sp);
                                                }
                                            }
                                            openInstalledAsProject(a);
                                        } catch (Exception e) {
                                            toast(err(e));
                                        }
                                    }
                                }));
                        actions.addView(btn("تشغيله", false,
                                new View.OnClickListener() {
                                    public void onClick(View v) {
                                        Intent i = getPackageManager()
                                                .getLaunchIntentForPackage(
                                                        found);
                                        if (i != null) startActivity(i);
                                    }
                                }));
                    }
                });
            }
        });
    }

    // ---- web tool ----

    private void openWebTool() {
        LinearLayout col = openEditorScreen("🌐 متصفح ويب", filesPane);
        final EditText urlInput = input("https://…", false, false);
        urlInput.setLayoutDirection(View.LAYOUT_DIRECTION_LTR);
        urlInput.setInputType(InputType.TYPE_TEXT_VARIATION_URI);
        col.addView(urlInput);
        final android.webkit.WebView web =
                new android.webkit.WebView(this);
        web.setLayoutParams(new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(460)));
        web.getSettings().setJavaScriptEnabled(true);
        web.getSettings().setDomStorageEnabled(true);
        final TextView status = body("");
        web.setWebViewClient(new android.webkit.WebViewClient() {
            @Override
            public void onPageFinished(android.webkit.WebView view,
                                       String url) {
                urlInput.setText(url);
                status.setText(view.getTitle() != null
                        ? view.getTitle() : url);
            }
        });
        web.setDownloadListener(new android.webkit.DownloadListener() {
            public void onDownloadStart(final String url,
                                        String userAgent,
                                        String contentDisposition,
                                        String mimeType, long contentLength) {
                downloadFromWeb(url, contentDisposition);
            }
        });
        LinearLayout bar = row();
        bar.addView(btn("فتح", true, new View.OnClickListener() {
            public void onClick(View v) {
                String url = urlInput.getText().toString().trim();
                if (url.length() == 0) return;
                if (!url.startsWith("http://")
                        && !url.startsWith("https://")) {
                    url = "https://" + url;
                }
                web.loadUrl(url);
            }
        }), weight1());
        bar.addView(btn("‹ رجوع", false, new View.OnClickListener() {
            public void onClick(View v) {
                if (web.canGoBack()) web.goBack();
            }
        }), weight1());
        bar.addView(btn("تقدم ›", false, new View.OnClickListener() {
            public void onClick(View v) {
                if (web.canGoForward()) web.goForward();
            }
        }), weight1());
        bar.addView(btn("⟳ تحديث", false, new View.OnClickListener() {
            public void onClick(View v) { web.reload(); }
        }), weight1());
        col.addView(bar);
        col.addView(status);
        col.addView(web);
        col.addView(btn("تنزيل الرابط الحالي كملف", false,
                new View.OnClickListener() {
                    public void onClick(View v) {
                        String url = web.getUrl();
                        if (url != null) downloadFromWeb(url, null);
                    }
                }));
        web.loadUrl("https://example.org");
    }

    private void downloadFromWeb(final String url,
                                 final String disposition) {
        String name = "download.bin";
        try {
            String path = Uri.parse(url).getLastPathSegment();
            if (path != null && path.length() > 0) name = path;
        } catch (Exception ignored) {}
        if (disposition != null && disposition.contains("filename=")) {
            String f = disposition.substring(
                    disposition.indexOf("filename=") + 9)
                    .replace("\"", "").trim();
            if (f.length() > 0) name = f;
        }
        final String fileName = InstalledApps.sanitize(name);
        toast("جارٍ تنزيل " + fileName + "…");
        bg.execute(new Runnable() {
            public void run() {
                try {
                    java.net.HttpURLConnection conn =
                            (java.net.HttpURLConnection)
                                    new java.net.URL(url).openConnection();
                    conn.setConnectTimeout(20000);
                    conn.setReadTimeout(60000);
                    conn.setInstanceFollowRedirects(true);
                    InputStream in = conn.getInputStream();
                    File dest = new File(getCacheDir(), fileName);
                    OutputStream out = new FileOutputStream(dest);
                    byte[] buf = new byte[65536];
                    int n;
                    long total = 0;
                    while ((n = in.read(buf)) > 0) {
                        out.write(buf, 0, n);
                        total += n;
                        if (total > 300_000_000L) {
                            throw new Exception("الملف أكبر من 300MB");
                        }
                    }
                    in.close();
                    out.close();
                    final long size = total;
                    runOnUiThread(new Runnable() {
                        public void run() {
                            boolean apkLike = fileName.toLowerCase(
                                    Locale.US).endsWith(".apk")
                                    || fileName.toLowerCase(Locale.US)
                                            .endsWith(".zip");
                            new AlertDialog.Builder(MainActivity.this)
                                    .setTitle("اكتمل التنزيل")
                                    .setMessage(fileName + " • "
                                            + humanSize(size))
                                    .setPositiveButton(apkLike
                                                    ? "فتح كمشروع" : "حفظ",
                                            (d, w) -> {
                                                if (apkLike) {
                                                    showPage(NavLayout.PAGE_PROJECTS);
                                                    importProject(dest,
                                                            fileName);
                                                } else {
                                                    pendingExtractFile =
                                                            dest;
                                                    pendingExtractName =
                                                            fileName;
                                                    createDocument(
                                                            REQ_SAVE_DB,
                                                            fileName,
                                                            "application/octet-stream");
                                                }
                                            })
                                    .setNeutralButton("حفظ نسخة", (d, w) -> {
                                        pendingExtractFile = dest;
                                        pendingExtractName = fileName;
                                        createDocument(REQ_SAVE_DB, fileName,
                                                "application/octet-stream");
                                    })
                                    .setNegativeButton("إغلاق", null)
                                    .show();
                        }
                    });
                } catch (final Exception e) {
                    runOnUiThread(new Runnable() {
                        public void run() {
                            errorDialog("فشل التنزيل", e);
                        }
                    });
                }
            }
        });
    }


    // ================= Signing page =================
    private File keystoreFile() {
        String path = prefs.getString("keystore_path", null);
        if (path != null) return new File(path);
        return new File(getFilesDir(), "apklab.p12");
    }

    private void setKeystoreFile(File f) {
        prefs.edit().putString("keystore_path", f.getAbsolutePath()).apply();
        refreshKeystoreStatus();
    }

    private void refreshKeystoreStatus() {
        if (ksStatus == null) return;
        File f = keystoreFile();
        ksStatus.setText(f.exists()
                ? "المخزن الحالي: " + f.getName() + " (" + humanSize(f.length()) + ")"
                : "لا يوجد مخزن مفاتيح بعد. أنشئ واحدًا أو استورد ملف .p12");
    }

    private View buildSigningPage() {
        LinearLayout col = pageColumn();
        LinearLayout card = card();
        card.addView(title("مخزن المفاتيح"));
        ksStatus = body("");
        card.addView(ksStatus);
        ksAlias = input("الاسم المستعار (Alias) — مثال: mykey", false, false);
        card.addView(ksAlias);
        ksCn = input("الاسم في الشهادة (CN) — مثال: اسمك", false, false);
        card.addView(ksCn);
        ksStorePass = input("كلمة مرور المخزن", false, true);
        card.addView(ksStorePass);
        ksKeyPass = input("كلمة مرور المفتاح (فارغ = نفس كلمة المخزن)", false, true);
        card.addView(ksKeyPass);
        card.addView(btn("إنشاء مخزن جديد", true, new View.OnClickListener() {
            public void onClick(View v) { createKeystore(); }
        }));
        LinearLayout row = row();
        row.addView(btn("استيراد .p12", false, new View.OnClickListener() {
            public void onClick(View v) { pickFile(REQ_IMPORT_KS, "*/*"); }
        }), weight1());
        row.addView(btn("تصدير المخزن", false, new View.OnClickListener() {
            public void onClick(View v) {
                if (!keystoreFile().exists()) { toast("لا يوجد مخزن لتصديره"); return; }
                createDocument(REQ_EXPORT_KS, keystoreFile().getName(),
                        "application/octet-stream");
            }
        }), weight1());
        row.addView(btn("عرض الأسماء", false, new View.OnClickListener() {
            public void onClick(View v) { listAliases(); }
        }), weight1());
        card.addView(row);
        card.addView(body("احتفظ بنسخة من المخزن وكلمات المرور في مكان آمن؛ بدونها لا تقدر تحدّث تطبيقاتك الموقعة به."));
        col.addView(card);

        LinearLayout signCard = card();
        signCard.addView(title("توقيع APK"));
        signCard.addView(body("التوقيع بمفتاحك أنت (v1 + v2 + v3). اختر APK أو وقّع مشروعك الحالي."));
        signStatus = body("");
        signCard.addView(signStatus);
        LinearLayout signRow = row();
        signRow.addView(btn("اختيار APK للتوقيع", false, new View.OnClickListener() {
            public void onClick(View v) { pickFile(REQ_PICK_APK_SIGN, "*/*"); }
        }), weight1());
        signRow.addView(btn("توقيع وحفظ", true, new View.OnClickListener() {
            public void onClick(View v) { signApk(); }
        }), weight1());
        signCard.addView(signRow);
        col.addView(signCard);

        LinearLayout verifyCard = card();
        verifyCard.addView(title("التحقق من توقيع"));
        verifyCard.addView(btn("اختيار APK للتحقق", false, new View.OnClickListener() {
            public void onClick(View v) { pickFile(REQ_PICK_APK_VERIFY, "*/*"); }
        }));
        verifyView = mono("");
        verifyCard.addView(verifyView);
        col.addView(verifyCard);
        return scroll(col);
    }

    private char[] storePass() {
        return ksStorePass.getText().toString().toCharArray();
    }

    private char[] keyPass() {
        String k = ksKeyPass.getText().toString();
        return (k.length() == 0 ? ksStorePass.getText().toString() : k).toCharArray();
    }

    private void createKeystore() {
        final String alias = ksAlias.getText().toString().trim();
        final String cn = ksCn.getText().toString().trim();
        if (alias.length() == 0) { toast("أدخل الاسم المستعار"); return; }
        if (ksStorePass.getText().length() < 6) {
            toast("كلمة مرور المخزن لازم 6 أحرف على الأقل");
            return;
        }
        final File target = new File(getFilesDir(), "apklab.p12");
        if (target.exists()) {
            new AlertDialog.Builder(this)
                    .setTitle("استبدال المخزن؟")
                    .setMessage("يوجد مخزن حالي. إنشاء جديد بيستبدله، ولن تقدر تحدّث التطبيقات الموقعة بالمخزن القديم. صدّره أولًا إن احتجته.")
                    .setPositiveButton("استبدال", (d, w) -> doCreateKeystore(target, alias, cn))
                    .setNegativeButton("إلغاء", null)
                    .show();
        } else {
            doCreateKeystore(target, alias, cn);
        }
    }

    private void doCreateKeystore(final File target, final String alias, final String cn) {
        final char[] sp = storePass();
        final char[] kp = keyPass();
        signStatus.setText("جارٍ إنشاء المخزن…");
        bg.execute(new Runnable() {
            public void run() {
                try {
                    CertGen.createKeystore(target, alias, cn, sp, kp);
                    runOnUiThread(new Runnable() {
                        public void run() {
                            setKeystoreFile(target);
                            signStatus.setText("تم إنشاء المخزن بالاسم المستعار: " + alias);
                            toast("تم إنشاء مخزن المفاتيح");
                        }
                    });
                } catch (final Exception e) {
                    runOnUiThread(new Runnable() {
                        public void run() { signStatus.setText("فشل الإنشاء: " + err(e)); }
                    });
                }
            }
        });
    }

    private void listAliases() {
        final File f = keystoreFile();
        if (!f.exists()) { toast("لا يوجد مخزن"); return; }
        final char[] sp = storePass();
        bg.execute(new Runnable() {
            public void run() {
                try {
                    KeyStore ks = CertGen.loadKeystore(f, sp);
                    StringBuilder sb = new StringBuilder("الأسماء المستعارة:\n");
                    Enumeration<String> aliases = ks.aliases();
                    while (aliases.hasMoreElements()) {
                        String a = aliases.nextElement();
                        sb.append("  ").append(a)
                                .append(ks.isKeyEntry(a) ? " (مفتاح)" : " (شهادة)").append('\n');
                    }
                    final String text = sb.toString();
                    runOnUiThread(new Runnable() {
                        public void run() { signStatus.setText(text); }
                    });
                } catch (final Exception e) {
                    runOnUiThread(new Runnable() {
                        public void run() {
                            signStatus.setText("فشل فتح المخزن (كلمة المرور؟): " + err(e));
                        }
                    });
                }
            }
        });
    }

    private void signApk() {
        File input = apkToSign;
        if (input == null && currentProject != null) {
            input = new File(currentProject.apkPath);
        }
        if (input == null || !input.exists()) {
            toast("اختر APK للتوقيع أو افتح مشروعًا أولًا");
            return;
        }
        final File signInput = input;
        final File ksFile = keystoreFile();
        if (!ksFile.exists()) { toast("أنشئ أو استورد مخزن مفاتيح أولًا"); return; }
        final String alias = ksAlias.getText().toString().trim();
        if (alias.length() == 0) { toast("أدخل الاسم المستعار"); return; }
        final char[] sp = storePass();
        final char[] kp = keyPass();
        signStatus.setText("جارٍ التوقيع…");
        bg.execute(new Runnable() {
            public void run() {
                try {
                    KeyStore ks = CertGen.loadKeystore(ksFile, sp);
                    PrivateKey key = CertGen.getPrivateKey(ks, alias, kp);
                    X509Certificate cert = CertGen.getCertificate(ks, alias);
                    File out = new File(getCacheDir(), "signed.apk");
                    Signing.sign(signInput, out, key, cert);
                    pendingSigned = out;
                    runOnUiThread(new Runnable() {
                        public void run() {
                            signStatus.setText("تم التوقيع (v1 + v2 + v3). اختر مكان الحفظ…");
                            createDocument(REQ_SAVE_SIGNED, "signed.apk",
                                    "application/vnd.android.package-archive");
                        }
                    });
                } catch (final Exception e) {
                    runOnUiThread(new Runnable() {
                        public void run() { signStatus.setText("فشل التوقيع: " + err(e)); }
                    });
                }
            }
        });
    }

    private void verifyApk(final File apk) {
        verifyView.setText("جارٍ التحقق…");
        bg.execute(new Runnable() {
            public void run() {
                try {
                    StringBuilder sb = new StringBuilder();
                    sb.append("مخططات التوقيع: ")
                            .append(Signing.detectSchemes(apk).describe()).append('\n');
                    PackageManager pm = getPackageManager();
                    int flags = Build.VERSION.SDK_INT >= 28
                            ? PackageManager.GET_SIGNING_CERTIFICATES
                            : PackageManager.GET_SIGNATURES;
                    PackageInfo pi = pm.getPackageArchiveInfo(apk.getAbsolutePath(), flags);
                    if (pi == null) {
                        sb.append("لم يتعرّف النظام على الملف كتطبيق صالح.");
                    } else {
                        List<X509Certificate> certs = archiveCertificates(pi);
                        if (certs.isEmpty()) sb.append("لا توجد شهادة توقيع.");
                        for (X509Certificate c : certs) sb.append(certificateInfo(c));
                    }
                    final String text = sb.toString();
                    runOnUiThread(new Runnable() {
                        public void run() { verifyView.setText(text); }
                    });
                } catch (final Exception e) {
                    runOnUiThread(new Runnable() {
                        public void run() { verifyView.setText("فشل: " + err(e)); }
                    });
                }
            }
        });
    }

    // ================= Report building =================
    private String buildReport(File apk, String displayName) throws Exception {
        StringBuilder sb = new StringBuilder();
        sb.append("الملف: ").append(displayName).append('\n');
        sb.append("الحجم: ").append(humanSize(apk.length()))
                .append(" (").append(apk.length()).append(" بايت)\n");
        sb.append("SHA-256: ").append(hashFile(apk, "SHA-256")).append('\n');
        sb.append("MD5: ").append(hashFile(apk, "MD5")).append("\n\n");

        PackageManager pm = getPackageManager();
        int flags = PackageManager.GET_ACTIVITIES | PackageManager.GET_SERVICES
                | PackageManager.GET_RECEIVERS | PackageManager.GET_PROVIDERS
                | PackageManager.GET_PERMISSIONS | PackageManager.GET_META_DATA;
        if (Build.VERSION.SDK_INT >= 28) flags |= PackageManager.GET_SIGNING_CERTIFICATES;
        else flags |= PackageManager.GET_SIGNATURES;
        PackageInfo pi = pm.getPackageArchiveInfo(apk.getAbsolutePath(), flags);
        if (pi == null) {
            sb.append("تنبيه: لم يتعرّف النظام على الملف كتطبيق صالح.\n");
        } else {
            pi.applicationInfo.sourceDir = apk.getAbsolutePath();
            pi.applicationInfo.publicSourceDir = apk.getAbsolutePath();
            CharSequence label = pi.applicationInfo.loadLabel(pm);
            long versionCode = Build.VERSION.SDK_INT >= 28
                    ? pi.getLongVersionCode() : pi.versionCode;
            sb.append("اسم التطبيق: ").append(label).append('\n');
            sb.append("الحزمة: ").append(pi.packageName).append('\n');
            sb.append("الإصدار: ").append(pi.versionName)
                    .append(" (").append(versionCode).append(")\n");
            sb.append("minSdk: ").append(pi.applicationInfo.minSdkVersion)
                    .append("  targetSdk: ").append(pi.applicationInfo.targetSdkVersion)
                    .append("\n\n");

            sb.append("الصلاحيات (")
                    .append(pi.requestedPermissions == null ? 0 : pi.requestedPermissions.length)
                    .append("):\n");
            if (pi.requestedPermissions != null) {
                for (String p : pi.requestedPermissions) sb.append("  ").append(p).append('\n');
            }
            sb.append('\n');
            appendComponents(sb, "الأنشطة", activityNames(pi.activities));
            appendComponents(sb, "الخدمات", serviceNames(pi.services));
            appendComponents(sb, "المستقبِلات", activityNames(pi.receivers));
            appendComponents(sb, "المزوّدون", providerNames(pi.providers));

            sb.append("\nالتوقيع: ").append(Signing.detectSchemes(apk).describe()).append('\n');
            List<X509Certificate> certs = archiveCertificates(pi);
            for (X509Certificate cert : certs) {
                sb.append(certificateInfo(cert));
            }
        }

        List<ZipTools.EntryInfo> list = ZipTools.list(apk);
        int dex = 0, assets = 0, res = 0;
        List<String> dexList = new ArrayList<String>();
        Set<String> abis = new LinkedHashSet<String>();
        for (ZipTools.EntryInfo e : list) {
            if (e.name.matches("classes[0-9]*\\.dex")) {
                dex++;
                dexList.add(e.name + " (" + humanSize(e.size) + ")");
            } else if (e.name.startsWith("assets/")) assets++;
            else if (e.name.startsWith("res/")) res++;
            if (e.name.startsWith("lib/")) {
                String[] parts = e.name.split("/");
                if (parts.length >= 3) abis.add(parts[1]);
            }
        }
        sb.append("\nالملفات داخل APK: ").append(list.size()).append('\n');
        sb.append("ملفات DEX (").append(dex).append("): ").append(join(dexList, "، ")).append('\n');
        sb.append("مكتبات أصلية ABI: ")
                .append(abis.isEmpty() ? "لا يوجد" : join(new ArrayList<String>(abis), "، "))
                .append('\n');
        sb.append("assets: ").append(assets).append("  res: ").append(res).append('\n');
        return sb.toString();
    }

    private void appendComponents(StringBuilder sb, String title, List<String> names) {
        sb.append(title).append(" (").append(names.size()).append("):\n");
        for (String n : names) sb.append("  ").append(n).append('\n');
    }

    private List<String> activityNames(ActivityInfo[] arr) {
        List<String> out = new ArrayList<String>();
        if (arr != null) for (ActivityInfo a : arr) out.add(a.name);
        return out;
    }

    private List<String> serviceNames(ServiceInfo[] arr) {
        List<String> out = new ArrayList<String>();
        if (arr != null) for (ServiceInfo a : arr) out.add(a.name);
        return out;
    }

    private List<String> providerNames(ProviderInfo[] arr) {
        List<String> out = new ArrayList<String>();
        if (arr != null) for (ProviderInfo a : arr) out.add(a.name);
        return out;
    }

    private List<X509Certificate> archiveCertificates(PackageInfo pi) throws Exception {
        List<X509Certificate> out = new ArrayList<X509Certificate>();
        Signature[] sigs = null;
        if (Build.VERSION.SDK_INT >= 28 && pi.signingInfo != null) {
            sigs = pi.signingInfo.getApkContentsSigners();
        } else if (pi.signatures != null) {
            sigs = pi.signatures;
        }
        if (sigs != null) {
            CertificateFactory cf = CertificateFactory.getInstance("X.509");
            for (Signature s : sigs) {
                out.add((X509Certificate) cf.generateCertificate(
                        new ByteArrayInputStream(s.toByteArray())));
            }
        }
        return out;
    }

    private String certificateInfo(X509Certificate cert) throws Exception {
        SimpleDateFormat f = new SimpleDateFormat("yyyy-MM-dd", Locale.US);
        StringBuilder sb = new StringBuilder();
        sb.append("الشهادة:\n");
        sb.append("  الموضوع: ").append(cert.getSubjectX500Principal().getName()).append('\n');
        sb.append("  المُصدِر: ").append(cert.getIssuerX500Principal().getName()).append('\n');
        sb.append("  صالحة من ").append(f.format(cert.getNotBefore()))
                .append(" إلى ").append(f.format(cert.getNotAfter())).append('\n');
        sb.append("  SHA-1: ").append(TextTools.toHex(
                MessageDigest.getInstance("SHA-1").digest(cert.getEncoded()))).append('\n');
        sb.append("  SHA-256: ").append(TextTools.toHex(
                MessageDigest.getInstance("SHA-256").digest(cert.getEncoded()))).append('\n');
        return sb.toString();
    }

    // ================= v1.7 Pages / visual preview / source gen =================
    private View buildPagesView() {
        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        LinearLayout head = new LinearLayout(this);
        head.setOrientation(LinearLayout.HORIZONTAL);
        head.setGravity(Gravity.CENTER_VERTICAL);
        head.setBackgroundColor(SURFACE);
        head.setPadding(dp(10), dp(8), dp(10), dp(8));
        TextView name = new TextView(this);
        name.setText("الصفحات");
        name.setTextSize(18);
        name.setTypeface(Typeface.DEFAULT_BOLD);
        name.setTextColor(INK);
        head.addView(name, new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        head.addView(smallBtn("توليد سورس قريب", new View.OnClickListener() {
            public void onClick(View v) { sourceGenDialog(); }
        }));
        head.addView(smallBtn("💬 المحادثة", new View.OnClickListener() {
            public void onClick(View v) {
                nav.openChatFrom(NavState.PAGES);
                chatReturnView = pagesView;
                showSection(NavState.CHAT);
            }
        }));
        col.addView(head);
        LinearLayout inner = new LinearLayout(this);
        inner.setOrientation(LinearLayout.VERTICAL);
        inner.setPadding(dp(14), dp(6), dp(14), dp(10));
        pageStatus = body("جارٍ كشف الصفحات…");
        inner.addView(pageStatus);
        pageSearch = input("ابحث باسم صفحة أو كلاس أو تخطيط…", false, false);
        pageSearch.addTextChangedListener(simpleWatcher(new Runnable() {
            public void run() { renderPages(); }
        }));
        inner.addView(pageSearch);
        ScrollView sv = new ScrollView(this);
        pagesScrollView = sv;
        pageList = new LinearLayout(this);
        pageList.setOrientation(LinearLayout.VERTICAL);
        sv.addView(pageList);
        inner.addView(sv, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
        col.addView(inner, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
        return col;
    }

    private void loadPagesData(final boolean force) {
        if (currentProject == null) return;
        pending();
        if (!force && currentProject.id.equals(pagesLoadedFor)
                && pagesResolver != null) {
            renderPages();
            return;
        }
        if (pageStatus != null) pageStatus.setText("جارٍ كشف الصفحات…");
        final File apk = new File(currentProject.apkPath);
        final String pid = currentProject.id;
        final String pkg = currentProject.packageName;
        bg.execute(new Runnable() {
            public void run() {
                try {
                    List<ZipTools.EntryInfo> list = entries;
                    if (list == null || list.isEmpty()
                            || !pid.equals(codeLoadedFor)) {
                        list = ZipTools.list(apk);
                    }
                    DexIndex.Index index = dexIndex;
                    if (index == null || !pid.equals(codeLoadedFor)) {
                        try { index = DexIndex.parseApk(apk); }
                        catch (Exception ignored) {}
                    }
                    List<String> names = new ArrayList<String>();
                    for (ZipTools.EntryInfo e : list) names.add(e.name);
                    Pages.Node manifest = null;
                    try {
                        manifest = Pages.parseTree(
                                entryBytes(apk, "AndroidManifest.xml"));
                    } catch (Exception ignored) {}
                    List<ArscEditor.Entry> arscEntries =
                            new ArrayList<ArscEditor.Entry>();
                    try {
                        byte[] arsc = entryBytes(apk, "resources.arsc");
                        if (ArscEditor.looksLikeArsc(arsc)) {
                            arscEntries = ArscEditor.listEntries(arsc);
                        }
                    } catch (Exception ignored) {}
                    Pages.Resolver resolver = new Pages.Resolver(arscEntries);
                    java.util.Set<Integer> layoutIds =
                            new java.util.HashSet<Integer>();
                    for (ArscEditor.Entry e : arscEntries) {
                        if ("layout".equals(e.typeName)) {
                            layoutIds.add(Pages.parseResId(e.resourceId));
                        }
                    }
                    java.util.Map<String, Pages.Node> trees =
                            new java.util.HashMap<String, Pages.Node>();
                    int parsed = 0;
                    for (String n : names) {
                        if (!Pages.isLayoutEntry(n) || parsed >= 400) continue;
                        try {
                            Pages.Node t = Pages.parseTree(entryBytes(apk, n));
                            if (t != null) { trees.put(n, t); parsed++; }
                        } catch (Exception ignored) {}
                    }
                    Pages.DexScan scan = Pages.scanDex(apk, layoutIds);
                    Pages.DetectInput in = new Pages.DetectInput();
                    in.manifest = manifest;
                    in.packageName = pkg != null ? pkg : "";
                    in.resolver = resolver;
                    in.entryNames = names;
                    if (index != null) in.classes = index.defined;
                    in.scan = scan;
                    in.layoutTrees = trees;
                    final List<Pages.Page> found = Pages.detectPages(in);
                    final Pages.Resolver resF = resolver;
                    final java.util.Map<String, Pages.Node> treesF = trees;
                    final List<ZipTools.EntryInfo> listF = list;
                    final DexIndex.Index indexF = index;
                    runOnUiThread(new Runnable() {
                        public void run() {
                            if (currentProject == null
                                    || !pid.equals(currentProject.id)) return;
                            entries = listF;
                            if (indexF != null) dexIndex = indexF;
                            pagesList = found;
                            pagesResolver = resF;
                            layoutTrees = treesF;
                            pagesLoadedFor = pid;
                            renderPages();
                            if (detailPage != null
                                    && pageDetailView != null
                                    && pageDetailView.getVisibility()
                                            == View.VISIBLE) {
                                for (Pages.Page p : found) {
                                    if (p.className.equals(detailPage.className)
                                            && p.layoutEntry.equals(
                                                    detailPage.layoutEntry)) {
                                        detailPage = p;
                                        break;
                                    }
                                }
                                renderPageDetail();
                            }
                        }
                    });
                } catch (final Exception e) {
                    runOnUiThread(new Runnable() {
                        public void run() {
                            if (pageStatus != null) {
                                pageStatus.setText("فشل كشف الصفحات: "
                                        + err(e));
                                pageStatus.setTextColor(RED);
                            }
                        }
                    });
                }
            }
        });
    }

    private void renderPages() {
        if (pageList == null) return;
        pageList.removeAllViews();
        String q = pageSearch != null
                ? pageSearch.getText().toString().trim()
                        .toLowerCase(Locale.US) : "";
        int shown = 0, matched = 0;
        for (final Pages.Page p : pagesList) {
            String hay = (p.title + " " + p.className + " " + p.layoutName
                    + " " + p.kindLabel).toLowerCase(Locale.US);
            if (q.length() > 0 && !hay.contains(q)) continue;
            matched++;
            if (shown >= 300) continue;
            shown++;
            String icon = p.launcher ? "🏠 " : p.compose ? "◆ "
                    : "activity".equals(p.kind) ? "▦ "
                    : "layout".equals(p.kind) ? "▤ " : "▧ ";
            TextView tv = listRow(icon + p.title + "\n" + p.subtitle()
                    + (p.className.length() > 0 ? "\n" + p.className : ""));
            tv.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) { openPageDetail(p); }
            });
            pageList.addView(tv);
        }
        if (pageStatus != null) {
            pageStatus.setTextColor(GRAY);
            pageStatus.setText("الصفحات المكتشفة: " + pagesList.size()
                    + (q.length() > 0 ? " — مطابق للبحث: " + matched : "")
                    + (matched > shown
                            ? " (يعرض أول " + shown + "، ضيّق البحث)" : "")
                    + "\nاضغط أي صفحة لمعاينتها بصريًا وتعديل عناصرها.");
        }
        if (shown == 0) {
            pageList.addView(body("لا صفحات مطابقة. لو التطبيق Compose"
                    + " بالكامل فقد لا توجد تخطيطات XML."));
        }
    }

    private void openPageDetail(Pages.Page page) {
        saveScrollOf(currentScreen());
        detailPage = page;
        nav.pushDeep(NavState.PAGE_DETAIL);
        if (pageDetailView == null) {
            pageDetailView = buildPageDetailView();
            projectsFrame.addView(pageDetailView);
        }
        showProjectsSub(pageDetailView);
        renderPageDetail();
    }

    private View buildPageDetailView() {
        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        LinearLayout head = new LinearLayout(this);
        head.setOrientation(LinearLayout.HORIZONTAL);
        head.setGravity(Gravity.CENTER_VERTICAL);
        head.setBackgroundColor(SURFACE);
        head.setPadding(dp(10), dp(8), dp(10), dp(8));
        TextView name = new TextView(this);
        name.setText("صفحة");
        name.setTextSize(18);
        name.setTypeface(Typeface.DEFAULT_BOLD);
        name.setTextColor(INK);
        head.addView(name, new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        head.addView(smallBtn("💬 اسأل عن هذه الصفحة",
                new View.OnClickListener() {
            public void onClick(View v) {
                if (detailPage == null) return;
                askAboutCurrent("صفحة: " + detailPage.title,
                        pageContext(detailPage),
                        "اشرح لي هذه الصفحة ومكوناتها وكيف أعدّلها: "
                                + detailPage.title);
            }
        }));
        head.addView(smallBtn("رجوع", new View.OnClickListener() {
            public void onClick(View v) {
                nav.popDeep();
                showSection(NavState.PAGES);
            }
        }));
        col.addView(head);
        ScrollView sv = new ScrollView(this);
        pageDetailScroll = sv;
        pageDetailCol = new LinearLayout(this);
        pageDetailCol.setOrientation(LinearLayout.VERTICAL);
        pageDetailCol.setPadding(dp(14), dp(8), dp(14), dp(18));
        sv.addView(pageDetailCol);
        col.addView(sv, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
        return col;
    }

    private String pageContext(Pages.Page p) {
        StringBuilder sb = new StringBuilder();
        sb.append("صفحة: ").append(p.title).append(" (").append(p.kindLabel)
                .append(")\n");
        if (p.className.length() > 0) {
            sb.append("الكلاس: ").append(p.className).append("\n");
        }
        if (p.layoutEntry.length() > 0) {
            sb.append("التخطيط: ").append(p.layoutEntry).append("\n");
        }
        Pages.Node tree = layoutTrees.get(p.layoutEntry);
        if (tree != null && pagesResolver != null) {
            String xml = Pages.nodeToXml(tree, pagesResolver);
            sb.append(xml.length() > 4000
                    ? xml.substring(0, 4000) + "\n… (مقصوص)" : xml);
        }
        return sb.toString();
    }

    private void renderPageDetail() {
        final Pages.Page p = detailPage;
        if (p == null || pageDetailCol == null) return;
        pageDetailCol.removeAllViews();
        LinearLayout headCard = card();
        headCard.addView(title((p.launcher ? "🏠 " : "") + p.title));
        headCard.addView(body(p.subtitle()));
        if (p.className.length() > 0) {
            TextView cn = mono(p.className);
            cn.setTextSize(12);
            headCard.addView(cn);
        }
        if (p.layoutEntry.length() > 0) {
            TextView ln = mono(p.layoutEntry);
            ln.setTextSize(12);
            headCard.addView(ln);
        }
        LinearLayout actions = row();
        if (p.className.length() > 0) {
            actions.addView(btn("الكلاس وشرحه", true,
                    new View.OnClickListener() {
                public void onClick(View v) {
                    DexIndex.ClassInfo ci = dexIndex != null
                            ? dexIndex.get(p.className) : null;
                    if (ci != null) openClassDetail(ci);
                    else toast("الكلاس غير موجود في فهرس DEX");
                }
            }), weight1());
        }
        if (p.layoutEntry.length() > 0) {
            actions.addView(btn("ملف التخطيط", false,
                    new View.OnClickListener() {
                public void onClick(View v) { openFileDetail(p.layoutEntry); }
            }), weight1());
        }
        actions.addView(btn("توليد سورس قريب", false,
                new View.OnClickListener() {
            public void onClick(View v) { sourceGenDialog(); }
        }), weight1());
        headCard.addView(actions);
        pageDetailCol.addView(headCard);

        Pages.Node tree = p.layoutEntry.length() > 0
                ? layoutTrees.get(p.layoutEntry) : null;
        if (p.compose && tree == null) {
            LinearLayout c = card();
            c.addView(title("شاشة Compose"));
            c.addView(body("هذه الشاشة مبنية بـ Jetpack Compose، فلا يوجد"
                    + " ملف تخطيط XML لها ولا معاينة بصرية صادقة من APK."
                    + " افتح الكلاس وSmali لقراءة بنائها، أو اسأل عنها"
                    + " في المحادثة."));
            pageDetailCol.addView(c);
            return;
        }
        if (tree == null) {
            LinearLayout c = card();
            c.addView(body("لا تخطيط XML مرتبط بهذه الصفحة (قد تُبنى"
                    + " بالكود أو بـ Compose). افتح الكلاس لفحصها."));
            pageDetailCol.addView(c);
            return;
        }

        // ---- visual preview ----
        LinearLayout previewCard = card();
        previewCard.addView(title("معاينة بصرية"));
        previewCard.addView(body("تقريب بأسلوب Android Studio: العناصر"
                + " مرسومة كواجهات حقيقية من التخطيط، والستايل يبقى كما"
                + " هو. اضغط أي عنصر لخصائصه وتعديله، والتعديل يظهر هنا"
                + " فورًا ويُحفظ معلّقًا."));
        LinearLayout toggles = row();
        toggles.addView(btn("شبح المخفي: " + (previewGhost ? "نعم" : "لا"),
                previewGhost, new View.OnClickListener() {
            public void onClick(View v) {
                previewGhost = !previewGhost;
                renderPageDetail();
            }
        }), weight1());
        toggles.addView(btn("حدود: " + (previewOutline ? "نعم" : "لا"),
                previewOutline, new View.OnClickListener() {
            public void onClick(View v) {
                previewOutline = !previewOutline;
                renderPageDetail();
            }
        }), weight1());
        toggles.addView(btn(previewDarkBg ? "خلفية فاتحة" : "خلفية داكنة",
                false, new View.OnClickListener() {
            public void onClick(View v) {
                previewDarkBg = !previewDarkBg;
                renderPageDetail();
            }
        }), weight1());
        previewCard.addView(toggles);
        LinearLayout zoomRow = row();
        zoomRow.addView(btn("تصغير −", false, new View.OnClickListener() {
            public void onClick(View v) {
                previewZoom = Math.max(0.5f, previewZoom - 0.15f);
                renderPageDetail();
            }
        }), weight1());
        zoomRow.addView(btn("تكبير +", false, new View.OnClickListener() {
            public void onClick(View v) {
                previewZoom = Math.min(2f, previewZoom + 0.15f);
                renderPageDetail();
            }
        }), weight1());
        previewCard.addView(zoomRow);

        Pages.PNode preview = Pages.buildPreview(tree, pagesResolver);
        FrameLayout phone = new FrameLayout(this);
        phone.setBackground(rounded(previewDarkBg ? 0xFF101216 : 0xFFF4F5F7,
                22));
        phone.setPadding(dp(10), dp(14), dp(10), dp(14));
        LinearLayout.LayoutParams phoneLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT);
        phoneLp.setMargins(dp(6), dp(8), dp(6), dp(8));
        phone.setLayoutParams(phoneLp);
        View rendered = buildPreviewView(preview, true);
        if (rendered != null) phone.addView(rendered);
        HorizontalScrollView hscroll = new HorizontalScrollView(this);
        hscroll.addView(phone);
        previewCard.addView(hscroll);
        pageDetailCol.addView(previewCard);

        // ---- structure tree ----
        LinearLayout treeCard = card();
        treeCard.addView(title("بنية الصفحة"));
        StringBuilder sb = new StringBuilder();
        appendTreeText(tree, 0, sb);
        TextView tv = mono(sb.toString());
        tv.setTextSize(12);
        treeCard.addView(tv);
        pageDetailCol.addView(treeCard);

        // ---- images / texts / colors ----
        Pages.Usage usage = Pages.collectUsage(tree);
        if (!usage.imageAttrs.isEmpty()) {
            LinearLayout imgCard = card();
            imgCard.addView(title("صور الصفحة"));
            for (final Pages.Attr a : usage.imageAttrs) {
                final String path = pagesResolver != null
                        ? pagesResolver.resolveDrawablePath(a) : null;
                String label = (path != null ? path
                        : pagesResolver.refName(a)) + "  (" + a.name + ")";
                TextView rowTv = listRow("🖼 " + label);
                rowTv.setOnClickListener(new View.OnClickListener() {
                    public void onClick(View v) {
                        if (path != null) openFileDetail(path);
                        else toast("مرجع صورة غير قابل للفتح مباشرة");
                    }
                });
                imgCard.addView(rowTv);
                if (path != null) {
                    imgCard.addView(btn("استبدال: " + path, false,
                            new View.OnClickListener() {
                        public void onClick(View v) { confirmReplace(path); }
                    }));
                }
            }
            pageDetailCol.addView(imgCard);
        }
        if (!usage.textAttrs.isEmpty()) {
            LinearLayout txtCard = card();
            txtCard.addView(title("نصوص الصفحة"));
            for (final Pages.Attr a : usage.textAttrs) {
                final String shown = pagesResolver.resolveText(a);
                TextView rowTv = listRow("✎ " + a.name + ": " + shown
                        + (a.type == 0x01
                                ? "  (" + pagesResolver.refName(a) + ")"
                                : ""));
                rowTv.setOnClickListener(new View.OnClickListener() {
                    public void onClick(View v) {
                        editPageAttrDialog(p, a, "text", shown);
                    }
                });
                txtCard.addView(rowTv);
            }
            pageDetailCol.addView(txtCard);
        }
        if (!usage.colorAttrs.isEmpty()) {
            LinearLayout colCard = card();
            colCard.addView(title("ألوان الصفحة"));
            for (final Pages.Attr a : usage.colorAttrs) {
                Integer c = pagesResolver.resolveColor(a);
                String hex = c != null
                        ? String.format(Locale.US, "#%08X", c) : a.value;
                TextView rowTv = listRow("🎨 " + a.name + ": " + hex
                        + (a.type == 0x01
                                ? "  (" + pagesResolver.refName(a) + ")"
                                : ""));
                if (c != null) rowTv.setTextColor(c);
                rowTv.setOnClickListener(new View.OnClickListener() {
                    public void onClick(View v) {
                        editPageAttrDialog(p, a, "color",
                                String.format(Locale.US, "#%08X",
                                        pagesResolver.resolveColor(a) != null
                                                ? pagesResolver.resolveColor(a)
                                                : 0));
                    }
                });
                colCard.addView(rowTv);
            }
            pageDetailCol.addView(colCard);
        }
    }

    private void appendTreeText(Pages.Node n, int depth, StringBuilder sb) {
        for (int i = 0; i < depth; i++) sb.append("  ");
        sb.append(depth == 0 ? "" : "├ ").append(n.name);
        Pages.Attr id = n.attr("id");
        if (id != null && pagesResolver != null) {
            ArscEditor.Entry e = id.type == 0x01
                    ? pagesResolver.byId(id.data) : null;
            sb.append("  @").append(e != null ? e.key : id.value);
        }
        Pages.Attr text = n.attr("text");
        if (text != null && pagesResolver != null) {
            String t = pagesResolver.resolveText(text);
            if (t.length() > 40) t = t.substring(0, 40) + "…";
            sb.append("  «").append(t).append("»");
        }
        sb.append("\n");
        for (Pages.Node c : n.children) appendTreeText(c, depth + 1, sb);
    }

    // ---- preview rendering: PNode -> real Views ----
    private View buildPreviewView(final Pages.PNode p, boolean root) {
        if (p == null) return null;
        if (p.visibility == 8 && !previewGhost) return null;
        String t = p.type;
        View view;
        boolean container = t.contains("Layout") || t.equals("merge")
                || t.contains("ScrollView") || t.contains("ViewGroup")
                || t.contains("Toolbar") || t.contains("AppBar")
                || t.contains("CardView") || t.contains("TabLayout")
                || t.contains("NavigationView") || t.contains("ViewPager");
        if (p.placeholder) {
            TextView tv = new TextView(this);
            tv.setText("▦ " + p.placeholderLabel);
            tv.setTextColor(GRAY);
            tv.setGravity(Gravity.CENTER);
            tv.setBackground(rounded(previewDarkBg ? SURFACE2 : 0xFFE3E6EC,
                    10));
            tv.setPadding(dp(8), dp(16), dp(8), dp(16));
            view = tv;
        } else if (t.equals("LinearLayout") || t.equals("merge")
                || t.contains("ScrollView") || t.contains("CardView")
                || t.contains("AppBar") || t.contains("TextInputLayout")) {
            LinearLayout ll = new LinearLayout(this);
            ll.setOrientation(t.equals("LinearLayout")
                    ? p.orientation : LinearLayout.VERTICAL);
            view = ll;
            addPreviewChildren(ll, p);
        } else if (t.equals("RelativeLayout")
                || t.equals("ConstraintLayout")
                || t.equals("CoordinatorLayout")
                || t.equals("DrawerLayout") || t.equals("FrameLayout")
                || t.contains("ViewPager")) {
            // approximation: stack vertically (constraints not solved)
            LinearLayout ll = new LinearLayout(this);
            ll.setOrientation(LinearLayout.VERTICAL);
            view = ll;
            addPreviewChildren(ll, p);
        } else if (t.contains("ImageView") || t.equals("ImageButton")) {
            ImageView iv = new ImageView(this);
            iv.setAdjustViewBounds(true);
            iv.setMinimumHeight(dp(48));
            if (p.srcDrawablePath != null) loadPreviewBitmap(iv,
                    p.srcDrawablePath);
            else iv.setBackground(rounded(0xFFD8DEE9, 8));
            view = iv;
        } else if (t.contains("Button") || t.contains("Chip")) {
            Button b = new Button(this);
            b.setText(p.text.length() > 0 ? p.text : t);
            b.setAllCaps(false);
            if (p.textColor != null) b.setTextColor(p.textColor);
            else b.setTextColor(Color.WHITE);
            b.setBackground(rounded(p.bgColor != null ? p.bgColor : BLUE,
                    12));
            view = b;
        } else if (t.equals("EditText") || t.contains("TextInputEditText")) {
            EditText et = new EditText(this);
            et.setText(p.text);
            et.setHint(p.hint.length() > 0 ? p.hint : "إدخال…");
            et.setEnabled(false);
            if (p.textColor != null) et.setTextColor(p.textColor);
            else et.setTextColor(previewDarkBg ? INK : 0xFF14181F);
            view = et;
        } else if (t.equals("CheckBox") || t.equals("RadioButton")) {
            CheckBox cb = new CheckBox(this);
            cb.setText(p.text);
            cb.setEnabled(false);
            cb.setTextColor(p.textColor != null ? p.textColor
                    : previewDarkBg ? INK : 0xFF14181F);
            view = cb;
        } else if (t.contains("Switch") || t.equals("ToggleButton")) {
            Switch sw = new Switch(this);
            sw.setText(p.text);
            sw.setEnabled(false);
            sw.setTextColor(p.textColor != null ? p.textColor
                    : previewDarkBg ? INK : 0xFF14181F);
            view = sw;
        } else if (t.equals("ProgressBar")) {
            ProgressBar pb = new ProgressBar(this, null,
                    android.R.attr.progressBarStyleHorizontal);
            pb.setProgress(60);
            view = pb;
        } else if (t.equals("Toolbar")) {
            TextView tv = new TextView(this);
            tv.setText(p.text.length() > 0 ? p.text
                    : detailPage != null ? detailPage.title : "شريط علوي");
            tv.setTextSize(17);
            tv.setTypeface(Typeface.DEFAULT_BOLD);
            tv.setTextColor(p.textColor != null ? p.textColor : Color.WHITE);
            tv.setBackgroundColor(p.bgColor != null ? p.bgColor : BLUE);
            tv.setPadding(dp(14), dp(12), dp(14), dp(12));
            view = tv;
            if (!p.children.isEmpty()) {
                LinearLayout wrap = new LinearLayout(this);
                wrap.setOrientation(LinearLayout.VERTICAL);
                wrap.addView(tv);
                addPreviewChildren(wrap, p);
                view = wrap;
            }
        } else if (t.equals("View") || t.equals("Space")) {
            View v = new View(this);
            v.setMinimumHeight(dp(2));
            view = v;
        } else {
            TextView tv = new TextView(this);
            tv.setText(p.text.length() > 0 ? p.text
                    : p.hint.length() > 0 ? p.hint : "");
            tv.setTextSize(Math.max(10f, Math.min(34f,
                    p.textSizeSp * previewZoom)));
            if (p.bold) tv.setTypeface(Typeface.DEFAULT_BOLD);
            tv.setTextColor(p.textColor != null ? p.textColor
                    : previewDarkBg ? INK : 0xFF14181F);
            view = tv;
            if (container && !p.children.isEmpty()) {
                LinearLayout wrap = new LinearLayout(this);
                wrap.setOrientation(LinearLayout.VERTICAL);
                if (tv.getText().length() > 0) wrap.addView(tv);
                addPreviewChildren(wrap, p);
                view = wrap;
            }
        }
        // background / padding / visibility / outline
        if (p.bgColor != null && !(view instanceof Button)) {
            view.setBackgroundColor(p.bgColor);
        } else if (p.bgDrawablePath != null && view instanceof ImageView) {
            loadPreviewBitmap((ImageView) view, p.bgDrawablePath);
        }
        float pad = p.paddingDp;
        int pl = dp(Math.round((p.padDp[0] >= 0 ? p.padDp[0] : pad)
                * previewZoom));
        int pt = dp(Math.round((p.padDp[1] >= 0 ? p.padDp[1] : pad)
                * previewZoom));
        int pr = dp(Math.round((p.padDp[2] >= 0 ? p.padDp[2] : pad)
                * previewZoom));
        int pb = dp(Math.round((p.padDp[3] >= 0 ? p.padDp[3] : pad)
                * previewZoom));
        if (pl + pt + pr + pb > 0) view.setPadding(pl, pt, pr, pb);
        if (p.visibility != 0 && previewGhost) view.setAlpha(0.35f);
        if (previewOutline) {
            GradientDrawable outline = new GradientDrawable();
            outline.setColor(Color.TRANSPARENT);
            outline.setStroke(dp(1), 0xFFFF9F0A);
            outline.setCornerRadius(dp(6));
            view.setForeground(outline);
        }
        view.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { showElementProps(p); }
        });
        return view;
    }

    private void addPreviewChildren(LinearLayout parent, Pages.PNode p) {
        for (Pages.PNode child : p.children) {
            View cv = buildPreviewView(child, false);
            if (cv == null) continue;
            LinearLayout.LayoutParams lp = previewLayoutParams(child, p);
            parent.addView(cv, lp);
        }
    }

    private LinearLayout.LayoutParams previewLayoutParams(Pages.PNode p,
            Pages.PNode parent) {
        int w = p.widthMode == -1 ? ViewGroup.LayoutParams.MATCH_PARENT
                : p.widthMode == 0
                        ? dp(Math.max(1, Math.round(p.widthDp * previewZoom)))
                        : ViewGroup.LayoutParams.WRAP_CONTENT;
        int h = p.heightMode == -1 ? ViewGroup.LayoutParams.MATCH_PARENT
                : p.heightMode == 0
                        ? dp(Math.max(1, Math.round(p.heightDp * previewZoom)))
                        : ViewGroup.LayoutParams.WRAP_CONTENT;
        boolean horiz = parent != null && parent.orientation == 0
                && "LinearLayout".equals(parent.type);
        if (p.weight > 0 && horiz && p.widthMode == 0 && p.widthDp == 0) {
            w = 0;
        }
        if (p.weight > 0 && !horiz && p.heightMode == 0 && p.heightDp == 0) {
            h = 0;
        }
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(w, h,
                p.weight);
        lp.setMargins(dp(Math.round(p.marginDp[0] * previewZoom)),
                dp(Math.round(p.marginDp[1] * previewZoom)),
                dp(Math.round(p.marginDp[2] * previewZoom)),
                dp(Math.round(p.marginDp[3] * previewZoom)));
        if (p.layoutGravity != 0) lp.gravity = p.layoutGravity;
        return lp;
    }

    private void loadPreviewBitmap(final ImageView iv, final String path) {
        if (currentProject == null) return;
        final File apk = new File(currentProject.apkPath);
        bg.execute(new Runnable() {
            public void run() {
                try {
                    byte[] data = entryBytes(apk, path);
                    final Bitmap bmp = BitmapFactory.decodeByteArray(data, 0,
                            data.length);
                    runOnUiThread(new Runnable() {
                        public void run() {
                            if (bmp != null) iv.setImageBitmap(bmp);
                            else iv.setBackground(rounded(0xFFD8DEE9, 8));
                        }
                    });
                } catch (Exception ignored) {}
            }
        });
    }

    private void showElementProps(final Pages.PNode p) {
        if (detailPage == null) return;
        final Pages.Page page = detailPage;
        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setPadding(dp(18), dp(8), dp(18), dp(4));
        col.addView(body("النوع: " + p.fullType));
        if (p.idName.length() > 0) col.addView(body("المعرف: @" + p.idName));
        col.addView(body("الحجم: " + dimLabel(p.widthMode, p.widthDp)
                + " × " + dimLabel(p.heightMode, p.heightDp)
                + (p.weight > 0 ? " • وزن " + p.weight : "")));
        col.addView(body("الظهور: " + (p.visibility == 0 ? "ظاهر"
                : p.visibility == 4 ? "غير مرئي" : "مخفي (gone)")));
        if (p.text.length() > 0) col.addView(body("النص: " + p.text));
        if (p.textColor != null) {
            col.addView(body("لون النص: "
                    + String.format(Locale.US, "#%08X", p.textColor)));
        }
        if (p.bgColor != null) {
            col.addView(body("لون الخلفية: "
                    + String.format(Locale.US, "#%08X", p.bgColor)));
        }
        if (p.srcRefName.length() > 0) {
            col.addView(body("الصورة: " + p.srcRefName
                    + (p.srcDrawablePath != null
                            ? "\n" + p.srcDrawablePath : "")));
        }
        col.addView(body("الحشوة: " + Math.round(p.paddingDp) + "dp"
                + " • حجم النص: " + Math.round(p.textSizeSp) + "sp"));
        ScrollView sv = new ScrollView(this);
        sv.addView(col);
        AlertDialog.Builder b = new AlertDialog.Builder(this)
                .setTitle("خصائص: " + p.type)
                .setView(sv)
                .setNegativeButton("إغلاق", null);
        final Pages.Node node = p.node;
        if (node != null) {
            final Pages.Attr textAttr = node.attr("text");
            final Pages.Attr colorAttr = node.attr("textColor") != null
                    ? node.attr("textColor") : node.attr("background");
            final Pages.Attr padAttr = node.attr("padding");
            final Pages.Attr sizeAttr = node.attr("textSize");
            final Pages.Attr visAttr = node.attr("visibility");
            b.setPositiveButton("تعديل…", (d, w) -> {
                List<String> opts = new ArrayList<String>();
                final List<Runnable> acts = new ArrayList<Runnable>();
                if (textAttr != null) {
                    opts.add("تعديل النص");
                    acts.add(new Runnable() {
                        public void run() {
                            editPageAttrDialog(page, textAttr, "text",
                                    pagesResolver.resolveText(textAttr));
                        }
                    });
                }
                if (colorAttr != null) {
                    opts.add("تعديل اللون (" + colorAttr.name + ")");
                    acts.add(new Runnable() {
                        public void run() {
                            Integer c = pagesResolver.resolveColor(colorAttr);
                            editPageAttrDialog(page, colorAttr, "color",
                                    String.format(Locale.US, "#%08X",
                                            c != null ? c : 0xFF000000));
                        }
                    });
                }
                if (padAttr != null) {
                    opts.add("تعديل الحشوة (padding)");
                    acts.add(new Runnable() {
                        public void run() {
                            editPageAttrDialog(page, padAttr, "dimension",
                                    padAttr.value);
                        }
                    });
                }
                if (sizeAttr != null) {
                    opts.add("تعديل حجم النص");
                    acts.add(new Runnable() {
                        public void run() {
                            editPageAttrDialog(page, sizeAttr, "dimension",
                                    sizeAttr.value);
                        }
                    });
                }
                if (visAttr != null) {
                    opts.add("تبديل الظهور");
                    acts.add(new Runnable() {
                        public void run() {
                            String next = p.visibility == 0
                                    ? "gone" : "visible";
                            applyPageAttrEdit(page, visAttr, next);
                        }
                    });
                }
                if (p.srcDrawablePath != null) {
                    opts.add("استبدال الصورة بملف");
                    acts.add(new Runnable() {
                        public void run() { confirmReplace(p.srcDrawablePath); }
                    });
                    opts.add("فتح ملف الصورة");
                    acts.add(new Runnable() {
                        public void run() { openFileDetail(p.srcDrawablePath); }
                    });
                }
                if (opts.isEmpty()) {
                    toast("لا خصائص قابلة للتعديل مباشرة لهذا العنصر");
                    return;
                }
                new AlertDialog.Builder(MainActivity.this)
                        .setTitle("تعديل: " + p.type)
                        .setItems(opts.toArray(new String[0]), (d2, which) ->
                                acts.get(which).run())
                        .show();
            });
        }
        b.show();
    }

    private String dimLabel(int mode, float dpVal) {
        return mode == -1 ? "match_parent" : mode == -2 ? "wrap_content"
                : Math.round(dpVal) + "dp";
    }

    private void editPageAttrDialog(final Pages.Page page,
            final Pages.Attr attr, final String kind, String current) {
        final EditText input = input("القيمة الجديدة", true, false);
        input.setText(current != null ? current : "");
        if ("color".equals(kind) || "dimension".equals(kind)) {
            input.setLayoutDirection(View.LAYOUT_DIRECTION_LTR);
        }
        String hint = "color".equals(kind)
                ? "لون بصيغة #AARRGGBB أو #RRGGBB"
                : "dimension".equals(kind) ? "مثال: 16dp أو 14sp"
                : attr.type == 0x01
                        ? "النص في resources.arsc ("
                                + pagesResolver.refName(attr)
                                + ") — تعديله يغيّر كل استعمالاته"
                        : "نص مباشر في التخطيط";
        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setPadding(dp(18), dp(4), dp(18), dp(4));
        col.addView(body(hint));
        col.addView(input);
        if ("color".equals(kind)) {
            col.addView(btn("🎨 محول/منتقي الألوان", false,
                    new View.OnClickListener() {
                        public void onClick(View v) {
                            int initial = 0xFF000000;
                            try {
                                initial = Colors.parse(
                                        input.getText().toString());
                            } catch (Exception ignored) {}
                            openColorConverter(initial, new ColorPicked() {
                                public void picked(int argb) {
                                    input.setText(Colors.toHex(argb));
                                }
                            });
                        }
                    }));
        }
        new AlertDialog.Builder(this)
                .setTitle("تعديل " + attr.name)
                .setView(col)
                .setPositiveButton("حفظ", (d, w) ->
                        applyPageAttrEdit(page, attr,
                                input.getText().toString()))
                .setNegativeButton("إلغاء", null)
                .show();
    }

    /** Apply a page property edit via arsc (ref) or AXML (literal). */
    private void applyPageAttrEdit(final Pages.Page page,
            final Pages.Attr attr, final String value) {
        if (currentProject == null) return;
        final File apk = new File(currentProject.apkPath);
        bg.execute(new Runnable() {
            public void run() {
                try {
                    if (attr.type == 0x01 && pagesResolver != null) {
                        ArscEditor.Entry e = pagesResolver.byId(attr.data);
                        if (e != null && e.editable) {
                            byte[] arsc = entryBytes(apk, "resources.arsc");
                            byte[] edited = ArscEditor.setEntryValue(arsc,
                                    e.ordinal, value);
                            ArscEditor.listEntries(edited);
                            pending().putReplace("resources.arsc", edited,
                                    false, "تحرير صفحة (arsc)");
                            finishPageEdit("حُفظ في resources.arsc معلّقًا");
                            return;
                        }
                    }
                    if (page.layoutEntry.length() == 0) {
                        throw new Exception("لا ملف تخطيط لهذه الصفحة");
                    }
                    byte[] layout = entryBytes(apk, page.layoutEntry);
                    byte[] edited = AxmlEditor.setAttr(layout, attr.ordinal,
                            value);
                    pending().putReplace(page.layoutEntry, edited, false,
                            "تحرير تخطيط صفحة");
                    finishPageEdit("حُفظ التخطيط معلّقًا");
                } catch (final Exception e) {
                    runOnUiThread(new Runnable() {
                        public void run() {
                            errorDialog("تعذّر التعديل", e);
                        }
                    });
                }
            }
        });
    }

    private void finishPageEdit(final String msg) {
        runOnUiThread(new Runnable() {
            public void run() {
                toast(msg + " — المعاينة تتحدث الآن");
                refreshPendingBar();
                pagesLoadedFor = "";
                loadPagesData(true);
            }
        });
    }

    // ---- offline close-source generation ----
    private void sourceGenDialog() {
        if (currentProject == null) return;
        if (pagesResolver == null || pagesList.isEmpty()) {
            toast("جارٍ كشف الصفحات أولًا…");
            showSection(NavState.PAGES);
            return;
        }
        final CheckBox includeImages = new CheckBox(this);
        includeImages.setText("تضمين صور التطبيق (لتطبيقك أنت فقط)");
        includeImages.setTextColor(INK);
        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setPadding(dp(18), dp(8), dp(18), dp(4));
        col.addView(body("يولّد أوفلاين مشروع Android بدايةً قريبًا من هذا"
                + " التطبيق بنفس البنية والاستايل: صفحاته وتخطيطاته"
                + " ونصوصه وألوانه وصلاحياته. ذا إعادة بناء قريبة، مو"
                + " السورس الأصلي حرفيًا (ما يرجع من APK)، ولتطبيقاتك أو"
                + " المصرح لك بها فقط."));
        col.addView(includeImages);
        new AlertDialog.Builder(this)
                .setTitle("توليد سورس قريب")
                .setView(col)
                .setPositiveButton("توليد وحفظ ZIP", (d, w) ->
                        generateSourceZip(includeImages.isChecked()))
                .setNeutralButton("حسّن بالذكاء", (d, w) -> {
                    Pages.Page p = detailPage != null ? detailPage
                            : pagesList.isEmpty() ? null : pagesList.get(0);
                    if (p == null) return;
                    askAboutCurrent("صفحة: " + p.title, pageContext(p),
                            "اكتب كود Activity وتخطيطًا قريبًا من هذه"
                                    + " الصفحة بنفس الاستايل، جاهزًا للصق في"
                                    + " مشروع مولّد: " + p.title);
                })
                .setNegativeButton("إلغاء", null)
                .show();
    }

    private void generateSourceZip(final boolean includeImages) {
        if (currentProject == null) return;
        final File apk = new File(currentProject.apkPath);
        toast("جارٍ توليد السورس…");
        bg.execute(new Runnable() {
            public void run() {
                try {
                    SourceGen.Input in = new SourceGen.Input();
                    in.packageName = currentProject.packageName != null
                            && currentProject.packageName.length() > 0
                            ? currentProject.packageName : "com.example.app";
                    in.appLabel = currentProject.label != null
                            && currentProject.label.length() > 0
                            ? currentProject.label : currentProject.name;
                    try {
                        AxmlEditor.ManifestInfo mi = AxmlEditor.manifestInfo(
                                entryBytes(apk, "AndroidManifest.xml"));
                        if (mi.minSdk > 0) in.minSdk = mi.minSdk;
                        if (mi.targetSdk > 0) in.targetSdk = mi.targetSdk;
                        in.permissions.addAll(mi.permissions);
                        if (mi.label.length() > 0
                                && !mi.label.startsWith("@")) {
                            in.appLabel = mi.label;
                        }
                    } catch (Exception ignored) {}
                    for (Pages.Page p : pagesList) {
                        if ("layout".equals(p.kind)
                                && p.layoutEntry.length() == 0) continue;
                        SourceGen.PageInput pi = new SourceGen.PageInput();
                        pi.title = p.title;
                        pi.className = p.className;
                        pi.layoutName = p.layoutName;
                        pi.launcher = p.launcher;
                        Pages.Node tree = layoutTrees.get(p.layoutEntry);
                        if (tree != null && pagesResolver != null) {
                            pi.layoutXml = Pages.nodeToXml(tree,
                                    pagesResolver);
                        }
                        in.pages.add(pi);
                    }
                    if (pagesResolver != null) {
                        for (ArscEditor.Entry e : pagesResolver.all) {
                            if ("string".equals(e.typeName)
                                    && e.value != null
                                    && !in.strings.containsKey(e.key)) {
                                in.strings.put(e.key, e.value);
                            } else if ("color".equals(e.typeName)
                                    && e.value != null
                                    && e.value.startsWith("#")
                                    && !in.colors.containsKey(e.key)) {
                                in.colors.put(e.key, e.value);
                            }
                        }
                        ArscEditor.Entry primary = pagesResolver
                                .byTypeKey("color", "colorPrimary");
                        if (primary != null && primary.value != null
                                && primary.value.startsWith("#")) {
                            in.themeColor = primary.value;
                        }
                    }
                    if (includeImages) {
                        int added = 0;
                        for (ZipTools.EntryInfo e : effectiveEntries()) {
                            if (added >= 200) break;
                            String n = e.name;
                            if (n.startsWith("res/")
                                    && (n.endsWith(".png") || n.endsWith(".jpg")
                                            || n.endsWith(".jpeg")
                                            || n.endsWith(".webp")
                                            || n.endsWith(".gif"))
                                    && e.size < 4 * 1024 * 1024) {
                                try {
                                    in.images.put(n, entryBytes(apk, n));
                                    added++;
                                } catch (Exception ignored) {}
                            }
                        }
                    }
                    final byte[] zip = SourceGen.zip(in);
                    runOnUiThread(new Runnable() {
                        public void run() {
                            pendingSourceZip = zip;
                            pendingSourceName = "source-close-"
                                    + in.packageName + ".zip";
                            createDocument(REQ_SAVE_SOURCE_ZIP,
                                    pendingSourceName, "application/zip");
                        }
                    });
                } catch (final Exception e) {
                    runOnUiThread(new Runnable() {
                        public void run() {
                            errorDialog("فشل توليد السورس", e);
                        }
                    });
                }
            }
        });
    }

    // ================= v1.7 dex unpack (MT-style) =================
    private File dexTreeRoot;
    private File dexTreeFolder;
    private String dexTreeEntry;
    private LinearLayout dexTreeCol;
    private boolean[] dexUnpackCancel = {false};

    private File dexUnpackDir(String entry) {
        String base = entry.replace(".dex", "");
        return new File(getFilesDir(), "projects/" + currentProject.id
                + "/dexunpack/" + base);
    }

    private void openDexUnpack(final String entry, final byte[] data) {
        if (currentProject == null) return;
        final File root = dexUnpackDir(entry);
        if (DexUnpack.countSmali(root) > 0) {
            new AlertDialog.Builder(this)
                    .setTitle("فكّ " + entry)
                    .setMessage("يوجد فكّ سابق: "
                            + DexUnpack.countSmali(root) + " ملف smali ("
                            + humanSize(DexUnpack.treeBytes(root))
                            + "). تفتحه كما هو أم تعيد الفكّ من الصفر؟"
                            + " إعادة الفكّ تحذف تعديلات المجلد غير"
                            + " المجمّعة.")
                    .setPositiveButton("فتح الموجود", (d, w) ->
                            showDexTree(entry, root))
                    .setNeutralButton("إعادة الفكّ", (d, w) ->
                            runDexUnpack(entry, data, root))
                    .setNegativeButton("إلغاء", null)
                    .show();
        } else {
            runDexUnpack(entry, data, root);
        }
    }

    private void runDexUnpack(final String entry, final byte[] data,
            final File root) {
        dexUnpackCancel[0] = false;
        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setPadding(dp(20), dp(10), dp(20), dp(4));
        final TextView status = body("جارٍ فكّ " + entry + " إلى مجلد…");
        final ProgressBar bar = new ProgressBar(this, null,
                android.R.attr.progressBarStyleHorizontal);
        bar.setMax(100);
        col.addView(status);
        col.addView(bar);
        final AlertDialog dialog = new AlertDialog.Builder(this)
                .setTitle("فكّ dex إلى مجلد")
                .setView(col)
                .setNegativeButton("إلغاء الفكّ", (d, w) ->
                        dexUnpackCancel[0] = true)
                .setCancelable(false)
                .show();
        bg.execute(new Runnable() {
            public void run() {
                try {
                    deleteRec(root);
                    DexUnpack.Result r = DexUnpack.unpack(data, root,
                            new DexUnpack.Progress() {
                        public boolean onProgress(final int done,
                                final int total, final String cur) {
                            runOnUiThread(new Runnable() {
                                public void run() {
                                    bar.setProgress(total > 0
                                            ? done * 100 / total : 0);
                                    status.setText("فُكّ " + done + " / "
                                            + total + " كلاسًا\n" + cur);
                                }
                            });
                            return !dexUnpackCancel[0];
                        }
                    });
                    final DexUnpack.Result res = r;
                    runOnUiThread(new Runnable() {
                        public void run() {
                            dialog.dismiss();
                            toast(res.cancelled
                                    ? "أُلغي الفكّ — المجلد جزئي ("
                                            + res.classes + " كلاسًا)"
                                    : "اكتمل الفكّ: " + res.classes
                                            + " ملف smali ("
                                            + humanSize(res.bytes) + ")");
                            showDexTree(entry, root);
                        }
                    });
                } catch (final Exception e) {
                    runOnUiThread(new Runnable() {
                        public void run() {
                            dialog.dismiss();
                            errorDialog("فشل فكّ dex", e);
                        }
                    });
                }
            }
        });
    }

    private void deleteRec(File f) {
        if (f == null || !f.exists()) return;
        if (f.isDirectory()) {
            File[] kids = f.listFiles();
            if (kids != null) for (File k : kids) deleteRec(k);
        }
        f.delete();
    }

    private void showDexTree(String entry, File root) {
        dexTreeEntry = entry;
        dexTreeRoot = root;
        dexTreeFolder = root;
        LinearLayout col = openEditorScreen("مجلد smali — " + entry,
                fileDetailView);
        dexTreeCol = col;
        renderDexTree();
    }

    private void renderDexTree() {
        if (dexTreeCol == null || dexTreeRoot == null) return;
        dexTreeCol.removeAllViews();
        final String entry = dexTreeEntry;
        final File root = dexTreeRoot;
        LinearLayout head = card();
        head.addView(title("📂 " + entry + " مفكوكًا"));
        head.addView(body(DexUnpack.countSmali(root) + " ملف smali • "
                + humanSize(DexUnpack.treeBytes(root))
                + " — تصفح الحزم كمجلدات مثل MT، حرّر أي .smali"
                + " واحفظ فيُجمّع كلاسه، أو أعد تجميع dex كاملًا."
                + " كل النتائج معلّقة والأصلي لا يُمس."));
        LinearLayout row1 = row();
        row1.addView(btn("إعادة تجميع dex كاملًا", true,
                new View.OnClickListener() {
            public void onClick(View v) { reassembleDexTree(entry, root); }
        }), weight1());
        row1.addView(btn("تحقق dex", false, new View.OnClickListener() {
            public void onClick(View v) { dexValidateDialog(entry); }
        }), weight1());
        head.addView(row1);
        LinearLayout row2 = row();
        row2.addView(btn("تصدير ZIP", false, new View.OnClickListener() {
            public void onClick(View v) {
                bg.execute(new Runnable() {
                    public void run() {
                        try {
                            final byte[] zip = DexUnpack.exportZip(root);
                            runOnUiThread(new Runnable() {
                                public void run() {
                                    pendingSourceZip = zip;
                                    pendingSourceName = entry.replace(".dex",
                                            "-smali.zip");
                                    createDocument(REQ_SAVE_SOURCE_ZIP,
                                            pendingSourceName,
                                            "application/zip");
                                }
                            });
                        } catch (final Exception e) {
                            runOnUiThread(new Runnable() {
                                public void run() {
                                    errorDialog("فشل التصدير", e);
                                }
                            });
                        }
                    }
                });
            }
        }), weight1());
        row2.addView(btn("استيراد ZIP معدّل", false,
                new View.OnClickListener() {
            public void onClick(View v) {
                pickFile(REQ_IMPORT_SMALI_ZIP, "application/zip");
            }
        }), weight1());
        row2.addView(btn("جدول النصوص", false, new View.OnClickListener() {
            public void onClick(View v) { dexStringTableDialog(entry); }
        }), weight1());
        head.addView(row2);
        LinearLayout row3 = row();
        row3.addView(btn("بحث دوال/حقول", false, new View.OnClickListener() {
            public void onClick(View v) { dexMemberSearchDialog(); }
        }), weight1());
        row3.addView(btn("معلومات dex", false, new View.OnClickListener() {
            public void onClick(View v) { dexValidateDialog(entry); }
        }), weight1());
        head.addView(row3);
        dexTreeCol.addView(head);

        final EditText search = input("ابحث باسم ملف أو نص داخل smali…",
                false, false);
        dexTreeCol.addView(search);
        final LinearLayout results = new LinearLayout(this);
        results.setOrientation(LinearLayout.VERTICAL);
        dexTreeCol.addView(results);
        search.addTextChangedListener(simpleWatcher(new Runnable() {
            public void run() {
                final String q = search.getText().toString().trim();
                results.removeAllViews();
                if (q.length() < 2) return;
                results.addView(body("جارٍ البحث…"));
                final boolean[] cancel = {false};
                bg.execute(new Runnable() {
                    public void run() {
                        final List<DexUnpack.Match> matches =
                                DexUnpack.search(root, q, 200, cancel);
                        runOnUiThread(new Runnable() {
                            public void run() {
                                if (!q.equals(search.getText().toString()
                                        .trim())) return;
                                results.removeAllViews();
                                results.addView(body("نتائج: "
                                        + matches.size()
                                        + (matches.size() >= 200
                                                ? " (أول 200)" : "")));
                                for (final DexUnpack.Match m : matches) {
                                    TextView tv = listRow(m.relPath
                                            + "\n" + m.snippet);
                                    tv.setOnClickListener(
                                            new View.OnClickListener() {
                                        public void onClick(View v) {
                                            openSmaliFile(entry, root,
                                                    new File(root, m.relPath));
                                        }
                                    });
                                    results.addView(tv);
                                }
                            }
                        });
                    }
                });
            }
        }));

        // breadcrumb + folder listing
        String rel = DexUnpack.relPath(root, dexTreeFolder);
        LinearLayout navRow = row();
        navRow.setGravity(Gravity.CENTER_VERTICAL);
        navRow.addView(smallBtn("⬆ أعلى", new View.OnClickListener() {
            public void onClick(View v) {
                if (!dexTreeFolder.equals(root)
                        && dexTreeFolder.getParentFile() != null) {
                    dexTreeFolder = dexTreeFolder.getParentFile();
                    renderDexTree();
                }
            }
        }));
        TextView crumb = body("/" + (rel.equals(dexTreeFolder.getName())
                && dexTreeFolder.equals(root) ? "" : rel));
        crumb.setTextColor(INK);
        crumb.setTypeface(Typeface.MONOSPACE);
        navRow.addView(crumb, new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        dexTreeCol.addView(navRow);
        List<File> kids = DexUnpack.listFolder(dexTreeFolder);
        if (kids.isEmpty()) {
            dexTreeCol.addView(body("مجلد فارغ."));
        }
        int shown = 0;
        for (final File k : kids) {
            if (++shown > 400) {
                dexTreeCol.addView(body("يعرض أول 400 — استخدم البحث"));
                break;
            }
            if (k.isDirectory()) {
                int count = DexUnpack.countSmali(k);
                TextView tv = listRow("📁 " + k.getName() + "/  •  "
                        + count + " كلاسًا");
                tv.setOnClickListener(new View.OnClickListener() {
                    public void onClick(View v) {
                        dexTreeFolder = k;
                        renderDexTree();
                    }
                });
                dexTreeCol.addView(tv);
            } else {
                TextView tv = listRow("📄 " + k.getName() + "  •  "
                        + humanSize(k.length()));
                tv.setOnClickListener(new View.OnClickListener() {
                    public void onClick(View v) {
                        openSmaliFile(entry, root, k);
                    }
                });
                dexTreeCol.addView(tv);
            }
        }
    }

    private void openSmaliFile(final String entry, final File root,
            final File file) {
        bg.execute(new Runnable() {
            public void run() {
                try {
                    final String text = DexUnpack.readText(file);
                    final String rel = DexUnpack.relPath(root, file);
                    runOnUiThread(new Runnable() {
                        public void run() {
                            openTextEditor(rel, text, new TextSave() {
                                public void save(String edited)
                                        throws Exception {
                                    DexUnpack.writeText(file, edited);
                                    File apk = new File(
                                            currentProject.apkPath);
                                    byte[] dex = entryBytes(apk, entry);
                                    byte[] newDex = SmaliTools
                                            .assembleClassIntoDex(dex,
                                                    edited);
                                    pending().putReplace(entry, newDex,
                                            false, "تحرير Smali (مجلد)");
                                }
                            }, editorView);
                        }
                    });
                } catch (final Exception e) {
                    runOnUiThread(new Runnable() {
                        public void run() {
                            errorDialog("تعذّر فتح الملف", e);
                        }
                    });
                }
            }
        });
    }

    private void reassembleDexTree(final String entry, final File root) {
        if (currentProject == null) return;
        toast("جارٍ إعادة تجميع dex من المجلد… قد يأخذ وقتًا");
        final File apk = new File(currentProject.apkPath);
        bg.execute(new Runnable() {
            public void run() {
                try {
                    byte[] orig = entryBytes(apk, entry);
                    int api = SmaliTools.apiLevel(orig);
                    byte[] newDex = DexUnpack.reassemble(root, api,
                            new DexUnpack.Progress() {
                        public boolean onProgress(int done, int total,
                                String cur) {
                            return true;
                        }
                    });
                    pending().putReplace(entry, newDex, false,
                            "إعادة تجميع dex من مجلد smali");
                    final int n = DexUnpack.countSmali(root);
                    runOnUiThread(new Runnable() {
                        public void run() {
                            toast("أُعيد تجميع " + n + " كلاسًا في "
                                    + entry + " وحُفظ معلّقًا");
                            refreshPendingBar();
                        }
                    });
                } catch (final Exception e) {
                    runOnUiThread(new Runnable() {
                        public void run() {
                            errorDialog("فشل إعادة التجميع", e);
                        }
                    });
                }
            }
        });
    }

    private void dexValidateDialog(final String entry) {
        if (currentProject == null) return;
        final File apk = new File(currentProject.apkPath);
        bg.execute(new Runnable() {
            public void run() {
                try {
                    final String report = DexUnpack.validateReport(entry,
                            entryBytes(apk, entry));
                    runOnUiThread(new Runnable() {
                        public void run() {
                            textDialog("معلومات وتحقق " + entry, report);
                        }
                    });
                } catch (final Exception e) {
                    runOnUiThread(new Runnable() {
                        public void run() { errorDialog("فشل التحقق", e); }
                    });
                }
            }
        });
    }

    private void dexStringTableDialog(final String entry) {
        if (currentProject == null) return;
        final File apk = new File(currentProject.apkPath);
        bg.execute(new Runnable() {
            public void run() {
                try {
                    final List<String> strings = DexUnpack.stringTable(
                            entryBytes(apk, entry), 20000);
                    runOnUiThread(new Runnable() {
                        public void run() {
                            LinearLayout col = new LinearLayout(
                                    MainActivity.this);
                            col.setOrientation(LinearLayout.VERTICAL);
                            col.setPadding(dp(16), dp(8), dp(16), dp(4));
                            col.addView(body("نصوص " + entry + ": "
                                    + strings.size()
                                    + " — اضغط نصًا لنسخه، أو استخدم"
                                    + " «بحث واستبدال نص داخل dex» لتعديله."));
                            final EditText search = input("ابحث في النصوص…",
                                    false, false);
                            col.addView(search);
                            final LinearLayout list = new LinearLayout(
                                    MainActivity.this);
                            list.setOrientation(LinearLayout.VERTICAL);
                            ScrollView sv = new ScrollView(MainActivity.this);
                            sv.addView(list);
                            col.addView(sv, new LinearLayout.LayoutParams(
                                    ViewGroup.LayoutParams.MATCH_PARENT,
                                    dp(420)));
                            final Runnable render = new Runnable() {
                                public void run() {
                                    list.removeAllViews();
                                    String q = search.getText().toString()
                                            .trim().toLowerCase(Locale.US);
                                    int shown = 0;
                                    for (final String s : strings) {
                                        if (q.length() > 0 && !s
                                                .toLowerCase(Locale.US)
                                                .contains(q)) continue;
                                        if (++shown > 300) {
                                            list.addView(body(
                                                    "يعرض أول 300 — ضيّق البحث"));
                                            break;
                                        }
                                        TextView tv = listRow(s);
                                        tv.setOnClickListener(
                                                new View.OnClickListener() {
                                            public void onClick(View v) {
                                                copyText(s);
                                                toast("نُسخ النص");
                                            }
                                        });
                                        list.addView(tv);
                                    }
                                    if (shown == 0) {
                                        list.addView(body("لا نصوص مطابقة."));
                                    }
                                }
                            };
                            search.addTextChangedListener(
                                    simpleWatcher(render));
                            render.run();
                            new AlertDialog.Builder(MainActivity.this)
                                    .setTitle("جدول نصوص " + entry)
                                    .setView(col)
                                    .setNegativeButton("إغلاق", null)
                                    .show();
                        }
                    });
                } catch (final Exception e) {
                    runOnUiThread(new Runnable() {
                        public void run() {
                            errorDialog("فشل قراءة النصوص", e);
                        }
                    });
                }
            }
        });
    }

    private void dexMemberSearchDialog() {
        if (dexIndex == null) {
            toast("حمّل الكلاسات أولًا من قسم الكود");
            return;
        }
        final EditText input = input("اسم دالة أو حقل…", false, false);
        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setPadding(dp(16), dp(8), dp(16), dp(4));
        col.addView(input);
        final LinearLayout list = new LinearLayout(this);
        list.setOrientation(LinearLayout.VERTICAL);
        ScrollView sv = new ScrollView(this);
        sv.addView(list);
        col.addView(sv, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(420)));
        input.addTextChangedListener(simpleWatcher(new Runnable() {
            public void run() {
                list.removeAllViews();
                String q = input.getText().toString().trim()
                        .toLowerCase(Locale.US);
                if (q.length() < 2) return;
                int shown = 0;
                for (final DexIndex.ClassInfo ci : dexIndex.defined) {
                    for (DexIndex.MethodInfo m : ci.methods) {
                        if (!m.name.toLowerCase(Locale.US).contains(q)) {
                            continue;
                        }
                        if (++shown > 200) break;
                        TextView tv = listRow("دالة " + m.signature()
                                + "\n" + ci.name);
                        tv.setOnClickListener(new View.OnClickListener() {
                            public void onClick(View v) {
                                openClassDetail(ci);
                            }
                        });
                        list.addView(tv);
                    }
                    for (DexIndex.FieldInfo f : ci.fields) {
                        if (!f.name.toLowerCase(Locale.US).contains(q)) {
                            continue;
                        }
                        if (++shown > 200) break;
                        TextView tv = listRow("حقل " + f.signature()
                                + "\n" + ci.name);
                        tv.setOnClickListener(new View.OnClickListener() {
                            public void onClick(View v) {
                                openClassDetail(ci);
                            }
                        });
                        list.addView(tv);
                    }
                    if (shown > 200) break;
                }
                if (shown == 0) list.addView(body("لا نتائج."));
            }
        }));
        new AlertDialog.Builder(this)
                .setTitle("بحث دوال وحقول في dex")
                .setView(col)
                .setNegativeButton("إغلاق", null)
                .show();
    }

    // ================= SAF =================
    private void pickFile(int code, String type) {
        Intent i = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        i.addCategory(Intent.CATEGORY_OPENABLE);
        i.setType(type);
        startActivityForResult(i, code);
    }

    private void createDocument(int code, String name, String type) {
        Intent i = new Intent(Intent.ACTION_CREATE_DOCUMENT);
        i.addCategory(Intent.CATEGORY_OPENABLE);
        i.setType(type);
        i.putExtra(Intent.EXTRA_TITLE, name);
        startActivityForResult(i, code);
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (resultCode != RESULT_OK || data == null || data.getData() == null) return;
        final Uri uri = data.getData();
        switch (requestCode) {
            case REQ_PICK_APK:
                copyPickedToCache(uri, "picked.apk", new FileCallback() {
                    public void done(File f, String name) { importProject(f, name); }
                });
                break;
            case REQ_PICK_APK_SIGN:
                copyPickedToCache(uri, "to-sign.apk", new FileCallback() {
                    public void done(File f, String name) {
                        apkToSign = f;
                        signStatus.setText("APK المختار للتوقيع: " + name);
                    }
                });
                break;
            case REQ_PICK_APK_VERIFY:
                copyPickedToCache(uri, "to-verify.apk", new FileCallback() {
                    public void done(File f, String name) { verifyApk(f); }
                });
                break;
            case REQ_SAVE_REPORT:
                if (currentProject != null) writeTextToUri(uri, currentProject.report);
                break;
            case REQ_EXTRACT:
                extractEntry(uri);
                break;
            case REQ_REPLACE_PICK:
                replaceEntry(uri);
                break;
            case REQ_REPLACE_ENTRY:
                replaceEntryPending(uri);
                break;
            case REQ_ADD_FILE:
                addEntryPending(uri);
                break;
            case REQ_SAVE_REBUILT:
                if (pendingRebuilt != null) copyFileToUri(pendingRebuilt, uri,
                        "حُفظ APK غير الموقّع. وقّعه من تبويب التوقيع قبل التثبيت");
                break;
            case REQ_IMPORT_KS:
                copyPickedToCache(uri, "imported.p12", new FileCallback() {
                    public void done(File f, String name) {
                        File dest = new File(getFilesDir(), "imported.p12");
                        try {
                            copyFile(f, dest);
                            setKeystoreFile(dest);
                            signStatus.setText("تم استيراد المخزن: " + name
                                    + ". أدخل كلمة مروره واضغط عرض الأسماء");
                        } catch (Exception e) {
                            signStatus.setText("فشل الاستيراد: " + err(e));
                        }
                    }
                });
                break;
            case REQ_EXPORT_KS:
                copyFileToUri(keystoreFile(), uri, "تم تصدير مخزن المفاتيح");
                break;
            case REQ_IMPORT_SMALI_ZIP:
                if (dexTreeRoot != null) {
                    final File root = dexTreeRoot;
                    final String entry = dexTreeEntry;
                    bg.execute(new Runnable() {
                        public void run() {
                            try {
                                InputStream in = getContentResolver()
                                        .openInputStream(uri);
                                if (in == null) {
                                    throw new Exception("تعذّر فتح ZIP");
                                }
                                final int n = DexUnpack.importZip(in, root);
                                runOnUiThread(new Runnable() {
                                    public void run() {
                                        toast("استُورد " + n
                                                + " ملف smali إلى المجلد");
                                        showDexTree(entry, root);
                                    }
                                });
                            } catch (final Exception e) {
                                runOnUiThread(new Runnable() {
                                    public void run() {
                                        errorDialog("فشل الاستيراد", e);
                                    }
                                });
                            }
                        }
                    });
                }
                break;
            case REQ_SAVE_SOURCE_ZIP:
                if (pendingSourceZip != null) {
                    final byte[] zipBytes = pendingSourceZip;
                    bg.execute(new Runnable() {
                        public void run() {
                            try {
                                OutputStream out = getContentResolver()
                                        .openOutputStream(uri);
                                if (out == null) {
                                    throw new Exception("تعذّر فتح وجهة الحفظ");
                                }
                                out.write(zipBytes);
                                out.close();
                                toast("حُفظ السورس القريب ZIP ("
                                        + humanSize(zipBytes.length) + ")");
                            } catch (Exception e) {
                                toast("فشل الحفظ: " + err(e));
                            }
                        }
                    });
                }
                break;
            case REQ_SAVE_SIGNED:
                if (pendingSigned != null) copyFileToUri(pendingSigned, uri,
                        "حُفظ APK الموقّع");
                break;
            case REQ_PICK_SOURCE_ZIP:
                importSourceZip(uri);
                break;
            case REQ_EXPORT_SOURCE_ZIP: {
                final File exportDir = pendingExportDir;
                bg.execute(new Runnable() {
                    public void run() {
                        try {
                            java.io.OutputStream os =
                                    getContentResolver().openOutputStream(uri);
                            SourceProjects.exportZip(exportDir, os);
                            os.close();
                            toast("صُدّر ZIP المعدّل");
                        } catch (final Exception e) {
                            runOnUiThread(new Runnable() {
                                public void run() {
                                    errorDialog("فشل تصدير ZIP", err(e));
                                }
                            });
                        }
                    }
                });
                break;
            }
            case REQ_PICK_DB:
                copyPickedToCache(uri, "picked.db", new FileCallback() {
                    public void done(File f, String name) {
                        openSqliteFile(f, name, null);
                    }
                });
                break;
            case REQ_SAVE_CSV:
                if (pendingCsvBytes != null) {
                    final byte[] csv = pendingCsvBytes;
                    bg.execute(new Runnable() {
                        public void run() {
                            try {
                                OutputStream out = getContentResolver()
                                        .openOutputStream(uri);
                                if (out == null) {
                                    throw new Exception("تعذّر فتح وجهة الحفظ");
                                }
                                out.write(csv);
                                out.close();
                                toast("حُفظ CSV (" + humanSize(csv.length)
                                        + ")");
                            } catch (Exception e) {
                                toast("فشل الحفظ: " + err(e));
                            }
                        }
                    });
                }
                break;
            case REQ_SAVE_DB:
                if (pendingExtractFile != null) {
                    copyFileToUri(pendingExtractFile, uri,
                            "حُفظ: " + pendingExtractName);
                    pendingExtractFile = null;
                } else if (pendingDbFile != null) {
                    copyFileToUri(pendingDbFile, uri, "حُفظت نسخة القاعدة");
                }
                break;
        }
    }

    private interface FileCallback {
        void done(File f, String name);
    }

    private void copyPickedToCache(final Uri uri, final String cacheName,
                                   final FileCallback cb) {
        bg.execute(new Runnable() {
            public void run() {
                try {
                    File dest = new File(getCacheDir(), cacheName);
                    InputStream in = getContentResolver().openInputStream(uri);
                    if (in == null) throw new Exception("تعذّر فتح الملف");
                    OutputStream out = new FileOutputStream(dest);
                    byte[] buf = new byte[65536];
                    int n;
                    while ((n = in.read(buf)) > 0) out.write(buf, 0, n);
                    in.close();
                    out.close();
                    final String name = queryDisplayName(uri);
                    runOnUiThread(new Runnable() {
                        public void run() { cb.done(dest, name); }
                    });
                } catch (final Exception e) {
                    runOnUiThread(new Runnable() {
                        public void run() { toast("فشل فتح الملف: " + err(e)); }
                    });
                }
            }
        });
    }

    private String queryDisplayName(Uri uri) {
        try {
            android.database.Cursor c = getContentResolver()
                    .query(uri, null, null, null, null);
            if (c != null) {
                int idx = c.getColumnIndex(android.provider.OpenableColumns.DISPLAY_NAME);
                if (idx >= 0 && c.moveToFirst()) {
                    String name = c.getString(idx);
                    c.close();
                    if (name != null) return name;
                }
                c.close();
            }
        } catch (Exception ignored) {}
        return "ملف";
    }

    private void extractEntry(final Uri uri) {
        final String entry = selectedEntry;
        if (currentProject == null || entry == null) return;
        final File apk = new File(currentProject.apkPath);
        bg.execute(new Runnable() {
            public void run() {
                try {
                    byte[] data = entryBytes(apk, entry);
                    OutputStream out = getContentResolver().openOutputStream(uri);
                    out.write(data);
                    out.close();
                    runOnUiThread(new Runnable() {
                        public void run() { toast("تم استخراج " + entry); }
                    });
                } catch (final Exception e) {
                    runOnUiThread(new Runnable() {
                        public void run() { toast("فشل الاستخراج: " + err(e)); }
                    });
                }
            }
        });
    }

    /** Entry bytes, honoring pending edits/additions. */
    private byte[] entryBytes(File apk, String entry) throws Exception {
        PendingChanges pc = pending();
        if (pc != null) {
            byte[] pendingData = pc.pendingData(entry);
            if (pendingData != null) return pendingData;
        }
        return ZipTools.readEntry(apk, entry);
    }

    /** Universal replace (v1.6): pick any file, compare, warn, confirm. */
    private void replaceEntryPending(final Uri replacementUri) {
        final String entry = selectedEntry;
        if (currentProject == null || entry == null) return;
        final File apk = new File(currentProject.apkPath);
        bg.execute(new Runnable() {
            public void run() {
                try {
                    InputStream in = getContentResolver()
                            .openInputStream(replacementUri);
                    final byte[] replacement = DexParser.readAll(in);
                    final String pickedName = queryDisplayName(replacementUri);
                    long oldSize = -1;
                    int oldW = 0, oldH = 0;
                    try {
                        byte[] old = entryBytes(apk, entry);
                        oldSize = old.length;
                        if (FileKnowledge.isImage(entry)) {
                            BitmapFactory.Options o =
                                    new BitmapFactory.Options();
                            o.inJustDecodeBounds = true;
                            BitmapFactory.decodeByteArray(old, 0,
                                    old.length, o);
                            oldW = o.outWidth;
                            oldH = o.outHeight;
                        }
                    } catch (Exception ignored) {}
                    final long fOldSize = oldSize;
                    final int fOldW = oldW, fOldH = oldH;
                    runOnUiThread(new Runnable() {
                        public void run() {
                            confirmReplaceWith(entry, pickedName, replacement,
                                    fOldSize, fOldW, fOldH);
                        }
                    });
                } catch (final Exception e) {
                    runOnUiThread(new Runnable() {
                        public void run() {
                            toast("فشل الاستبدال: " + err(e));
                        }
                    });
                }
            }
        });
    }

    private void confirmReplaceWith(final String entry,
                                    final String pickedName,
                                    final byte[] replacement,
                                    long oldSize, final int oldW,
                                    final int oldH) {
        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setPadding(dp(18), dp(8), dp(18), dp(4));
        StringBuilder sb = new StringBuilder();
        sb.append("الأصلي: ").append(entry).append("\n");
        if (oldSize >= 0) {
            sb.append("  الحجم: ").append(humanSize(oldSize))
                    .append(" (").append(oldSize).append(" بايت)");
            if (oldW > 0) sb.append(" • ").append(oldW).append("×").append(oldH);
            sb.append("\n");
        }
        sb.append("الجديد: ").append(pickedName).append("\n");
        sb.append("  الحجم: ").append(humanSize(replacement.length))
                .append(" (").append(replacement.length).append(" بايت)");
        int newW = 0, newH = 0;
        if (FileKnowledge.isImage(entry)
                || FileKnowledge.isImage(pickedName)) {
            BitmapFactory.Options o = new BitmapFactory.Options();
            o.inJustDecodeBounds = true;
            BitmapFactory.decodeByteArray(replacement, 0,
                    replacement.length, o);
            newW = o.outWidth;
            newH = o.outHeight;
            if (newW > 0) sb.append(" • ").append(newW).append("×").append(newH);
        }
        sb.append("\n");
        if (oldSize >= 0) {
            sb.append("الفرق: ").append(ReplaceCheck.sizeDeltaArabic(
                    oldSize, replacement.length)).append("\n");
        }
        java.util.List<String> warns = ReplaceCheck.warnings(entry,
                pickedName, Math.max(0, oldSize), replacement.length);
        for (String w : warns) sb.append("\n⚠ ").append(w);
        sb.append("\n\nيُحفظ في التغييرات المعلقة والأصلي لا يُمس،")
                .append(" ثم «بناء المعدّل» ← توقيع بمفتاحك.");
        TextView tv = body(sb.toString());
        tv.setTextColor(INK);
        col.addView(tv);
        final CheckBox resizeBox = new CheckBox(this);
        final boolean canResize = oldW > 0 && oldH > 0 && newW > 0
                && (newW != oldW || newH != oldH);
        if (canResize) {
            resizeBox.setText("تغيير أبعاد الصورة الجديدة إلى أبعاد الأصلية ("
                    + oldW + "×" + oldH + ")");
            resizeBox.setTextColor(INK);
            resizeBox.setChecked(true);
            col.addView(resizeBox);
        }
        new AlertDialog.Builder(this)
                .setTitle("استبدال بملف")
                .setView(col)
                .setPositiveButton("استبدال وحفظ معلّقًا", (d, w) -> {
                    byte[] data = replacement;
                    if (canResize && resizeBox.isChecked()) {
                        byte[] resized = resizeImage(replacement, entry,
                                oldW, oldH);
                        if (resized != null) data = resized;
                    }
                    pending().putReplace(entry, data, false, "استبدال بملف");
                    toast("حُفظ الاستبدال في التغييرات المعلقة — "
                            + "ابنِ المعدّل من الشريط الأصفر");
                    refreshPendingBar();
                    renderFiles();
                    if (fileDetailView != null
                            && fileDetailView.getVisibility() == View.VISIBLE
                            && entry.equals(detailEntry)) {
                        renderFileDetail();
                    }
                })
                .setNegativeButton("إلغاء", null)
                .show();
    }

    private byte[] resizeImage(byte[] data, String entry, int w, int h) {
        try {
            Bitmap bmp = BitmapFactory.decodeByteArray(data, 0, data.length);
            if (bmp == null) return null;
            Bitmap scaled = Bitmap.createScaledBitmap(bmp, w, h, true);
            java.io.ByteArrayOutputStream out =
                    new java.io.ByteArrayOutputStream();
            String ext = ReplaceCheck.extensionOf(entry);
            if (ext.equals("jpg") || ext.equals("jpeg")) {
                scaled.compress(Bitmap.CompressFormat.JPEG, 92, out);
            } else if (ext.equals("webp")
                    && Build.VERSION.SDK_INT >= 30) {
                scaled.compress(Bitmap.CompressFormat.WEBP_LOSSY, 92, out);
            } else {
                scaled.compress(Bitmap.CompressFormat.PNG, 100, out);
            }
            return out.toByteArray();
        } catch (Exception e) {
            return null;
        }
    }

    private void addEntryPending(final Uri uri) {
        final String path = pendingAddPath;
        if (currentProject == null || path == null) return;
        bg.execute(new Runnable() {
            public void run() {
                try {
                    InputStream in = getContentResolver().openInputStream(uri);
                    byte[] data = DexParser.readAll(in);
                    boolean exists = false;
                    for (ZipTools.EntryInfo e : entries) {
                        if (e.name.equals(path)) exists = true;
                    }
                    pending().putReplace(path, data, !exists);
                    runOnUiThread(new Runnable() {
                        public void run() {
                            toast("أُضيف " + path
                                    + " للتغييرات المعلقة");
                            renderFiles();
                        }
                    });
                } catch (final Exception e) {
                    runOnUiThread(new Runnable() {
                        public void run() { toast("فشلت الإضافة: " + err(e)); }
                    });
                }
            }
        });
    }

    private void replaceEntry(final Uri replacementUri) {
        final String entry = selectedEntry;
        if (currentProject == null || entry == null) return;
        final File apk = new File(currentProject.apkPath);
        fileStatus.setText("جارٍ إعادة البناء…");
        bg.execute(new Runnable() {
            public void run() {
                try {
                    InputStream in = getContentResolver().openInputStream(replacementUri);
                    byte[] replacement = DexParser.readAll(in);
                    File out = new File(getCacheDir(), "rebuilt-unsigned.apk");
                    ZipTools.rebuildWithReplacement(apk, entry, replacement, out);
                    pendingRebuilt = out;
                    runOnUiThread(new Runnable() {
                        public void run() {
                            fileStatus.setText("تمت إعادة البناء بدون توقيع. اختر مكان الحفظ…");
                            createDocument(REQ_SAVE_REBUILT, "rebuilt-unsigned.apk",
                                    "application/vnd.android.package-archive");
                        }
                    });
                } catch (final Exception e) {
                    runOnUiThread(new Runnable() {
                        public void run() { fileStatus.setText("فشلت إعادة البناء: " + err(e)); }
                    });
                }
            }
        });
    }

    private void writeTextToUri(final Uri uri, final String text) {
        bg.execute(new Runnable() {
            public void run() {
                try {
                    OutputStream out = getContentResolver().openOutputStream(uri);
                    out.write(text.getBytes("UTF-8"));
                    out.close();
                    runOnUiThread(new Runnable() {
                        public void run() { toast("حُفظ التقرير"); }
                    });
                } catch (final Exception e) {
                    runOnUiThread(new Runnable() {
                        public void run() { toast("فشل الحفظ: " + err(e)); }
                    });
                }
            }
        });
    }

    private void copyFileToUri(final File src, final Uri uri, final String okMessage) {
        bg.execute(new Runnable() {
            public void run() {
                try {
                    InputStream in = new FileInputStream(src);
                    OutputStream out = getContentResolver().openOutputStream(uri);
                    byte[] buf = new byte[65536];
                    int n;
                    while ((n = in.read(buf)) > 0) out.write(buf, 0, n);
                    in.close();
                    out.close();
                    runOnUiThread(new Runnable() {
                        public void run() { toast(okMessage); }
                    });
                } catch (final Exception e) {
                    runOnUiThread(new Runnable() {
                        public void run() { toast("فشل الحفظ: " + err(e)); }
                    });
                }
            }
        });
    }

    private void copyFile(File src, File dest) throws Exception {
        InputStream in = new FileInputStream(src);
        OutputStream out = new FileOutputStream(dest);
        byte[] buf = new byte[65536];
        int n;
        while ((n = in.read(buf)) > 0) out.write(buf, 0, n);
        in.close();
        out.close();
    }

    // ================= helpers =================
    private TextWatcher simpleWatcher(final Runnable r) {
        return new TextWatcher() {
            public void beforeTextChanged(CharSequence s, int a, int b, int c) {}
            public void onTextChanged(CharSequence s, int a, int b, int c) {}
            public void afterTextChanged(Editable s) { r.run(); }
        };
    }

    private String hashFile(File f, String algo) throws Exception {
        MessageDigest md = MessageDigest.getInstance(algo);
        InputStream in = new FileInputStream(f);
        byte[] buf = new byte[65536];
        int n;
        while ((n = in.read(buf)) > 0) md.update(buf, 0, n);
        in.close();
        return TextTools.toHex(md.digest());
    }

    // ================= Source projects + library downloads + on-device build (v2.2) =================
    private LinearLayout sourceCol;
    private LinearLayout libsCol;
    private File currentSourceDir;
    private String currentSourceName;
    private File pendingExportDir;
    private String lastBuildLog = "";
    private File lastBuiltApk;

    private File sourceProjectsDir() {
        File base = getExternalFilesDir(null);
        if (base == null) base = getFilesDir();
        File d = new File(base, "source-projects");
        d.mkdirs();
        return d;
    }

    private File libraryDownloadsDir() {
        File base = getExternalFilesDir(null);
        if (base == null) base = getFilesDir();
        File d = new File(base, "library-downloads");
        d.mkdirs();
        return d;
    }

    private void errorDialog(String title, final String detail) {
        new AlertDialog.Builder(this)
                .setTitle(title)
                .setMessage(detail)
                .setPositiveButton("حسنًا", null)
                .setNeutralButton("نسخ التفاصيل",
                        new android.content.DialogInterface.OnClickListener() {
                            public void onClick(android.content.DialogInterface d, int w) {
                                copyText(detail);
                                toast("نُسخت التفاصيل");
                            }
                        })
                .show();
    }

    /** One plain Arabic line + next step; raw detail stays in copy. */
    private void buildErrorDialog(String stage, final String detail) {
        String d = detail == null ? "" : detail;
        String friendly;
        if (d.contains("conflicting value")
                || d.contains("failed to merge resource")) {
            friendly = "تعارضت موارد مكتبتين عند الربط. "
                    + "جرّب البناء مرة أخرى بعد التحديث، "
                    + "وإن تكرر انسخ التفاصيل وأرسلها.";
        } else if (stage != null && stage.contains("aapt2")) {
            friendly = "خطأ في موارد المشروع أو مكتباته عند مرحلة "
                    + stage + ". راجع ملفات res، أو انسخ التفاصيل "
                    + "واسأل الذكاء عن الخطأ.";
        } else if (stage != null && stage.contains("ECJ")) {
            friendly = "خطأ ترجمة في كود Java. افتح السجل لترى "
                    + "الملف والسطر، أو اسأل الذكاء عن الخطأ.";
        } else if (stage != null && stage.contains("D8")) {
            friendly = "فشل تحويل الكلاسات إلى Dex، غالبًا مكتبة "
                    + "ناقصة أو مكررة. راجع مكتبات المشروع.";
        } else {
            friendly = "توقف البناء عند مرحلة: " + stage
                    + ". انسخ التفاصيل إن أردت المساعدة.";
        }
        final String full = "المرحلة: " + stage + "\n" + d;
        new AlertDialog.Builder(this)
                .setTitle("فشل البناء")
                .setMessage(friendly)
                .setPositiveButton("حسنًا", null)
                .setNeutralButton("نسخ التفاصيل",
                        new android.content.DialogInterface.OnClickListener() {
                            public void onClick(android.content.DialogInterface dlg, int w) {
                                copyText(full);
                                toast("نُسخت التفاصيل");
                            }
                        })
                .show();
    }

    private View buildSourcePage() {
        LinearLayout col = pageColumn();
        sourceCol = new LinearLayout(this);
        sourceCol.setOrientation(LinearLayout.VERTICAL);
        col.addView(sourceCol);
        refreshSourcePage();
        return scroll(col);
    }

    private void refreshSourcePage() {
        if (sourceCol == null) return;
        sourceCol.removeAllViews();
        if (currentSourceDir != null && currentSourceDir.exists()) {
            buildSourceDetail(sourceCol);
            return;
        }
        sourceCol.addView(title("مشاريع السورس"));
        sourceCol.addView(body("اجلب ملف سورس ZIP، حرّره، وابنِ APK كاملًا على هاتفك. "
                + "المشاريع محفوظة هنا: " + sourceProjectsDir().getAbsolutePath()));
        sourceCol.addView(btn("+ استيراد سورس ZIP", true,
                new View.OnClickListener() {
                    public void onClick(View v) {
                        pickFile(REQ_PICK_SOURCE_ZIP, "application/zip");
                    }
                }));
        sourceCol.addView(btn("تحميلات المكتبات وأدوات البناء", false,
                new View.OnClickListener() {
                    public void onClick(View v) {
                        showPage(NavLayout.PAGE_LIBS);
                    }
                }));
        File[] kids = sourceProjectsDir().listFiles();
        boolean any = false;
        if (kids != null) {
            java.util.Arrays.sort(kids);
            for (final File k : kids) {
                if (!k.isDirectory()) continue;
                any = true;
                final String name = prefs.getString("srcname_" + k.getName(), k.getName());
                final SourceProjects.Project p =
                        SourceProjects.describe(SourceProjects.projectRoot(k), name);
                LinearLayout c = card();
                TextView t = body(name);
                t.setTextColor(INK);
                t.setTypeface(Typeface.DEFAULT_BOLD);
                c.addView(t);
                c.addView(body(p.type + " • " + p.fileCount + " ملفًا • "
                        + humanSize(p.totalBytes)));
                if (!p.buildFiles.isEmpty()) {
                    c.addView(body("ملفات البناء: " + join(p.buildFiles, "، ")));
                }
                c.setOnClickListener(new View.OnClickListener() {
                    public void onClick(View v) {
                        currentSourceDir = k;
                        currentSourceName = name;
                        refreshSourcePage();
                    }
                });
                sourceCol.addView(c);
            }
        }
        if (!any) {
            sourceCol.addView(body("لا مشاريع سورس بعد — استورد ZIP مشروعك الأول."));
        }
    }

    private void buildSourceDetail(LinearLayout col) {
        final File root = SourceProjects.projectRoot(currentSourceDir);
        final SourceProjects.Project p =
                SourceProjects.describe(root, currentSourceName);
        LinearLayout head = row();
        head.addView(smallBtn("‹ المشاريع", new View.OnClickListener() {
            public void onClick(View v) {
                currentSourceDir = null;
                refreshSourcePage();
            }
        }));
        TextView t = title(currentSourceName);
        head.addView(t, new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        col.addView(head);
        col.addView(body(p.type + " • " + p.fileCount + " ملفًا • "
                + humanSize(p.totalBytes) + "\n" + root.getAbsolutePath()));
        col.addView(btn("🔨 بناء APK على الهاتف", true,
                new View.OnClickListener() {
                    public void onClick(View v) { buildCurrentSource(root); }
                }));
        if (lastBuiltApk != null && lastBuiltApk.exists()) {
            col.addView(btn("تثبيت آخر APK مبني (" + humanSize(lastBuiltApk.length()) + ")",
                    false, new View.OnClickListener() {
                        public void onClick(View v) { installApk(lastBuiltApk); }
                    }));
        }
        if (lastBuildLog.length() > 0) {
            col.addView(sectionLabel("سجل البناء"));
            col.addView(mono(lastBuildLog));
            LinearLayout r = row();
            Button copy = smallBtn("نسخ السجل", new View.OnClickListener() {
                public void onClick(View v) {
                    copyText(lastBuildLog);
                    toast("نُسخ سجل البناء");
                }
            });
            copy.setLayoutParams(weight1());
            r.addView(copy);
            Button ask = smallBtn("اسأل الذكاء عن الخطأ", new View.OnClickListener() {
                public void onClick(View v) {
                    askInChat(null, "سجل بناء", lastBuildLog,
                            "هذا سجل بناء APK على الهاتف. اشرح الخطأ واقترح إصلاحًا محددًا للملفات.",
                            false);
                }
            });
            ask.setLayoutParams(weight1());
            r.addView(ask);
            col.addView(r);
        }
        LinearLayout actions = row();
        Button rename = smallBtn("إعادة تسمية", new View.OnClickListener() {
            public void onClick(View v) { renameSourceProject(); }
        });
        rename.setLayoutParams(weight1());
        actions.addView(rename);
        Button export = smallBtn("تصدير ZIP", new View.OnClickListener() {
            public void onClick(View v) {
                pendingExportDir = root;
                createDocument(REQ_EXPORT_SOURCE_ZIP,
                        currentSourceName + ".zip", "application/zip");
            }
        });
        export.setLayoutParams(weight1());
        actions.addView(export);
        Button del = smallBtn("حذف", new View.OnClickListener() {
            public void onClick(View v) {
                new AlertDialog.Builder(MainActivity.this)
                        .setTitle("حذف المشروع؟")
                        .setMessage("سيُحذف «" + currentSourceName + "» وملفاته من التطبيق.")
                        .setPositiveButton("حذف",
                                new android.content.DialogInterface.OnClickListener() {
                                    public void onClick(android.content.DialogInterface d, int w) {
                                        SourceProjects.deleteRecursively(currentSourceDir);
                                        currentSourceDir = null;
                                        refreshSourcePage();
                                    }
                                })
                        .setNegativeButton("إلغاء", null)
                        .show();
            }
        });
        del.setLayoutParams(weight1());
        actions.addView(del);
        col.addView(actions);

        // attach downloaded libraries into project libs/
        List<File> downloaded = downloadedLibraryFiles();
        if (!downloaded.isEmpty()) {
            col.addView(sectionLabel("ربط مكتبة منزّلة بالمشروع"));
            for (final File lib : downloaded) {
                LinearLayout r = row();
                TextView lt = body(lib.getName() + " • " + humanSize(lib.length()));
                r.addView(lt, new LinearLayout.LayoutParams(0,
                        ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
                r.addView(smallBtn("نسخ إلى libs", new View.OnClickListener() {
                    public void onClick(View v) {
                        try {
                            File dst = new File(root, "libs/" + lib.getName());
                            SourceProjects.copyFile(lib, dst);
                            toast("نُسخت إلى libs/" + lib.getName());
                            refreshSourcePage();
                        } catch (Exception e) {
                            errorDialog("تعذّر نسخ المكتبة", err(e));
                        }
                    }
                }));
                col.addView(r);
            }
        }

        col.addView(sectionLabel("ملفات المشروع"));
        final EditText search = input("ابحث في الملفات…", false, false);
        col.addView(search);
        final LinearLayout treeCol = new LinearLayout(this);
        treeCol.setOrientation(LinearLayout.VERTICAL);
        col.addView(treeCol);
        final Runnable renderTree = new Runnable() {
            public void run() {
                treeCol.removeAllViews();
                List<String> rels = SourceProjects.search(root,
                        search.getText().toString());
                int shown = 0;
                for (final String rel : rels) {
                    if (++shown > 400) {
                        treeCol.addView(body("…والمزيد، ضيّق البحث"));
                        break;
                    }
                    int depth = rel.split("/").length - 1;
                    StringBuilder indent = new StringBuilder();
                    for (int i = 0; i < depth; i++) indent.append("    ");
                    TextView tv = body(indent.toString() + rel);
                    tv.setTextColor(SourceProjects.isTextFile(rel) ? INK : GRAY);
                    tv.setSingleLine(true);
                    tv.setEllipsize(android.text.TextUtils.TruncateAt.MIDDLE);
                    if (SourceProjects.isTextFile(rel)) {
                        tv.setOnClickListener(new View.OnClickListener() {
                            public void onClick(View v) {
                                openSourceEditor(root, rel);
                            }
                        });
                    }
                    treeCol.addView(tv);
                }
                if (rels.isEmpty()) treeCol.addView(body("لا ملفات مطابقة"));
            }
        };
        search.addTextChangedListener(new TextWatcher() {
            public void beforeTextChanged(CharSequence s, int a, int b, int c) {}
            public void onTextChanged(CharSequence s, int a, int b, int c) {
                renderTree.run();
            }
            public void afterTextChanged(Editable s) {}
        });
        renderTree.run();
    }

    private void openSourceEditor(final File root, final String rel) {
        final File f = new File(root, rel);
        if (f.length() > 2 * 1024 * 1024) {
            errorDialog("ملف كبير", "الملف أكبر من 2MB، التحرير هنا للملفات النصية الأصغر.");
            return;
        }
        final String text;
        try {
            byte[] data = new byte[(int) f.length()];
            java.io.InputStream in = new java.io.FileInputStream(f);
            int n = 0, r;
            while (n < data.length && (r = in.read(data, n, data.length - n)) > 0) n += r;
            in.close();
            text = new String(data, 0, n, "UTF-8");
        } catch (Exception e) {
            errorDialog("تعذّرت قراءة الملف", err(e));
            return;
        }
        sourceCol.removeAllViews();
        LinearLayout head = row();
        head.addView(smallBtn("‹ رجوع", new View.OnClickListener() {
            public void onClick(View v) { refreshSourcePage(); }
        }));
        TextView t = title(rel);
        t.setTextSize(15 * fontScale);
        head.addView(t, new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        sourceCol.addView(head);
        final EditText editor = input("", true, false);
        editor.setText(text);
        editor.setTypeface(Typeface.MONOSPACE);
        editor.setTextSize(13);
        editor.setMinLines(18);
        editor.setLayoutDirection(View.LAYOUT_DIRECTION_LTR);
        sourceCol.addView(editor);
        sourceCol.addView(btn("حفظ", true, new View.OnClickListener() {
            public void onClick(View v) {
                try {
                    java.io.OutputStream os = new java.io.FileOutputStream(f);
                    os.write(editor.getText().toString().getBytes("UTF-8"));
                    os.close();
                    toast("حُفظ " + rel);
                    refreshSourcePage();
                } catch (Exception e) {
                    errorDialog("تعذّر الحفظ", err(e));
                }
            }
        }));
    }

    private void renameSourceProject() {
        final EditText et = input("الاسم الجديد", false, false);
        et.setText(currentSourceName);
        new AlertDialog.Builder(this)
                .setTitle("إعادة تسمية المشروع")
                .setView(et)
                .setPositiveButton("حفظ",
                        new android.content.DialogInterface.OnClickListener() {
                            public void onClick(android.content.DialogInterface d, int w) {
                                String name = et.getText().toString().trim();
                                if (name.length() == 0) return;
                                prefs.edit().putString(
                                        "srcname_" + currentSourceDir.getName(), name).apply();
                                currentSourceName = name;
                                refreshSourcePage();
                            }
                        })
                .setNegativeButton("إلغاء", null)
                .show();
    }

    private void importSourceZip(final Uri uri) {
        toast("جارٍ استيراد السورس…");
        bg.execute(new Runnable() {
            public void run() {
                try {
                    String display = sourceDisplayName(uri);
                    String base = display == null ? "مشروع سورس"
                            : display.replaceAll("(?i)\\.zip$", "");
                    String id = "src" + System.currentTimeMillis();
                    File dir = new File(sourceProjectsDir(), id);
                    java.io.InputStream in = getContentResolver().openInputStream(uri);
                    if (in == null) throw new Exception("تعذّر فتح الملف");
                    SourceProjects.extractSafely(in, dir);
                    prefs.edit().putString("srcname_" + id, base).apply();
                    final String name = base;
                    runOnUiThread(new Runnable() {
                        public void run() {
                            currentSourceDir = new File(sourceProjectsDir(), id);
                            currentSourceName = name;
                            showPage(NavLayout.PAGE_SOURCE);
                            refreshSourcePage();
                            toast("استُورد «" + name + "»");
                        }
                    });
                } catch (final Exception e) {
                    runOnUiThread(new Runnable() {
                        public void run() {
                            errorDialog("فشل استيراد السورس", err(e));
                        }
                    });
                }
            }
        });
    }

    private String sourceDisplayName(Uri uri) {
        try {
            android.database.Cursor c = getContentResolver().query(uri,
                    new String[]{android.provider.OpenableColumns.DISPLAY_NAME},
                    null, null, null);
            if (c != null && c.moveToFirst()) {
                String n = c.getString(0);
                c.close();
                return n;
            }
        } catch (Exception ignored) {
        }
        return null;
    }

    private List<File> downloadedLibraryFiles() {
        List<File> out = new ArrayList<File>();
        File[] kids = libraryDownloadsDir().listFiles();
        if (kids != null) {
            for (File k : kids) {
                String n = k.getName().toLowerCase();
                if (k.isFile() && (n.endsWith(".jar") || n.endsWith(".aar"))) {
                    out.add(k);
                }
            }
        }
        return out;
    }

    private View buildLibsPage() {
        LinearLayout col = pageColumn();
        libsCol = new LinearLayout(this);
        libsCol.setOrientation(LinearLayout.VERTICAL);
        col.addView(libsCol);
        refreshLibsPage();
        return scroll(col);
    }

    private void refreshLibsPage() {
        if (libsCol == null) return;
        libsCol.removeAllViews();
        libsCol.addView(title("تحميلات المكتبات"));
        libsCol.addView(body("مكتبات وأدوات بناء من مصادرها الرسمية، الحجم والبصمة قبل الضغط، "
                + "ولا تنزيل تلقائي. مخزن مشترك دائم بين كل مشاريعك: "
                + libraryDownloadsDir().getAbsolutePath()
                + "\nلبناء APK على الهاتف تحتاج: مترجم Java وandroid.jar من هنا "
                + "(aapt2 وD8 مضمّنان بالتطبيق)."));
        // ---- pre-download everything (like Android Studio) ----
        final File storeDir = libraryDownloadsDir();
        LinearLayout allCard = card();
        TextView allTitle = body("تنزيل كل الحزم مسبقًا");
        allTitle.setTextColor(INK);
        allTitle.setTypeface(Typeface.DEFAULT_BOLD);
        allCard.addView(allTitle);
        final TextView allInfo = body("حجم الكتالوج كاملًا: "
                + humanSize(LibCatalog.totalCatalogSize()) + " ("
                + LibCatalog.totalCatalogSize() + " بايت) — كلفة البيانات "
                + "مرة واحدة، وبعدها بناء أي مشروع Java أوفلاين كامل "
                + "ولا يعاد تنزيل مكتبة لأي مشروع جديد."
                + "\nالمساحة المستخدمة الآن: "
                + humanSize(LibCatalog.storeUsedBytes(storeDir)));
        allCard.addView(allInfo);
        final TextView allStatus = body("");
        allCard.addView(allStatus);
        allCard.addView(btn("تنزيل كل الحزم مسبقًا", true,
                new View.OnClickListener() {
                    public void onClick(View v) {
                        downloadAllLibraries(allStatus, allInfo);
                    }
                }));
        libsCol.addView(allCard);
        bg.execute(new Runnable() {
            public void run() {
                final long missing = LibCatalog.missingSize(storeDir);
                final int total = LibCatalog.catalog().size();
                int have = 0;
                for (LibCatalog.Entry e : LibCatalog.catalog()) {
                    if (LibCatalog.state(e, storeDir)
                            == LibCatalog.State.DOWNLOADED) have++;
                }
                final int haveF = have;
                runOnUiThread(new Runnable() {
                    public void run() {
                        allInfo.setText("حجم الكتالوج كاملًا: "
                                + humanSize(LibCatalog.totalCatalogSize())
                                + " (" + LibCatalog.totalCatalogSize()
                                + " بايت) — كلفة البيانات مرة واحدة، "
                                + "وبعدها بناء أي مشروع Java أوفلاين كامل."
                                + "\nمنزّلة: " + haveF + " من " + total
                                + " حزمة • الباقي للتنزيل: "
                                + humanSize(missing)
                                + "\nالمساحة المستخدمة الآن: "
                                + humanSize(LibCatalog
                                        .storeUsedBytes(storeDir)));
                    }
                });
            }
        });
        final EditText urlInput = input("رابط مباشر لمكتبة JAR/AAR/ZIP…", false, false);
        libsCol.addView(urlInput);
        libsCol.addView(btn("تنزيل من الرابط", false, new View.OnClickListener() {
            public void onClick(View v) {
                try {
                    LibCatalog.Entry e = LibCatalog.customEntry(
                            urlInput.getText().toString());
                    downloadLibrary(e);
                } catch (Exception ex) {
                    errorDialog("رابط غير صالح", err(ex));
                }
            }
        }));
        String lastKind = "";
        for (final LibCatalog.Entry e : LibCatalog.catalog()) {
            if (!e.kind.equals(lastKind)) {
                lastKind = e.kind;
                libsCol.addView(sectionLabel(
                        "أداة بناء".equals(e.kind) ? "أدوات البناء" : "المكتبات"));
            }
            final File have = LibCatalog.downloadedFile(e, libraryDownloadsDir());
            LinearLayout c = card();
            TextView t = body(e.name + " " + e.version);
            t.setTextColor(INK);
            t.setTypeface(Typeface.DEFAULT_BOLD);
            c.addView(t);
            c.addView(body("الحجم: " + (e.size > 0 ? humanSize(e.size)
                    + " (" + e.size + " بايت)" : "غير معروف")
                    + " • المصدر: " + e.source));
            if (e.sha256 != null) {
                TextView sha = mono("SHA-256: " + e.sha256);
                sha.setTextSize(10);
                c.addView(sha);
            }
            if (have != null) {
                boolean stale = e.zipEntry == null && e.sha256 != null
                        && have.length() != e.size;
                c.addView(body(stale
                        ? "↻ تحديث متوفر — النسخة المحلية مختلفة، "
                                + "أعد التنزيل لاستبدالها"
                        : "✓ منزّلة: " + have.getAbsolutePath()));
                if (stale) {
                    final TextView st = body("");
                    c.addView(st);
                    c.addView(btn("تنزيل التحديث " + humanSize(e.size),
                            true, new View.OnClickListener() {
                                public void onClick(View v) {
                                    downloadLibrary(e, st);
                                }
                            }));
                }
                c.addView(smallBtn("حذف", new View.OnClickListener() {
                    public void onClick(View v) {
                        have.delete();
                        refreshLibsPage();
                    }
                }));
            } else {
                c.addView(body("○ ناقصة — لم تُنزّل بعد"));
                final TextView status = body("");
                c.addView(status);
                c.addView(btn("تنزيل " + humanSize(e.size), true,
                        new View.OnClickListener() {
                            public void onClick(View v) {
                                downloadLibrary(e, status);
                            }
                        }));
            }
            libsCol.addView(c);
        }
    }

    private void downloadLibrary(final LibCatalog.Entry e) {
        downloadLibrary(e, null);
    }

    private void downloadLibrary(final LibCatalog.Entry e, final TextView status) {
        if (status != null) status.setText("جارٍ التنزيل…");
        bg.execute(new Runnable() {
            public void run() {
                try {
                    final File f = LibCatalog.download(e, libraryDownloadsDir(),
                            new LibCatalog.Progress() {
                                public void onProgress(final long done, final long total) {
                                    if (status == null) return;
                                    runOnUiThread(new Runnable() {
                                        public void run() {
                                            status.setText("جارٍ التنزيل: "
                                                    + humanSize(done)
                                                    + (total > 0 ? " / " + humanSize(total)
                                                            + " (" + (done * 100 / total) + "%)" : ""));
                                        }
                                    });
                                }
                            });
                    runOnUiThread(new Runnable() {
                        public void run() {
                            toast("تم تنزيل " + e.name);
                            refreshLibsPage();
                        }
                    });
                } catch (final Exception ex) {
                    runOnUiThread(new Runnable() {
                        public void run() {
                            if (status != null) status.setText("فشل التنزيل — اضغط مجددًا للاستئناف");
                            errorDialog("فشل تنزيل «" + e.name + "»", err(ex));
                        }
                    });
                }
            }
        });
    }

    /**
     * Pre-download the whole catalog into the shared store, like
     * Android Studio: sequential, resumable per package, SHA-256
     * verified, already-downloaded packages skipped, aggregate
     * progress. Failures are collected and named, never silent.
     */
    private void downloadAllLibraries(final TextView status,
            final TextView info) {
        status.setText("جارٍ فحص الحزم…");
        bg.execute(new Runnable() {
            public void run() {
                final File dir = libraryDownloadsDir();
                java.util.List<LibCatalog.Entry> todo =
                        new java.util.ArrayList<LibCatalog.Entry>();
                long totalBytes = 0;
                for (LibCatalog.Entry e : LibCatalog.catalog()) {
                    if (LibCatalog.state(e, dir)
                            != LibCatalog.State.DOWNLOADED) {
                        todo.add(e);
                        File part = new File(dir, e.fileName + ".part");
                        long have = part.exists() ? part.length() : 0;
                        totalBytes += Math.max(0, e.size - have);
                    }
                }
                if (todo.isEmpty()) {
                    runOnUiThread(new Runnable() {
                        public void run() {
                            status.setText("✓ كل الحزم منزّلة — "
                                    + "البناء أوفلاين جاهز لأي مشروع");
                        }
                    });
                    return;
                }
                final long totalF = totalBytes;
                final int countF = todo.size();
                final long[] doneBase = new long[]{0};
                final java.util.List<String> failures =
                        new java.util.ArrayList<String>();
                int index = 0;
                for (final LibCatalog.Entry e : todo) {
                    index++;
                    final int idx = index;
                    final long base = doneBase[0];
                    try {
                        LibCatalog.download(e, dir,
                                new LibCatalog.Progress() {
                            public void onProgress(final long done,
                                    long total) {
                                runOnUiThread(new Runnable() {
                                    public void run() {
                                        long agg = base + done;
                                        status.setText("تنزيل الحزم: "
                                                + idx + "/" + countF
                                                + " — " + e.name
                                                + "\nالإجمالي: "
                                                + humanSize(agg) + " / "
                                                + humanSize(totalF)
                                                + (totalF > 0 ? " ("
                                                        + (agg * 100
                                                                / totalF)
                                                        + "%)" : ""));
                                    }
                                });
                            }
                        });
                    } catch (Exception ex) {
                        failures.add(e.name + ": " + err(ex));
                    }
                    File part = new File(dir, e.fileName + ".part");
                    long have = part.exists() ? part.length() : 0;
                    doneBase[0] = base + Math.max(0, e.size - have);
                }
                runOnUiThread(new Runnable() {
                    public void run() {
                        if (failures.isEmpty()) {
                            toast("تم تنزيل كل الحزم");
                            refreshLibsPage();
                        } else {
                            StringBuilder sb = new StringBuilder();
                            sb.append("اكتمل مع ")
                                    .append(failures.size())
                                    .append(" فشل — اضغط الزر مجددًا "
                                            + "للاستئناف:\n");
                            for (String f : failures) {
                                sb.append("• ").append(f).append('\n');
                            }
                            status.setText(sb.toString());
                            refreshLibsPage();
                        }
                    }
                });
            }
        });
    }

    private void installApk(File apk) {
        try {
            File cached = new File(getCacheDir(), apk.getName());
            SourceProjects.copyFile(apk, cached);
            Uri uri = androidxFileUri(cached);
            Intent i = new Intent(Intent.ACTION_VIEW);
            i.setDataAndType(uri, "application/vnd.android.package-archive");
            i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION
                    | Intent.FLAG_ACTIVITY_NEW_TASK);
            startActivity(i);
        } catch (Exception e) {
            errorDialog("تعذّر فتح المثبّت", err(e)
                    + "\nالملف موجود هنا: " + apk.getAbsolutePath());
        }
    }

    private void buildCurrentSource(final File root) {
        final LibCatalog.Entry ecjE = LibCatalog.byId("ecj");
        final LibCatalog.Entry platE = LibCatalog.byId("android-jar");
        final File ecj = LibCatalog.downloadedFile(ecjE, libraryDownloadsDir());
        final File androidJar = LibCatalog.downloadedFile(platE, libraryDownloadsDir());
        if (ecj == null || androidJar == null) {
            new AlertDialog.Builder(this)
                    .setTitle("أدوات البناء ناقصة")
                    .setMessage("لبناء APK على الهاتف نزّل أولًا من قسم تحميلات المكتبات:\n"
                            + (ecj == null ? "• مترجم Java (ECJ) — " + humanSize(ecjE.size) + "\n" : "")
                            + (androidJar == null ? "• android.jar — " + humanSize(platE.size) + "\n" : "")
                            + "aapt2 وD8 مضمّنان بالتطبيق. بعد التنزيل يبني أوفلاين.")
                    .setPositiveButton("فتح التحميلات",
                            new android.content.DialogInterface.OnClickListener() {
                                public void onClick(android.content.DialogInterface d, int w) {
                                    showPage(NavLayout.PAGE_LIBS);
                                }
                            })
                    .setNegativeButton("إلغاء", null)
                    .show();
            return;
        }
        lastBuildLog = "بدأ البناء…\n";
        refreshSourcePage();
        bg.execute(new Runnable() {
            public void run() {
                final StringBuilder log = new StringBuilder();
                try {
                    OnDeviceBuilder.Tools t = new OnDeviceBuilder.Tools();
                    t.aapt2 = new File(getApplicationInfo().nativeLibraryDir,
                            "libaapt2.so");
                    if (!t.aapt2.exists()) {
                        throw new Exception("aapt2 المضمّن غير موجود بمعمارية جهازك");
                    }
                    t.aapt2.setExecutable(true);
                    File d8 = new File(getFilesDir(), "d8-dex.zip");
                    if (!d8.exists() || d8.length() == 0) {
                        java.io.InputStream in = getAssets().open("d8-dex.zip");
                        java.io.OutputStream os = new java.io.FileOutputStream(d8);
                        byte[] buf = new byte[65536];
                        int r;
                        while ((r = in.read(buf)) > 0) os.write(buf, 0, r);
                        in.close();
                        os.close();
                    }
                    t.d8Dex = d8;
                    t.ecjJar = ecj;
                    t.androidJar = androidJar;
                    t.workDir = new File(getFilesDir(), "build-tools");
                    // dedicated persistent build key inside the app
                    File ksFile = new File(getFilesDir(), "build-key.p12");
                    String pass = prefs.getString("build_key_pass", null);
                    if (pass == null) {
                        pass = java.util.UUID.randomUUID().toString();
                        prefs.edit().putString("build_key_pass", pass).apply();
                    }
                    if (!ksFile.exists()) {
                        CertGen.createKeystore(ksFile, "apklab-build",
                                "APK Lab Build", pass.toCharArray(),
                                pass.toCharArray());
                    }
                    java.security.KeyStore ks = CertGen.loadKeystore(
                            ksFile, pass.toCharArray());
                    java.security.PrivateKey key = CertGen.getPrivateKey(
                            ks, "apklab-build", pass.toCharArray());
                    java.security.cert.X509Certificate cert =
                            CertGen.getCertificate(ks, "apklab-build");
                    final File out = OnDeviceBuilder.build(
                            MainActivity.this, root, t,
                            downloadedLibraryFiles(), key, cert,
                            new OnDeviceBuilder.Log() {
                                public void line(String s) {
                                    log.append(s).append('\n');
                                }
                            });
                    lastBuildLog = log.toString();
                    lastBuiltApk = out;
                    runOnUiThread(new Runnable() {
                        public void run() {
                            refreshSourcePage();
                            toast("تم بناء APK: " + humanSize(out.length()));
                        }
                    });
                } catch (final OnDeviceBuilder.BuildException be) {
                    lastBuildLog = log.toString()
                            + "\n✗ توقف عند مرحلة: " + be.stage
                            + "\n" + be.getMessage();
                    runOnUiThread(new Runnable() {
                        public void run() {
                            refreshSourcePage();
                            buildErrorDialog(be.stage, be.getMessage());
                        }
                    });
                } catch (final Exception e) {
                    lastBuildLog = log.toString() + "\n✗ " + err(e);
                    runOnUiThread(new Runnable() {
                        public void run() {
                            refreshSourcePage();
                            errorDialog("فشل البناء", err(e));
                        }
                    });
                }
            }
        });
    }


    private static String humanSize(long bytes) {
        if (bytes < 1024) return bytes + " B";
        if (bytes < 1024 * 1024) return String.format(Locale.US, "%.1f KB", bytes / 1024.0);
        return String.format(Locale.US, "%.2f MB", bytes / (1024.0 * 1024));
    }

    private static String join(List<String> parts, String sep) {
        StringBuilder sb = new StringBuilder();
        for (String p : parts) {
            if (sb.length() > 0) sb.append(sep);
            sb.append(p);
        }
        return sb.toString();
    }

    private static String err(Exception e) {
        String m = e.getMessage();
        return (m == null || m.length() == 0) ? e.getClass().getSimpleName() : m;
    }

    private void toast(final String msg) {
        runOnUiThread(new Runnable() {
            public void run() {
                Toast.makeText(MainActivity.this, msg, Toast.LENGTH_LONG).show();
            }
        });
    }

    private void copyText(String s) {
        ClipboardManager cm = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
        cm.setPrimaryClip(ClipData.newPlainText("apklab", s));
    }

    private int dp(int v) {
        return (int) (v * getResources().getDisplayMetrics().density + 0.5f);
    }

    private GradientDrawable rounded(int color, int radiusDp) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(color);
        d.setCornerRadius(dp(radiusDp));
        return d;
    }

    private ScrollView scroll(LinearLayout col) {
        ScrollView sv = new ScrollView(this);
        sv.addView(col);
        return sv;
    }

    private LinearLayout pageColumn() {
        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setPadding(dp(14), dp(6), dp(14), dp(18));
        return col;
    }

    private LinearLayout card() {
        LinearLayout c = new LinearLayout(this);
        c.setOrientation(LinearLayout.VERTICAL);
        c.setBackground(rounded(SURFACE, 18));
        c.setPadding(dp(16), dp(14), dp(16), dp(14));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.setMargins(0, dp(6), 0, dp(6));
        c.setLayoutParams(lp);
        return c;
    }

    private TextView title(String s) {
        TextView tv = new TextView(this);
        tv.setText(s);
        tv.setTextSize(19 * fontScale);
        tv.setTypeface(Typeface.DEFAULT_BOLD);
        tv.setTextColor(INK);
        tv.setPadding(0, 0, 0, dp(6));
        return tv;
    }

    private TextView body(String s) {
        TextView tv = new TextView(this);
        tv.setText(s);
        tv.setTextSize(14 * fontScale);
        tv.setTextColor(GRAY);
        tv.setPadding(0, dp(3), 0, dp(3));
        return tv;
    }

    private TextView mono(String s) {
        TextView tv = new TextView(this);
        tv.setText(s);
        tv.setTextSize(13);
        tv.setTextColor(INK);
        tv.setTypeface(Typeface.MONOSPACE);
        tv.setTextIsSelectable(true);
        tv.setPadding(0, dp(4), 0, dp(4));
        return tv;
    }

    private Button btn(String s, boolean primary, View.OnClickListener listener) {
        Button b = new Button(this);
        b.setText(s);
        b.setTextSize(15 * fontScale);
        b.setAllCaps(false);
        b.setSingleLine(true);
        b.setEllipsize(android.text.TextUtils.TruncateAt.END);
        b.setMinHeight(dp(48));
        b.setBackground(rounded(primary ? BLUE : SURFACE2, 14));
        b.setTextColor(primary ? Color.WHITE : INK);
        if (primary) b.setTypeface(Typeface.DEFAULT_BOLD);
        b.setOnClickListener(listener);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.setMargins(dp(3), dp(5), dp(3), dp(5));
        b.setLayoutParams(lp);
        return b;
    }

    private Button smallBtn(String s, View.OnClickListener listener) {
        Button b = new Button(this);
        b.setText(s);
        b.setTextSize(13 * fontScale);
        b.setAllCaps(false);
        b.setSingleLine(true);
        b.setEllipsize(android.text.TextUtils.TruncateAt.END);
        b.setMinHeight(dp(40));
        b.setMinWidth(dp(48));
        b.setBackground(rounded(SURFACE2, 12));
        b.setTextColor(INK);
        b.setPadding(dp(12), dp(6), dp(12), dp(6));
        b.setOnClickListener(listener);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.setMargins(dp(3), dp(3), dp(3), dp(3));
        b.setLayoutParams(lp);
        return b;
    }

    private EditText input(String hint, boolean multiline, boolean password) {
        EditText et = new EditText(this);
        et.setHint(hint);
        et.setHintTextColor(GRAY);
        et.setTextSize(15);
        et.setTextColor(INK);
        et.setBackground(rounded(SURFACE2, 12));
        et.setPadding(dp(12), dp(10), dp(12), dp(10));
        if (multiline) {
            et.setMinLines(4);
            et.setGravity(Gravity.TOP);
            et.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_MULTI_LINE);
        } else if (password) {
            et.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD);
        }
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.setMargins(0, dp(5), 0, dp(5));
        et.setLayoutParams(lp);
        return et;
    }

    private LinearLayout row() {
        LinearLayout r = new LinearLayout(this);
        r.setOrientation(LinearLayout.HORIZONTAL);
        return r;
    }

    private LinearLayout.LayoutParams weight1() {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        lp.setMargins(dp(3), dp(5), dp(3), dp(5));
        return lp;
    }
}
