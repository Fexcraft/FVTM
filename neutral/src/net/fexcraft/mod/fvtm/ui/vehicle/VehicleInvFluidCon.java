package net.fexcraft.mod.fvtm.ui.vehicle;

import net.fexcraft.app.json.JsonMap;
import net.fexcraft.lib.common.math.Time;
import net.fexcraft.lib.common.math.V3I;
import net.fexcraft.mod.fvtm.data.inv.FvtmInvFluid;
import net.fexcraft.mod.fvtm.data.part.PartData;
import net.fexcraft.mod.fvtm.function.part.InventoryFunction;
import net.fexcraft.mod.fvtm.sys.uni.FvtmWorld;
import net.fexcraft.mod.fvtm.sys.uni.VehicleInstance;
import net.fexcraft.mod.uni.UniEntity;
import net.fexcraft.mod.uni.inv.StackWrapper;
import net.fexcraft.mod.uni.inv.UniInventory;
import net.fexcraft.mod.uni.tag.TagCW;
import net.fexcraft.mod.uni.ui.ContainerInterface;
import org.apache.commons.lang3.tuple.Pair;

/**
 * @author Ferdinand Calo' (FEX___96)
 */
public class VehicleInvFluidCon extends ContainerInterface {

	protected VehicleInstance vehicle;
	protected FvtmInvFluid inv;
	protected String name;
	protected long date;

	public VehicleInvFluidCon(JsonMap map, UniEntity player, V3I pos){
		super(map, player, pos);
		vehicle = ((FvtmWorld)player.entity.getWorld()).getVehicle(pos.x);
		if(pos.y < vehicle.data.getVehInvKeys().size()){
			inv = (FvtmInvFluid)vehicle.data.getVehInventories().get(pos.y);
			name = vehicle.data.getVehInvKeys().get(pos.y);
		}
		else{
			PartData data = vehicle.data.getPart(name = vehicle.data.getInventories().get(pos.y - vehicle.data.getVehInvKeys().size()));
			inv = (FvtmInvFluid)data.getFunction(InventoryFunction.class, "fvtm:inventory").inventory();
		}
		inventory = UniInventory.create(2).stacksize(1).drop(true);
	}

	@Override
	public void packet(TagCW com, boolean client){
		if(!client) return;
		if(com.getString("cargo").equals("update_tank")){
			inv.tank.load(com.getCompound("state"));
		}
	}

	@Override
	public void update(Object lc){
		if(date + 50 > Time.getDate()) return;
		date = Time.getDate();
		boolean changes = false;
		if(!inventory.empty(0) && inv.tank.amount() > 0){
			if(inventory.get(0).count() > 1) return;
			if(tryFillItem()) changes = true;
		}
		if(!inventory.empty(1) && inv.tank.amount() < inv.tank.capacity()){
			if(inventory.get(1).count() > 1) return;
			if(tryFillTank()) changes = true;
		}
		if(!player.entity.isOnClient() && changes){
			TagCW com = TagCW.create();
			com.set("cargo", "update_tank");
			com.set("state", inv.tank.save());
			SEND_TO_CLIENT.accept(com, player);
		}
	}

	private boolean tryFillItem(){
		StackWrapper stack = inventory.get(0);
		Pair<StackWrapper, Boolean> res = inv.tank.fill(stack, 1000);
		if(res.getRight()){
			inventory.set(0, res.getLeft());
			return true;
		}
		return false;
	}

	private boolean tryFillTank(){
		StackWrapper stack = inventory.get(1);
		Pair<StackWrapper, Boolean> res = inv.tank.drain(stack, 1000);
		if(res.getRight()){
			inventory.set(1, res.getLeft());
			return true;
		}
		return false;
	}

}
