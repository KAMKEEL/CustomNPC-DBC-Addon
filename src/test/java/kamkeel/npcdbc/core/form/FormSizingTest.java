package kamkeel.npcdbc.core.form;

import org.junit.Test;

import static org.junit.Assert.assertEquals;

public class FormSizingTest {
    @Test
    public void aFormSizeStandsInPlaceOfDbcsUnlessItKeepsTheOriginalUnderDbcsForms() {
        assertEquals(1.25f, new FormSizing(1.25f, 1.5f, false, true).height(0.8f), 0);
        assertEquals(1.25f, new FormSizing(1.25f, 1.5f, true, false).height(0.8f), 0);
        assertEquals(1f, new FormSizing(1.25f, 1.5f, true, true).height(0.8f), 1e-6f);
        assertEquals(1.5f, new FormSizing(1.25f, 1.5f, false, true).width(0.8f), 0);
        assertEquals(1.2f, new FormSizing(1.25f, 1.5f, true, true).width(0.8f), 1e-6f);
    }
}
