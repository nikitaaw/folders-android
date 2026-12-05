package app.folders;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.BroadcastReceiver;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.pm.ActivityInfo;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.Drawable;
import android.os.Build;
import android.os.Bundle;
import android.text.Editable;
import android.text.InputType;
import android.text.TextWatcher;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.HapticFeedbackConstants;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import java.text.Collator;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.Date;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Random;
import java.util.Set;

import app.folders.data.FoldersData;
import app.folders.data.Model;
import app.folders.data.Store;
import app.folders.ui.Ui;

/** Папки: установленные приложения, разложенные по дереву папок. */
public class MainActivity extends Activity {

    private Store.State st;
    private Ui.Palette p;

    private final List<Model.AppRef> apps = new ArrayList<Model.AppRef>();
    private final Map<String, List<Model.AppRef>> groups = new HashMap<String, List<Model.AppRef>>();
    private List<Model.AppRef> free = new ArrayList<Model.AppRef>();
    private final Map<String, Drawable> iconCache = new HashMap<String, Drawable>();
    private final Collator collator = Collator.getInstance(new Locale("ru", "RU"));

    private String cur = "";
    private String q = "";
    private boolean editing = false;
    private boolean showSnaps = false;
    private String cutId = null;
    private String moveFor = null;
    private String restoreFor = null;

    private LinearLayout root;
    private LinearLayout headerBox;
    private LinearLayout content;
    private ScrollView scroll;
    private EditText searchBox;
    private LinearLayout listBox;
    private LinearLayout footBox;

    private final Random rnd = new Random();

    private final BroadcastReceiver pkgReceiver = new BroadcastReceiver() {
        @Override
        public void onReceive(Context context, Intent intent) {
            reloadApps();
            render();
        }
    };
    private boolean receiverOn = false;

    // ---------------------------------------------------------------- lifecycle

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setTheme(android.R.style.Theme_DeviceDefault_NoActionBar);
        p = Ui.Palette.of(this);
        st = Store.load(this);
        reloadApps();

        getWindow().setBackgroundDrawable(new ColorDrawable(p.bg));
        getWindow().setStatusBarColor(p.bg);
        getWindow().setNavigationBarColor(p.bg);
        if (!p.dark) {
            getWindow().getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR);
        }
        render();
    }

    @Override
    protected void onResume() {
        super.onResume();
        reloadApps();
        render();
    }

    @Override
    protected void onStart() {
        super.onStart();
        IntentFilter f = new IntentFilter();
        f.addAction(Intent.ACTION_PACKAGE_ADDED);
        f.addAction(Intent.ACTION_PACKAGE_REMOVED);
        f.addAction(Intent.ACTION_PACKAGE_CHANGED);
        f.addAction(Intent.ACTION_PACKAGE_REPLACED);
        f.addDataScheme("package");
        try {
            if (Build.VERSION.SDK_INT >= 33) {
                registerReceiver(pkgReceiver, f, Context.RECEIVER_NOT_EXPORTED);
            } else {
                registerReceiver(pkgReceiver, f);
            }
            receiverOn = true;
        } catch (Exception ignored) {
        }
    }

    @Override
    protected void onStop() {
        if (receiverOn) {
            try {
                unregisterReceiver(pkgReceiver);
            } catch (Exception ignored) {
            }
            receiverOn = false;
        }
        super.onStop();
    }

    @Override
    public void onBackPressed() {
        if (moveFor != null) {
            moveFor = null;
            render();
        } else if (cutId != null) {
            cutId = null;
            render();
        } else if (restoreFor != null) {
            restoreFor = null;
            render();
        } else if (!cur.isEmpty()) {
            Model.Folder f = st.folder(cur);
            cur = f == null ? "" : f.parent;
            q = "";
            render();
        } else if (!"tree".equals(st.view)) {
            st.view = "tree";
            q = "";
            save();
            render();
        } else {
            super.onBackPressed();
        }
    }

    // ------------------------------------------------------------------- data

    private void reloadApps() {
        PackageManager pm = getPackageManager();
        Intent main = new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER);
        List<ResolveInfo> found;
        try {
            found = pm.queryIntentActivities(main, 0);
        } catch (Exception e) {
            found = new ArrayList<ResolveInfo>();
        }
        Set<String> seen = new HashSet<String>();
        apps.clear();
        for (ResolveInfo ri : found) {
            ActivityInfo ai = ri.activityInfo;
            if (ai == null) continue;
            String key = new ComponentName(ai.packageName, ai.name).flattenToString();
            if (!seen.add(key)) continue;
            String label;
            try {
                label = ri.loadLabel(pm).toString();
            } catch (Exception e) {
                label = ai.packageName;
            }
            apps.add(new Model.AppRef(key, ai.packageName, ai.name, label));
        }
        Collections.sort(apps, new Comparator<Model.AppRef>() {
            @Override
            public int compare(Model.AppRef a, Model.AppRef b) {
                return collator.compare(a.label, b.label);
            }
        });
        computeGroups();
    }

    private void computeGroups() {
        groups.clear();
        free = new ArrayList<Model.AppRef>();
        for (Model.AppRef a : apps) {
            String moved = st.moves.get(a.key);
            String target = null;
            if (moved != null && moved.length() > 0 && st.folderExists(moved)) {
                target = moved;
            } else {
                String cat = FoldersData.classify(a.label + " " + a.pkg + " " + a.key);
                if (st.folderExists(cat)) target = cat;
            }
            if (target == null) {
                free.add(a);
            } else {
                List<Model.AppRef> list = groups.get(target);
                if (list == null) {
                    list = new ArrayList<Model.AppRef>();
                    groups.put(target, list);
                }
                list.add(a);
            }
        }
    }

    private void save() {
        Store.save(this, st);
    }

    private Model.AppRef app(String key) {
        for (Model.AppRef a : apps) if (a.key.equals(key)) return a;
        return null;
    }

    // ---------------------------------------------------------------- tree math

    private List<Model.Folder> roots() {
        List<Model.Folder> out = new ArrayList<Model.Folder>();
        for (Model.Folder f : st.folders) if (f.parent.isEmpty()) out.add(f);
        Collections.sort(out, byName());
        return out;
    }

    private List<Model.Folder> children(String id) {
        List<Model.Folder> out = new ArrayList<Model.Folder>();
        for (Model.Folder f : st.folders) if (f.parent.equals(id)) out.add(f);
        Collections.sort(out, byName());
        return out;
    }

    private Comparator<Model.Folder> byName() {
        return new Comparator<Model.Folder>() {
            @Override
            public int compare(Model.Folder a, Model.Folder b) {
                return collator.compare(a.name, b.name);
            }
        };
    }

    private int depthOf(String id) {
        int d = 1;
        Model.Folder f = st.folder(id);
        int guard = 0;
        while (f != null && !f.parent.isEmpty() && guard++ < 20) {
            f = st.folder(f.parent);
            d++;
        }
        return d;
    }

    /** Высота поддерева: 1 — только сама папка. */
    private int heightOf(String id) {
        int h = 1;
        for (Model.Folder c : children(id)) h = Math.max(h, 1 + heightOf(c.id));
        return h;
    }

    private List<String> subtree(String id) {
        List<String> out = new ArrayList<String>();
        out.add(id);
        for (Model.Folder c : children(id)) out.addAll(subtree(c.id));
        return out;
    }

    private int countAll(String id) {
        List<Model.AppRef> own = groups.get(id);
        int n = own == null ? 0 : own.size();
        for (Model.Folder c : children(id)) n += countAll(c.id);
        return n;
    }

    private List<Model.AppRef> previewApps(String id, int limit) {
        List<Model.AppRef> out = new ArrayList<Model.AppRef>();
        collectPreview(id, out, limit);
        return out;
    }

    private void collectPreview(String id, List<Model.AppRef> out, int limit) {
        List<Model.AppRef> own = groups.get(id);
        if (own != null) {
            for (Model.AppRef a : own) {
                if (out.size() >= limit) return;
                out.add(a);
            }
        }
        for (Model.Folder c : children(id)) {
            if (out.size() >= limit) return;
            collectPreview(c.id, out, limit);
        }
    }

    private Drawable iconOf(Model.AppRef a) {
        Drawable d = iconCache.get(a.key);
        if (d == null) {
            try {
                d = getPackageManager().getApplicationIcon(a.pkg);
            } catch (Exception e) {
                try {
                    d = getPackageManager().getDefaultActivityIcon();
                } catch (Exception ignored) {
                }
            }
            if (d == null) return null;
            iconCache.put(a.key, d);
        }
        return d;
    }

    private void launch(Model.AppRef a) {
        Intent i = null;
        try {
            i = getPackageManager().getLaunchIntentForPackage(a.pkg);
        } catch (Exception ignored) {
        }
        if (i == null) {
            ComponentName cn = ComponentName.unflattenFromString(a.key);
            if (cn != null) {
                i = new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER).setComponent(cn);
            }
        }
        if (i == null) {
            toast("не удалось открыть «" + a.label + "»");
            return;
        }
        try {
            startActivity(i);
        } catch (Exception e) {
            toast("не удалось открыть «" + a.label + "»");
        }
    }

    // ------------------------------------------------------------------- render

    private void render() {
        int scrollY = scroll == null ? 0 : scroll.getScrollY();
        if (root == null) {
            root = Ui.col(this);
            root.setBackgroundColor(p.bg);
            headerBox = Ui.col(this);
            root.addView(headerBox, new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

            scroll = new ScrollView(this);
            scroll.setFillViewport(true);
            scroll.setClipToPadding(false);
            content = Ui.col(this);
            Ui.pad(content, this, 12, 8, 12, 24);
            scroll.addView(content, new ScrollView.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
            LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f);
            root.addView(scroll, slp);
            setContentView(root);
        }
        headerBox.removeAllViews();
        headerBox.addView(buildHeader());

        searchBox = null;
        listBox = null;
        footBox = null;
        content.removeAllViews();
        renderContent();

        final int y = scrollY;
        scroll.post(new Runnable() {
            @Override
            public void run() {
                scroll.scrollTo(0, y);
            }
        });
    }

    private View buildHeader() {
        LinearLayout box = Ui.col(this);
        Ui.pad(box, this, 12, 10, 12, 6);

        LinearLayout r = Ui.row(this);
        r.setGravity(Gravity.CENTER_VERTICAL);

        boolean folderView = !"tree".equals(st.view);
        if (folderView && !cur.isEmpty()) {
            TextView back = Ui.text(this, "‹", 24, p.accent);
            back.setGravity(Gravity.CENTER);
            back.setPadding(Ui.dp(this, 4), 0, Ui.dp(this, 10), 0);
            back.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    Model.Folder f = st.folder(cur);
                    cur = f == null ? "" : f.parent;
                    q = "";
                    render();
                }
            });
            r.addView(back);
        }

        TextView ic = Ui.text(this, "📂", 15, p.fg);
        r.addView(ic);

        String title = folderView && !cur.isEmpty()
                ? (st.folder(cur) == null ? "папки" : st.folder(cur).name)
                : "папки";
        TextView t = Ui.bold(this, title, 13, p.fg);
        t.setSingleLine(true);
        t.setEllipsize(android.text.TextUtils.TruncateAt.END);
        LinearLayout.LayoutParams tlp = new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        tlp.leftMargin = Ui.dp(this, 6);
        r.addView(t, tlp);

        if (folderView) {
            TextView cnt = Ui.text(this, entriesCount() + " эл.", 11, p.muted);
            cnt.setSingleLine(true);
            cnt.setPadding(Ui.dp(this, 0), 0, Ui.dp(this, 8), 0);
            r.addView(cnt);
        }

        r.addView(modeButton("🗂", "tree"));
        r.addView(modeButton("▦", "icons"));
        r.addView(modeButton("☰", "list"));

        if ("tree".equals(st.view)) {
            TextView openRoot = Ui.text(this, "›", 18, p.muted);
            openRoot.setPadding(Ui.dp(this, 6), 0, Ui.dp(this, 2), 0);
            openRoot.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    st.view = "icons";
                    cur = "";
                    q = "";
                    save();
                    render();
                }
            });
            r.addView(openRoot);
        }
        box.addView(r);

        if ("tree".equals(st.view)) {
            LinearLayout r2 = Ui.row(this);
            r2.setPadding(0, Ui.dp(this, 6), 0, 0);

            TextView fold = Ui.text(this, st.open.isEmpty() ? "развернуть" : "свернуть", 11, p.muted);
            fold.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    if (st.open.isEmpty()) {
                        for (Model.Folder f : st.folders) st.open.add(f.id);
                    } else {
                        st.open.clear();
                    }
                    save();
                    render();
                }
            });
            r2.addView(fold);

            TextView status = Ui.text(this,
                    st.moves.isEmpty() ? "раскладка: авто" : "авто + переносов: " + st.moves.size(),
                    11, p.green);
            LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            slp.leftMargin = Ui.dp(this, 10);
            r2.addView(status, slp);

            View spacer = new View(this);
            r2.addView(spacer, new LinearLayout.LayoutParams(0, 1, 1f));

            TextView edit = Ui.text(this, editing ? "готово" : "изменить", 11,
                    editing ? p.green : p.accent);
            edit.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    editing = !editing;
                    q = "";
                    render();
                }
            });
            r2.addView(edit);
            box.addView(r2);
        } else {
            Model.Folder here = st.folder(cur);
            String crumb;
            if (cur.isEmpty()) {
                crumb = "верхний уровень";
            } else if (here == null) {
                crumb = "верхний уровень";
            } else if (here.parent.isEmpty()) {
                crumb = "верхний уровень";
            } else {
                Model.Folder par = st.folder(here.parent);
                List<String> chain = new ArrayList<String>();
                if (par != null) {
                    if (!par.parent.isEmpty()) {
                        Model.Folder top = st.folder(par.parent);
                        if (top != null) chain.add(top.name);
                    }
                    chain.add(par.name);
                }
                StringBuilder sb = new StringBuilder();
                for (String s : chain) {
                    if (sb.length() > 0) sb.append(" / ");
                    sb.append(s);
                }
                crumb = sb.toString();
            }
            LinearLayout r3 = Ui.row(this);
            r3.setPadding(0, Ui.dp(this, 5), 0, 0);
            TextView ct = Ui.text(this, crumb, 11, p.muted);
            ct.setSingleLine(true);
            ct.setEllipsize(android.text.TextUtils.TruncateAt.END);
            r3.addView(ct, new LinearLayout.LayoutParams(0,
                    ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
            if (!cur.isEmpty()) {
                TextView up = Ui.text(this, "наверх", 11, p.accent);
                up.setPadding(Ui.dp(this, 8), 0, 0, 0);
                up.setOnClickListener(new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        cur = "";
                        q = "";
                        render();
                    }
                });
                r3.addView(up);
            }
            box.addView(r3);
        }

        View line = new View(this);
        line.setBackgroundColor(p.border);
        LinearLayout.LayoutParams llp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, Ui.dp(this, 1));
        llp.topMargin = Ui.dp(this, 8);
        box.addView(line, llp);
        return box;
    }

    private View modeButton(String glyph, final String mode) {
        boolean on = mode.equals(st.view);
        TextView v = Ui.text(this, glyph, 15, on ? p.accent : p.muted);
        v.setGravity(Gravity.CENTER);
        v.setPadding(Ui.dp(this, 8), Ui.dp(this, 4), Ui.dp(this, 8), Ui.dp(this, 4));
        v.setBackground(Ui.ripple(Color.TRANSPARENT, this, 8, p.accentSoft));
        v.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View x) {
                if (!mode.equals(st.view)) {
                    st.view = mode;
                    q = "";
                    save();
                }
                render();
            }
        });
        return v;
    }

    private int entriesCount() {
        if (cur.isEmpty()) {
            return roots().size() + free.size();
        }
        int n = children(cur).size();
        List<Model.AppRef> own = groups.get(cur);
        if (own != null) n += own.size();
        return n;
    }

    private void renderContent() {
        if (moveFor != null) {
            renderMoveChooser();
            return;
        }
        if ("tree".equals(st.view)) {
            renderTree();
        } else {
            renderFolder();
        }
    }

    // ------------------------------------------------------------------- tree

    private void renderTree() {
        LinearLayout snaps = Ui.col(this);
        snaps.setPadding(0, Ui.dp(this, 4), 0, Ui.dp(this, 4));

        LinearLayout head = Ui.row(this);
        TextView toggle = Ui.text(this, (showSnaps ? "▾ " : "▸ ") + "конфигурации: " + st.snapshots.size(),
                12, p.accent);
        head.addView(toggle);
        if (!showSnaps && !st.snapshots.isEmpty()) {
            TextView last = Ui.text(this, "последняя: " + st.snapshots.get(st.snapshots.size() - 1).name,
                    11, p.muted);
            last.setSingleLine(true);
            last.setEllipsize(android.text.TextUtils.TruncateAt.END);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0,
                    ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
            lp.leftMargin = Ui.dp(this, 8);
            head.addView(last, lp);
        }
        toggle.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                showSnaps = !showSnaps;
                render();
            }
        });
        snaps.addView(head);

        if (showSnaps) {
            LinearLayout saveRow = Ui.row(this);
            saveRow.setPadding(0, Ui.dp(this, 6), 0, Ui.dp(this, 2));
            final EditText name = input("название снимка");
            saveRow.addView(name, new LinearLayout.LayoutParams(0,
                    ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
            TextView saveBtn = actionButton("сохранить");
            saveBtn.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    saveSnapshot(name.getText().toString());
                }
            });
            LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(
                    Ui.dp(this, 104), ViewGroup.LayoutParams.WRAP_CONTENT);
            blp.leftMargin = Ui.dp(this, 6);
            saveRow.addView(saveBtn, blp);
            snaps.addView(saveRow);

            TextView hint = Ui.text(this, "снимок папок как сейчас; одинаковое имя заменяет старый снимок",
                    10, p.muted);
            snaps.addView(hint);

            if (st.snapshots.isEmpty()) {
                snaps.addView(Ui.text(this, "пока ничего не сохранено — нажмите «сохранить»", 11, p.muted));
            }
            SimpleDateFormat df = dateFormat();
            for (int i = 0; i < st.snapshots.size(); i++) {
                final Model.Snapshot sn = st.snapshots.get(i);
                LinearLayout row = Ui.row(this);
                row.setPadding(0, Ui.dp(this, 6), 0, Ui.dp(this, 2));

                LinearLayout info = Ui.col(this);
                TextView nm = Ui.text(this, sn.name, 13, p.fg);
                nm.setSingleLine(true);
                nm.setEllipsize(android.text.TextUtils.TruncateAt.END);
                info.addView(nm);
                info.addView(Ui.text(this, sn.folders.size() + " пап. · " + df.format(new Date(sn.at)),
                        10, p.muted));
                row.addView(info, new LinearLayout.LayoutParams(0,
                        ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

                if (sn.id.equals(restoreFor)) {
                    TextView yes = actionButton("да, вернуть");
                    yes.setTextColor(p.green);
                    yes.setOnClickListener(new View.OnClickListener() {
                        @Override
                        public void onClick(View v) {
                            restoreSnapshot(sn);
                        }
                    });
                    row.addView(yes);
                    TextView no = Ui.text(this, "отмена", 11, p.muted);
                    no.setPadding(Ui.dp(this, 8), 0, 0, 0);
                    no.setOnClickListener(new View.OnClickListener() {
                        @Override
                        public void onClick(View v) {
                            restoreFor = null;
                            render();
                        }
                    });
                    row.addView(no);
                } else {
                    TextView back = actionButton("вернуть");
                    back.setOnClickListener(new View.OnClickListener() {
                        @Override
                        public void onClick(View v) {
                            restoreFor = sn.id;
                            render();
                        }
                    });
                    row.addView(back);
                    TextView del = Ui.text(this, "✕", 13, p.red);
                    del.setPadding(Ui.dp(this, 10), 0, Ui.dp(this, 4), 0);
                    del.setOnClickListener(new View.OnClickListener() {
                        @Override
                        public void onClick(View v) {
                            st.snapshots.remove(sn);
                            if (sn.id.equals(restoreFor)) restoreFor = null;
                            save();
                            render();
                        }
                    });
                    row.addView(del);
                }
                snaps.addView(row);
            }
            if (restoreFor != null) {
                TextView warn = Ui.text(this,
                        "возврат заменит текущее дерево папок: чтобы его не потерять, сначала сохраните его",
                        10, p.yellow);
                warn.setPadding(0, Ui.dp(this, 4), 0, 0);
                snaps.addView(warn);
            }
        }
        content.addView(snaps);

        View sep = new View(this);
        sep.setBackgroundColor(p.border);
        content.addView(sep, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, Ui.dp(this, 1)));

        if (st.folders.isEmpty()) {
            content.addView(Ui.text(this, "нет папок — нажмите «изменить»", 12, p.muted));
        }

        for (Model.Folder f : roots()) {
            addFolderRow(f, 1);
        }

        if (editing) {
            LinearLayout add = Ui.row(this);
            add.setPadding(0, Ui.dp(this, 12), 0, 0);
            final EditText name = input("новая папка");
            add.addView(name, new LinearLayout.LayoutParams(0,
                    ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
            TextView b = actionButton("добавить");
            b.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    String nm = name.getText().toString().trim();
                    if (nm.isEmpty()) nm = "папка";
                    Model.Folder f = new Model.Folder(String.valueOf(st.next), nm, "");
                    st.next++;
                    st.folders.add(f);
                    save();
                    render();
                }
            });
            LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(
                    Ui.dp(this, 104), ViewGroup.LayoutParams.WRAP_CONTENT);
            blp.leftMargin = Ui.dp(this, 6);
            add.addView(b, blp);
            content.addView(add);
        }
    }

    private void addFolderRow(final Model.Folder f, int depth) {
        final boolean open = st.open.contains(f.id);
        int indent = 4 + (depth - 1) * 16;

        LinearLayout row = Ui.row(this);
        row.setPadding(Ui.dp(this, indent), Ui.dp(this, 3), Ui.dp(this, 2), Ui.dp(this, 3));
        if (!editing) {
            row.setBackground(Ui.ripple(Color.TRANSPARENT, this, 8, p.accentSoft));
            row.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    if (st.open.contains(f.id)) st.open.remove(f.id);
                    else st.open.add(f.id);
                    save();
                    render();
                }
            });
            row.setOnLongClickListener(new View.OnLongClickListener() {
                @Override
                public boolean onLongClick(View v) {
                    v.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS);
                    folderMenu(f);
                    return true;
                }
            });
        }

        TextView chev = Ui.text(this, open ? "▾" : "▸", 11, p.accent);
        chev.setGravity(Gravity.CENTER);
        chev.setWidth(Ui.dp(this, 16));
        row.addView(chev);

        TextView glyph = Ui.text(this, open ? "📂" : "📁", 16, p.fg);
        row.addView(glyph);

        if (editing) {
            final EditText name = input(f.name);
            name.setText(f.name);
            LinearLayout.LayoutParams nlp = new LinearLayout.LayoutParams(0,
                    ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
            nlp.leftMargin = Ui.dp(this, 6);
            row.addView(name, nlp);
            name.setOnFocusChangeListener(new View.OnFocusChangeListener() {
                @Override
                public void onFocusChange(View v, boolean hasFocus) {
                    if (!hasFocus) {
                        String nm = name.getText().toString().trim();
                        if (!nm.isEmpty() && !nm.equals(f.name)) {
                            f.name = nm;
                            save();
                        }
                    }
                }
            });

            row.addView(smallButton("↑", new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    moveSibling(f, -1);
                }
            }));
            row.addView(smallButton("↓", new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    moveSibling(f, 1);
                }
            }));
            row.addView(smallButton("✕", new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    dialogDelete(f);
                }
            }));
        } else {
            TextView name = Ui.text(this, f.name, 15, p.fg);
            if (depth == 1) name.setTypeface(android.graphics.Typeface.DEFAULT_BOLD);
            name.setSingleLine(true);
            name.setEllipsize(android.text.TextUtils.TruncateAt.END);
            LinearLayout.LayoutParams nlp = new LinearLayout.LayoutParams(0,
                    ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
            nlp.leftMargin = Ui.dp(this, 6);
            row.addView(name, nlp);

            row.addView(Ui.text(this, String.valueOf(countAll(f.id)), 12, p.muted));

            if (!open) {
                List<Model.AppRef> prev = previewApps(f.id, 4);
                for (Model.AppRef a : prev) {
                    ImageView iv = new ImageView(this);
                    Drawable d = iconOf(a);
                    if (d != null) iv.setImageDrawable(d);
                    LinearLayout.LayoutParams ilp = new LinearLayout.LayoutParams(
                            Ui.dp(this, 17), Ui.dp(this, 17));
                    ilp.leftMargin = Ui.dp(this, 2);
                    row.addView(iv, ilp);
                }
            }
        }
        content.addView(row);

        if (open) {
            for (Model.Folder c : children(f.id)) {
                if (depth < FoldersData.MAX_DEPTH) addFolderRow(c, depth + 1);
            }
            List<Model.AppRef> own = groups.get(f.id);
            if (own != null) {
                for (Model.AppRef a : own) addAppRow(a, depth);
            }
        }
    }

    private void addAppRow(final Model.AppRef a, int depth) {
        LinearLayout row = Ui.row(this);
        row.setPadding(Ui.dp(this, 34 + (depth - 1) * 12), Ui.dp(this, 3), Ui.dp(this, 4), Ui.dp(this, 3));
        row.setBackground(Ui.ripple(Color.TRANSPARENT, this, 8, p.accentSoft));
        row.setMinimumHeight(Ui.dp(this, 36));

        ImageView iv = new ImageView(this);
        Drawable d = iconOf(a);
        if (d != null) iv.setImageDrawable(d);
        row.addView(iv, new LinearLayout.LayoutParams(Ui.dp(this, 20), Ui.dp(this, 20)));

        TextView name = Ui.text(this, a.label, 13, p.fg);
        name.setSingleLine(true);
        name.setEllipsize(android.text.TextUtils.TruncateAt.END);
        LinearLayout.LayoutParams nlp = new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        nlp.leftMargin = Ui.dp(this, 8);
        row.addView(name, nlp);

        row.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                launch(a);
            }
        });
        row.setOnLongClickListener(new View.OnLongClickListener() {
            @Override
            public boolean onLongClick(View v) {
                v.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS);
                moveFor = a.key;
                render();
                return true;
            }
        });
        content.addView(row);
    }

    private void moveSibling(Model.Folder f, int dir) {
        List<Model.Folder> sibs = children(f.parent);
        int at = sibs.indexOf(f);
        int to = at + dir;
        if (at < 0 || to < 0 || to >= sibs.size()) return;
        Model.Folder other = sibs.get(to);
        int ai = st.folders.indexOf(f);
        int bi = st.folders.indexOf(other);
        st.folders.set(ai, other);
        st.folders.set(bi, f);
        save();
        render();
    }

    // ------------------------------------------------------------------ folder

    private static final class Entry {
        final boolean isFolder;
        final Model.Folder folder;
        final Model.AppRef app;

        Entry(Model.Folder f) {
            isFolder = true;
            folder = f;
            app = null;
        }

        Entry(Model.AppRef a) {
            isFolder = false;
            app = a;
            folder = null;
        }

        String key() {
            return isFolder ? "f:" + folder.id : "a:" + app.key;
        }

        String searchText() {
            return isFolder ? folder.name : app.label + " " + app.pkg;
        }
    }

    private List<Entry> entries() {
        List<Entry> out = new ArrayList<Entry>();
        for (Model.Folder f : cur.isEmpty() ? roots() : children(cur)) out.add(new Entry(f));

        List<Model.AppRef> list;
        if (cur.isEmpty()) {
            list = free;
        } else {
            list = groups.get(cur);
        }
        if (list != null) {
            for (Model.AppRef a : list) out.add(new Entry(a));
        }
        String needle = q.trim().toLowerCase(Locale.ROOT);
        if (!needle.isEmpty()) {
            List<Entry> filtered = new ArrayList<Entry>();
            for (Entry e : out) {
                if (e.searchText().toLowerCase(Locale.ROOT).contains(needle)) filtered.add(e);
            }
            return filtered;
        }
        return out;
    }

    private void renderFolder() {
        if (cutId != null) {
            final Model.Folder cut = st.folder(cutId);
            if (cut == null) {
                cutId = null;
            } else {
                LinearLayout banner = Ui.row(this);
                banner.setBackground(Ui.round(p.accentSoft, this, 8));
                banner.setPadding(Ui.dp(this, 10), Ui.dp(this, 8), Ui.dp(this, 10), Ui.dp(this, 8));
                TextView label = Ui.text(this, "перемещение: «" + cut.name + "»", 12, p.fg);
                label.setSingleLine(true);
                label.setEllipsize(android.text.TextUtils.TruncateAt.END);
                banner.addView(label, new LinearLayout.LayoutParams(0,
                        ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

                TextView here = Ui.text(this, cur.isEmpty() ? "наверх" : "сюда", 12, p.accent);
                here.setOnClickListener(new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        applyFolderMove(cut);
                    }
                });
                banner.addView(here);

                TextView cancel = Ui.text(this, "✕", 14, p.muted);
                cancel.setPadding(Ui.dp(this, 10), 0, Ui.dp(this, 2), 0);
                cancel.setOnClickListener(new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        cutId = null;
                        render();
                    }
                });
                banner.addView(cancel);
                content.addView(banner);
            }
        }

        if (searchBox == null) {
            searchBox = input("поиск в этой папке…");
            searchBox.setText(q);
            searchBox.setBackground(Ui.round(p.surface, this, 8));
            searchBox.setPadding(Ui.dp(this, 10), Ui.dp(this, 9), Ui.dp(this, 10), Ui.dp(this, 9));
            searchBox.addTextChangedListener(new TextWatcher() {
                @Override
                public void beforeTextChanged(CharSequence s, int a, int b, int c) {
                }

                @Override
                public void onTextChanged(CharSequence s, int a, int b, int c) {
                }

                @Override
                public void afterTextChanged(Editable s) {
                    String text = s.toString();
                    if (!text.equals(q)) {
                        q = text;
                        fillList();
                    }
                }
            });
        }
        LinearLayout.LayoutParams searchLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        searchLp.topMargin = Ui.dp(this, 8);
        content.addView(searchBox, searchLp);

        listBox = Ui.col(this);
        footBox = Ui.col(this);
        content.addView(listBox);
        content.addView(footBox);

        fillList();
    }

    private void fillList() {
        if (listBox == null || footBox == null) return;
        listBox.removeAllViews();
        footBox.removeAllViews();

        List<Entry> list = entries();
        if (list.isEmpty()) {
            listBox.addView(Ui.text(this, q.trim().isEmpty() ? "пусто" : "ничего не найдено", 12, p.muted));
            return;
        }
        if ("icons".equals(st.view)) {
            listBox.addView(grid(list));
        } else {
            for (Entry e : list) {
                listBox.addView(listRow(e));
            }
        }

        int depth = cur.isEmpty() ? 0 : depthOf(cur);
        LinearLayout foot = Ui.row(this);
        foot.setPadding(0, Ui.dp(this, 10), 0, 0);
        if (q.trim().isEmpty()) {
            TextView add = actionButton(depth < FoldersData.MAX_DEPTH ? "+ папка" : "3 уровня");
            if (depth >= FoldersData.MAX_DEPTH) add.setTextColor(p.muted);
            add.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    dialogNew(cur);
                }
            });
            foot.addView(add);
        }
        View sp = new View(this);
        foot.addView(sp, new LinearLayout.LayoutParams(0, 1, 1f));
        TextView hint = Ui.text(this, "долгое нажатие на ярлыке — перенос в папку", 10, p.muted);
        hint.setSingleLine(true);
        hint.setEllipsize(android.text.TextUtils.TruncateAt.END);
        foot.addView(hint);
        footBox.addView(foot);
    }

    private View listRow(final Entry e) {
        LinearLayout row = Ui.row(this);
        row.setPadding(Ui.dp(this, 2), Ui.dp(this, 7), Ui.dp(this, 2), Ui.dp(this, 7));
        row.setMinimumHeight(Ui.dp(this, 46));
        row.setBackground(Ui.ripple(Color.TRANSPARENT, this, 8, p.accentSoft));

        if (e.isFolder) {
            row.addView(Ui.text(this, "📁", 20, p.fg));
            TextView name = Ui.text(this, e.folder.name, 14, p.fg);
            name.setSingleLine(true);
            name.setEllipsize(android.text.TextUtils.TruncateAt.END);
            LinearLayout.LayoutParams nlp = new LinearLayout.LayoutParams(0,
                    ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
            nlp.leftMargin = Ui.dp(this, 8);
            row.addView(name, nlp);
            row.addView(Ui.text(this, String.valueOf(countAll(e.folder.id)), 12, p.muted));
            TextView arrow = Ui.text(this, "›", 17, p.muted);
            arrow.setPadding(Ui.dp(this, 8), 0, Ui.dp(this, 2), 0);
            row.addView(arrow);
            row.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    cur = e.folder.id;
                    q = "";
                    render();
                }
            });
            row.setOnLongClickListener(new View.OnLongClickListener() {
                @Override
                public boolean onLongClick(View v) {
                    v.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS);
                    folderMenu(e.folder);
                    return true;
                }
            });
        } else {
            ImageView iv = new ImageView(this);
            Drawable d = iconOf(e.app);
            if (d != null) iv.setImageDrawable(d);
            row.addView(iv, new LinearLayout.LayoutParams(Ui.dp(this, 24), Ui.dp(this, 24)));

            LinearLayout info = Ui.col(this);
            TextView name = Ui.text(this, e.app.label, 13, p.fg);
            name.setSingleLine(true);
            name.setEllipsize(android.text.TextUtils.TruncateAt.END);
            info.addView(name);
            TextView pkg = Ui.text(this, e.app.pkg, 9, p.muted);
            pkg.setSingleLine(true);
            pkg.setEllipsize(android.text.TextUtils.TruncateAt.END);
            info.addView(pkg);
            LinearLayout.LayoutParams ilp = new LinearLayout.LayoutParams(0,
                    ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
            ilp.leftMargin = Ui.dp(this, 8);
            row.addView(info, ilp);

            row.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    launch(e.app);
                }
            });
            row.setOnLongClickListener(new View.OnLongClickListener() {
                @Override
                public boolean onLongClick(View v) {
                    v.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS);
                    moveFor = e.app.key;
                    render();
                    return true;
                }
            });
        }
        return row;
    }

    private View grid(List<Entry> list) {
        int widthDp = getResources().getConfiguration().screenWidthDp;
        if (widthDp <= 0) widthDp = 360;
        int cols = Math.max(3, (widthDp - 24) / 78);

        LinearLayout gridBox = Ui.col(this);
        int i = 0;
        while (i < list.size()) {
            LinearLayout row = Ui.row(this);
            row.setPadding(0, Ui.dp(this, 2), 0, Ui.dp(this, 2));
            for (int c = 0; c < cols; c++) {
                LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(0,
                        ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
                if (i < list.size()) {
                    row.addView(card(list.get(i)), clp);
                    i++;
                } else {
                    row.addView(new View(this), clp);
                }
            }
            gridBox.addView(row);
        }
        return gridBox;
    }

    private View card(final Entry e) {
        LinearLayout box = Ui.col(this);
        box.setGravity(Gravity.CENTER_HORIZONTAL);
        box.setPadding(Ui.dp(this, 2), Ui.dp(this, 6), Ui.dp(this, 2), Ui.dp(this, 6));
        box.setBackground(Ui.ripple(Color.TRANSPARENT, this, 8, p.accentSoft));

        if (e.isFolder) {
            TextView g = Ui.text(this, "📁", 30, p.fg);
            g.setGravity(Gravity.CENTER);
            box.addView(g);
            TextView name = Ui.text(this, e.folder.name, 10, p.fg);
            name.setGravity(Gravity.CENTER);
            name.setMaxLines(2);
            name.setEllipsize(android.text.TextUtils.TruncateAt.END);
            box.addView(name);
            TextView cnt = Ui.text(this, countAll(e.folder.id) + " эл.", 9, p.muted);
            cnt.setGravity(Gravity.CENTER);
            box.addView(cnt);
            box.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    cur = e.folder.id;
                    q = "";
                    render();
                }
            });
            box.setOnLongClickListener(new View.OnLongClickListener() {
                @Override
                public boolean onLongClick(View v) {
                    v.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS);
                    folderMenu(e.folder);
                    return true;
                }
            });
        } else {
            ImageView iv = new ImageView(this);
            Drawable d = iconOf(e.app);
            if (d != null) iv.setImageDrawable(d);
            LinearLayout.LayoutParams ilp = new LinearLayout.LayoutParams(
                    Ui.dp(this, 44), Ui.dp(this, 44));
            ilp.bottomMargin = Ui.dp(this, 4);
            box.addView(iv, ilp);
            TextView name = Ui.text(this, e.app.label, 10, p.fg);
            name.setGravity(Gravity.CENTER);
            name.setMaxLines(2);
            name.setEllipsize(android.text.TextUtils.TruncateAt.END);
            box.addView(name);
            box.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    launch(e.app);
                }
            });
            box.setOnLongClickListener(new View.OnLongClickListener() {
                @Override
                public boolean onLongClick(View v) {
                    v.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS);
                    moveFor = e.app.key;
                    render();
                    return true;
                }
            });
        }
        return box;
    }

    // ------------------------------------------------------------ move chooser

    private void renderMoveChooser() {
        final Model.AppRef a = app(moveFor);
        if (a == null) {
            moveFor = null;
            renderFolder();
            return;
        }
        LinearLayout head = Ui.row(this);
        TextView title = Ui.bold(this, "перенести «" + a.label + "»", 13, p.fg);
        title.setMaxLines(2);
        head.addView(title, new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        TextView cancel = Ui.text(this, "отмена", 12, p.muted);
        cancel.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                moveFor = null;
                render();
            }
        });
        head.addView(cancel);
        content.addView(head);
        content.addView(Ui.text(this, "куда положить ярлык", 11, p.muted));

        List<Model.Folder> opts = new ArrayList<Model.Folder>();
        for (Model.Folder f : roots()) {
            opts.add(f);
            if (depthOf(f.id) < FoldersData.MAX_DEPTH) collectChildren(f.id, opts);
        }
        String currentMove = st.moves.get(moveFor);

        for (final Model.Folder f : opts) {
            int lvl = depthOf(f.id) - 1;
            LinearLayout row = Ui.row(this);
            row.setPadding(Ui.dp(this, 6 + lvl * 14), Ui.dp(this, 8), Ui.dp(this, 4), Ui.dp(this, 8));
            row.setBackground(Ui.ripple(Color.TRANSPARENT, this, 8, p.accentSoft));
            row.addView(Ui.text(this, "📁", 16, p.fg));
            TextView name = Ui.text(this, f.name, 14, p.fg);
            LinearLayout.LayoutParams nlp = new LinearLayout.LayoutParams(0,
                    ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
            nlp.leftMargin = Ui.dp(this, 8);
            row.addView(name, nlp);
            if (f.id.equals(currentMove)) row.addView(Ui.text(this, "✓", 13, p.green));
            row.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    st.moves.put(moveFor, f.id);
                    moveFor = null;
                    save();
                    computeGroups();
                    toast("перенесено");
                    render();
                }
            });
            content.addView(row);
        }

        if (currentMove != null) {
            TextView back = Ui.text(this, "вернуть в авто", 12, p.accent);
            back.setPadding(0, Ui.dp(this, 10), 0, 0);
            back.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    st.moves.remove(moveFor);
                    moveFor = null;
                    save();
                    computeGroups();
                    toast("вернули в авто");
                    render();
                }
            });
            content.addView(back);
        }
    }

    private void collectChildren(String id, List<Model.Folder> out) {
        for (Model.Folder c : children(id)) {
            out.add(c);
            if (depthOf(c.id) < FoldersData.MAX_DEPTH) collectChildren(c.id, out);
        }
    }

    // ------------------------------------------------------------------ folder ops

    private void folderMenu(final Model.Folder f) {
        final List<String> items = new ArrayList<String>();
        items.add("открыть");
        items.add("переименовать");
        items.add("переместить");
        if (depthOf(f.id) < FoldersData.MAX_DEPTH) items.add("новая папка внутри");
        if (!f.parent.isEmpty()) items.add("на верхний уровень");
        items.add("удалить");

        new AlertDialog.Builder(this)
                .setTitle(f.name)
                .setItems(items.toArray(new String[0]), new android.content.DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(android.content.DialogInterface d, int which) {
                        String pick = items.get(which);
                        if (pick.equals("открыть")) {
                            cur = f.id;
                            st.view = "icons";
                            q = "";
                            save();
                            render();
                        } else if (pick.equals("переименовать")) {
                            dialogRename(f);
                        } else if (pick.equals("переместить")) {
                            cutId = f.id;
                            Model.Folder par = st.folder(f.parent);
                            cur = par == null ? "" : par.id;
                            st.view = "icons";
                            q = "";
                            save();
                            render();
                        } else if (pick.equals("новая папка внутри")) {
                            dialogNew(f.id);
                        } else if (pick.equals("на верхний уровень")) {
                            f.parent = "";
                            save();
                            render();
                        } else if (pick.equals("удалить")) {
                            dialogDelete(f);
                        }
                    }
                })
                .show();
    }

    private void dialogNew(final String parentId) {
        if (depthOf(parentId) >= FoldersData.MAX_DEPTH) {
            toast("глубже трёх уровней нельзя");
            return;
        }
        final EditText et = input("название папки");
        LinearLayout box = Ui.col(this);
        box.setPadding(Ui.dp(this, 18), Ui.dp(this, 8), Ui.dp(this, 18), 0);
        String where = parentId.isEmpty() ? "верхний уровень"
                : (st.folder(parentId) == null ? "верхний уровень" : st.folder(parentId).name);
        box.addView(Ui.text(this, "в «" + where + "»", 11, p.muted));
        box.addView(et);
        new AlertDialog.Builder(this)
                .setTitle("новая папка")
                .setView(box)
                .setNegativeButton("отмена", null)
                .setPositiveButton("создать", new android.content.DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(android.content.DialogInterface d, int w) {
                        String nm = et.getText().toString().trim();
                        if (nm.isEmpty()) nm = "папка";
                        st.folders.add(new Model.Folder(String.valueOf(st.next), nm, parentId));
                        st.next++;
                        if (!parentId.isEmpty() && !st.open.contains(parentId)) st.open.add(parentId);
                        save();
                        toast("папка создана");
                        render();
                    }
                })
                .show();
    }

    private void dialogRename(final Model.Folder f) {
        final EditText et = input("название папки");
        et.setText(f.name);
        LinearLayout box = Ui.col(this);
        box.setPadding(Ui.dp(this, 18), Ui.dp(this, 8), Ui.dp(this, 18), 0);
        box.addView(et);
        new AlertDialog.Builder(this)
                .setTitle("переименовать")
                .setView(box)
                .setNegativeButton("отмена", null)
                .setPositiveButton("сохранить", new android.content.DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(android.content.DialogInterface d, int w) {
                        String nm = et.getText().toString().trim();
                        if (nm.isEmpty()) nm = "папка";
                        f.name = nm;
                        save();
                        toast("переименовано");
                        render();
                    }
                })
                .show();
    }

    private void dialogDelete(final Model.Folder f) {
        new AlertDialog.Builder(this)
                .setTitle("удалить папку?")
                .setMessage("«" + f.name + "» и всё, что внутри, исчезнет. Приложения не удалятся — они вернутся в «прочее».")
                .setNegativeButton("отмена", null)
                .setPositiveButton("удалить", new android.content.DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(android.content.DialogInterface d, int w) {
                        List<String> kill = subtree(f.id);
                        st.folders.remove(f);
                        for (String id : kill) {
                            st.open.remove(id);
                            for (Map.Entry<String, String> e : new ArrayList<Map.Entry<String, String>>(st.moves.entrySet())) {
                                if (id.equals(e.getValue())) st.moves.remove(e.getKey());
                            }
                        }
                        if (kill.contains(cur)) cur = "";
                        if (kill.contains(cutId)) cutId = null;
                        save();
                        computeGroups();
                        toast("папка удалена");
                        render();
                    }
                })
                .show();
    }

    private void applyFolderMove(Model.Folder cut) {
        if (subtree(cut.id).contains(cur)) {
            toast("нельзя вложить папку в себя");
            return;
        }
        if ((cur.isEmpty() ? 0 : depthOf(cur)) + heightOf(cut.id) > FoldersData.MAX_DEPTH) {
            toast("глубже трёх уровней нельзя");
            return;
        }
        cut.parent = cur;
        cutId = null;
        save();
        toast("перемещено");
        render();
    }

    // ----------------------------------------------------------------- snapshots

    private void saveSnapshot(String rawName) {
        String wanted = rawName == null ? "" : rawName.trim();
        SimpleDateFormat df = dateFormat();
        String name = wanted.isEmpty()
                ? "снимок " + (st.snapshots.size() + 1) + " · " + df.format(new Date())
                : wanted;
        Model.Snapshot existing = null;
        for (Model.Snapshot s : st.snapshots) if (s.name.equals(name)) existing = s;

        Model.Snapshot sn;
        if (existing != null) {
            sn = existing;
        } else {
            sn = new Model.Snapshot(String.valueOf(System.currentTimeMillis()) + "-" + rnd.nextInt(100000),
                    name, System.currentTimeMillis(), st.next);
            st.snapshots.add(sn);
        }
        sn.name = name;
        sn.at = System.currentTimeMillis();
        sn.next = st.next;
        sn.folders.clear();
        for (Model.Folder f : st.folders) sn.folders.add(f.copy());
        sn.open.clear();
        sn.open.addAll(st.open);
        save();
        showSnaps = true;
        toast("снимок сохранён");
        render();
    }

    private void restoreSnapshot(Model.Snapshot sn) {
        st.folders.clear();
        for (Model.Folder f : sn.folders) st.folders.add(f.copy());
        st.next = Math.max(st.next, sn.next);
        st.open.clear();
        st.open.addAll(sn.open);
        cur = "";
        editing = false;
        q = "";
        cutId = null;
        restoreFor = null;
        save();
        computeGroups();
        toast("раскладка восстановлена");
        render();
    }

    // -------------------------------------------------------------------- utils

    private EditText input(String hint) {
        EditText et = new EditText(this);
        et.setHint(hint);
        et.setSingleLine(true);
        et.setInputType(InputType.TYPE_CLASS_TEXT);
        et.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14);
        et.setTextColor(p.fg);
        et.setHintTextColor(p.muted);
        et.setBackground(Ui.round(p.surface, p.border, this, 8));
        et.setPadding(Ui.dp(this, 10), Ui.dp(this, 8), Ui.dp(this, 10), Ui.dp(this, 8));
        return et;
    }

    private TextView actionButton(String text) {
        TextView b = Ui.text(this, text, 12, p.accent);
        b.setGravity(Gravity.CENTER);
        b.setSingleLine(true);
        b.setBackground(Ui.ripple(p.accentSoft, this, 8, p.accentSoft));
        b.setPadding(Ui.dp(this, 12), Ui.dp(this, 8), Ui.dp(this, 12), Ui.dp(this, 8));
        return b;
    }

    private View smallButton(String text, View.OnClickListener l) {
        TextView b = Ui.text(this, text, 13, p.muted);
        b.setGravity(Gravity.CENTER);
        b.setWidth(Ui.dp(this, 30));
        b.setHeight(Ui.dp(this, 30));
        b.setOnClickListener(l);
        return b;
    }

    private SimpleDateFormat dateFormat() {
        return new SimpleDateFormat("d MMM, HH:mm", new Locale("ru", "RU"));
    }

    private void toast(String s) {
        Toast.makeText(this, s, Toast.LENGTH_SHORT).show();
    }
}
