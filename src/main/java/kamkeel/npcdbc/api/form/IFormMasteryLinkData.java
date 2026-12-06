package kamkeel.npcdbc.api.form;

public interface IFormMasteryLinkData {

    boolean hasLinkData(int race);

    boolean isCustomFormLink(int race);

    /**
     * @return the DBC form ID, or for a custom form link the custom form's ID
     */
    int getFormID(int race);

    /**
     * @return "namespace/name" key of the linked custom form, or null if the link is not to a custom form
     */
    String getFormKey(int race);

    IForm getForm(int race);

    /**
     * @deprecated IDs are not stable between worlds, use {@link #setCustomFormLink(IForm, int)}
     */
    @Deprecated
    void setCustomFormLink(int formID, int race);

    void setCustomFormLink(IForm form, int race);

    void setDBCFormLink(int formID, int race);

    /**
     * @deprecated IDs of custom forms are not stable between worlds, use {@link #setCustomFormLink(IForm, int)} or {@link #setDBCFormLink(int, int)}
     */
    @Deprecated
    void setMasteryLink(int formID, int race, boolean isCustomFormLink);

    void removeLinkData(int race);

    void removeAllLinkData();
}
