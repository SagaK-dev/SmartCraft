# SmartCraftWarehouse 1.4.1

SmartCraftWarehouse is a search-only crafting and remote-storage plugin for **Spigot 1.21.1** and **Java 21**.

## `/scraft` main GUI

Running `/scraft` opens a client-side inventory GUI containing only these actions:

- **Search items** — accepts Japanese item names and English material IDs through chat input.
- **Favorites** — opens the player's saved favorite items.
- **Storage information** — shows the number of linked chests and a coordinate preview.
- **Add or remove storage** — opens the complete storage-management GUI.
- **Close** — closes the menu.

Search text is cancelled before it reaches normal chat. Search examples include `チェスト`, `エリトラ`, `オークの板材`, and `iron_pickaxe`.

## Storage management GUI

The storage-management screen displays every linked chest as a chest icon with:

- world name
- X, Y, and Z coordinates
- left-click coordinate display
- right-click direct unlink

The bottom-row buttons start normal chest-selection mode:

- **Add storage** — close the GUI, then left-click the chest to link.
- **Remove storage** — close the GUI, then left-click the linked chest to unlink.

After selecting a chest, run `/scraft` again to return to the menu.

The default maximum remains **32 linked chests per player**. Players with `smartcraft.admin` may bypass the limit.

## Crafting and retrieval behavior

- Player inventory is searched before linked storage.
- Linked chest inventories are searched remotely across loaded worlds and dimensions.
- Item-form shulker boxes inside linked chests are searched as one additional storage level.
- Registered shaped and shapeless recipes support recursive intermediate crafting.
- Survival items without a supported recipe are retrieved as real matching items from storage.
- Item metadata is retained for directly retrieved items.
- Crafted or retrieved items are delivered to the player; overflow is dropped at their feet.
- Right-clicking search results toggles favorites.

## Commands

```text
/scraft
/scraft <item> [amount]
/scraft favorites
/scraft favorite <item>
/scraft storage add
/scraft storage remove
/scraft storage list
/scraft storage clear confirm
/scraft reload
```

## Requirements

- Minecraft / Spigot 1.21.1
- Java 21
- No required third-party plugins

## Build

```bash
gradle build
```

The Gradle project uses the official compile-only dependency:

```text
org.spigotmc:spigot-api:1.21.1-R0.1-SNAPSHOT
```
