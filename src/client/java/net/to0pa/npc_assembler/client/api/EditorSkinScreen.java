package net.to0pa.npc_assembler.client.api;

/**
 * Marker for screens that belong to an NPC editor UI -> the built-in editor and its pickers, or addon screens
 * styled with the editor skin. While a screen implementing this is open, editor widgets render in the editor
 * style (e.g. EditBox text is drawn without a shadow). Addons: implement this on their editor/picker screen
 * base class.
 */
public interface EditorSkinScreen {
}
