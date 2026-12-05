package app.folders.data;

import android.content.Context;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Хранение раскладки в filesDir/folders.json. */
public final class Store {

    public static final int VERSION = 4;

    public static final class State {
        public int version = VERSION;
        public int next = 40;
        public String view = "tree";
        public final List<Model.Folder> folders = new ArrayList<Model.Folder>();
        public final List<String> open = new ArrayList<String>();
        public final Map<String, String> moves = new LinkedHashMap<String, String>();
        public final List<Model.Snapshot> snapshots = new ArrayList<Model.Snapshot>();

        public State() {
            for (String[] row : FoldersData.DEFAULT_TREE) {
                folders.add(new Model.Folder(row[0], row[1], row[2]));
            }
            open.add("1");
            open.add("2");
        }

        public boolean folderExists(String id) {
            if (id == null) return false;
            for (Model.Folder f : folders) if (f.id.equals(id)) return true;
            return false;
        }

        public Model.Folder folder(String id) {
            for (Model.Folder f : folders) if (f.id.equals(id)) return f;
            return null;
        }
    }

    private static File file(Context c) {
        return new File(c.getFilesDir(), "folders.json");
    }

    public static State load(Context c) {
        File f = file(c);
        if (!f.exists()) return new State();
        try {
            String text = read(f);
            JSONObject o = new JSONObject(text);
            State s = new State();
            s.folders.clear();
            s.open.clear();
            s.moves.clear();
            s.snapshots.clear();
            s.version = o.optInt("version", VERSION);
            s.next = o.optInt("next", 40);
            s.view = o.optString("view", "tree");

            JSONArray fa = o.optJSONArray("folders");
            if (fa != null) {
                for (int i = 0; i < fa.length(); i++) {
                    JSONObject fo = fa.getJSONObject(i);
                    s.folders.add(new Model.Folder(
                            fo.optString("id"), fo.optString("name"), fo.optString("parent", "")));
                }
            }
            if (s.folders.isEmpty()) {
                for (String[] row : FoldersData.DEFAULT_TREE) {
                    s.folders.add(new Model.Folder(row[0], row[1], row[2]));
                }
            }

            JSONArray oa = o.optJSONArray("open");
            if (oa != null) for (int i = 0; i < oa.length(); i++) s.open.add(oa.getString(i));

            JSONObject mo = o.optJSONObject("moves");
            if (mo != null) {
                java.util.Iterator<String> it = mo.keys();
                while (it.hasNext()) {
                    String k = it.next();
                    String v = mo.optString(k, "");
                    if (s.folderExists(v)) s.moves.put(k, v);
                }
            }

            JSONArray sa = o.optJSONArray("snapshots");
            if (sa != null) {
                for (int i = 0; i < sa.length(); i++) {
                    JSONObject so = sa.getJSONObject(i);
                    Model.Snapshot sn = new Model.Snapshot(
                            so.optString("id"), so.optString("name"), so.optLong("at"),
                            so.optInt("next", 40));
                    JSONArray sfa = so.optJSONArray("folders");
                    if (sfa != null) {
                        for (int j = 0; j < sfa.length(); j++) {
                            JSONObject fo = sfa.getJSONObject(j);
                            sn.folders.add(new Model.Folder(
                                    fo.optString("id"), fo.optString("name"), fo.optString("parent", "")));
                        }
                    }
                    JSONArray soa = so.optJSONArray("open");
                    if (soa != null) for (int j = 0; j < soa.length(); j++) sn.open.add(soa.getString(j));
                    s.snapshots.add(sn);
                }
            }
            return s;
        } catch (Exception e) {
            return new State();
        }
    }

    public static void save(Context c, State s) {
        try {
            JSONObject o = new JSONObject();
            o.put("version", VERSION);
            o.put("next", s.next);
            o.put("view", s.view);

            JSONArray fa = new JSONArray();
            for (Model.Folder f : s.folders) {
                JSONObject fo = new JSONObject();
                fo.put("id", f.id);
                fo.put("name", f.name);
                fo.put("parent", f.parent);
                fa.put(fo);
            }
            o.put("folders", fa);

            JSONArray oa = new JSONArray();
            for (String id : s.open) oa.put(id);
            o.put("open", oa);

            JSONObject mo = new JSONObject();
            for (Map.Entry<String, String> e : s.moves.entrySet()) mo.put(e.getKey(), e.getValue());
            o.put("moves", mo);

            JSONArray sa = new JSONArray();
            for (Model.Snapshot sn : s.snapshots) {
                JSONObject so = new JSONObject();
                so.put("id", sn.id);
                so.put("name", sn.name);
                so.put("at", sn.at);
                so.put("next", sn.next);
                JSONArray sfa = new JSONArray();
                for (Model.Folder f : sn.folders) {
                    JSONObject fo = new JSONObject();
                    fo.put("id", f.id);
                    fo.put("name", f.name);
                    fo.put("parent", f.parent);
                    sfa.put(fo);
                }
                so.put("folders", sfa);
                JSONArray soa = new JSONArray();
                for (String id : sn.open) soa.put(id);
                so.put("open", soa);
                sa.put(so);
            }
            o.put("snapshots", sa);

            FileOutputStream out = new FileOutputStream(file(c));
            out.write(o.toString().getBytes("UTF-8"));
            out.close();
        } catch (Exception ignored) {
        }
    }

    private static String read(File f) throws Exception {
        FileInputStream in = new FileInputStream(f);
        ByteArrayOutputStream bo = new ByteArrayOutputStream();
        byte[] buf = new byte[8192];
        int n;
        while ((n = in.read(buf)) > 0) bo.write(buf, 0, n);
        in.close();
        return new String(bo.toByteArray(), "UTF-8");
    }

    private Store() {}
}
