package dev.lilac.fabric;

import dev.lilac.core.*;
import java.util.OptionalInt;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents;
import net.minecraft.block.*;
import net.minecraft.block.enums.*;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.*;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.*;
import net.minecraft.entity.decoration.DisplayEntity;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.passive.AnimalEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.projectile.ProjectileEntity;
import net.minecraft.state.property.Properties;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.*;
import net.minecraft.util.shape.*;
import net.minecraft.world.BlockView;
import org.lwjgl.glfw.GLFW;

/** Real voxel outlines and entity boxes; all world reads and buffers stay on the render thread. */
public final class LilacOverlays {
    private static ClientConfig config;
    private static boolean hitboxes=true,keyDown;
    private static final VertexConsumerProvider.Immediate BUFFERS=VertexConsumerProvider.immediate(new BufferBuilder(4096));
    static void register(ClientConfig c){
        config=c;
        WorldRenderEvents.BEFORE_BLOCK_OUTLINE.register((ctx,hit)->!config.hud(HudModule.BLOCK_OVERLAY).enabled);
        WorldRenderEvents.AFTER_TRANSLUCENT.register(ctx->{
            var client=MinecraftClient.getInstance();if(client.world==null||client.player==null||ctx.matrixStack()==null)return;
            HudSettings s=config.hud(HudModule.BLOCK_OVERLAY);
            if(!s.enabled || !(client.crosshairTarget instanceof BlockHitResult hit) || hit.getType()!=HitResult.Type.BLOCK)return;
            if(s.option(HudOption.BLOCK_RESTRICTED)&&(!(client.getCameraEntity() instanceof PlayerEntity)||client.options.hudHidden||client.player.isSpectator()&&client.world.getBlockState(hit.getBlockPos()).createScreenHandlerFactory(client.world,hit.getBlockPos())==null))return;
            BlockState state=client.world.getBlockState(hit.getBlockPos());if(state.isAir()||state.isOf(Blocks.WATER)||state.isOf(Blocks.LAVA))return;
            ShapeContext shapeContext=client.getCameraEntity()==null?ShapeContext.absent():ShapeContext.of(client.getCameraEntity());
            VoxelShape shape=shape(state,client.world,hit.getBlockPos(),shapeContext,s.value(ModuleValue.BLOCK_SHAPE));if(shape.isEmpty())return;
            var matrices=ctx.matrixStack();var camera=ctx.camera().getPos();var pos=hit.getBlockPos();
            matrices.push();matrices.translate(pos.getX()-camera.x,pos.getY()-camera.y,pos.getZ()-camera.z);
            try{
                if(s.option(HudOption.BLOCK_FILL)){
                    VertexConsumer fill=BUFFERS.getBuffer(OverlayLayers.fillLayer(s.option(HudOption.BLOCK_THROUGH)));
                    for(Box box:shape.getBoundingBoxes())for(Direction face:Direction.values()){
                        if(s.option(HudOption.BLOCK_SIDE)&&face!=hit.getSide())continue;
                        boolean side=s.option(HudOption.BLOCK_SIDE_COLOR)&&face==hit.getSide();int rgb=s.value(side?ModuleValue.BLOCK_FACE_COLOR:ModuleValue.BLOCK_FILL_COLOR),alpha=s.value(side?ModuleValue.BLOCK_FACE_ALPHA:ModuleValue.BLOCK_FILL_ALPHA);
                        face(matrices,fill,box.expand(.001),face,alpha<<24|rgb);
                    }
                }
                if(s.option(HudOption.BLOCK_OUTLINE)){
                    var lines=BUFFERS.getBuffer(OverlayLayers.lines(s.value(ModuleValue.BLOCK_LINE_WIDTH),s.option(HudOption.BLOCK_THROUGH),s.value(ModuleValue.BLOCK_LINE_MODE)==1));
                    int rgb=s.value(ModuleValue.BLOCK_LINE_ALPHA)<<24|s.value(ModuleValue.BLOCK_LINE_COLOR);drawShape(matrices,lines,shape,rgb);
                }
            }finally{BUFFERS.draw();matrices.pop();}
        });
        WorldRenderEvents.AFTER_ENTITIES.register(ctx->{
            var client=MinecraftClient.getInstance();if(!hitboxActive()||client.world==null||client.player==null||ctx.matrixStack()==null)return;
            HudSettings s=config.hud(HudModule.HITBOX);var matrices=ctx.matrixStack();var camera=ctx.camera().getPos();var lines=BUFFERS.getBuffer(OverlayLayers.lines(20,false,false));
            try{
                for(Entity entity:client.world.getEntities()){
                    if(entity==client.getCameraEntity()&&client.options.getPerspective().isFirstPerson() || entity.isInvisible() || !entity.shouldRender(camera.x,camera.y,camera.z))continue;
                    OptionalInt color=entityColor(entity,s);if(color.isEmpty())continue;
                    Box box=entity.getBoundingBox();if(ctx.frustum()!=null&&!ctx.frustum().isVisible(box))continue;
                    double dx=MathHelper.lerp(ctx.tickDelta(),entity.prevX,entity.getX())-entity.getX()-camera.x,dy=MathHelper.lerp(ctx.tickDelta(),entity.prevY,entity.getY())-entity.getY()-camera.y,dz=MathHelper.lerp(ctx.tickDelta(),entity.prevZ,entity.getZ())-entity.getZ()-camera.z;
                    matrices.push();matrices.translate(dx,dy,dz);drawBox(matrices,lines,box,color.getAsInt());
                    if(s.option(HudOption.HITBOX_EYES)){double y=box.minY+entity.getEyeHeight(entity.getPose());drawBox(matrices,lines,new Box(box.minX,y,box.minZ,box.maxX,y,box.maxZ),s.value(ModuleValue.HITBOX_EYE_ALPHA)<<24|s.value(ModuleValue.HITBOX_EYE_COLOR));}
                    matrices.pop();
                }
            }finally{BUFFERS.draw();}
        });
    }
    static void tick(MinecraftClient c){
        if(config==null)return;int key=config.hud(HudModule.HITBOX).value(ModuleValue.HITBOX_KEY);boolean down=key>=0&&GLFW.glfwGetKey(c.getWindow().getHandle(),key)==GLFW.GLFW_PRESS;
        if(down&&!keyDown&&c.currentScreen==null&&c.isWindowFocused()&&config.hud(HudModule.HITBOX).enabled)hitboxes=!hitboxes;keyDown=down;
    }
    public static boolean hitboxActive(){return config!=null&&hitboxes&&config.hud(HudModule.HITBOX).enabled;}
    static OptionalInt entityColor(Entity entity,HudSettings s){
        return classColor(entity.getClass(),s);
    }
    static OptionalInt classColor(Class<? extends Entity> type,HudSettings s){
        HudOption option;ModuleValue color,alpha;
        if(DisplayEntity.class.isAssignableFrom(type)||MarkerEntity.class.isAssignableFrom(type))return OptionalInt.empty();
        if(ProjectileEntity.class.isAssignableFrom(type)){option=HudOption.HITBOX_PROJECTILES;color=ModuleValue.HITBOX_PROJECTILE_COLOR;alpha=ModuleValue.HITBOX_PROJECTILE_ALPHA;}
        else if(ItemEntity.class.isAssignableFrom(type)){option=HudOption.HITBOX_ITEMS;color=ModuleValue.HITBOX_ITEM_COLOR;alpha=ModuleValue.HITBOX_ITEM_ALPHA;}
        else if(AnimalEntity.class.isAssignableFrom(type)){option=HudOption.HITBOX_ANIMALS;color=ModuleValue.HITBOX_ANIMAL_COLOR;alpha=ModuleValue.HITBOX_ANIMAL_ALPHA;}
        else if(MobEntity.class.isAssignableFrom(type)){option=HudOption.HITBOX_MONSTERS;color=ModuleValue.HITBOX_MONSTER_COLOR;alpha=ModuleValue.HITBOX_MONSTER_ALPHA;}
        else if(PlayerEntity.class.isAssignableFrom(type)){option=HudOption.HITBOX_PLAYERS;color=ModuleValue.HITBOX_PLAYER_COLOR;alpha=ModuleValue.HITBOX_PLAYER_ALPHA;}
        else {option=HudOption.HITBOX_OTHER;color=ModuleValue.HITBOX_OTHER_COLOR;alpha=ModuleValue.HITBOX_OTHER_ALPHA;}
        return s.option(option)?OptionalInt.of(s.value(alpha)<<24|s.value(color)):OptionalInt.empty();
    }
    /** Bounds only, extended bounds, or union of actual partner shapes (doors/beds/chests/pistons). */
    static VoxelShape shape(BlockState state,BlockView world,BlockPos pos,ShapeContext context,int mode){
        VoxelShape original=state.getOutlineShape(world,pos,context);if(original.isEmpty())return original;
        if(mode==0)return VoxelShapes.cuboid(original.getBoundingBox());
        Direction partner=null;double amount=1;
        if(state.contains(Properties.BED_PART)){partner=state.get(Properties.HORIZONTAL_FACING);if(state.get(Properties.BED_PART)==BedPart.HEAD)partner=partner.getOpposite();}
        else if(state.contains(Properties.DOUBLE_BLOCK_HALF))partner=state.get(Properties.DOUBLE_BLOCK_HALF)==DoubleBlockHalf.LOWER?Direction.UP:Direction.DOWN;
        else if(state.contains(Properties.CHEST_TYPE)&&state.get(Properties.CHEST_TYPE)!=ChestType.SINGLE)partner=ChestBlock.getFacing(state);
        else if(state.contains(Properties.EXTENDED)&&state.get(Properties.EXTENDED)){partner=state.get(Properties.FACING);amount=1.25;}
        else if(state.getBlock() instanceof PistonHeadBlock){partner=state.get(Properties.FACING).getOpposite();amount=.75;}
        if(mode==1){Box box=original.getBoundingBox();if(partner!=null)box=box.stretch(partner.getOffsetX()*amount,partner.getOffsetY()*amount,partner.getOffsetZ()*amount);return VoxelShapes.cuboid(box);}
        if(partner==null)return original;
        BlockPos other=pos.offset(partner);VoxelShape next=world.getBlockState(other).getOutlineShape(world,other,context).offset(partner.getOffsetX(),partner.getOffsetY(),partner.getOffsetZ());
        return VoxelShapes.union(original,next);
    }
    private static void drawBox(MatrixStack matrices,VertexConsumer lines,Box box,int rgb){WorldRenderer.drawBox(matrices,lines,box,(rgb>>16&255)/255f,(rgb>>8&255)/255f,(rgb&255)/255f,(rgb>>>24)/255f);}
    private static void drawShape(MatrixStack m,VertexConsumer lines,VoxelShape shape,int rgb){shape.forEachEdge((x,y,z,X,Y,Z)->{
        double length=Math.sqrt((X-x)*(X-x)+(Y-y)*(Y-y)+(Z-z)*(Z-z));if(length==0)return;
        float nx=(float)((X-x)/length),ny=(float)((Y-y)/length),nz=(float)((Z-z)/length);var pose=m.peek();
        lines.vertex(pose.getPositionMatrix(),(float)x,(float)y,(float)z).color(rgb>>16&255,rgb>>8&255,rgb&255,rgb>>>24).normal(pose.getNormalMatrix(),nx,ny,nz).next();
        lines.vertex(pose.getPositionMatrix(),(float)X,(float)Y,(float)Z).color(rgb>>16&255,rgb>>8&255,rgb&255,rgb>>>24).normal(pose.getNormalMatrix(),nx,ny,nz).next();
    });}
    private static void vertex(MatrixStack m,VertexConsumer v,double x,double y,double z,int color){v.vertex(m.peek().getPositionMatrix(),(float)x,(float)y,(float)z).color(color>>16&255,color>>8&255,color&255,color>>>24).next();}
    private static void face(MatrixStack m,VertexConsumer v,Box b,Direction face,int color){
        double x=b.minX,y=b.minY,z=b.minZ,X=b.maxX,Y=b.maxY,Z=b.maxZ;
        switch(face){
            case DOWN:vertex(m,v,x,y,z,color);vertex(m,v,X,y,z,color);vertex(m,v,X,y,Z,color);vertex(m,v,x,y,Z,color);break;
            case UP:vertex(m,v,x,Y,z,color);vertex(m,v,x,Y,Z,color);vertex(m,v,X,Y,Z,color);vertex(m,v,X,Y,z,color);break;
            case NORTH:vertex(m,v,x,y,z,color);vertex(m,v,x,Y,z,color);vertex(m,v,X,Y,z,color);vertex(m,v,X,y,z,color);break;
            case SOUTH:vertex(m,v,x,y,Z,color);vertex(m,v,X,y,Z,color);vertex(m,v,X,Y,Z,color);vertex(m,v,x,Y,Z,color);break;
            case WEST:vertex(m,v,x,y,z,color);vertex(m,v,x,y,Z,color);vertex(m,v,x,Y,Z,color);vertex(m,v,x,Y,z,color);break;
            case EAST:vertex(m,v,X,y,z,color);vertex(m,v,X,Y,z,color);vertex(m,v,X,Y,Z,color);vertex(m,v,X,y,Z,color);break;
        }
    }
}

