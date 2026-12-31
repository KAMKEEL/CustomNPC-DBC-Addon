package kamkeel.npcdbc.core.overlay;

import kamkeel.npcdbc.core.key.ContentKind;
import kamkeel.npcdbc.core.key.ResourceKey;
import kamkeel.npcdbc.core.record.ContentRecord;
import kamkeel.npcdbc.core.record.EntryChange;
import kamkeel.npcdbc.core.record.Fields;
import kamkeel.npcdbc.core.record.InheritingResolver;
import kamkeel.npcdbc.core.record.RecordId;
import kamkeel.npcdbc.core.record.RecordStore;
import kamkeel.npcdbc.core.record.SelectableBook;
import kamkeel.npcdbc.core.record.Value;
import org.junit.Test;

import java.util.Arrays;
import java.util.Collections;
import java.util.EnumSet;
import java.util.List;
import java.util.stream.Collectors;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

public class RecordOverlayTest {
    private final RecordStore records = new RecordStore();
    private final InheritingResolver resolver = new InheritingResolver(records);

    private RecordId record(String name, RecordId parent, Fields fields) {
        ContentRecord record = new ContentRecord(RecordId.random(), ContentKind.OVERLAY, ResourceKey.custom(name), parent, fields);
        records.put(record);
        return record.id();
    }

    private RecordOverlay overlay(RecordId id) {
        return SelectableBook.read(RecordOverlay.SHELF, resolver, id);
    }

    private static Fields texture(String texture) {
        return Fields.builder().set("texture", Value.constant(texture)).build();
    }

    private static List<String> textures(RecordOverlay overlay) {
        return overlay.layers().stream().map(OverlayLayer::texture).collect(Collectors.toList());
    }

    @Test
    public void aLayerHasTheValuesOfANewOne() {
        RecordId id = record("plain", null,
            Fields.builder().change("layers", EntryChange.add("a", Fields.EMPTY)).build());

        RecordOverlay overlay = overlay(id);
        assertTrue(overlay.enabled());
        assertTrue(overlay.hidden().isEmpty());
        assertEquals(new OverlayLayer("a", OverlayLayer.Part.ALL, OverlayLayer.Coloring.Custom, 0xffffff, 1, "", false, true,
            new LayerScript("", Collections.emptyList(), Collections.emptyList())),
            overlay.layers().get(0));
    }

    @Test
    public void aChildEditsItsParentsLayersOneByOne() {
        RecordId parent = record("parent", null, Fields.builder()
            .change("layers", EntryChange.add("a", texture("one")))
            .change("layers", EntryChange.add("b", texture("two")))
            .set("hideNose", Value.constant(true))
            .set("hideMouth", Value.constant(true))
            .build());
        RecordId child = record("child", parent, Fields.builder()
            .change("layers", EntryChange.edit("a", Fields.builder().set("part", Value.constant("rightarm"))
                .set("colorType", Value.constant("Hair")).build()))
            .change("layers", EntryChange.remove("b"))
            .change("layers", EntryChange.add("c", texture("three")).first())
            .set("hideNose", Value.constant(false))
            .build());

        RecordOverlay overlay = overlay(child);
        assertEquals(Arrays.asList("three", "one"), textures(overlay));
        assertEquals(OverlayLayer.Part.RightArm, overlay.layers().get(1).part());
        assertEquals(OverlayLayer.Coloring.Hair, overlay.layers().get(1).colorType());
        assertEquals(EnumSet.of(RecordOverlay.FacePart.Mouth), overlay.hidden());
        assertEquals(Arrays.asList("one", "two"), textures(overlay(parent)));
    }

    @Test
    public void aValueThatDoesNotFitIsReportedWithItsLayer() {
        RecordId id = record("wrong", null, Fields.builder().change("layers", EntryChange.add("a",
            Fields.builder().set("part", Value.constant("tail")).build())).build());

        assertEquals(OverlayLayer.Part.ALL, overlay(id).layers().get(0).part());
        assertEquals(Arrays.asList("overlay npcdbc:custom/wrong: layers a: part: there is no tail"),
            resolver.resolve(id).problems());
    }

    @Test
    public void aTexturePathTakesTheTypesOfTheBodyAndFace() {
        assertEquals("a/1_2_3_4_5_1.png", RecordOverlay.fillTexture("a/%b_%f_%e_%n_%m_%b.png", 1, 2, 3, 4, 5));
    }
}
