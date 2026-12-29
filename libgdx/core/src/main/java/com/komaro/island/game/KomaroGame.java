package com.komaro.island.game;

import com.badlogic.gdx.ApplicationAdapter;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.graphics.*;
import com.badlogic.gdx.graphics.g3d.*;
import com.badlogic.gdx.graphics.g3d.attributes.ColorAttribute;
import com.badlogic.gdx.graphics.g3d.environment.DirectionalLight;
import com.badlogic.gdx.graphics.g3d.utils.*;
import com.badlogic.gdx.math.*;
import com.badlogic.gdx.utils.*;

public final class KomaroGame extends ApplicationAdapter {
    private PerspectiveCamera camera;
    private ModelBatch batch;
    private Environment environment;
    private ModelBuilder builder;
    private Model islandModel, waterModel, treeModel, rockModel;
    private ModelInstance island, water;
    private final Array<ModelInstance> props = new Array<>();
    private final Vector3 forward = new Vector3(), right = new Vector3();
    private float yaw = 0f, pitch = -18f, playerX = 0f, playerZ = 0f;
    private int lookPointer = -1;
    private float lastTouchX, lastTouchY;
    private boolean forwardHeld, backHeld, leftHeld, rightHeld;

    @Override public void create() {
        Gdx.graphics.setForegroundFPS(60);
        Gdx.gl.glEnable(GL20.GL_DEPTH_TEST);
        batch = new ModelBatch();
        builder = new ModelBuilder();
        environment = new Environment();
        environment.set(new ColorAttribute(ColorAttribute.AmbientLight, .58f, .62f, .66f, 1f));
        environment.add(new DirectionalLight().set(.9f, .88f, .78f, -0.5f, -1f, -0.35f));
        camera = new PerspectiveCamera(70, Gdx.graphics.getWidth(), Gdx.graphics.getHeight());
        camera.near = .1f; camera.far = 2600f;
        createWorld();
        updateCamera();
    }

    private void createWorld() {
        Material land = new Material(ColorAttribute.createDiffuse(new Color(.28f,.38f,.22f,1)));
        islandModel = builder.createBox(900, 12, 900, land, VertexAttributes.Usage.Position | VertexAttributes.Usage.Normal);
        island = new ModelInstance(islandModel); island.transform.setToTranslation(0,-8,0);
        waterModel = builder.createBox(2200, 2, 2200, new Material(ColorAttribute.createDiffuse(new Color(.025f,.16f,.22f,1))), VertexAttributes.Usage.Position | VertexAttributes.Usage.Normal);
        water = new ModelInstance(waterModel); water.transform.setToTranslation(0,-15,0);
        treeModel = builder.createCone(5, 15, 5, 8, new Material(ColorAttribute.createDiffuse(new Color(.10f,.27f,.12f,1))), VertexAttributes.Usage.Position | VertexAttributes.Usage.Normal);
        rockModel = builder.createSphere(5, 4, 5, 8, 8, new Material(ColorAttribute.createDiffuse(new Color(.34f,.35f,.34f,1))), VertexAttributes.Usage.Position | VertexAttributes.Usage.Normal);
        java.util.Random random = new java.util.Random(481516);
        for (int i=0;i<240;i++) {
            float x=random.nextFloat()*820-410, z=random.nextFloat()*820-410;
            if (x*x+z*z > 390*390) continue;
            boolean tree = i%4 != 0;
            ModelInstance item = new ModelInstance(tree ? treeModel : rockModel);
            item.transform.setToTranslation(x, tree ? 1.5f : -2f, z);
            if (!tree) item.transform.scale(.8f+random.nextFloat()*1.8f,.7f+random.nextFloat()*1.3f,.8f+random.nextFloat()*1.8f);
            props.add(item);
        }
    }

    private void updateCamera() {
        float yr = yaw * MathUtils.degreesToRadians;
        float pr = pitch * MathUtils.degreesToRadians;
        forward.set(MathUtils.sin(yr)*MathUtils.cos(pr), MathUtils.sin(pr), -MathUtils.cos(yr)*MathUtils.cos(pr)).nor();
        camera.position.set(playerX, 4.5f, playerZ);
        camera.direction.set(forward);
        camera.up.set(Vector3.Y);
        camera.update();
    }

    @Override public void render() {
        float dt = Math.min(Gdx.graphics.getDeltaTime(), .04f);
        handleInput(dt);
        updateCamera();
        Gdx.gl.glViewport(0,0,Gdx.graphics.getWidth(),Gdx.graphics.getHeight());
        Gdx.gl.glClearColor(.48f,.68f,.82f,1);
        Gdx.gl.glClear(GL20.GL_COLOR_BUFFER_BIT | GL20.GL_DEPTH_BUFFER_BIT);
        batch.begin(camera);
        batch.render(water, environment);
        batch.render(island, environment);
        for (ModelInstance item : props) batch.render(item, environment);
        batch.end();
    }

    private void handleInput(float dt) {
        float speed = 26f * dt;
        float dx=0, dz=0;
        if (Gdx.input.isKeyPressed(Input.Keys.W) || forwardHeld) dz -= speed;
        if (Gdx.input.isKeyPressed(Input.Keys.S) || backHeld) dz += speed;
        if (Gdx.input.isKeyPressed(Input.Keys.A) || leftHeld) dx -= speed;
        if (Gdx.input.isKeyPressed(Input.Keys.D) || rightHeld) dx += speed;
        float yr=yaw*MathUtils.degreesToRadians;
        playerX += dx*MathUtils.cos(yr)-dz*MathUtils.sin(yr);
        playerZ += dx*MathUtils.sin(yr)+dz*MathUtils.cos(yr);
        float limit=420f;
        playerX=MathUtils.clamp(playerX,-limit,limit);
        playerZ=MathUtils.clamp(playerZ,-limit,limit);
        for(int p=0;p< Gdx.input.getMaxPointers();p++) {
            if(!Gdx.input.isTouched(p)) { if(lookPointer==p) lookPointer=-1; continue; }
            float x=Gdx.input.getX(p), y=Gdx.input.getY(p);
            if(x>Gdx.graphics.getWidth()*.42f) {
                if(lookPointer==-1) { lookPointer=p; lastTouchX=x; lastTouchY=y; }
                else if(lookPointer==p) {
                    yaw += (x-lastTouchX)*.22f;
                    pitch=MathUtils.clamp(pitch-(y-lastTouchY)*.18f,-75f,5f);
                    lastTouchX=x; lastTouchY=y;
                }
            }
        }
        if(Gdx.input.isTouched(0) && Gdx.input.getX(0)<Gdx.graphics.getWidth()*.38f) {
            float x=Gdx.input.getX(0), y=Gdx.input.getY(0);
            float h=Gdx.graphics.getHeight();
            forwardHeld=y>h*.55f; backHeld=y<h*.38f;
            leftHeld=x<Gdx.graphics.getWidth()*.16f; rightHeld=x>Gdx.graphics.getWidth()*.22f;
        } else { forwardHeld=backHeld=leftHeld=rightHeld=false; }
    }

    @Override public void resize(int width,int height) { if(camera!=null){camera.viewportWidth=width;camera.viewportHeight=height;camera.update();} }
    @Override public void dispose() {
        if(batch!=null) batch.dispose();
        if(islandModel!=null) islandModel.dispose();
        if(waterModel!=null) waterModel.dispose();
        if(treeModel!=null) treeModel.dispose();
        if(rockModel!=null) rockModel.dispose();
    }
}
