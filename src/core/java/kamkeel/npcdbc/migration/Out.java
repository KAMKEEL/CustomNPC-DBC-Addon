package kamkeel.npcdbc.migration;

import kamkeel.npcdbc.core.record.Embed;
import kamkeel.npcdbc.core.record.EntryChange;
import kamkeel.npcdbc.core.record.Fields;
import kamkeel.npcdbc.core.record.RecordId;
import kamkeel.npcdbc.core.record.Value;

/** The fields of one record or list entry being written. A null value leaves the field at the record's default. */
final class Out {
    private final Fields.Builder fields = Fields.builder();

    Out set(String name, Object value) {
        if (value != null)
            fields.set(name, Value.constant(value));
        return this;
    }

    Out color(String name, int rgb) {
        fields.set(name, Value.color(rgb));
        return this;
    }

    Out reference(String name, RecordId target) {
        if (target != null)
            fields.set(name, Value.reference(target));
        return this;
    }

    Out entry(String list, String id, Out entry) {
        fields.change(list, EntryChange.add(id, entry.build()));
        return this;
    }

    Out embed(String slot, RecordId target) {
        if (target != null)
            fields.embed(slot, Embed.of(target, Fields.EMPTY));
        return this;
    }

    Fields build() {
        return fields.build();
    }
}
