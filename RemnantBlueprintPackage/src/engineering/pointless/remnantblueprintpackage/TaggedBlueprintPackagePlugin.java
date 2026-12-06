package engineering.pointless.remnantblueprintpackage;

import com.fs.starfarer.api.Global;
import com.fs.starfarer.api.campaign.CargoStackAPI;
import com.fs.starfarer.api.campaign.SpecialItemSpecAPI;
import com.fs.starfarer.api.campaign.impl.items.MultiBlueprintItemPlugin;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * A blueprint package with separate tag filters per category. Vanilla's MultiBlueprintItemPlugin
 * applies one tag set to ships, weapons and wings alike.
 *
 * Plugin params (special_items.csv "plugin params"), categories separated by ';':
 *   ships: remnant, auto_rec; wings: remnant, auto_fighter; weapons: remnant, no_dealer
 * Within a category, tags are ANDed and "!tag" negates (same semantics as vanilla). A missing or
 * empty category provides nothing.
 *
 * Anything also provided by a package_bp item tagged "restricted" or "no_drop" (i.e. a package
 * meant to be quest/reward-only, such as Emergent Threats' drone package) is excluded, so this
 * package never bypasses another mod's gated unlock.
 */
public class TaggedBlueprintPackagePlugin extends MultiBlueprintItemPlugin {

    protected Set<String> shipTags = new LinkedHashSet<>();
    protected Set<String> wingTags = new LinkedHashSet<>();
    protected Set<String> weaponTags = new LinkedHashSet<>();

    @Override
    public void init(CargoStackAPI stack) {
        super.init(stack);
        String params = spec.getParams();
        if (params == null) return;
        for (String part : params.split(";")) {
            int colon = part.indexOf(':');
            if (colon < 0) continue;
            String category = part.substring(0, colon).trim().toLowerCase();
            Set<String> target;
            switch (category) {
                case "ships": target = shipTags; break;
                case "wings": case "fighters": target = wingTags; break;
                case "weapons": target = weaponTags; break;
                default: continue;
            }
            for (String tag : part.substring(colon + 1).split(",")) {
                tag = tag.trim();
                if (!tag.isEmpty()) target.add(tag);
            }
        }
    }

    @Override
    public List<String> getProvidedShips() {
        if (cachedShips == null) {
            cachedShips = shipTags.isEmpty() ? new ArrayList<>() : getShipIds(shipTags);
            cachedShips.removeAll(gated().ships);
        }
        return cachedShips;
    }

    @Override
    public List<String> getProvidedFighters() {
        if (cachedFighters == null) {
            cachedFighters = wingTags.isEmpty() ? new ArrayList<>() : getWingIds(wingTags);
            cachedFighters.removeAll(gated().wings);
        }
        return cachedFighters;
    }

    @Override
    public List<String> getProvidedWeapons() {
        if (cachedWeapons == null) {
            // Note: vanilla getWeaponIds() returns *every* weapon for an empty tag set.
            cachedWeapons = weaponTags.isEmpty() ? new ArrayList<>() : getWeaponIds(weaponTags);
            cachedWeapons.removeAll(gated().weapons);
        }
        return cachedWeapons;
    }

    /** Contents of restricted / no-drop blueprint packages (other than this one). */
    protected static final class Gated {
        final Set<String> ships = new HashSet<>();
        final Set<String> wings = new HashSet<>();
        final Set<String> weapons = new HashSet<>();
    }

    protected transient Gated gated = null;

    protected Gated gated() {
        if (gated != null) return gated;
        gated = new Gated();
        for (SpecialItemSpecAPI other : Global.getSettings().getAllSpecialItemSpecs()) {
            if (other == null || other.getId().equals(spec.getId())) continue;
            if (!other.hasTag("package_bp")) continue;
            if (!other.hasTag("restricted") && !other.hasTag("no_drop")) continue;
            String p = other.getParams();
            if (p == null || p.contains(";") || p.contains(":")) continue; // not a plain tag list
            Set<String> tags = new LinkedHashSet<>();
            for (String tag : p.split(",")) {
                tag = tag.trim();
                if (!tag.isEmpty()) tags.add(tag);
            }
            if (tags.isEmpty()) continue;
            gated.ships.addAll(getShipIds(tags));
            gated.wings.addAll(getWingIds(tags));
            gated.weapons.addAll(getWeaponIds(tags));
        }
        return gated;
    }
}
