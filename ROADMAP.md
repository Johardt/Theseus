# Theseus 1.0 Roadmap

This roadmap starts from the `rc/1.0.0` release for Minecraft 26.x on NeoForge.

## Current baseline: `rc/1.0.0`

`rc/1.0.0` is the current implementation baseline. The feature set is frozen
for 1.0.0; remaining work is release hardening and fixes found against this
baseline.

### Compatibility

- [x] Run the compatibility fixture corpus through load, no-op edit, save,
  copy, import, and export round trips.
- [x] Publish the field-by-field compatibility matrix below with the four
  contract statuses.
- [x] Document intentional format and behavior changes.
- [x] Pin task handler, reward handler, editor metadata, and icon registration
  contracts, including the custom editor form limit.

### Pinned 1.0 quest-file contract

The test corpus is in
`neoforge/test/resources/fixtures/compatibility/`. It includes supported legacy
Theseus spellings, a current document containing every built-in type, unknown
fields and types, and pre-rename `heracles:` identifiers. The round-trip test
covers load, a no-op edit/save, copy, import, and JSON export. Equality means
JSON values are retained; whitespace and pretty-print formatting are not part
of the contract.

Statuses mean:

- **Supported**: understood by the 1.0 editor and/or runtime and safe to use.
- **Preserved read-only**: no built-in gameplay behavior is assigned to the
  value; the original JSON subtree remains available through no-op save, copy,
  and import/export. The raw JSON inspector may still expose it for manual use.
- **Intentionally changed**: 1.0 uses a documented replacement or omits the
  value from a transfer operation.
- **Unsupported**: invalid input that blocks import or cannot be loaded as a
  quest document.

| Field or shape | Status | 1.0 contract |
| --- | --- | --- |
| One `.json` file with a JSON object at its root | **Supported** | Quest ID comes from the lowercase filename (`[a-z0-9_.-]+`). Import accepts one quest per file up to 1 MiB. |
| Unknown root fields | **Preserved read-only** | Kept as raw JSON; built-in forms do not interpret them. |
| `display` object | **Supported** | Required by import validation. Unknown children are retained. |
| `display.title` | **Supported** | Non-empty string is the editable 1.0 shape. Legacy `{text: ...}` and `{translate: ...}` components load and import. |
| `display.subtitle` | **Supported** | String or legacy `{text: ...}` / `{translate: ...}` component; absent values project to an empty string. |
| `display.description` | **Supported** | Legacy string and current string array load. An explicit description edit writes an array of lines. |
| `display.icon` as an item ID string | **Supported** | Legacy item shorthand loads as an item icon and stays in its original form until explicitly edited. |
| `display.icon` object with `type: "theseus:item"` and `item` | **Supported** | Current built-in icon shape. |
| Other icon types or icon-specific fields | **Preserved read-only** | Unknown icon JSON is retained and rendered with a fallback unless its addon registers a client renderer. |
| `display.icon_background` | **Supported** | The source value is retained. The built-in picker authors Theseus background resource IDs. |
| `display.icon_size` | **Supported** | Integer from 8 through 64; missing values project to 16. Invalid values block import. |
| `display.groups.<id>.position` | **Supported** | Two-number position array. Other group properties are retained. |
| `dependencies` as a string or string array | **Supported** | String is the legacy single-dependency form; arrays are the current form. |
| `settings.individual_progress`, `hidden`, `repeatable` | **Supported** | All load and save. `hidden` accepts `never`, `locked`, `dependencies_visible`, `in_progress`, and `completed`; runtime effects are listed below. |
| `settings.unlockNotification` / `unlock_notification` | **Supported** | Both spellings load; an explicit edit updates the spelling already in the source. |
| `settings.showDependencyArrow` / `show_dependency_arrow` | **Supported** | Both spellings load; an explicit edit updates the spelling already in the source. |
| `settings.autoClaimRewards` / `auto_claim_rewards` | **Supported** | Both spellings load; an explicit edit updates the spelling already in the source. |
| Unknown `settings` or `display` fields | **Preserved read-only** | Kept unless the author explicitly replaces their containing subtree. |
| Task common fields: `type`, `title`, `icon`, `amount` or `target` | **Supported** | Type-specific rules below apply. Per-task icon overrides use the icon contract above. |
| `theseus:dummy` / `value` | **Supported** | Manual trigger value. |
| `theseus:item` / `item`, `amount`, `components`, `nbt`, `collection`, `manual` | **Supported** | `collection` accepts automatic/manual/consume. Legacy `manual: true/false` maps to manual/consume when `collection` is absent. Item predicates accept IDs, tags, and structured forms. |
| `theseus:check` / `components`, legacy `nbt` | **Supported** | `components` takes precedence when both fields are present. |
| `theseus:advancement` / `advancements`, legacy `advancement` | **Supported** | A string or array is accepted. |
| `theseus:xp` / `amount`, `xpType`, `collectionType`, legacy `collection` | **Supported** | Point/level unit and automatic/manual/consume behavior are read from the raw fields. |
| `theseus:kill_entity` / `entity`, `amount` | **Supported** | Entity IDs and tags are supported. |
| `theseus:item_interaction`, `theseus:item_use` / `item`, `components` | **Supported** | Item ID/tag and component predicate. |
| `theseus:block_interaction` / `block` | **Supported** | Block ID or tag match. |
| `theseus:block_interaction` / `state`, `components` | **Preserved read-only** | The editor retains these fields, but the current event signal carries no block state or components and the task handler does not evaluate them. |
| `theseus:entity_interaction` / `entity` | **Supported** | Entity ID or tag match. |
| `theseus:entity_interaction` / `components` | **Preserved read-only** | The editor retains this field, but the current event signal carries no entity components and the task handler does not evaluate it. |
| `theseus:changed_dimension` / `from`, `to` | **Supported** | Either endpoint may be omitted. |
| `theseus:biome` / `biomes`, legacy `biome` | **Supported** | Accepts an ID, tag, or list. |
| `theseus:location` / `predicate` | **Supported** | Supports dimension, biome, and coordinate bounds. |
| `theseus:recipe` / `recipes`, legacy `recipe` | **Supported** | Accepts a string or array of recipe IDs. |
| `theseus:stat` / `stat`, `target` | **Supported** | Tracks the configured statistic up to its target. |
| `theseus:structure` / `structures` | **Supported** | Accepts structure IDs and tags. |
| `theseus:composite` / `amount`, nested `tasks` | **Supported** | Nested task progress is evaluated recursively by `QuestRuntime`; it has no direct `TaskEngine` handler. |
| Unknown fields on a known task type | **Preserved read-only** | Built-in code ignores fields it does not own; raw fields survive no-op operations. |
| Unknown task type | **Preserved read-only** | Without a server task handler it warns and cannot progress. A registered handler makes it executable; a client descriptor alone never authorizes execution. |
| Third-party task type with a registered server handler | **Supported** | `QuestRuntime.registerTaskHandler` registers execution and the server advertises its ID; a client descriptor only adds metadata. |
| Reward common fields: `type`, `title`, `icon` | **Supported** | Per-reward icon override follows the icon contract above. |
| `theseus:xp` reward / `xptype`, `amount` | **Supported** | Grants points or levels. |
| `theseus:item` reward / `item`, `item.id`, `item.count` | **Supported** | Legacy item ID string and current `{id,count}` object load. |
| `theseus:loottable` / `loot_table` | **Supported** | Loot table must exist when claimed. |
| `theseus:command` / `command` | **Supported** | Runs through the server reward adapter. |
| `theseus:selectable` / `amount`, nested `rewards` | **Supported** | Requires one or more distinct choices, up to `amount`; choices may be built-in non-selectable rewards. |
| Selectable reward nested inside another selectable reward | **Unsupported** | Import/save validation rejects recursive selectable rewards. |
| Unknown fields on a known reward type | **Preserved read-only** | Retained in raw JSON. |
| Unknown reward type | **Preserved read-only** | Without a server reward handler it warns and cannot be claimed. A registered handler makes it executable and the server advertises its type; the raw source remains addon-owned. |
| Third-party reward type with a registered server handler | **Supported** | `RewardEngine.Handler` validates and grants the raw reward source; the client enables claiming only when the server advertises the type. |
| Third-party icon type with a server type ID and client renderer | **Supported** | Server advertisement and editor metadata identify the type; the client renderer handles its JSON source. |
| Pre-rename `heracles:*` task, reward, and icon IDs | **Intentionally changed** | No ID rewrite; these values remain raw and are treated as unknown types. |
| Pre-rename `heracles:` background resource IDs | **Intentionally changed** | Values are retained, but the bundled assets now use `theseus:` and old resource IDs are not aliased. |
| Runtime snapshot fields (`progress`, `unlocked`, `complete`, `claimed`, `claimed_rewards`, `pinned`, `issues`) | **Intentionally changed** | Stripped when opening a client snapshot and from clipboard/copy transfer data. They are not authored quest fields. |
| Sync metadata (`__chapters`, `__editor_types`) | **Intentionally changed** | Stripped from client snapshots and clipboard/copy transfer data. Standalone JSON import retains supplied fields. |
| Duplicate JSON keys, malformed JSON, non-object roots, invalid required shapes, or imports over 1 MiB | **Unsupported** | Import blocks these inputs with diagnostics. |

#### Intentional format and behavior changes

- The mod namespace, command root, asset namespace, and config directory changed
  from `heracles` to `theseus`. The loader reads `config/theseus/quests`; it does
  not move files from `config/heracles/quests`. The progress file changed from
  `data/heracles_progress.json` to `data/theseus_progress.json` and is not
  migrated.
- Built-in type IDs changed from `heracles:*` to `theseus:*`. There is no
  automatic ID rewrite. Pre-rename task, reward, and icon IDs remain raw and
  read-only as unknown types until an author or migration tool changes them.
- New quest creation writes the canonical document shape (`display`,
  `settings`, `tasks`, and `rewards`) from the compact editor request. The
  compact request is not a second on-disk quest format.
- A no-op round trip preserves JSON values and unknown subtrees, but saves may
  rewrite whitespace and indentation as pretty-printed JSON.
- An explicit description edit writes a string array, even when the source was
  the legacy single-string form. An explicit icon edit replaces the whole icon
  value with the selected shape; extension fields inside the previous icon
  value are removed by that edit.
- Explicit title or subtitle edits write strings, flattening a legacy text
  component object.
- Setting edits retain whichever camelCase or snake_case alias already exists.
  If both spellings are present, the canonical camelCase value is read first.
- Copy and paste transfer authored quest configuration. Runtime progress and
  sync envelope metadata are deliberately omitted.
- Unknown task/reward types may be loaded and preserved. Registered handlers
  execute add-on task and reward types; unregistered types remain inert. Unknown
  icon types use the renderer fallback unless a client renderer is registered.
- `settings.individual_progress`, `settings.repeatable`, and
  `settings.autoClaimRewards` are parsed, shown, and saved by the editor, but
  have no runtime effect in the 1.0 server. `settings.hidden`,
  `settings.unlockNotification`, and `settings.showDependencyArrow` do affect
  presentation or notifications.

#### Built-in type and extension contract

| Domain | Built-ins in 1.0 | Execution or rendering path |
| --- | --- | --- |
| Tasks | `theseus:dummy`, `theseus:item`, `theseus:check`, `theseus:advancement`, `theseus:xp`, `theseus:kill_entity`, `theseus:item_interaction`, `theseus:item_use`, `theseus:block_interaction`, `theseus:entity_interaction`, `theseus:changed_dimension`, `theseus:biome`, `theseus:location`, `theseus:recipe`, `theseus:stat`, `theseus:structure`, `theseus:composite` | Editor descriptors match all 17. `TaskEngine` directly handles 16; `QuestRuntime` evaluates `composite` recursively. The fixture and tests cover each direct handler and the composite path. |
| Rewards | `theseus:xp`, `theseus:item`, `theseus:loottable`, `theseus:command`, `theseus:selectable` | All five have editor descriptors and server execution coverage. Add-ons register custom execution with `QuestRuntime.registerRewardHandler` or a standalone `RewardEngine`; registered IDs are advertised and unknown reward JSON is passed to the handler. An editor descriptor alone never makes a reward claimable. |
| Icons | `theseus:item` | Editor metadata, server type advertisement, and client renderer registries contain the same built-in set. A custom icon needs server type registration plus a client renderer; server registration alone does not render it. |

Task and reward handlers can be registered with `QuestRuntime` before the
server starts, or composed into standalone `TaskEngine` and `RewardEngine`
instances. A reward handler's `canClaim` check runs before any reward in a
claim is granted; its `grant` method receives the parsed reward (including its
raw JSON), player, and `QuestWorld`, then returns an optional notification
detail. The server advertises registered task and reward IDs. A third-party
`EditorTypeRegistry.Descriptor` supplies client metadata and availability; it
does not supply a type-specific form factory. The screen has built-in forms for
built-in types and preserves custom configuration for add-on-owned authoring.
The descriptor's `editable` flag does not register server behavior.

Icon extensions register a server identifier with `QuestIconTypes.register`,
a client renderer/default with `QuestIconRegistry.register`, and client editor
metadata with `EditorTypeRegistry.register`. The server registry controls
advertisement; the client registry controls rendering. Unknown extension data
stays in the original JSON until explicitly edited. The executable example and
contract test are in `examples/third-party-addon/` and
`neoforge/test/java/me/johardt/theseus/addonexample/`.

### Reliability and recovery

- Make every multi-file mutation atomic or recoverable from backups.
- Add optimistic concurrency checks so two operators cannot silently overwrite
  each other's changes.
- Keep timestamped backups for destructive editor operations with a documented
  retention policy.
- Exercise malformed JSON, deep nesting, huge strings, and hostile identifiers.
- Verify permission checks for every editor operation on dedicated servers.
- Check disconnect and reconnect behavior during pending mutations.

### Product quality and packaging

- Localization: remove hard-coded editor strings and provide translation keys.
- Accessibility: keyboard traversal, narration labels, contrast, focus cues, and
  reduced visual ambiguity.
- Performance: profile opening, validating, and rendering large catalogs.
- Documentation: authoring guide, import and clipboard behavior, extension
  guide, diagnostics reference, backup and recovery instructions, and known
  limitations.
- Packaging: clean install, upgrade, dedicated-server smoke test, and release
  artifact verification.

### Stable release gate

- No open data-loss or privilege-escalation defects.
- No known crash from a valid quest file.
- No silent normalization in a no-op edit/save round trip.
- Supported built-in types have gameplay and editor coverage.
- Release and dedicated-server checks pass.

## 1.0.0 release

The stable release contains no new feature work beyond fixes found during RC
hardening. It declares:

- the quest JSON compatibility contract is documented;
- unsupported extension data is preserved losslessly;
- authoring mutations are validated, acknowledged, and recoverable;
- built-in task, reward, and settings editing is complete;
- import, clipboard, rich descriptions, custom icons, and large-tree navigation
  are supported;
- task handler registration, editor type metadata, and icon rendering
  registration follow the pinned interfaces below for the 1.x line; custom
  reward execution and custom type-specific editor forms are not 1.0 APIs.

After 1.0, use minor releases for new editor descriptors, presentation
features, and quality-of-life work. Reserve patch releases for compatible bug,
security, localization, and data-preservation fixes.

## Architecture constraints

Keep the quest screen as the composition point, while keeping draft state,
validation, type-specific forms, and network coordination behind narrower
modules. New features should build on these seams instead of expanding a single
screen interface.

### `QuestDraft`

One lossless representation of an editable quest. It owns the source JSON,
typed projections used by forms, field-level patches, dirty comparison,
cloning, and serialization.

Small interface:

- open from raw quest JSON;
- apply a named edit;
- produce a snapshot for save, copy, or import;
- report whether the draft differs from its baseline.

Unknown fields stay in the implementation and survive no-op save, copy, and
transfer. An explicit edit that replaces a containing subtree may replace its
unknown children as described in the compatibility contract.

### `QuestDiagnostics`

One validation module shared by editor preflight, import, server mutation, and
`/theseus validate`. It returns structured diagnostics with severity, stable
code, quest ID, JSON path, user-facing message, and an optional suggested fix.

Registry existence is authoritative on the server. Client registry data is an
autocomplete and early-feedback adapter, not the final authority.

### `EditorTypeRegistry`

A registry of task, reward, and icon editor metadata. A descriptor owns its
kind, type ID, label, availability, editability, executability metadata, and
nested-value policy. It does not currently own a form factory or diagnostics
callback; built-in form widgets and validation remain in their existing UI and
diagnostics modules.

Built-in and third-party descriptors use the same metadata seam. Server type
advertisement remains authoritative. Unknown types use an explicit read-only
descriptor and are preserved without a fake fallback.

### `QuestMutationCoordinator`

The client sends an operation and keeps local state until the server returns a
structured result. The server performs preflight, writes atomically, reloads,
and acknowledges. The same path covers save, delete, import, chapter changes,
dependency changes, and clipboard moves.

### UI boundaries

- Graph view: positions, selection, links, panning, and large-tree navigation.
- Details dock: player-facing quest information.
- Editor dock: widgets bound to a `QuestDraft`.
- Modal host: focus trapping, dismissal policy, and focus restoration.
- Type forms: built-in forms are implemented by the editor; descriptors expose
  type metadata and availability.

These interfaces, rather than internal class count, define the test surface.

## Beyond 1.0

With the 1.0 release baseline established, Theseus can grow beyond a questing
mod and develop into a declarative challenge engine for Minecraft.

Possible directions include:

- mutually exclusive paths that ask players to choose between outcomes;
- composable predicates such as AND, OR, and NOT;
- grades based on time or optional challenges, with additional rewards;
- conditions observable over time;
- first-class repeatable contracts, such as bulk orders with deadlines and
  bonus rewards;
- quests that change world state or unlock dimensions;
- discoverable quests and chapters;
- first-class quest failure that can unlock other paths;
- a broader outcome model that includes more than success and failure;
- further work to make the UI joyful.
