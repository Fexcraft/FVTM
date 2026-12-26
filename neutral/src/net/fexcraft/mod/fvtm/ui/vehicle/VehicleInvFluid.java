package net.fexcraft.mod.fvtm.ui.vehicle;

import net.fexcraft.app.json.JsonMap;
import net.fexcraft.mod.fvtm.data.inv.FvtmInvFluid;
import net.fexcraft.mod.uni.ui.ContainerInterface;
import net.fexcraft.mod.uni.ui.UIText;
import net.fexcraft.mod.uni.ui.UserInterface;

/**
 * @author Ferdinand Calo' (FEX___96)
 */
public class VehicleInvFluid extends UserInterface {

	private FvtmInvFluid inv;
	private UIText type;
	private UIText stored;

	public VehicleInvFluid(JsonMap map, ContainerInterface con) throws Exception{
		super(map, con);
		inv = ((VehicleInvFluidCon)con).inv;
	}

	@Override
	public void init(){
		texts.get("name").value(((VehicleInvFluidCon)container).name);
		type = texts.get("type");
		stored = texts.get("stored");
	}

	@Override
	public void predraw(float ticks, int mx, int my){
		type.value(inv.tank.amount() == 0 ? "---" : inv.tank.getFluid());
		stored.value(inv.tank.amount() + "/" + inv.tank.capacity() + "mB");
	}

	@Override
	public void drawbackground(float ticks, int mx, int my){
		float percent = inv.tank.amount() / (float)inv.tank.capacity() * 100f;
		if(percent > 0) drawer.draw(gLeft + 38, gTop + 49, 0, 238, (int)percent, 18);
	}

}
