package kamkeel.npcdbc.api.aura;

import noppes.npcs.api.entity.IPlayer;

public interface IAura {

    String getName();

    /**
     * @param name Name of the aura. Must be unique to each aura
     */
    void setName(String name);

    String getMenuName();

    /**
     * @param name Name of aura to be displayed in all aura rendering, whether Aura Selection GUI or DBC stat sheet or chat. Minecraft Color codes are allowed "&amp;4&amp;l"
     */
    void setMenuName(String name);

    /**
     * @return Fixed "namespace/name" key of this aura. Unlike the ID it never changes, so it is what references should store. Null until the aura is saved
     */
    String getKey();

    int getID();

    /**
     * Do not use this unless you know what you are changing. Dangerous to change.
     *
     * @param newID new Aura ID
     */
    void setID(int newID);

    /**
     * @param player Player to give this aura to
     */
    void assignToPlayer(IPlayer player);

    void removeFromPlayer(IPlayer player);

    void assignToPlayer(String playerName);

    void removeFromPlayer(String playerName);

    /**
     * @return An interface containing getters and setters for all the aura's rendering data
     */

    IAuraDisplay getDisplay();

    /**
     * @deprecated IDs are not stable between worlds, use {@link #getSecondaryAuraKey()}
     */
    @Deprecated
    int getSecondaryAuraID();

    IAura getSecondaryAura();

    /**
     * @deprecated IDs are not stable between worlds, use {@link #setSecondaryAuraKey(String)}
     */
    @Deprecated
    void setSecondaryAura(int id);

    void setSecondaryAura(IAura aura);

    /**
     * @return "namespace/name" key of the secondary aura, or null if none is set
     */
    String getSecondaryAuraKey();

    /**
     * @param key "namespace/name" key of the secondary aura, as returned by {@link #getKey()}. Null removes it
     */
    void setSecondaryAuraKey(String key);

    /**
     * @return clones this IAura object and returns a new IAura with the same exact properties
     */
    IAura clone();

    /**
     * @return Saves all Aura data. Always call this when changing any aura data
     */
    IAura save();


}
