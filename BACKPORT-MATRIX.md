# API matrix: 26.1.2 to 1.21.1

| 26.1.2 | 1.21.1 |
| --- | --- |
| `Identifier` | `ResourceLocation` |
| `ValueInput` / `ValueOutput` block entity saving | `CompoundTag` with `HolderLookup.Provider` (`util/TagIO`) |
| `Item.Properties.useBlockDescriptionPrefix()` | Block items use the block name by default |
| `appendHoverText(..., TooltipDisplay, Consumer<Component>, ...)` | `appendHoverText(..., List<Component>, ...)` |
| `Player.sendOverlayMessage(c)` | `Player.displayClientMessage(c, true)` |
| `Entity.hurtServer(level, source, amount)` | `Entity.hurt(source, amount)` |
| `EntitySpawnReason` | `MobSpawnType` |
| `neighborChanged(..., Orientation, boolean)` | `neighborChanged(..., BlockPos fromPos, boolean)` |
| `BlockEntity.preRemoveSideEffects` | `Block.onRemove` calling the block entity |
| `useItemOn` returning `InteractionResult` | `useItemOn` returning `ItemInteractionResult` |
| `Item.use` returning `InteractionResult` | `Item.use` returning `InteractionResultHolder<ItemStack>` |
| `CustomRecipe` without size check | `canCraftInDimensions(width, height)` |
| `new RecipeSerializer<>(MapCodec.unit(...), ...)` for custom crafts | `SimpleCraftingRecipeSerializer` |
| `DataComponents.EQUIPPABLE` and equipment assets | `ArmorItem` slot plus the `gadomancyawakened:disguise` component and `HumanoidArmorLayerMixin` |
| `ItemContainerContents.nonEmptyItemCopyStream()` | `ItemContainerContents.nonEmptyStream()` |
| Transfer API `ResourceHandler<ItemResource>`, `Transaction` | `IItemHandler`, `ItemStackHandler`, `SidedInvWrapper` |
| `items/*.json` item definitions | `models/item/*.json` with `overrides` and `ItemProperties` |
| `BlockEntityRenderer<T, S>` with render states and `submit` | `BlockEntityRenderer<T>.render(be, partialTick, pose, buffers, light, overlay)` |
| Special item model for jars | `IClientItemExtensions` with Thaumaturge `JarItemSpecialRenderer` |
| `GuiGraphicsExtractor`, `extractBackground` | `GuiGraphics`, `renderBg` |
| JEI 29 `IRecipeType.create` | JEI 19 `new RecipeType<>(id, class)` |
| Recipe ingredients as plain ids or `#tags` | `{"item": ...}` / `{"tag": ...}` objects |
| Plural or singular datapack folders | Singular (`recipe`, `loot_table`, `tags/item`) |
| Global loot modifiers found by registry | `data/neoforge/loot_modifiers/global_loot_modifiers.json` list |
| Pack `min_format` / `max_format` 101 | `pack_format` 48 |
| Thaumaturge `WandVisHelper.topUpCentivis` / `storedIn` / `capacityOf` | `addRealVis` / `getVis` / `getMaxVis` (centivis in both) |
| Thaumaturge `isConnectable` / `canInputFrom` / `canOutputTo` | `connectsOn` / `receivesOn` / `releasesOn` |
| Thaumaturge `getSuctionAmount` / `getSuctionType` | `pull(face)` returning `EssentiaPull` |
| Thaumaturge `getEssentiaType` / `getEssentiaAmount` / `addEssentia` / `takeEssentia` | `heldAspect` / `heldAmount` / `insert` / `extract` (with a simulate flag), plus `roomFor` |
| Thaumaturge node `capacity()` / `trait()` / `kind()` | `getAspectsBase()` / `getNodeModifier()` / `getNodeType()` |
| Thaumaturge `BlockEntityNode.invalidateRefill()` | Not needed; the refill interval is worked out each tick |
| Thaumaturge golem `setTrailingOwner` | `setFollowingOwner` |
| Thaumaturge `IPlayerKnowledge` research migration | Removed with `LegacyIds` |
