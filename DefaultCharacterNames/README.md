# Default Character and Faction Names

A small utility mod for Starsector. It fills in default names in two places:

* the **new-game screen**
* the **faction setup dialog** (requires LunaLib)

## Requirements

* Starsector 0.98.5a-RC9.
* Optional: [LunaLib](https://github.com/Lukas22041/LunaLib) for settings.

## New-game screen

The **Name** field starts with a default that matches the chosen honorific:

| Honorific | Default name |
| --- | --- |
| Sir | John Starsector |
| Ma'am | Jane Starsector |
| Captain | Jean Starsector |

* The name follows the honorific until you type or generate a name of your
  own.
* If you clear the field, it is filled in again the next time the honorific
  changes.
* With LunaLib, you can change these names. If you leave a name blank, that
  honorific gets an empty default.
* Settings changes don't need a game restart.

## Faction setup dialog (needs LunaLib)

With LunaLib, you can pre-populate the faction dialog with a name (and other
settings) of your choice.

* **Everything in the dialog can still be changed.** The mod only sets what
  the dialog starts with.
* Values that you or another mod have already set are never replaced.

## Settings (LunaLib)

**Default Names**

| Setting | Default | Meaning |
| --- | --- | --- |
| Sir | John Starsector | Default name when the honorific is Sir. Leave blank for no default. |
| Ma'am | Jane Starsector | The same, for Ma'am. |
| Captain | Jean Starsector | The same, for Captain. |

**Faction Setup Defaults**

| Setting | Default | Meaning |
| --- | --- | --- |
| Default Faction Name | off | On: use the Faction Name below. Off: use the game's default choice. |
| Faction Name | `{surname} Syndicate` | Used when Default Faction Name is on. `{surname}` is replaced by the last word of your character's name that is longer than three letters. If no word is that long, the last word is used. |
| Default Ship Prefix | off | On: use the Ship Prefix below. Off: the game's own prefix, ISS. |
| Ship Prefix | ISS | Used when Default Ship Prefix is on. It may be left empty, for no prefix. |
| The | Game Default | Whether "the" goes in front of the faction name. The game's default is no. |
| Is or Are | Game Default | Whether the faction name takes "is" or "are". The game's default is "is". |
| A or An | Game Default | Whether the faction name takes "a" or "an". The game's default depends on the name's first letter. |

## Save compatibility

This mod is safe to add to, and remove from, saves.

## Known issues and limits

* **Another mod that replaces the new-game dialog will conflict.** This mod
  replaces the code that generates the game's new-game dialog plugin. (Further
  screens are not affected.)
* **Text before setup can show the default name.** While you are at an
  uncolonized planet and your faction isn't set up yet, text that uses your
  faction's name can show the default name instead of "Your". If "The" is set
  to "Use 'the'" and Default Faction Name is off, that text reads "the Your".
* The faction's flag can't be given a default.

## Misc

<details>

<summary>AI usage disclaimer</summary>

Some or all of the assets in this mod were generated with AI tools:

* Code and data: Claude Opus 5.5

</details>
