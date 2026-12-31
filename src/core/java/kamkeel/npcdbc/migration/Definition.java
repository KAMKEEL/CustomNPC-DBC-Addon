package kamkeel.npcdbc.migration;

import kamkeel.npcdbc.core.key.ContentKind;

/** One 1.2.1 definition file that could be read. */
record Definition(ContentKind kind, String category, String fileName, Tag tag) {
}
