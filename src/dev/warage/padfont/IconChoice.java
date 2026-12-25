// SPDX-License-Identifier: GPL-3.0-only
package dev.warage.padfont;

/**
 * Pure-Java model of PadFont's five launcher icon variants and the {@code <activity-alias>}
 * components used to switch between them.
 *
 * <p>Each variant is one launcher alias in AndroidManifest.xml ({@code .LauncherAmber} …
 * {@code .LauncherBurgundy}). Exactly one alias is enabled at a time; MainActivity feeds
 * {@link #componentsToEnable(String)} / {@link #componentsToDisable(String)} into
 * {@code PackageManager.setComponentEnabledSetting}. No Android imports here so the JVM tests
 * cover the whole selection model.
 */
public final class IconChoice {
  /** SharedPreferences file and key that remember the picked icon on this device. */
  public static final String PREFS = "ui";

  public static final String KEY = "icon";

  /** The default icon (the one enabled in the installed manifest before any choice is made). */
  public static final String DEFAULT_ID = "amber";

  /** One selectable launcher icon variant. */
  public static final class Option {
    /** Stable id stored in SharedPreferences and used in resource names. */
    public final String id;
    /** Lang key of the short label shown under the thumbnail (localized via {@link #labelFor}). */
    public final String labelKey;
    /** Simple class name of the {@code <activity-alias>} in this package. */
    public final String alias;
    /** Base name of the mipmap icon resources ({@code ic_launcher_<id>}). */
    public final String iconName;

    Option(String id, String labelKey, String alias, String iconName) {
      this.id = id;
      this.labelKey = labelKey;
      this.alias = alias;
      this.iconName = iconName;
    }
  }

  /** Display order of the five variants; amber (default) is always first. */
  public static final Option[] OPTIONS = {
    new Option("amber", "icon_amber", "LauncherAmber", "ic_launcher_amber"),
    new Option("cobalt", "icon_cobalt", "LauncherCobalt", "ic_launcher_cobalt"),
    new Option("sage", "icon_sage", "LauncherSage", "ic_launcher_sage"),
    new Option("titanium", "icon_titanium", "LauncherTitanium", "ic_launcher_titanium"),
    new Option("burgundy", "icon_burgundy", "LauncherBurgundy", "ic_launcher_burgundy"),
  };

  private IconChoice() {}

  /** Returns the option for {@code id}, or null when it is null/unknown. */
  public static Option find(String id) {
    if (id == null) return null;
    for (Option o : OPTIONS) {
      if (o.id.equals(id)) return o;
    }
    return null;
  }

  public static boolean valid(String id) {
    return find(id) != null;
  }

  /** Maps an unknown or missing stored id to the default so the screen always has a selection. */
  public static String normalize(String id) {
    return valid(id) ? id : DEFAULT_ID;
  }

  /** Index in {@link #OPTIONS}, or -1 for null/unknown. */
  public static int indexOf(String id) {
    for (int i = 0; i < OPTIONS.length; i++) {
      if (OPTIONS[i].id.equals(id)) return i;
    }
    return -1;
  }

  public static String aliasFor(String id) {
    Option o = find(id);
    return o == null ? null : o.alias;
  }

  public static String iconNameFor(String id) {
    Option o = find(id);
    return o == null ? null : o.iconName;
  }

  /**
   * Drawable name of the same icon shown inside the app (top-bar logo and icon thumbnails):
   * {@code ic_padfont_icon_<id>} in res/drawable-xxhdpi. Unknown ids fall back to amber, so the
   * in-app logo can never go blank.
   */
  public static String inAppDrawableName(String id) {
    return "ic_padfont_icon_" + normalize(id);
  }

  /**
   * True when the in-app drawable ({@link #inAppDrawableName}) differs from the default one, i.e.
   * the header logo has to be swapped after the user picks another variant.
   */
  public static boolean changesInAppIcon(String currentId, String chosenId) {
    return !normalize(currentId).equals(normalize(chosenId));
  }

  /** Localized display label for {@code id} in the active UI language, or null when unknown. */
  public static String labelFor(String id) {
    Option o = find(id);
    return o == null ? null : Lang.t(o.labelKey);
  }

  /** All five launcher alias simple names, in display order. */
  public static String[] allAliases() {
    String[] out = new String[OPTIONS.length];
    for (int i = 0; i < OPTIONS.length; i++) out[i] = OPTIONS[i].alias;
    return out;
  }

  /**
   * The single alias to enable when {@code chosenId} is picked. An unknown id falls back to the
   * default (amber) so the app never ends up with every launcher alias disabled.
   */
  public static String[] componentsToEnable(String chosenId) {
    Option o = find(normalize(chosenId));
    return new String[] {o.alias};
  }

  /**
   * The other four aliases to disable, in display order. Never contains the chosen alias, so the
   * enable list and this list always partition {@link #allAliases()}.
   */
  public static String[] componentsToDisable(String chosenId) {
    String chosen = normalize(chosenId);
    String[] out = new String[OPTIONS.length - 1];
    int n = 0;
    for (Option o : OPTIONS) {
      if (!o.id.equals(chosen)) out[n++] = o.alias;
    }
    return out;
  }

  /** True when picking {@code chosenId} from {@code currentId} needs a PackageManager toggle. */
  public static boolean needsSwitch(String currentId, String chosenId) {
    return !normalize(currentId).equals(normalize(chosenId));
  }
}
