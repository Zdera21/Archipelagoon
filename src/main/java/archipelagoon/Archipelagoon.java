package archipelagoon;

import archipelagoon.ap.APContext;
import archipelagoon.ap.mapping.LocationState;
import archipelagoon.ap.mapping.items.Goods;
import archipelagoon.ap.mapping.locations.Additions;
import archipelagoon.ap.mapping.locations.GoodsLocations;
import archipelagoon.config.ArchipelagoConfigEntry;
import archipelagoon.config.GoldMultiplierConfigEntry;
import archipelagoon.config.ItemIndexConfigEntry;
import archipelagoon.config.XpMultiplierConfigEntry;
import archipelagoon.data.APInventoryEntry;
import archipelagoon.data.APShopExtension;
import archipelagoon.data.SlotData;
import archipelagoon.data.enums.ChestType;
import archipelagoon.data.enums.Submaps;
import archipelagoon.icons.APIconUiType;
import archipelagoon.interfaces.LloydInterface;
import archipelagoon.interfaces.LloydNotLoaded;
import archipelagoon.randomizer.AdditionManager;
import archipelagoon.randomizer.MagicManager;
import archipelagoon.randomizer.ShopManager;
import archipelagoon.randomizer.StoryFlagManager;
import legend.core.AddRegistryEvent;
import legend.core.GameEngine;
import legend.core.tags.BoolTag;
import legend.core.tags.IntTag;
import legend.core.tags.ListTag;
import legend.core.tags.LongTag;
import legend.core.tags.MapTag;
import legend.core.tags.StringTag;
import legend.core.tags.Tag;
import legend.core.lang.I18nText;
import legend.game.Scus94491BpeSegment_800b;
import legend.game.characters.LevelUpSource;
import legend.game.combat.BattleTransitionMode;
import legend.game.combat.deff.RegisterDeffsEvent;
import legend.game.combat.effects.TransformationMode;
import legend.game.combat.ui.GatherBattleActionsEvent;
import legend.game.inventory.Good;
import legend.game.inventory.GoodsRegistryEvent;
import legend.game.inventory.GoodsSource;
import legend.game.inventory.Item;
import legend.game.inventory.ItemRegistryEvent;
import legend.game.inventory.screens.GatherShopExtensionsEvent;
import legend.game.inventory.screens.ShopScreen;
import legend.game.modding.coremod.CoreEngineStateTypes;
import legend.game.modding.coremod.config.QuickTextMode;
import legend.game.modding.events.RenderEvent;
import legend.game.modding.events.battle.BattleEndedEvent;
import legend.game.modding.events.battle.EnemyRewardsEvent;
import legend.game.modding.events.characters.AdditionUnlockEvent;
import legend.game.modding.events.characters.CloneCharacterEvent;
import legend.game.modding.events.characters.PostAdditionLevelUpEvent;
import legend.game.modding.events.characters.PostCharacterDragoonLevelUpEvent;
import legend.game.modding.events.characters.PostCharacterLevelUpEvent;
import legend.game.modding.events.engine.EngineStateChangeEvent;
import legend.game.modding.events.gamestate.GameLoadedEvent;
import legend.game.modding.events.gamestate.NewGameEvent;
import legend.game.modding.events.gamestate.PartyFlagsChangeEvent;
import legend.game.modding.events.gamestate.PrimaryPartyChangeEvent;
import legend.game.modding.events.inventory.GiveEquipmentEvent;
import legend.game.modding.events.inventory.GiveGoodsEvent;
import legend.game.modding.events.inventory.GiveItemEvent;
import legend.game.modding.events.inventory.ScriptFlags1ChangedEvent;
import legend.game.modding.events.inventory.ScriptFlags2ChangedEvent;
import legend.game.modding.events.inventory.ShopBuyEvent;
import legend.game.modding.events.inventory.ShopContentsEvent;
import legend.game.modding.events.inventory.TakeGoodsEvent;
import legend.game.modding.events.scripting.ReadGlobalFlagsEvent;
import legend.game.modding.events.submap.SubmapWarpEvent;
import legend.game.saves.ConfigCategory;
import legend.game.saves.ConfigCollection;
import legend.game.saves.ConfigDefaultPresetsEvent;
import legend.game.saves.ConfigEntry;
import legend.game.saves.ConfigPreset;
import legend.game.saves.ConfigPresetEntry;
import legend.game.saves.ConfigRegistryEvent;
import legend.game.saves.ConfigStorageLocation;
import legend.game.saves.ReadSaveDataEvent;
import legend.game.saves.WriteSaveDataEvent;
import legend.game.saves.StringConfigEntry;
import legend.game.scripting.ScriptLifecycleEvent;
import legend.lodmod.LodBattleActions;
import legend.lodmod.LodEncounters;
import legend.lodmod.LodGoods;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.legendofdragoon.modloader.Mod;
import org.legendofdragoon.modloader.events.EventListener;
import org.legendofdragoon.modloader.events.Priority;
import org.legendofdragoon.modloader.registries.Registrar;
import org.legendofdragoon.modloader.registries.RegistryDelegate;
import org.legendofdragoon.modloader.registries.RegistryId;

import java.lang.reflect.InvocationTargetException;
import java.net.URISyntaxException;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.CompletableFuture;

import static legend.core.GameEngine.EVENTS;
import static legend.core.GameEngine.MODS;
import static legend.game.SItem.buildUiRenderable;
import static legend.game.Scus94491BpeSegment_8005.submapCut_80052c30;
import static legend.game.Scus94491BpeSegment_8006.battleState_8006e398;
import static legend.game.modding.coremod.CoreMod.AUTO_TEXT_CONFIG;
import static legend.game.modding.coremod.CoreMod.AUTO_TEXT_DELAY_CONFIG;
import static legend.game.modding.coremod.CoreMod.BATTLE_TRANSITION_MODE_CONFIG;
import static legend.game.modding.coremod.CoreMod.INVENTORY_SIZE_CONFIG;
import static legend.game.modding.coremod.CoreMod.QUICK_TEXT_CONFIG;
import static legend.game.modding.coremod.CoreMod.SAVE_ANYWHERE_CONFIG;
import static legend.game.modding.coremod.CoreMod.SECONDARY_CHARACTER_XP_MULTIPLIER_CONFIG;
import static legend.game.modding.coremod.CoreMod.TRANSFORMATION_MODE_CONFIG;
import static legend.game.modding.coremod.CoreMod.UNLOCK_PARTY_CONFIG;
import static legend.game.scripting.ScriptLifecycleEvent.Lifecycle.PRE_SCRIPT_VM_TICK;
import static legend.lodmod.LodConfig.EXTENDED_DRAGOON_ACTIONS;
import static legend.lodmod.LodConfig.ITEM_STACK_SIZE;

@Mod(id = Archipelagoon.MOD_ID, version = "^3.0.0")
public class Archipelagoon {
  public static final String MOD_ID = "archipelagoon";
  private static final Registrar<ConfigEntry<?>, ConfigRegistryEvent> CONFIG_REGISTRAR = new Registrar<>(GameEngine.REGISTRIES.config, MOD_ID);
  public static final RegistryDelegate<ArchipelagoConfigEntry> ARCHIPELAGO_CONFIG = CONFIG_REGISTRAR.register("archipelago_config", ArchipelagoConfigEntry::new);
  public static final RegistryDelegate<StringConfigEntry> ADDRESS_CONFIG = CONFIG_REGISTRAR.register("address", () -> new StringConfigEntry("archipelago.gg:12345", 1, ConfigStorageLocation.CAMPAIGN, ConfigCategory.OTHER));
  public static final RegistryDelegate<StringConfigEntry> SLOT_NAME_CONFIG = CONFIG_REGISTRAR.register("slot_name", () -> new StringConfigEntry("", 1, ConfigStorageLocation.CAMPAIGN, ConfigCategory.OTHER));
  public static final RegistryDelegate<StringConfigEntry> PASSWORD_CONFIG = CONFIG_REGISTRAR.register("password", () -> new StringConfigEntry("", 1, ConfigStorageLocation.CAMPAIGN, ConfigCategory.OTHER));
  public static final RegistryDelegate<XpMultiplierConfigEntry> XP_MULTIPLIER_CONFIG = CONFIG_REGISTRAR.register("xp_multiplier", XpMultiplierConfigEntry::new);
  public static final RegistryDelegate<GoldMultiplierConfigEntry> GOLD_MULTIPLIER_CONFIG = CONFIG_REGISTRAR.register("gold_multiplier", GoldMultiplierConfigEntry::new);
  public static final RegistryDelegate<ItemIndexConfigEntry> LAST_ITEM_INDEX = CONFIG_REGISTRAR.register("last_item_index", () -> new ItemIndexConfigEntry(0));
  private static final Registrar<Item, ItemRegistryEvent> ITEM_REGISTRAR = new Registrar<>(GameEngine.REGISTRIES.items, MOD_ID);
  private static final Logger LOGGER = LogManager.getFormatterLogger(Archipelagoon.class);
  private LloydInterface lloydInterface = new LloydNotLoaded();

  public Archipelagoon() {
    EVENTS.register(this);
  }

  private static ConfigPreset getArchipelagoonDefaultPreset() {
    final ConfigCollection config = new ConfigCollection();
    config.setConfig(BATTLE_TRANSITION_MODE_CONFIG.get(), BattleTransitionMode.INSTANT);
    config.setConfig(TRANSFORMATION_MODE_CONFIG.get(), TransformationMode.SHORT);
    config.setConfig(AUTO_TEXT_CONFIG.get(), true);
    config.setConfig(AUTO_TEXT_DELAY_CONFIG.get(), 0.0f);
    config.setConfig(QUICK_TEXT_CONFIG.get(), QuickTextMode.INSTANT);
    config.setConfig(UNLOCK_PARTY_CONFIG.get(), true);
    config.setConfig(SAVE_ANYWHERE_CONFIG.get(), true);
    config.setConfig(SECONDARY_CHARACTER_XP_MULTIPLIER_CONFIG.get(), 1.0f);
    config.setConfig(INVENTORY_SIZE_CONFIG.get(), 108);
    config.setConfig(ITEM_STACK_SIZE.get(), 32);
    config.setConfig(EXTENDED_DRAGOON_ACTIONS.get(), true);

    return new ConfigPreset(new I18nText(MOD_ID + ".config_presets.default"), config);
  }

  @EventListener
  public void presetEvent(final ConfigDefaultPresetsEvent event) {
    final ConfigPreset defaultPreset = getArchipelagoonDefaultPreset();

    event.presetEntries.add(new ConfigPresetEntry(null, defaultPreset.name, CompletableFuture.completedFuture(defaultPreset), false));
  }

  @EventListener
  public void registerItems(final ItemRegistryEvent event) {
    APItems.register(event);
  }

  @EventListener
  public void registerGoods(final GoodsRegistryEvent event) {
    APGoods.register(event);
  }

  @EventListener
  public void registerDeffs(final RegisterDeffsEvent event) {
    APDeffs.register(event);
  }

  @EventListener
  public void gameConfig(final ConfigRegistryEvent event) {
    CONFIG_REGISTRAR.registryEvent(event);
  }

  @EventListener
  public void gameStateChangeListener(final EngineStateChangeEvent event) {
    final APContext ctx = APContext.getContext();
    if(event.engineState.type.getRegistryId() == CoreEngineStateTypes.TITLE.getId()) {
      ctx.disconnect();
    }
  }

  @EventListener(priority = Priority.LOWEST)
  public void newGameEventListener(final NewGameEvent event) {
    final APContext ctx = APContext.getContext();
    ctx.initGame(event.gameState);
    // causes error on new game, still works though?
    submapCut_80052c30 = 10; // warp to seles
  }

  @EventListener
  public void gatherShopExtensions(final GatherShopExtensionsEvent event) {
    event.addExtension(new APShopExtension(), 999);
  }

  @EventListener(priority = Priority.LOWEST)
  public void gameLoaded(final GameLoadedEvent event) {
    final APContext ctx = APContext.getContext();

    if(ctx.isConnected()) {
      ctx.initAdditions(event.gameState);
      ctx.initMagic(event.gameState);
    }

    try {
      ctx.reconnect();
    } catch(final URISyntaxException e) {
      // Will only happen if the player submits a malformed URL
      LOGGER.error("User error - malformed URL", e);
      //TODO should probably display a message or something
    }
  }

  @EventListener
  public void writeSaveDataListener(final WriteSaveDataEvent event) {
    final APContext ctx = APContext.getContext();
    final MapTag mapTag = new MapTag();
    final ListTag locationStatesTag = new ListTag();

    ctx.getLocationStates().forEach(ls -> {
      final MapTag lsTag = new MapTag();
      lsTag.set("itemID", new LongTag(ls.getItemID()));
      lsTag.set("locationID", new LongTag(ls.getLocationID()));
      lsTag.set("playerID", new IntTag(ls.getPlayerID()));
      lsTag.set("flags", new IntTag(ls.getFlags()));
      lsTag.set("applied", new BoolTag(ls.isApplied()));
      lsTag.set("playerName", new StringTag(ls.getPlayerName()));
      lsTag.set("itemName", new StringTag(ls.getItemName()));
      locationStatesTag.add(lsTag);
    });

    mapTag.set("location_states", locationStatesTag);
    event.add(new RegistryId(MOD_ID, "save_data"), mapTag);
  }

  @EventListener
  public void readSaveDataListener(final ReadSaveDataEvent event) {
    final Tag tag = event.get(new RegistryId(MOD_ID, "save_data"));
    if(tag == null) {
      return;
    }

    final MapTag saveData = tag.asMap();

    final List<LocationState> locationStateList = new ArrayList<>();
    final ListTag locationStatesTag = saveData.get("location_states").asList();
    locationStatesTag.forEach(locationStateTag -> {
      final MapTag lsTag = locationStateTag.asMap();
      final LocationState locationState = new LocationState(
        lsTag.get("locationID").asLong().get(),
        lsTag.get("itemID").asLong().get(),
        lsTag.get("playerID").asInt().get(),
        lsTag.get("flags").asInt().get(),
        lsTag.get("applied").asBool().get(),
        lsTag.get("playerName").asString().get(),
        lsTag.get("itemName").asString().get()
      );
      locationStateList.add(locationState);
    });

    final APContext ctx = APContext.getContext();
    ctx.setLocationStates(locationStateList);
    ctx.setLocationsInitialized();
  }

  @EventListener
  public void additionUnlock(final AdditionUnlockEvent event) {
    final APContext ctx = APContext.getContext();

    if(!Additions.getStaticMap().containsKey(event.addition.getRegistryId())) {
      return;
    }

    final long apId = Additions.getAPLocationId(event.addition.getRegistryId());

    final LocationState locationState = ctx.getLocationStates().stream().filter(ls -> ls.getLocationID() == apId).findFirst().orElse(null);

    event.cancel();

    if(locationState == null) {
      return;
    }

    if(locationState.isApplied()) {
      return;
    }

    ctx.applyLocationState(locationState.getLocationID());
    ctx.checkLocation(locationState.getLocationID());
  }

  @EventListener
  public void shopContents(final ShopContentsEvent event) {
    final APContext ctx = APContext.getContext();
    final SlotData slotData = ctx.getSlotData();
    if(slotData.enableShopsanity == 0) {
      return;
    }

    final List<ShopScreen.ShopEntry<?>> adjustedContents = new ArrayList<>();

    adjustedContents.addAll(ShopManager.getInstance().getRepeatConsumables());
    adjustedContents.addAll(ShopManager.getInstance().getShopItems(event.shop));

    event.contents.clear();
    event.contents.addAll((Collection)adjustedContents);
  }

  @EventListener
  public void shopBuy(final ShopBuyEvent event) {
    if(!(event.item instanceof final APInventoryEntry entry)) {
      return;
    }

    final APContext ctx = APContext.getContext();
    final LocationState locationState = ctx.getLocationStates().stream().filter(ls -> ls.getLocationID() == entry.locationId).findFirst().orElse(null);
    if(locationState == null) {
      return;
    }

    ctx.applyLocationState(locationState.getLocationID());
    ctx.checkLocation(entry.locationId);
  }

  @EventListener
  public void giveGood(final GiveGoodsEvent event) {
    final APContext ctx = APContext.getContext();
    if(!ctx.isConnected()) {
      return;
    }

    final Set<Long> receivedIds = Set.copyOf(ctx.getReceivedItemIDs());
    final List<Good> allowedGoods = new ArrayList<>();

    switch(event.source) {
      case GoodsSource.INITIALIZATION:
        // unsure if needed
        // allowedGoods.addAll(this.handleExternalGoods(event.givenGoods, receivedIds));
        break;
      case GoodsSource.DEBUGGER:
      case GoodsSource.EXTERNAL:
        allowedGoods.addAll(event.givenGoods);
        break;
      case GoodsSource.GAMEPLAY:
        // given from story
        allowedGoods.addAll(this.handleGameplayGoods(event.givenGoods, receivedIds));
        break;
      default:
        break;
    }

    if(allowedGoods.isEmpty()) {
      event.cancel();
    } else {
      event.givenGoods.clear();
      event.givenGoods.addAll(allowedGoods);
    }
  }

  private Collection<? extends Good> handleGameplayGoods(final List<Good> givenGoods, final Set<Long> receivedIds) {
    final List<Good> allowedGoods = new ArrayList<>();

    for(final Good good : givenGoods) {
      final RegistryId id = good.getRegistryId();
      final Long apId;
      if(Objects.equals(id, LodGoods.LAW_MAKER.getId())) {
        apId = Goods.getAPItemIdFromRegistryId(APGoods.LAW_MAKING_LICENSE.getId());
      } else if(Objects.equals(id, LodGoods.LAW_OUTPUT.getId())) {
        apId = Goods.getAPItemIdFromRegistryId(APGoods.LAW_LAUNCHING_LICENSE.getId());
      } else {
        // if not law maker or law output, we check a location
        //        apId = Goods.getAPItemIdFromRegistryId(id);
        final APContext ctx = APContext.getContext();
        ctx.checkLocation(GoodsLocations.getAPLocationId(id));
        // no good to add here
        apId = null;
      }

      if(apId == null) {
        continue;
      }

      if(receivedIds.contains(apId)) {
        allowedGoods.add(good);
      }
    }

    return allowedGoods;
  }

  @EventListener
  public void takeGood(final TakeGoodsEvent event) {
    final List<Good> allowedGoods = new ArrayList<>();

    for(final Good good : event.takenGoods) {
      if(Objects.equals(good.getRegistryId(), LodGoods.LAW_MAKER.getId())) {
        allowedGoods.add(good);
      }

      if(Objects.equals(good.getRegistryId(), LodGoods.LAW_OUTPUT.getId())) {
        allowedGoods.add(good);
      }
    }

    if(allowedGoods.isEmpty()) {
      event.cancel();
    } else {
      event.takenGoods.clear();
      event.takenGoods.addAll(allowedGoods);
    }
  }

  @EventListener
  public void additionLevelUpListener(final PostAdditionLevelUpEvent event) {
    AdditionManager.getInstance().checkAdditionLevelLocation(event.additionId, event.additionInfo.level, event.charData);
  }

  @EventListener
  public void characterLevelUp(final PostCharacterLevelUpEvent event) {
    if(event.source != LevelUpSource.GAMEPLAY) {
      return;
    }

    AdditionManager.getInstance().checkUnlock(event.character);
  }

  @EventListener
  public void dragoonLevelUp(final PostCharacterDragoonLevelUpEvent event) {
    MagicManager.getInstance().checkUnlock(event.character);
  }

  @EventListener
  public void battleEnded(final BattleEndedEvent event) {
    final APContext ctx = APContext.getContext();
    final ArrayList<RegistryId> heroCompEncounters = new ArrayList<>(List.of(
      LodEncounters.ENCOUNTER_GORGAGA.getId(),
      LodEncounters.ENCOUNTER_SERFIUS.getId(),
      LodEncounters.ENCOUNTER_DANTON.getId(),
      LodEncounters.ENCOUNTER_ATLOW.getId(),
      LodEncounters.ENCOUNTER_LLOYD.getId()
    ));

    final RegistryId encounterId = event.encounter.getRegistryId();
    if(battleState_8006e398.hasAlivePlayers() || heroCompEncounters.contains(encounterId)) {
      ctx.handleEncounter(encounterId);
      return;
    }

    if(ctx.getSlotData().deathLink == 1) {
      ctx.sendDeathlink();
    }
  }

  @EventListener
  public void gatherBattleActionsListener(final GatherBattleActionsEvent event) {
    if(Scus94491BpeSegment_800b.encounter.getRegistryId() != LodEncounters.ENCOUNTER_LLOYD.getId()) {
      return;
    }

    event.disabledActions.add(LodBattleActions.TRANSFORM.get());
  }

  @EventListener
  public void enemyRewards(final EnemyRewardsEvent event) {
    event.xp *= GameEngine.CONFIG.getConfig(XP_MULTIPLIER_CONFIG.get());
    event.gold *= GameEngine.CONFIG.getConfig(GOLD_MULTIPLIER_CONFIG.get());
  }

  @EventListener
  public void onRender(final RenderEvent event) {

    if(APIconUiType._ICONS.obj == null) {
      APIconUiType._ICONS.obj = buildUiRenderable(APIconUiType._ICONS, "AP icons");
      APIconUiType._ICONS.obj.persistent = true;
    }

    final APContext ctx = APContext.getContext();
    ctx.renderMessage();
  }

  @EventListener
  public void submapWarpListener(final SubmapWarpEvent event) {
    StoryFlagManager.submapWarpListener(event);
  }

  @EventListener
  public void scriptLifecycleListener(final ScriptLifecycleEvent event) {
    if(event.getLifecycle() != PRE_SCRIPT_VM_TICK) {
      return;
    }

    final APContext ctx = APContext.getContext();
    ctx.storeObjectIndex(event.scriptIndex);
  }

  @EventListener
  public void readScriptFlags(final ReadGlobalFlagsEvent event) {
    StoryFlagManager.readScriptFlags(event);
  }

  @EventListener
  public void cloneCharacterListener(final CloneCharacterEvent event) {
    event.cancel();
  }

/* Example of giving the player an ice trap item impersonating healing breeze
  @EventListener
  public void onLoad(final GameLoadedEvent event) {
    event.gameState.items_2e9.give(APItems.ICE_TRAP.get().impersonate(LodItems.HEALING_BREEZE.get()));
  }
*/

  @EventListener
  public void giveItemListener(final GiveItemEvent event) {
    final APContext ctx = APContext.getContext();
    ctx.handleChest(ChestType.ITEM);
  }

  @EventListener
  public void giveEquipmentListener(final GiveEquipmentEvent event) {
    final APContext ctx = APContext.getContext();
    ctx.handleChest(ChestType.EQUIPMENT);
  }

  @EventListener
  public void partyFlagChangedListener(final PartyFlagsChangeEvent event) {
    event.partyFlags = event.gameState.charData_32c.get(event.characterIndex).partyFlags_04;
  }

  @EventListener
  public void primaryPartyChangeListener(final PrimaryPartyChangeEvent event) {
    try {
      switch(StoryFlagManager.getCurrentSubmap()) {
        case Submaps.VALLEY_OF_CORRUPTED_GRAVITY_POST_VIRAGE:
        case Submaps.HOME_OF_GIGANTO_GEHRICH_ROOM:
        case Submaps.HOME_OF_GIGANTO_BELOW_THRONE:
          break;
        default:
          event.characterIndex = event.gameState.charIds_88.getInt(event.activePartySlot);
          break;
      }
    } catch(final Exception e) {
      event.characterIndex = -1;
    }
  }

  @EventListener
  public void addRegistry(final AddRegistryEvent event) {
    if(MODS.isLoaded("lloyd_mod")) {
      try {
        final Class<?> cls = Class.forName("archipelagoon.interfaces.LloydLoaded");
        this.lloydInterface = (LloydInterface)cls.getConstructor().newInstance();
      } catch(final ClassNotFoundException | InvocationTargetException | InstantiationException | IllegalAccessException | NoSuchMethodException e) {
        throw new RuntimeException(e);
      }
    }
    this.lloydInterface.registerEvents();
  }

  /**
   * this listener handles locations that can't be hit b/c of already owning the good.
   *
   */
  @EventListener
  public void scriptFlags1ChangedListener(final ScriptFlags1ChangedEvent event) {
    StoryFlagManager.handleScriptFlagsChanged(event);
  }

  /**
   * this listener handles locations that can't be hit b/c of already owning the good.
   *
   */
  @EventListener
  public void scriptFlags2ChangedListener(final ScriptFlags2ChangedEvent event) {
    StoryFlagManager.handleScriptFlagsChanged(event);
  }
}
