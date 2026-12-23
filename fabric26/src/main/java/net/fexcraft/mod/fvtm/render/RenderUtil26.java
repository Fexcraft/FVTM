package net.fexcraft.mod.fvtm.render;

import com.mojang.blaze3d.vertex.PoseStack;
import net.fexcraft.lib.common.Static;
import net.fexcraft.lib.common.math.V3D;
import net.fexcraft.lib.frl.Polyhedron;
import net.fexcraft.mod.fcl.util.Renderer26;
import net.fexcraft.mod.fvtm.model.*;
import net.fexcraft.mod.fvtm.util.DebugUtils;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderType;
import org.joml.Quaternionf;

import static net.fexcraft.lib.frl.Renderer.RENDERER;
import static net.fexcraft.mod.fcl.util.Renderer26.*;
import static net.fexcraft.mod.fvtm.util.DebugUtils.*;

/**
 * @author Ferdinand Calo' (FEX___96)
 */
public class RenderUtil26 extends RenderUtil {

	public static SubmitNodeCollector noco;

	public static void set(PoseStack pose, SubmitNodeCollector nocoll, RenderType type, int lc){
		Renderer26.stack = pose;
		noco = nocoll;
		Renderer26.type = type;
		Renderer26.light = lc;
	}

	public static void type(RenderType type){
		Renderer26.type = type;
	}

	@Override
	public void render(ModelGroup group, ModelRenderData data){
		if(group.has_pre_prog) for(Program program : group.getPrePrograms()) if(program.order().blended()) program.pre(group, data);
		if(group.visible){
			noco.submitCustomGeometry(Renderer26.stack, Renderer26.type, (last, cons) -> {
				if(group.has_pre_prog) for(Program program : group.getPrePrograms()) if(program.order().not_blended()) program.pre(group, data);
				if(group.visible){
					if(group.offset != null) last.translate((float)group.offset.x, (float)group.offset.y, (float)group.offset.z);
					if(group.rotation.notNull()) last.rotate(new Quaternionf().rotateAxis((float)Static.toRadians(group.rotation.y), AY).rotateAxis((float)Static.toRadians(group.rotation.x), AX).rotateAxis((float)Static.toRadians(group.rotation.z), AZ));
					last.scale((float)group.scale.x, (float)group.scale.y, (float)group.scale.z);
					Renderer26.pose = last;
					Renderer26.cons = cons;
					if(data.light != 0) Renderer26.light = data.light;
					group.render();
					Renderer26.pose = null;
				}
				if(group.has_pst_prog) for(Program program : group.getPstPrograms()) if(program.order().not_blended()) program.post(group, data);
				group.rotation.set(0, 0, 0);
				if(group.offset != null) group.offset.set(0, 0, 0);
			});
		}
		if(group.has_pst_prog) for(Program program : group.getPstPrograms()) if(program.order().blended()) program.post(group, data);
	}

	//TODO add color param
	@Override
	public void render(ModelGroup group){
		int col = Renderer26.color;
		int lig = Renderer26.light;
		noco.submitCustomGeometry(Renderer26.stack, Renderer26.type, (last, cons) -> {
			Renderer26.setColor(col);
			Renderer26.pose = last;
			Renderer26.cons = cons;
			Renderer26.light = lig;
			group.render();
			Renderer26.pose = null;
		});
	}

	@Override
	public void render(Polyhedron poly){
		if(!poly.visible) return;
		int col = Renderer26.color;
		int lig = Renderer26.light;
		noco.submitCustomGeometry(Renderer26.stack, Renderer26.type, (last, cons) -> {
			Renderer26.setColor(col);
			Renderer26.pose = last;
			Renderer26.cons = cons;
			Renderer26.light = lig;
			RENDERER.render(poly);
			Renderer26.pose = null;
		});
	}

	public static void render(Runnable run){
		int col = Renderer26.color;
		int lig = Renderer26.light;
		noco.submitCustomGeometry(Renderer26.stack, Renderer26.type, (last, cons) -> {
			Renderer26.setColor(col);
			Renderer26.pose = last;
			Renderer26.cons = cons;
			Renderer26.light = lig;
			run.run();
			Renderer26.pose = null;
		});
	}

	public static void render(Polyhedron poly, int col){
		if(!poly.visible) return;
		int lig = Renderer26.light;
		noco.submitCustomGeometry(Renderer26.stack, Renderer26.type, (last, cons) -> {
			Renderer26.setColor(col);
			Renderer26.pose = last;
			Renderer26.cons = cons;
			Renderer26.light = lig;
			RENDERER.render(poly);
			Renderer26.pose = null;
			Renderer26.resetColor();
		});
	}

	public static void renderLine(double sx, double sy, double sz, double ex, double ey, double ez){
		int col = Renderer26.color;
		Renderer26.type = FvtmRenderTypes.white();
		int lig = Renderer26.light;
		noco.submitCustomGeometry(Renderer26.stack, Renderer26.type, (last, cons) -> {
			Renderer26.setColor(col);
			Renderer26.pose = last;
			Renderer26.cons = cons;
			Renderer26.light = lig;
			DebugUtils.renderLine2D(sx, sy, sz, ex, ey, ez);
			Renderer26.pose = null;
			Renderer26.resetColor();
		});
	}

	public static void renderSphere(float scale, int col){
		Renderer26.type = FvtmRenderTypes.sphere();
		Renderer26.stack.pushPose();
		Renderer26.stack.scale(scale, scale, scale);
		int lig = Renderer26.light;
		noco.submitCustomGeometry(Renderer26.stack, Renderer26.type, (last, cons) -> {
			Renderer26.setColor(col);
			Renderer26.pose = last;
			Renderer26.cons = cons;
			Renderer26.light = lig;
			RENDERER.render(DebugUtils.SPHERE);
			Renderer26.pose = null;
			Renderer26.resetColor();
		});
		Renderer26.stack.popPose();
	}

	public static void renderPane(float scale, int col){
		Renderer26.type = FvtmRenderTypes.white();
		//float hs = scale * 0.5f;
		RENDERER.push();
		RENDERER.scale(scale, 1, scale);
		//RENDERER.translate(-hs, 0, -hs);
		int lig = Renderer26.light;
		noco.submitCustomGeometry(Renderer26.stack, Renderer26.type, (last, cons) -> {
			RENDERER.color(col);
			Renderer26.pose = last;
			Renderer26.cons = cons;
			Renderer26.light = lig;
			RENDERER.render(PANE);
			Renderer26.pose = null;
			Renderer26.resetColor();
		});
		RENDERER.pop();
	}

	public static void renderBB(V3D pos, float scale, int col){
		RENDERER.translate(pos.x, pos.y, pos.z);
		RENDER_UTIL.renderBB(scale, col);
		RENDERER.translate(-pos.x, -pos.y, -pos.z);
	}

	@Override
	public void renderBB(float scale, int col){
		Renderer26.type = FvtmRenderTypes.white();
		float hs = scale * 0.5f;
		//
		RENDERER.push();
		RENDERER.scale(scale, 1, 1);
		RENDERER.translate(0, -hs, -hs);
		render(LLBB0, col);
		RENDERER.translate(0, 0, scale);
		render(LLBB0, col);
		RENDERER.translate(0, scale, 0);
		render(LLBB0, col);
		RENDERER.translate(0, 0, -scale);
		render(LLBB0, col);
		RENDERER.pop();
		//
		RENDERER.push();
		RENDERER.scale(1, scale, 1);
		RENDERER.translate(-hs, 0, -hs);
		render(LLBB1, col);
		RENDERER.translate(scale, 0, 0);
		render(LLBB1, col);
		RENDERER.translate(0, 0, scale);
		render(LLBB1, col);
		RENDERER.translate(-scale, 0, 0);
		render(LLBB1, col);
		RENDERER.pop();
		//
		RENDERER.push();
		RENDERER.scale(1, 1, scale);
		RENDERER.translate(-hs, -hs, 0);
		render(LLBB2, col);
		RENDERER.translate(scale, 0, 0);
		render(LLBB2, col);
		RENDERER.translate(0, scale, 0);
		render(LLBB2, col);
		RENDERER.translate(-scale, 0, 0);
		render(LLBB2, col);
		RENDERER.pop();
	}

	public static void typeWhite(){
		type(FvtmRenderTypes.white());
	}

}
