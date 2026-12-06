package engineering.pointless.defaultcharacternames;

import java.util.Map;

import com.fs.starfarer.api.campaign.InteractionDialogAPI;
import com.fs.starfarer.api.campaign.VisualPanelAPI;
import com.fs.starfarer.api.characters.CharacterCreationData;
import com.fs.starfarer.api.impl.campaign.NewGameDialogPluginImpl;
import com.fs.starfarer.api.ui.TextFieldAPI;
import com.fs.starfarer.api.ui.UIComponentAPI;
import com.fs.starfarer.api.ui.UIPanelAPI;

/**
 * Vanilla new-game dialog plus one feature: the Name field of the "Initializing Domain Ident
 * Chip" panel is pre-filled with a default that depends on the chosen honorific, and follows the
 * honorific until the player types or generates a name of their own.
 *
 * Registered via data/config/settings.json, plugins.newGameDialogPlugin. Uses only the public API.
 *
 * Why it writes the text field and not CharacterData: the engine panel copies the field into
 * CharacterData.setName(...) every frame, so a setName from here would be overwritten on the next
 * frame.
 */
public class DefaultNameNewGameDialogPlugin extends NewGameDialogPluginImpl {

    private static final String SEED_PATTERN = "[YAOM][SNE]-\\d+";

    private InteractionDialogAPI dialog;
    private CharacterCreationData data;
    private Map<String, String> defaultNames;
    private TextFieldAPI nameField;
    private String lastHonorific;
    /** The last name this plugin wrote; any other non-empty text is the player's own. */
    private String lastAutoName;
    private boolean finished;

    @Override
    public void init(InteractionDialogAPI dialog) {
        super.init(dialog); // shows the ident-chip panel
        this.dialog = dialog;
        // The base class keeps this private; fetch it the same way its init() does.
        this.data = (CharacterCreationData) dialog.getInteractionTarget()
                .getMemoryWithoutUpdate().get("$characterData");
        // Read on every dialog open (the engine makes a new plugin each time), so edits in
        // LunaLib's settings take effect without a restart.
        this.defaultNames = NameSettings.load();
    }

    @Override
    public void advance(float amount) {
        if (!finished) {
            try {
                applyDefaultName();
            } catch (RuntimeException e) {
                // Never break the new-game screen over a convenience feature.
                finished = true;
                Settings.LOG.warn("Default Character and Faction Names disabled for this dialog", e);
            }
        }
        super.advance(amount); // enables "Continue" once the name is non-empty
    }

    @Override
    public void optionSelected(String text, Object optionData) {
        // Non-String option data is the base class's private OptionId (Continue or Leave): the
        // ident-chip panel is going away, so stop touching it.
        if (optionData != null && !(optionData instanceof String)) finished = true;
        super.optionSelected(text, optionData);
    }

    private void applyDefaultName() {
        if (data == null) return;
        String honorific = data.getCharacterData().getHonorific();
        if (honorific == null) return; // the panel has not synced its first frame yet
        if (honorific.equals(lastHonorific)) return;

        if (nameField == null) nameField = findNameField();
        if (nameField == null) return; // retry next frame
        lastHonorific = honorific;

        String current = nameField.getText();
        boolean untouched = current == null || current.isEmpty() || current.equals(lastAutoName);
        if (!untouched) return;

        String wanted = defaultNames.get(honorific);
        if (wanted == null || wanted.isEmpty()) {
            // No default for this honorific: clear our own earlier default, if any.
            if (lastAutoName != null) nameField.setText("");
            lastAutoName = null;
        } else {
            nameField.setText(wanted);
            lastAutoName = wanted;
        }
    }

    /**
     * The ident panel is a direct child of the visual panel and holds two text fields: the name
     * (added first) and the read-only sector seed, e.g. "MN-881234". Take the first text field
     * that does not look like a seed.
     */
    private TextFieldAPI findNameField() {
        VisualPanelAPI visual = dialog.getVisualPanel();
        if (!(visual instanceof UIPanelAPI)) return null;
        for (UIComponentAPI child : ((UIPanelAPI) visual).getChildrenCopy2()) {
            if (!(child instanceof UIPanelAPI)) continue;
            for (UIComponentAPI c : ((UIPanelAPI) child).getChildrenCopy2()) {
                if (c instanceof TextFieldAPI) {
                    String t = ((TextFieldAPI) c).getText();
                    if (t == null || !t.matches(SEED_PATTERN)) return (TextFieldAPI) c;
                }
            }
        }
        return null;
    }
}
