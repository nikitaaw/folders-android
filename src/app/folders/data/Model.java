package app.folders.data;

import android.graphics.drawable.Drawable;

import java.util.ArrayList;
import java.util.List;

/** Простые модели приложения. */
public final class Model {

    public static final class Folder {
        public String id;
        public String name;
        public String parent;   // "" — верхний уровень

        public Folder(String id, String name, String parent) {
            this.id = id;
            this.name = name;
            this.parent = parent == null ? "" : parent;
        }

        public Folder copy() {
            return new Folder(id, name, parent);
        }
    }

    public static final class AppRef {
        public final String key;        // ComponentName.flattenToString()
        public final String pkg;
        public final String label;
        public final String activity;
        public Drawable icon;           // грузится лениво

        public AppRef(String key, String pkg, String activity, String label) {
            this.key = key;
            this.pkg = pkg;
            this.activity = activity;
            this.label = label;
        }
    }

    public static final class Snapshot {
        public String id;
        public String name;
        public long at;
        public int next;
        public List<Folder> folders = new ArrayList<Folder>();
        public List<String> open = new ArrayList<String>();

        public Snapshot(String id, String name, long at, int next) {
            this.id = id;
            this.name = name;
            this.at = at;
            this.next = next;
        }
    }

    private Model() {}
}
