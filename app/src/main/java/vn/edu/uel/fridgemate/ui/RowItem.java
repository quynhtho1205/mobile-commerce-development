package vn.edu.uel.fridgemate.ui;

import vn.edu.uel.fridgemate.R;
import vn.edu.uel.fridgemate.logic.Shelf;

/** Một dòng trong danh sách: tiêu đề nhóm, hoặc món có hình, chữ và nhãn. */
public class RowItem {
    String header;
    String icon;
    boolean faded;
    CharSequence title = "";
    CharSequence subtitle;
    CharSequence note;
    String tag;
    int tagColor = R.color.muted;
    int tagBackground = R.color.mist;
    Runnable onClick;

    public static RowItem header(String text) {
        RowItem r = new RowItem();
        r.header = text;
        return r;
    }

    public static RowItem of(CharSequence title) {
        RowItem r = new RowItem();
        r.title = title;
        return r;
    }

    public RowItem icon(String name, boolean faded) {
        icon = name;
        this.faded = faded;
        return this;
    }

    public RowItem subtitle(CharSequence s) {
        subtitle = s;
        return this;
    }

    public RowItem note(CharSequence s) {
        note = s;
        return this;
    }

    public RowItem tag(String text, int color, int background) {
        tag = text;
        tagColor = color;
        tagBackground = background;
        return this;
    }

    public RowItem tag(String text, Shelf.Status status) {
        return tag(text, Ui.color(status), Ui.background(status));
    }

    public RowItem click(Runnable r) {
        onClick = r;
        return this;
    }
}
