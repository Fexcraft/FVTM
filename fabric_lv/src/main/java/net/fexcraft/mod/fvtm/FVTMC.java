package net.fexcraft.mod.fvtm;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientChunkEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.model.loading.v1.ModelLoadingPlugin;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.RenderStateDataKey;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents;
import net.fexcraft.mod.fvtm.entity.RootVehicle;
import net.fexcraft.mod.fvtm.impl.Packets21;
import net.fexcraft.mod.fvtm.model.program.DefaultPrograms;
import net.fexcraft.mod.fvtm.render.*;
import net.fexcraft.mod.fvtm.render.state.LevelRS;
import net.fexcraft.mod.fvtm.render.state.OutlineRS;
import net.fexcraft.mod.fvtm.sys.uni.KeyPress;
import net.fexcraft.mod.fvtm.sys.uni.Passenger;
import net.fexcraft.mod.fvtm.sys.uni.SeatInstance;
import net.fexcraft.mod.fvtm.sys.uni.SystemManager;
import net.fexcraft.mod.fvtm.util.BakingPlugin;
import net.fexcraft.mod.fvtm.util.QV3D;
import net.fexcraft.mod.fvtm.util.Resources21;
import net.fexcraft.mod.uni.EnvInfo;
import net.fexcraft.mod.uni.UniChunk;
import net.fexcraft.mod.uni.UniEntity;
import net.fexcraft.mod.uni.packet.PacketBase;
import net.fexcraft.mod.uni.packet.PacketHandler;
import net.fexcraft.mod.uni.world.EntityW;
import net.fexcraft.mod.uni.world.WrapperHolder;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.core.registries.BuiltInClientRegistries;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderers;
import net.minecraft.client.renderer.entity.EntityRenderers;
import net.minecraft.core.BlockPos;
import net.minecraft.core.WritableRegistry;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

import static net.fexcraft.mod.fvtm.impl.Packets21.*;

/**
 * @author Ferdinand Calo' (FEX___96)
 */
public class FVTMC implements ClientModInitializer {

	public static KeyMapping engine_toggle;
	public static KeyMapping inventory_open;
	public static KeyMapping control;
	public static KeyMapping script_ui;
	public static KeyMapping lights_toggle;
	public static KeyMapping trailer_toggle;
	public static KeyMapping wagon_toggle;
	public static KeyMapping reset;
	public static KeyMapping brake;
	public static KeyMapping pbrake;
	public static KeyMapping arrow_up;
	public static KeyMapping arrow_down;
	public static KeyMapping arrow_left;
	public static KeyMapping arrow_right;
	public static KeyMapping.Category category;
	public static RenderStateDataKey<LevelRS> LEVEL_RS_KEY;
	public static LevelRS LEVEL_RS = new LevelRS();
	public static RenderStateDataKey<OutlineRS> OUTLINE_RS_KEY;
	public static OutlineRS OUTLINE_RS = new OutlineRS();

	@Override
	public void onInitializeClient(){
		EnvInfo.CLIENT = true;
		RenderUtil.RENDER_UTIL = new RenderUtil26();
		FvtmRegistry.CONFIG.addListener(DefaultPrograms::setupSignalTimer);
		ClientLifecycleEvents.CLIENT_STARTED.register(server -> {
			FvtmResources.initModelSystem();
			if(DefaultPrograms.SIGNAL_TIMER[0] == null){
				DefaultPrograms.setupSignalTimer();
			}
		});
		if(Config.MD_VEHICLE){
			BlockEntityRenderers.register((WritableRegistry<BlockEntityRendererProvider<?,?>>)BuiltInClientRegistries.BLOCK_ENTITY_RENDERER, Resources21.CONST_ENTITY, context -> new ConstRenderer());
			BlockEntityRenderers.register((WritableRegistry<BlockEntityRendererProvider<?,?>>)BuiltInClientRegistries.BLOCK_ENTITY_RENDERER, Resources21.FUELFILLER_ENTITY, context -> new FuelFillerRenderer());
			EntityRenderers.register(BuiltInClientRegistries.ENTITY_RENDERER, Resources21.VEHICLE_ENTITY, context -> new RVRenderer(context));
			EntityRenderers.register(BuiltInClientRegistries.ENTITY_RENDERER, Resources21.RAIL_ENTITY, context -> new RVRenderer(context));
		}
		if(Config.MD_BLOCK){
			BlockEntityRenderers.register((WritableRegistry<BlockEntityRendererProvider<?,?>>)BuiltInClientRegistries.BLOCK_ENTITY_RENDERER, Resources21.BASE_ENTITY, context -> new BaseBlockRenderer());
			BlockEntityRenderers.register((WritableRegistry<BlockEntityRendererProvider<?,?>>)BuiltInClientRegistries.BLOCK_ENTITY_RENDERER, Resources21.JACK_ENTITY, context -> new BaseBlockRenderer());
		}
		if(Config.MD_ROAD){
			EntityRenderers.register(BuiltInClientRegistries.ENTITY_RENDERER, Resources21.ROAD_MARKER_ENTITY, context -> new RoadMarkerRenderer(context));
		}
		if(Config.MD_RAIL){
			EntityRenderers.register(BuiltInClientRegistries.ENTITY_RENDERER, Resources21.RAIL_MARKER_ENTITY, context -> new RailMarkerRenderer(context));
		}
		Packets21.PACKET_HANDLERS.add(() -> {
			registerClientPacket(TAG_PACKET_TYPE, HTL);
			registerClientPacket(VEHMOVE_PACKET_TYPE, HVM);
			registerClientPacket(VEHKEYPRESS_PACKET_TYPE, HVK);
			registerClientPacket(VEHKEYSTATE_PACKET_TYPE, HVKS);
			registerClientPacket(SEATUPDATE_PACKET_TYPE, HSU);
			registerClientPacket(SPUPDATE_PACKET_TYPE, HSPU);
			Packets21.INSTANCE.initClient();
		});
		//
		category = KeyMapping.Category.register(Identifier.tryParse("fvtm:controls"));
		KeyMappingHelper.registerKeyMapping(engine_toggle = new KeyMapping("key.fvtm.engine", InputConstants.Type.KEYBOARD, InputConstants.KEY_I, category));
		KeyMappingHelper.registerKeyMapping(inventory_open = new KeyMapping("key.fvtm.vehicle_inventory", InputConstants.Type.KEYBOARD, InputConstants.KEY_R, category));
		KeyMappingHelper.registerKeyMapping(control = new KeyMapping("key.fvtm.vehicle_control", InputConstants.Type.KEYBOARD, InputConstants.KEY_K, category));
		KeyMappingHelper.registerKeyMapping(script_ui = new KeyMapping("key.fvtm.vehicle_scripts", InputConstants.Type.KEYBOARD, InputConstants.KEY_G, category));
		KeyMappingHelper.registerKeyMapping(lights_toggle = new KeyMapping("key.fvtm.vehicle_lights", InputConstants.Type.KEYBOARD, InputConstants.KEY_U, category));
		KeyMappingHelper.registerKeyMapping(trailer_toggle = new KeyMapping("key.fvtm.vehicle_trailer", InputConstants.Type.KEYBOARD, InputConstants.KEY_0, category));
		KeyMappingHelper.registerKeyMapping(wagon_toggle = new KeyMapping("key.fvtm.vehicle_wagon", InputConstants.Type.KEYBOARD, InputConstants.KEY_MINUS, category));
		KeyMappingHelper.registerKeyMapping(arrow_up = new KeyMapping("key.fvtm.arrow_up", InputConstants.Type.KEYBOARD, InputConstants.KEY_UP, category));
		KeyMappingHelper.registerKeyMapping(arrow_down = new KeyMapping("key.fvtm.arrow_down", InputConstants.Type.KEYBOARD, InputConstants.KEY_DOWN, category));
		KeyMappingHelper.registerKeyMapping(arrow_left = new KeyMapping("key.fvtm.arrow_left", InputConstants.Type.KEYBOARD, InputConstants.KEY_LEFT, category));
		KeyMappingHelper.registerKeyMapping(arrow_right = new KeyMapping("key.fvtm.arrow_right", InputConstants.Type.KEYBOARD, InputConstants.KEY_RIGHT, category));
		KeyMappingHelper.registerKeyMapping(reset = new KeyMapping("key.fvtm.reset", InputConstants.Type.KEYBOARD, InputConstants.KEY_SEMICOLON, category));
		KeyMappingHelper.registerKeyMapping(brake = new KeyMapping("key.fvtm.brake", InputConstants.Type.KEYBOARD, InputConstants.KEY_SPACE, category));
		KeyMappingHelper.registerKeyMapping(pbrake = new KeyMapping("key.fvtm.pbrake", InputConstants.Type.KEYBOARD, InputConstants.KEY_O, category));
		if(Config.MD_VEHICLE) ClientTickEvents.END_CLIENT_TICK.register(mc -> handleKeyboardInput(mc));
		//
		/*AttackBlockCallback.EVENT.register((player, world, hand, pos, dir) -> {
			if(hand == InteractionHand.MAIN_HAND && InteractionHandler.handle(KeyPress.MOUSE_MAIN, UniStack.getStack(player.getItemInHand(hand)))){
				return InteractionResult.SUCCESS;
			}
			return InteractionResult.PASS;
		});
		UseBlockCallback.EVENT.register((player, world, hand, res) -> {
			if(hand == InteractionHand.MAIN_HAND && InteractionHandler.handle(KeyPress.MOUSE_RIGHT, UniStack.getStack(player.getItemInHand(hand)))){
				return InteractionResult.SUCCESS;
			}
			return InteractionResult.PASS;
		});
		UseItemCallback.EVENT.register((player, world, hand) -> {
			if(hand == InteractionHand.MAIN_HAND && InteractionHandler.handle(KeyPress.MOUSE_RIGHT, UniStack.getStack(player.getItemInHand(hand)))){
				return InteractionResult.SUCCESS;
			}
			return InteractionResult.PASS;
		});*/
		ClientChunkEvents.CHUNK_LOAD.register((level, chunk) -> {
			SystemManager.onChunkLoad(WrapperHolder.getWorld(level), UniChunk.getChunk(chunk));
		});
		ClientChunkEvents.CHUNK_UNLOAD.register((level, chunk) -> {
			SystemManager.onChunkUnload(WrapperHolder.getWorld(level), UniChunk.getChunk(chunk));
		});
		ClientTickEvents.START_CLIENT_TICK.register(serv -> {
			SystemManager.onClientTick();
		});
		LEVEL_RS_KEY = RenderStateDataKey.create(() -> "fvtm");
		LevelRenderEvents.END_EXTRACTION.register(e -> {
			e.levelState().setData(LEVEL_RS_KEY, LEVEL_RS);
			LEVEL_RS.key = WrapperHolder.getWorld(e.level()).type().side_key();
		});
		LevelRenderEvents.AFTER_BLOCK_OUTLINE_EXTRACTION.register((e, res) -> {
			e.levelState().setData(OUTLINE_RS_KEY, OUTLINE_RS);
			OUTLINE_RS.result = new QV3D(res.getLocation().x, res.getLocation().y, res.getLocation().z);
			OUTLINE_RS.pos = BlockPos.containing(res.getLocation());
		});
		if(Config.MD_DECORATION){
			LevelRenderEvents.COLLECT_SUBMITS.register(DecoRenderer::renderDecos);
		}
		if(Config.MD_SIGN){
			LevelRenderEvents.COLLECT_SUBMITS.register(SignRenderer::renderSigns);
		}
		if(Config.MD_VEHICLE || Config.MD_BLOCK){
			LevelRenderEvents.COLLECT_SUBMITS.register(SepRenderer::renderSeparate);
		}
		if(Config.MD_VEHICLE){
			LevelRenderEvents.COLLECT_SUBMITS.register(VehicleRenderer::renderVehicles);
			HudElementRegistry.attachElementAfter(VanillaHudElements.HOTBAR, VehicleHUD.ID, new VehicleHUD());
		}
		if(Config.MD_WIRE){
			LevelRenderEvents.COLLECT_SUBMITS.register(WireRenderer::renderWires);
		}
		if(Config.MD_RAIL){
			LevelRenderEvents.COLLECT_SUBMITS.register(RailRenderer::renderRails);
			LevelRenderEvents.COLLECT_SUBMITS.register(RailRenderer::renderGrid);
			LevelRenderEvents.COLLECT_SUBMITS.register(RailRenderer::renderRailPreview);
		}
		if(Config.MD_ROAD){
			LevelRenderEvents.COLLECT_SUBMITS.register(RoadRenderer::renderRoadPreview);
		}
		if(Config.MD_BLOCK){
			ModelLoadingPlugin.register(new BakingPlugin());
		}
	}

	public static <T extends CustomPacketPayload> void registerClientPacket(CustomPacketPayload.Type<T> type, PacketHandler ph){
		ClientPlayNetworking.registerGlobalReceiver(type, (packet, context) -> context.client().execute(ph.handleClient((PacketBase)packet, UniEntity.getEntity(context.player()))));
	}

	private static void handleKeyboardInput(Minecraft minecraft){
		if(minecraft.player == null || minecraft.player.getVehicle() instanceof RootVehicle == false) return;
		Passenger pass = UniEntity.getApp(minecraft.player, Passenger.class);
		EntityW player = pass.entity;
		SeatInstance seat = pass.getSeatOn();
		if(seat == null) return;
		boolean state = minecraft.options.keyUp.isDown();
		if(state != seat.root.getKeyPressState(KeyPress.ACCELERATE)){
			seat.onKeyPress(KeyPress.ACCELERATE, player, state);
		}
		state = minecraft.options.keyDown.isDown();
		if(state != seat.root.getKeyPressState(KeyPress.DECELERATE)){
			seat.onKeyPress(KeyPress.DECELERATE, player, state);
		}
		if(minecraft.options.keyLeft.isDown()){
			seat.onKeyPress(KeyPress.TURN_LEFT, player);
		}
		if(minecraft.options.keyRight.isDown()){
			seat.onKeyPress(KeyPress.TURN_RIGHT, player);
		}
		if(arrow_up.isDown()){
			seat.onKeyPress(seat.root.type.isAirVehicle() ? KeyPress.ACCELERATE : KeyPress.GEAR_UP, player);
		}
		if(arrow_down.isDown()){
			seat.onKeyPress(seat.root.type.isAirVehicle() ? KeyPress.DECELERATE : KeyPress.GEAR_DOWN, player);
		}
		if(arrow_left.isDown()){
			seat.onKeyPress(KeyPress.ROLL_LEFT, player);
		}
		if(arrow_right.isDown()){
			seat.onKeyPress(KeyPress.ROLL_RIGHT, player);
		}
		if(pbrake.isDown()){
			seat.onKeyPress(KeyPress.PBRAKE, player);
		}
		state = minecraft.options.keyJump.isDown() || brake.isDown();
		if(state != seat.root.getKeyPressState(KeyPress.BRAKE)){
			seat.onKeyPress(KeyPress.BRAKE, player, state);
		}
		if(engine_toggle.isDown()){
			seat.onKeyPress(KeyPress.ENGINE, player);
		}
		if(minecraft.options.keyShift.isDown()){
			seat.onKeyPress(KeyPress.DISMOUNT, player);
		}
		if(inventory_open.isDown()){
			seat.onKeyPress(KeyPress.INVENTORY, player);
		}
		if(control.isDown()){
			seat.onKeyPress(KeyPress.CONTROL, player);
		}
		if(script_ui.isDown()){
			seat.onKeyPress(KeyPress.SCRIPTS, player);
		}
		if(lights_toggle.isDown()){
			seat.onKeyPress(KeyPress.LIGHTS, player);
		}
		if(trailer_toggle.isDown()){
			seat.onKeyPress(KeyPress.COUPLER_REAR, player);
		}
		if(wagon_toggle.isDown()){
			seat.onKeyPress(KeyPress.COUPLER_FRONT, player);
		}
		if(reset.isDown()){
			seat.onKeyPress(KeyPress.RESET, player);
		}
	}

}
