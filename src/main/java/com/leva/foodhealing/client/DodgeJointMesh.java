package com.leva.foodhealing.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.ArrayList;
import java.util.List;
import java.util.WeakHashMap;
import net.minecraft.client.model.geom.ModelPart;
import org.joml.Matrix3f;
import org.joml.Vector3f;

/** Split the baked skin or armor quad at its elbow/knee. Both halves retain the
 * texture, mirroring, dilation, light, overlay and render buffer of the original cube. */
public final class DodgeJointMesh {
    private static final int SEGMENTS = DodgeRig.Joint.SEGMENTS;
    private record Point(float x, float y, float z, float u, float v, int ring) {
        Point cut(Point other, float plane, int ring) {
            float t = (plane - y) / (other.y - y);
            return new Point(x + (other.x - x) * t, plane, z + (other.z - z) * t,
                    u + (other.u - u) * t, v + (other.v - v) * t, ring);
        }
    }
    private record Quad(List<Point> vertices,float nx,float ny,float nz) {}
    private record Baked(float pivot, List<Quad> faces) {}
    private static final WeakHashMap<ModelPart.Cube,Baked> mesh = new WeakHashMap<>();

    public static boolean draw(ModelPart.Cube cube, DodgeRig.Joint joint, PoseStack.Pose pose,
            VertexConsumer buffer, int light, int overlay, float red, float green, float blue, float alpha) {
        if (Math.abs(joint.radians()) < .001f || Math.abs(cube.maxY - cube.minY - 12) > .01f) return false;
        float pivot = joint.pivot() / 16;
        Baked baked = mesh.get(cube);
        if (baked == null || baked.pivot != pivot) {
            baked = new Baked(pivot, bake(cube, joint));
            mesh.put(cube, baked);
        }
        // The original face UVs run continuously across all five cross sections.
        // Move the axis into the bend so the inside surface compresses without folding over.
        float axisZ = joint.axisZ() / 16;
        float[] sin = new float[SEGMENTS+1], cos = new float[SEGMENTS+1];
        Matrix3f[] normals = new Matrix3f[SEGMENTS+1];
        cos[0] = 1;
        normals[0] = pose.normal();
        for (int ring = 1; ring <= SEGMENTS; ring++) {
            float angle = joint.radians() * ring / SEGMENTS;
            sin[ring] = (float)Math.sin(angle);
            cos[ring] = (float)Math.cos(angle);
            normals[ring] = new Matrix3f(pose.normal()).rotateX(angle);
        }
        Vector3f[] corners = {new Vector3f(), new Vector3f(), new Vector3f(), new Vector3f()};
        for (Quad q : baked.faces) {
            for (int i=0; i<4; i++) {
                Point v = q.vertices.get(i);
                Vector3f point = corners[i].set(v.x, v.y, v.z);
                if (v.ring != 0) {
                    float dy = v.y - pivot, dz = v.z - axisZ;
                    point.y = pivot + dy * cos[v.ring] - dz * sin[v.ring];
                    point.z = axisZ + dy * sin[v.ring] + dz * cos[v.ring];
                }
            }
            // At deep flexion a side panel may be concave. Minecraft triangulates QUADS
            // across 0--2; rotate the starting vertex to use the interior diagonal.
            int start = q.nx != 0 && sideArea(corners[0],corners[1],corners[2])
                    * sideArea(corners[0],corners[2],corners[3]) <= 0 ? 1 : 0;
            for (int i=0; i<4; i++) {
                int index = (start+i)%4;
                Point v = q.vertices.get(index);
                Vector3f point = corners[index];
                Matrix3f normal = normals[v.ring];
                buffer.vertex(pose.pose(),point.x,point.y,point.z).color(red,green,blue,alpha)
                        .uv(v.u,v.v).overlayCoords(overlay).uv2(light)
                        .normal(normal,q.nx,q.ny,q.nz).endVertex();
            }
        }
        return true;
    }

    private static float sideArea(Vector3f a, Vector3f b, Vector3f c) {
        return (b.y-a.y)*(c.z-a.z) - (b.z-a.z)*(c.y-a.y);
    }

    private static List<Quad> bake(ModelPart.Cube cube,DodgeRig.Joint joint) {
        var reader=new Reader(joint);
        cube.compile(new PoseStack().last(),reader,0,0,1,1,1,1);
        return List.copyOf(reader.faces);
    }
    private static final class Reader implements VertexConsumer {
        private final DodgeRig.Joint joint;
        private final List<Quad> faces=new ArrayList<>();
        private final List<Point> quad=new ArrayList<>(4);
        private float x,y,z,u,v,nx,ny,nz;
        Reader(DodgeRig.Joint joint){this.joint=joint;}
        @Override public VertexConsumer vertex(double x,double y,double z){this.x=(float)x;this.y=(float)y;this.z=(float)z;return this;}
        @Override public VertexConsumer uv(float u,float v){this.u=u;this.v=v;return this;}
        @Override public VertexConsumer normal(float x,float y,float z){nx=x;ny=y;nz=z;return this;}
        @Override public VertexConsumer color(int r,int g,int b,int a){return this;}
        @Override public VertexConsumer overlayCoords(int u,int v){return this;}
        @Override public VertexConsumer uv2(int u,int v){return this;}
        @Override public void defaultColor(int r,int g,int b,int a){}
        @Override public void unsetDefaultColor(){}
        @Override public void endVertex(){
            quad.add(new Point(x,y,z,u,v,y > joint.pivot()/16 ? SEGMENTS : 0));
            if (quad.size() == 4) {
                split(quad, 0);
                quad.clear();
            }
        }

        // Vanilla cube faces are axis-aligned. Peel off the strip above each ring,
        // preserving the original winding and interpolating only on the original edges.
        private void split(List<Point> polygon, int ring) {
            if (ring > SEGMENTS) {
                faces.add(new Quad(List.copyOf(polygon),nx,ny,nz));
                return;
            }
            float plane = joint.ringHeight(ring) / 16;
            boolean above = false, below = false;
            for (Point p : polygon) {
                above |= p.y < plane;
                below |= p.y > plane;
            }
            if (!below) {
                faces.add(new Quad(List.copyOf(polygon),nx,ny,nz));
            } else if (!above) {
                split(polygon, ring+1);
            } else {
                var top = new ArrayList<Point>(4);
                var bottom = new ArrayList<Point>(4);
                for (int i=0; i<4; i++) {
                    Point a=polygon.get(i), b=polygon.get((i+1)%4);
                    if (a.y <= plane) top.add(a);
                    if (a.y >= plane) bottom.add(a);
                    if ((a.y < plane && b.y > plane) || (a.y > plane && b.y < plane)) {
                        Point cut = a.cut(b,plane,ring);
                        top.add(cut);
                        bottom.add(cut);
                    }
                }
                faces.add(new Quad(List.copyOf(top),nx,ny,nz));
                split(bottom, ring+1);
            }
        }
    }
}
