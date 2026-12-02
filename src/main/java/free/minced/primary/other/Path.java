package free.minced.primary.other;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.AirBlock;
import net.minecraft.world.phys.Vec3;

public class Path {
    public Vec3 start;
    public Vec3 end;
    public List<Vec3> path = new ArrayList<>();

    public Path(Vec3 from, Vec3 to) {
        this.start = from;
        this.end = to;
    }

    public Vec3 getStart() {
        return start;
    }

    public Vec3 getEnd() {
        return end;
    }

    public List<Vec3> getPath() {
        return path;
    }

    public void calculatePath(float step, boolean enabled) {
        for (float i = 0; i < start.distanceTo(end); i += step) {
            float x = (float) (start.x + i * (end.x - start.x) / start.distanceTo(end));
            float y = enabled ? (float) (start.y + i * (end.y - start.y) / start.distanceTo(end)) : (float) start.y;
            float z = (float) (start.z + i * (end.z - start.z) / start.distanceTo(end));

            if (Minecraft.getInstance().level.getBlockState(new BlockPos((int) x, (int) y, (int) z)).getBlock() instanceof AirBlock) {
                path.add(new Vec3(x, y, z));
            } else {
                path.add(new Vec3(x, y + 1, z));
            }
        }
    }


}
