package com.komaro.island.game;

import com.jme3.app.SimpleApplication;
import com.jme3.light.AmbientLight;
import com.jme3.light.DirectionalLight;
import com.jme3.material.Material;
import com.jme3.math.ColorRGBA;
import com.jme3.math.FastMath;
import com.jme3.math.Vector3f;
import com.jme3.renderer.queue.RenderQueue.ShadowMode;
import com.jme3.scene.Geometry;
import com.jme3.scene.Mesh;
import com.jme3.scene.Node;
import com.jme3.scene.VertexBuffer;
import com.jme3.scene.shape.Box;
import com.jme3.scene.shape.Cylinder;
import com.jme3.scene.shape.Sphere;
import com.jme3.texture.Image;
import com.jme3.texture.Texture;
import com.jme3.texture.Texture2D;
import java.nio.ByteBuffer;
import com.jme3.shadow.DirectionalLightShadowRenderer;
import com.jme3.shadow.EdgeFilteringMode;
import com.jme3.util.BufferUtils;
import java.util.Random;

public final class IslandApplication extends SimpleApplication {
    public static final float MAP_SIZE=2300f;
    private static final float HALF_MAP=MAP_SIZE*.5f;
    private volatile float moveX,moveY,yaw,pitch=-.12f;
    private volatile boolean paused;
    private float playerX,playerZ;
    private Material groundMat,waterMat,leafMat,trunkMat,stoneMat,ironMat,sulfurMat,copperMat,caveMat,grassMat;
    private Node vegetation;
    private DirectionalLight sun;
    private final java.util.ArrayList<Geometry> animatedCrowns=new java.util.ArrayList<>();
    private float worldClock;

    public void setMove(float x,float y){moveX=x;moveY=y;}
    public void setPaused(boolean value){paused=value;setMove(0,0);}
    public float getPlayerX(){return playerX;}
    public float getPlayerZ(){return playerZ;}
    public void setPlayerPosition(float x,float z){
        playerX=FastMath.clamp(x,-HALF_MAP+20,HALF_MAP-20);
        playerZ=FastMath.clamp(z,-HALF_MAP+20,HALF_MAP-20);
        if(cam!=null)updateCamera();
    }
    public void rotateView(float dx,float dy){
        yaw+=dx*.0045f;pitch=FastMath.clamp(pitch-dy*.0035f,-1.15f,.45f);
    }

    @Override public void simpleInitApp(){
        setDisplayFps(false);setDisplayStatView(false);
        viewPort.setBackgroundColor(new ColorRGBA(.49f,.65f,.70f,1));
        flyCam.setEnabled(false);cam.setFrustumPerspective(72f,(float)cam.getWidth()/cam.getHeight(),.1f,3400f);
        groundMat=mat(ColorRGBA.White,.05f);
        groundMat.setTexture("DiffuseMap",createGroundTexture());
        waterMat=mat(new ColorRGBA(.025f,.14f,.19f,1),.28f);
        leafMat=mat(new ColorRGBA(.095f,.22f,.105f,1),.02f);
        trunkMat=mat(new ColorRGBA(.25f,.16f,.095f,1),.01f);
        stoneMat=mat(new ColorRGBA(.34f,.35f,.33f,1),.04f);
        ironMat=mat(new ColorRGBA(.36f,.38f,.40f,1),.18f);
        sulfurMat=mat(new ColorRGBA(.69f,.57f,.19f,1),.05f);
        copperMat=mat(new ColorRGBA(.55f,.29f,.16f,1),.08f);
        caveMat=mat(new ColorRGBA(.018f,.022f,.02f,1),0);
        grassMat=new Material(assetManager,"Common/MatDefs/Misc/Unshaded.j3md");
        grassMat.setColor("Color",new ColorRGBA(.22f,.34f,.13f,1));

        Geometry terrain=new Geometry("2300x2300-island-terrain",makeTerrain(288));
        terrain.setMaterial(groundMat);terrain.setShadowMode(ShadowMode.Receive);rootNode.attachChild(terrain);
        Geometry sea=new Geometry("ocean",new Box(2700f,.9f,2700f));
        sea.setMaterial(waterMat);sea.setLocalTranslation(0,-12.5f,0);rootNode.attachChild(sea);

        AmbientLight ambient=new AmbientLight();ambient.setColor(new ColorRGBA(.55f,.59f,.63f,1));rootNode.addLight(ambient);
        sun=new DirectionalLight();sun.setDirection(new Vector3f(-.48f,-1f,-.34f).normalizeLocal());
        sun.setColor(new ColorRGBA(1f,.94f,.82f,1));rootNode.addLight(sun);
        DirectionalLightShadowRenderer shadows=new DirectionalLightShadowRenderer(assetManager,1024,3);
        shadows.setLight(sun);shadows.setShadowIntensity(.48f);shadows.setEdgeFilteringMode(EdgeFilteringMode.PCF4);
        viewPort.addProcessor(shadows);
        rootNode.setShadowMode(ShadowMode.CastAndReceive);

        vegetation=new Node("island-biomes");rootNode.attachChild(vegetation);
        populateIsland();
        addSettlement();
        Geometry grass=new Geometry("coastal-grass",makeGrass(2200));
        grass.setMaterial(grassMat);grass.setQueueBucket(com.jme3.renderer.queue.RenderQueue.Bucket.Opaque);
        vegetation.attachChild(grass);
        updateCamera();
    }

    private Material mat(ColorRGBA color,float shine){
        Material m=new Material(assetManager,"Common/MatDefs/Light/Lighting.j3md");
        m.setBoolean("UseMaterialColors",true);m.setColor("Diffuse",color);
        m.setColor("Ambient",color.mult(.72f));m.setColor("Specular",ColorRGBA.White.mult(shine));m.setFloat("Shininess",12f);
        return m;
    }

    private Texture2D createGroundTexture(){
        int size=256;ByteBuffer pixels=ByteBuffer.allocateDirect(size*size*4);Random random=new Random(71023);
        int[] noise=new int[size*size];for(int i=0;i<noise.length;i++)noise[i]=random.nextInt(31)-15;
        for(int y=0;y<size;y++)for(int x=0;x<size;x++){
            float broad=FastMath.sin(x*.075f)*7f+FastMath.cos(y*.061f)*6f+FastMath.sin((x+y)*.031f)*5f;
            int n=(int)(noise[y*size+x]+broad);
            int red=clampColor(48+n/2),green=clampColor(68+n),blue=clampColor(37+n/3);
            if(n< -13){red=clampColor(red+12);green=clampColor(green-10);blue=clampColor(blue-7);}
            pixels.put((byte)red).put((byte)green).put((byte)blue).put((byte)255);
        }
        pixels.flip();Image image=new Image(Image.Format.RGBA8,size,size,pixels);
        Texture2D texture=new Texture2D(image);texture.setWrap(Texture.WrapMode.Repeat);
        texture.setMinFilter(Texture.MinFilter.Trilinear);texture.setMagFilter(Texture.MagFilter.Bilinear);
        return texture;
    }
    private int clampColor(int value){return Math.max(0,Math.min(255,value));}

    private Mesh makeTerrain(int n){
        int side=n+1,count=side*side;float[] pos=new float[count*3],normals=new float[count*3],uv=new float[count*2];
        int[] idx=new int[n*n*6];
        for(int z=0;z<=n;z++)for(int x=0;x<=n;x++){
            float wx=(x/(float)n*2f-1f)*HALF_MAP,wz=(z/(float)n*2f-1f)*HALF_MAP;
            float h=terrainHeight(wx,wz);int k=(z*side+x)*3;
            pos[k]=wx;pos[k+1]=h;pos[k+2]=wz;
            float hx=terrainHeight(wx+2,wz)-terrainHeight(wx-2,wz);
            float hz=terrainHeight(wx,wz+2)-terrainHeight(wx,wz-2);
            Vector3f normal=new Vector3f(-hx,4f,-hz).normalizeLocal();
            normals[k]=normal.x;normals[k+1]=normal.y;normals[k+2]=normal.z;
            int t=(z*side+x)*2;uv[t]=x/(float)n*72f;uv[t+1]=z/(float)n*72f;
        }
        int p=0;for(int z=0;z<n;z++)for(int x=0;x<n;x++){
            int a=z*side+x,b=a+1,c=a+side,d=c+1;
            idx[p++]=a;idx[p++]=c;idx[p++]=b;idx[p++]=b;idx[p++]=c;idx[p++]=d;
        }
        Mesh mesh=new Mesh();mesh.setMode(Mesh.Mode.Triangles);
        mesh.setBuffer(VertexBuffer.Type.Position,3,BufferUtils.createFloatBuffer(pos));
        mesh.setBuffer(VertexBuffer.Type.Normal,3,BufferUtils.createFloatBuffer(normals));
        mesh.setBuffer(VertexBuffer.Type.TexCoord,2,BufferUtils.createFloatBuffer(uv));
        mesh.setBuffer(VertexBuffer.Type.Index,3,BufferUtils.createIntBuffer(idx));mesh.updateBound();mesh.setStatic();return mesh;
    }

    private float terrainHeight(float x,float z){
        float edgeCoord=Math.max(Math.abs(x),Math.abs(z))/HALF_MAP;
        float coastNoise=(FastMath.sin(x*.012f)+FastMath.cos(z*.014f)+FastMath.sin((x-z)*.009f))*.018f;
        float edge=FastMath.clamp((1f-edgeCoord+coastNoise)*5.5f,0f,1f);
        float hills=FastMath.sin(x*.006f)*18f+FastMath.cos(z*.008f)*14f+
            FastMath.sin((x+z)*.013f)*7f+FastMath.cos((x-z)*.021f)*3.5f;
        float ridge=FastMath.pow(Math.abs(FastMath.sin(x*.0035f)+FastMath.cos(z*.004f))*.5f,2f)*28f;
        return -12f+edge*(18f+hills+ridge);
    }

    private void populateIsland(){
        Random r=new Random(23002300);
        Cylinder trunkShape=new Cylinder(5,7,.55f,5.4f,true);
        Sphere crownShape=new Sphere(6,7,3.8f);
        Sphere rockShape=new Sphere(7,7,2.7f);
        Sphere oreShape=new Sphere(7,7,1.8f);
        int treeCount=0,rockCount=0,oreCount=0;
        for(int i=0;i<850;i++){
            float x=(r.nextFloat()*2f-1f)*(HALF_MAP-65),z=(r.nextFloat()*2f-1f)*(HALF_MAP-65);
            float y=terrainHeight(x,z);if(y< -7.5f)continue;
            float chance=r.nextFloat();
            if(chance<.58f&&treeCount<420){
                Node tree=new Node("pine-"+treeCount++);
                Geometry trunk=new Geometry("trunk",trunkShape);trunk.setMaterial(trunkMat);trunk.setLocalTranslation(0,2.6f,0);
                Geometry crown=new Geometry("foliage",crownShape);crown.setMaterial(leafMat);crown.setLocalTranslation(0,7.2f,0);crown.setLocalScale(.9f,1.5f,.9f);
                tree.attachChild(trunk);tree.attachChild(crown);tree.setLocalTranslation(x,y,z);animatedCrowns.add(crown);
                float scale=.72f+r.nextFloat()*.85f;tree.setLocalScale(scale);vegetation.attachChild(tree);
            }else if(chance<.84f&&rockCount<190){
                Geometry rock=new Geometry("boulder-"+rockCount++,rockShape);rock.setMaterial(stoneMat);
                rock.setLocalTranslation(x,y+1.1f,z);rock.setLocalScale(.7f+r.nextFloat()*2f,.55f+r.nextFloat()*1.25f,.7f+r.nextFloat()*1.7f);
                vegetation.attachChild(rock);
            }else if(oreCount<100){
                int kind=oreCount++%3;Geometry ore=new Geometry(kind==0?"iron-vein":kind==1?"sulfur-vein":"copper-vein",oreShape);
                ore.setMaterial(kind==0?ironMat:kind==1?sulfurMat:copperMat);ore.setLocalTranslation(x,y+1.1f,z);
                ore.setLocalScale(1.0f+r.nextFloat(),.7f+r.nextFloat(),1.0f+r.nextFloat());vegetation.attachChild(ore);
                for(int j=0;j<3;j++){Geometry nugget=new Geometry("ore-fragment",oreShape);nugget.setMaterial(ore.getMaterial());
                    nugget.setLocalTranslation(x+(r.nextFloat()-.5f)*4f,y+.5f+r.nextFloat()*1.5f,z+(r.nextFloat()-.5f)*4f);
                    nugget.setLocalScale(.35f+r.nextFloat()*.45f);vegetation.attachChild(nugget);}
            }
        }
        addCaves();
    }

    private void addCaves(){
        Sphere rock=new Sphere(8,8,7f);Sphere dark=new Sphere(10,10,4.2f);
        for(int i=0;i<6;i++){
            float angle=(float)(i*Math.PI/3.0);float x=FastMath.cos(angle)*610f,z=FastMath.sin(angle)*610f;
            float y=terrainHeight(x,z);
            Geometry mouth=new Geometry("cave-mouth-"+i,dark);mouth.setMaterial(caveMat);
            mouth.setLocalTranslation(x,y+3.1f,z);mouth.setLocalScale(1.25f,.92f,.35f);vegetation.attachChild(mouth);
            for(int side=-1;side<=1;side+=2){
                Geometry boulder=new Geometry("cave-rock",rock);boulder.setMaterial(stoneMat);
                boulder.setLocalTranslation(x+side*6.2f,y+2f,z);boulder.setLocalScale(.8f,1.1f,.7f);vegetation.attachChild(boulder);
            }
            Geometry lintel=new Geometry("cave-lintel",rock);lintel.setMaterial(stoneMat);
            lintel.setLocalTranslation(x,y+8.5f,z);lintel.setLocalScale(1.5f,.55f,.8f);vegetation.attachChild(lintel);
        }
    }

    private Mesh makeGrass(int tufts){
        int blades=tufts*3,verts=blades*3;float[] pos=new float[verts*3],norm=new float[verts*3];int[] idx=new int[blades*3];
        Random r=new Random(99173);int v=0,t=0;
        for(int i=0;i<tufts;i++){
            float x=(r.nextFloat()*2f-1f)*(HALF_MAP-40),z=(r.nextFloat()*2f-1f)*(HALF_MAP-40);
            float y=terrainHeight(x,z);if(y< -8f)continue;
            for(int b=0;b<3;b++){
                float a=r.nextFloat()*FastMath.TWO_PI,w=.10f+r.nextFloat()*.12f,h=.35f+r.nextFloat()*.75f;
                float dx=FastMath.cos(a),dz=FastMath.sin(a);
                float[] points={x-dx*w,y,z-dz*w,x+dx*w,y,z+dz*w,x+dx*.22f*h,y+h,z+dz*.22f*h};
                for(int q=0;q<9;q++)pos[v*3+q]=points[q];
                for(int q=0;q<3;q++){norm[v*3+q*3]=.15f;norm[v*3+q*3+1]=.96f;norm[v*3+q*3+2]=.12f;}
                idx[t++]=v;idx[t++]=v+1;idx[t++]=v+2;v+=3;
            }
        }
        int used=v*3;float[] p2=java.util.Arrays.copyOf(pos,used),n2=java.util.Arrays.copyOf(norm,used);
        int[] i2=java.util.Arrays.copyOf(idx,t);
        Mesh mesh=new Mesh();mesh.setMode(Mesh.Mode.Triangles);
        mesh.setBuffer(VertexBuffer.Type.Position,3,BufferUtils.createFloatBuffer(p2));
        mesh.setBuffer(VertexBuffer.Type.Normal,3,BufferUtils.createFloatBuffer(n2));
        mesh.setBuffer(VertexBuffer.Type.Index,3,BufferUtils.createIntBuffer(i2));
        mesh.updateBound();mesh.setStatic();return mesh;
    }

    private void updateCamera(){
        Vector3f direction=new Vector3f(FastMath.sin(yaw)*FastMath.cos(pitch),FastMath.sin(pitch),-FastMath.cos(yaw)*FastMath.cos(pitch));
        cam.setLocation(new Vector3f(playerX,terrainHeight(playerX,playerZ)+2.0f,playerZ));cam.lookAtDirection(direction,Vector3f.UNIT_Y);
    }
    private void addSettlement(){
        Material timber=mat(new ColorRGBA(.24f,.17f,.11f,1),.02f);
        Material roof=mat(new ColorRGBA(.16f,.18f,.17f,1),.08f);
        Material concrete=mat(new ColorRGBA(.38f,.39f,.36f,1),.02f);
        addCabin(-185f, terrainHeight(-185f,-120f), -120f, timber, roof);
        addCabin(245f, terrainHeight(245f,190f), 190f, timber, roof);
        addWatchtower(520f,terrainHeight(520f,-280f),-280f,timber);
        addRuinedFoundation(-430f,terrainHeight(-430f,360f),360f,concrete);
        addDock(-90f,terrainHeight(-90f,-720f),-720f,timber);
    }
    private void addCabin(float x,float y,float z,Material wood,Material roof){
        Node cabin=new Node("abandoned-coastal-cabin");
        Geometry floor=new Geometry("cabin-floor",new Box(8f,.45f,6f));floor.setMaterial(wood);floor.setLocalTranslation(0,.5f,0);cabin.attachChild(floor);
        for(int side=-1;side<=1;side+=2){
            Geometry wall=new Geometry("weathered-wall",new Box(8f,3.2f,.35f));wall.setMaterial(wood);wall.setLocalTranslation(0,3.7f,side*5.7f);cabin.attachChild(wall);
            Geometry end=new Geometry("weathered-wall",new Box(.35f,3.2f,5.5f));end.setMaterial(wood);end.setLocalTranslation(side*7.7f,3.7f,0);cabin.attachChild(end);
        }
        Geometry roofA=new Geometry("metal-roof",new Box(8.8f,.35f,4.2f));roofA.setMaterial(roof);roofA.setLocalTranslation(0,7f,-2.5f);roofA.setLocalRotation(new com.jme3.math.Quaternion().fromAngleAxis(.28f,Vector3f.UNIT_X));cabin.attachChild(roofA);
        Geometry roofB=new Geometry("metal-roof",new Box(8.8f,.35f,4.2f));roofB.setMaterial(roof);roofB.setLocalTranslation(0,7f,2.5f);roofB.setLocalRotation(new com.jme3.math.Quaternion().fromAngleAxis(-.28f,Vector3f.UNIT_X));cabin.attachChild(roofB);
        cabin.setLocalTranslation(x,y,z);vegetation.attachChild(cabin);
    }
    private void addWatchtower(float x,float y,float z,Material wood){
        Node tower=new Node("abandoned-watch-platform");
        for(int sx=-1;sx<=1;sx+=2)for(int sz=-1;sz<=1;sz+=2){Geometry leg=new Geometry("support-post",new Box(.38f,6f,.38f));leg.setMaterial(wood);leg.setLocalTranslation(sx*3.2f,6f,sz*3.2f);tower.attachChild(leg);}
        Geometry deck=new Geometry("platform",new Box(4.2f,.35f,4.2f));deck.setMaterial(wood);deck.setLocalTranslation(0,11.8f,0);tower.attachChild(deck);
        Geometry canopy=new Geometry("platform-cover",new Box(4.8f,.25f,4.8f));canopy.setMaterial(wood);canopy.setLocalTranslation(0,16f,0);tower.attachChild(canopy);
        tower.setLocalTranslation(x,y,z);vegetation.attachChild(tower);
    }
    private void addRuinedFoundation(float x,float y,float z,Material stone){
        Node ruin=new Node("overgrown-ruin");
        for(int i=0;i<7;i++){float a=i*FastMath.TWO_PI/7f;Geometry block=new Geometry("broken-stone-wall",new Box(3.2f,1.1f,.65f));block.setMaterial(stone);block.setLocalTranslation(FastMath.cos(a)*7f,1f,FastMath.sin(a)*7f);block.setLocalRotation(new com.jme3.math.Quaternion().fromAngleAxis(-a,Vector3f.UNIT_Y));ruin.attachChild(block);}
        ruin.setLocalTranslation(x,y,z);vegetation.attachChild(ruin);
    }
    private void addDock(float x,float y,float z,Material wood){
        Node dock=new Node("weathered-fishing-dock");
        for(int i=0;i<8;i++){Geometry plank=new Geometry("dock-plank",new Box(1.15f,.16f,8f));plank.setMaterial(wood);plank.setLocalTranslation(i*2.35f-8.2f,.2f,0);dock.attachChild(plank);}
        for(int i=0;i<8;i+=2){Geometry post=new Geometry("dock-pile",new Cylinder(5,7,.28f,4f,true));post.setMaterial(wood);post.setLocalTranslation(i*2.35f-8.2f,-1.7f,0);dock.attachChild(post);}
        dock.setLocalTranslation(x,y,z);vegetation.attachChild(dock);
    }
    @Override public void simpleUpdate(float tpf){
        worldClock+=tpf;
        for(int i=0;i<animatedCrowns.size();i++){Geometry crown=animatedCrowns.get(i);crown.setLocalRotation(new com.jme3.math.Quaternion().fromAngles(FastMath.sin(worldClock*.65f+i*.7f)*.018f,0,FastMath.cos(worldClock*.53f+i*.9f)*.014f));}
        if(paused)return;
        float speed=24f*tpf,forward=-moveY,strafe=moveX,sin=FastMath.sin(yaw),cos=FastMath.cos(yaw);
        playerX+=(strafe*cos+forward*sin)*speed;playerZ+=(strafe*sin-forward*cos)*speed;
        playerX=FastMath.clamp(playerX,-HALF_MAP+12,HALF_MAP-12);playerZ=FastMath.clamp(playerZ,-HALF_MAP+12,HALF_MAP-12);
        updateCamera();
    }
}
