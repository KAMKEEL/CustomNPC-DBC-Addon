package kamkeel.npcdbc.util;

import kamkeel.npcdbc.hook.UltraInstinctNames;

/** Keeps the names in the public fields of {@link DBCUtils}, which scripts can write. */
public final class DBCUtilsUltraInstinctNames implements UltraInstinctNames {
    public DBCUtilsUltraInstinctNames(UltraInstinctNames loaded) {
        setOwn(loaded.own());
        setUsed(loaded.used());
    }

    @Override
    public String[] own() {
        return DBCUtils.cCONFIG_UI_NAME;
    }

    @Override
    public void setOwn(String[] names) {
        DBCUtils.cCONFIG_UI_NAME = names;
    }

    @Override
    public String[] used() {
        return DBCUtils.CONFIG_UI_NAME;
    }

    @Override
    public void setUsed(String[] names) {
        DBCUtils.CONFIG_UI_NAME = names;
    }
}
