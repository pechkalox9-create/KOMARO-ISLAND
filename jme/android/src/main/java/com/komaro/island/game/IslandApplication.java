package com.komaro.island.game;

import com.jme3.app.SimpleApplication;
import com.jme3.light.AmbientLight;
import com.jme3.light.DirectionalLight;
import com.jme3.material.Material;
import com.jme3.math.ColorRGBA;
import com.jme3.math.FastMath;
import com.jme3.math.Vector3f;
import com.jme3.scene.Geometry;
import com.jme3.scene.Mesh;
import com.jme3.scene.Node;
import com.jme3.scene.VertexBuffer;
import com.jme3.scene.shape.Box;
import com.jme3.scene.shape.Cylinder;
import com.jme3.scene.shape.Sphere;
import com.jme3.util.BufferUtils;
import java.nio.FloatBuffer;
import java.nio.IntBuffer;
import java.util.Random;

public final class IslandApplication extends SimpleApplication {
    private volatile float moveX, moveY, yaw, pitch=-0.12f;
    private float playerX, playerZ;
    private final Vector3f walk = new Vector3f();
    private Material groundMat, waterMat, leafMat, trunkMat, stoneMat;
    private Node vegetation;

    public void setMove(float x,float y) { moveX=x; moveY=y; }
    public void rotateView(float dx,float dy) {
        yaw -= dx*.0045f;
        pitch = FastMath.clamp(pitch-dy*.0035f,-1.15f,.45f);
    }

    @Override public void simpleInitApp() {
        setDisplayFps(false); setDisplayStatView(false);
        viewPort.setBackgroundColor(new ColorRGBA(.48f,.68f,.82f,1));
        flyCam.setEnabled(false);
        cam.setFrustumPerspective(72f,(float)cam.getWidth()/cam.getHeight(),.1f,1800f);
        groundMat=mat(new ColorRGBA(.30f,.39f,.23f,1));
        waterMat=mat(new ColorRGBA(.035f,.19f,.25f,1));
        leafMat=mat(new ColorRGBA(.12f,.29f,.13f,1));
        trunkMat=mat(new ColorRGBA(.29f,.19f,.10f,1));
        stoneMat=mat(new ColorRGBA(.37f,.39f,.38f,1));
        Geometry ground=new Geometry("island-terrain",makeTerrain(128,420f));
        ground.setMaterial(groundMat); rootNode.attachChild(ground);
        Geometry sea=new Geometry("ocean",new Box(1200f,.7f,1200f));
        sea.setMaterial(waterMat); sea.setLocalTranslation(0,-8f,0); rootNode.attachChild(sea);
        AmbientLight ambient=new AmbientLight(); ambient.setColor(new ColorRGBA(.72f,.72f,.78f,1)); rootNode.addLight(ambient);
        DirectionalLight sun=new DirectionalLight(); sun.setDirection(new Vector3f(-.5f,-1f,-.35f).normalizeLocal());
        sun.setColor(new ColorRGBA(1f,.94f,.82f,1)); rootNode.addLight(sun);
        vegetation=new Node("island-vegetation"); rootNode.attachChild(vegetation);
        populateIsland();
        updateCamera();
    }

    private Material mat(ColorRGBA color) {
        Material m=new Material(assetManager,"Common/MatDefs/Light/Lighting.j3md");
        m.setBoolean("UseMaterialColors",true);
        m.setColor("Diffuse",color); m.setColor("Ambient",color.mult(.7f));
        m.setColor("Specular",ColorRGBA.White.mult(.12f)); m.setFloat("Shininess",8f);
        return m;
    }

    private Mesh makeTerrain(int n,float radius) {
        int side=n+1, count=side*side;
        float[] pos=new float[count*3], normals=new float[count*3], uv=new float[count*2];
        int[] idx=new int[n*n*6];
        for(int z=0;z<=n;z++) for(int x=0;x<=n;x++) {
            float wx=(x/(float)n*2f-1f)*radius, wz=(z/(float)n*2f-1f)*radius;
            float r=FastMath.sqrt(wx*wx+wz*wz)/radius;
            float edge=FastMath.clamp((1f-r)*3.2f,0f,1f);
            float noise=FastMath.sin(wx*.035f)*2.1f+FastMath.cos(wz*.027f)*1.8f+FastMath.sin((wx+wz)*.018f)*2.4f;
            float h=-8f+FastMath.sqr(edge)*(16f+noise);
            int k=(z*side+x)*3;
            pos[k]=wx; pos[k+1]=h; pos[k+2]=wz;
            normals[k]=-wx*.0008f; normals[k+1]=1f; normals[k+2]=-wz*.0008f;
            int t=(z*side+x)*2; uv[t]=x/(float)n*12f; uv[t+1]=z/(float)n*12f;
        }
        int p=0;
        for(int z=0;z<n;z++) for(int x=0;x<n;x++) {
            int a=z*side+x,b=a+1,c=a+side,d=c+1;
            idx[p++]=a;idx[p++]=c;idx[p++]=b;
            idx[p++]=b;idx[p++]=c;idx[p++]=d;
        }
        Mesh mesh=new Mesh(); mesh.setMode(Mesh.Mode.Triangles);
        mesh.setBuffer(VertexBuffer.Type.Position,3,BufferUtils.createFloatBuffer(pos));
        mesh.setBuffer(VertexBuffer.Type.Normal,3,BufferUtils.createFloatBuffer(normals));
        mesh.setBuffer(VertexBuffer.Type.TexCoord,2,BufferUtils.createFloatBuffer(uv));
        mesh.setBuffer(VertexBuffer.Type.Index,3,BufferUtils.createIntBuffer(idx));
        mesh.updateBound(); mesh.setStatic();
        return mesh;
    }

    private void populateIsland() {
        Random random=new Random(917331);
        Cylinder trunkShape=new Cylinder(6,8,.55f,5f,true);
        Sphere rockShape=new Sphere(8,8,2.4f);
        for(int i=0;i<210;i++) {
            float x=(random.nextFloat()*2f-1f)*380f,z=(random.nextFloat()*2f-1f)*380f;
            float r=FastMath.sqrt(x*x+z*z);
            if(r>360f) continue;
            float y=terrainHeight(x,z);
            if(i%5==0) {
                Geometry rock=new Geometry("stone-"+i,rockShape);
                rock.setMaterial(stoneMat); rock.setLocalTranslation(x,y+1.1f,z);
                rock.setLocalScale(.6f+random.nextFloat()*1.5f,.5f+random.nextFloat(),.6f+random.nextFloat()*1.5f);
                vegetation.attachChild(rock);
            } else {
                Node tree=new Node("tree-"+i);
                Geometry trunk=new Geometry("trunk",trunkShape); trunk.setMaterial(trunkMat); trunk.setLocalTranslation(0,2.5f,0);
                Geometry crown=new Geometry("crown",new com.jme3.scene.shape.Sphere(7,7,3.8f));
                crown.setMaterial(leafMat); crown.setLocalTranslation(0,7f,0); crown.setLocalScale(.9f,1.35f,.9f);
                tree.attachChild(trunk); tree.attachChild(crown);
                tree.setLocalTranslation(x,y,z); tree.setLocalScale(.8f+random.nextFloat()*.8f);
                vegetation.attachChild(tree);
            }
        }
    }

    private float terrainHeight(float x,float z) {
        float r=FastMath.sqrt(x*x+z*z)/420f;
        float edge=FastMath.clamp((1f-r)*3.2f,0f,1f);
        float noise=FastMath.sin(x*.035f)*2.1f+FastMath.cos(z*.027f)*1.8f+FastMath.sin((x+z)*.018f)*2.4f;
        return -8f+FastMath.sqr(edge)*(16f+noise);
    }

    private void updateCamera() {
        Vector3f direction=new Vector3f(FastMath.sin(yaw)*FastMath.cos(pitch),FastMath.sin(pitch),-FastMath.cos(yaw)*FastMath.cos(pitch));
        cam.setLocation(new Vector3f(playerX,terrainHeight(playerX,playerZ)+2.0f,playerZ));
        cam.lookAtDirection(direction,Vector3f.UNIT_Y);
    }

    @Override public void simpleUpdate(float tpf) {
        float speed=19f*tpf;
        float forward=-moveY, strafe=moveX;
        float sin=FastMath.sin(yaw), cos=FastMath.cos(yaw);
        playerX += (strafe*cos-forward*sin)*speed;
        playerZ += (strafe*sin+forward*cos)*speed;
        float max=390f, r=FastMath.sqrt(playerX*playerX+playerZ*playerZ);
        if(r>max){playerX=playerX/r*max;playerZ=playerZ/r*max;}
        updateCamera();
    }
}
