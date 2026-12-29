package com.komaro.island;

import com.badlogic.gdx.ApplicationAdapter;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.InputAdapter;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.PerspectiveCamera;
import com.badlogic.gdx.graphics.VertexAttributes;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.g3d.Environment;
import com.badlogic.gdx.graphics.g3d.Model;
import com.badlogic.gdx.graphics.g3d.ModelBatch;
import com.badlogic.gdx.graphics.g3d.ModelInstance;
import com.badlogic.gdx.graphics.g3d.attributes.ColorAttribute;
import com.badlogic.gdx.graphics.g3d.environment.DirectionalLight;
import com.badlogic.gdx.graphics.g3d.utils.ModelBuilder;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Vector3;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/** First native libGDX scene for KOMARO ISLAND. */
public class IslandGame extends ApplicationAdapter {
    private static final long SEED = 781204L;
    private final List<ModelInstance> world = new ArrayList<>();
    private ModelBatch modelBatch;
    private Environment environment;
    private PerspectiveCamera camera;
    private SpriteBatch hudBatch;
    private BitmapFont font;
    private Model groundModel, waterModel, trunkModel, crownModel, rockModel;
    private float yaw = -90f, pitch = 0f;
    private float moveForward, moveSide;
    private int pointer = -1;
    private float lastX, lastY;
    private int width, height;

    @Override public void create() {
        modelBatch = new ModelBatch();
        hudBatch = new SpriteBatch();
        font = new BitmapFont();
        environment = new Environment();
        environment.set(new ColorAttribute(ColorAttribute.AmbientLight, 0.72f, 0.74f, 0.70f, 1f));
        environment.add(new DirectionalLight().set(0.95f, 0.91f, 0.82f, -0.45f, -1f, -0.25f));

        camera = new PerspectiveCamera(70f, Gdx.graphics.getWidth(), Gdx.graphics.getHeight());
        camera.position.set(0f, 2.2f, 8f);
        camera.near = 0.1f;
        camera.far = 2600f;
        updateCameraDirection();

        buildWorld();
        Gdx.input.setInputProcessor(new InputAdapter() {
            @Override public boolean touchDown(int screenX, int screenY, int p, int button) {
                pointer = p;
                lastX = screenX;
                lastY = screenY;
                return true;
            }
            @Override public boolean touchDragged(int screenX, int screenY, int p) {
                if (p != pointer) return false;
                float dx = screenX - lastX;
                float dy = screenY - lastY;
                if (lastX > Gdx.graphics.getWidth() * 0.48f) {
                    yaw -= dx * 0.20f;
                    pitch = MathUtils.clamp(pitch + dy * 0.16f, -72f, 72f);
                    updateCameraDirection();
                } else {
                    moveSide = MathUtils.clamp(dx * 0.018f, -1f, 1f);
                    moveForward = MathUtils.clamp(-dy * 0.018f, -1f, 1f);
                }
                lastX = screenX;
                lastY = screenY;
                return true;
            }
            @Override public boolean touchUp(int screenX, int screenY, int p, int button) {
                if (p == pointer) {
                    pointer = -1;
                    moveForward = 0f;
                    moveSide = 0f;
                }
                return true;
            }
        });
    }

    private void updateCameraDirection() {
        float cp = MathUtils.cosDeg(pitch);
        camera.direction.set(MathUtils.cosDeg(yaw) * cp, MathUtils.sinDeg(pitch),
                MathUtils.sinDeg(yaw) * cp).nor();
        camera.up.set(Vector3.Y);
    }

    private void buildWorld() {
        ModelBuilder mb = new ModelBuilder();
        long attr = VertexAttributes.Usage.Position | VertexAttributes.Usage.Normal;
        groundModel = mb.createBox(2300f, 2f, 2300f,
                new com.badlogic.gdx.graphics.g3d.Material(ColorAttribute.createDiffuse(new Color(0.22f, 0.34f, 0.19f, 1f))), attr);
        waterModel = mb.createBox(2600f, 0.5f, 2600f,
                new com.badlogic.gdx.graphics.g3d.Material(ColorAttribute.createDiffuse(new Color(0.10f, 0.28f, 0.36f, 1f))), attr);
        trunkModel = mb.createCylinder(0.48f, 4.2f, 0.48f, 7,
                new com.badlogic.gdx.graphics.g3d.Material(ColorAttribute.createDiffuse(new Color(0.27f, 0.16f, 0.09f, 1f))), attr);
        crownModel = mb.createSphere(3.2f, 3.5f, 3.2f, 8, 7,
                new com.badlogic.gdx.graphics.g3d.Material(ColorAttribute.createDiffuse(new Color(0.12f, 0.29f, 0.13f, 1f))), attr);
        rockModel = mb.createSphere(2.1f, 1.25f, 1.8f, 7, 5,
                new com.badlogic.gdx.graphics.g3d.Material(ColorAttribute.createDiffuse(new Color(0.34f, 0.35f, 0.32f, 1f))), attr);

        world.add(new ModelInstance(waterModel, 0f, -2.0f, 0f));
        world.add(new ModelInstance(groundModel, 0f, -0.9f, 0f));

        Random random = new Random(SEED);
        for (int i = 0; i < 300; i++) {
            float x = random.nextFloat() * 1900f - 950f;
            float z = random.nextFloat() * 1900f - 950f;
            if (x * x + z * z > 940f * 940f) continue;
            float scale = 0.75f + random.nextFloat() * 0.7f;
            world.add(new ModelInstance(trunkModel, x, 1.1f * scale, z));
            ModelInstance crown = new ModelInstance(crownModel, x, 3.5f * scale, z);
            crown.transform.scl(scale);
            world.add(crown);
        }
        for (int i = 0; i < 110; i++) {
            float x = random.nextFloat() * 1850f - 925f;
            float z = random.nextFloat() * 1850f - 925f;
            if (x * x + z * z > 930f * 930f) continue;
            ModelInstance rock = new ModelInstance(rockModel, x, -0.1f, z);
            rock.transform.rotate(Vector3.Y, random.nextFloat() * 360f);
            world.add(rock);
        }
    }

    @Override public void render() {
        float dt = Math.min(Gdx.graphics.getDeltaTime(), 0.05f);
        Vector3 forward = new Vector3(camera.direction.x, 0f, camera.direction.z).nor();
        Vector3 right = new Vector3(forward).crs(Vector3.Y).nor();
        camera.position.mulAdd(forward, moveForward * 6f * dt);
        camera.position.mulAdd(right, moveSide * 6f * dt);
        camera.position.y = 2.2f;
        camera.update();

        Gdx.gl.glViewport(0, 0, Gdx.graphics.getWidth(), Gdx.graphics.getHeight());
        Gdx.gl.glClearColor(0.48f, 0.67f, 0.78f, 1f);
        Gdx.gl.glClear(GL20.GL_COLOR_BUFFER_BIT | GL20.GL_DEPTH_BUFFER_BIT);
        Gdx.gl.glEnable(GL20.GL_DEPTH_TEST);

        modelBatch.begin(camera);
        for (ModelInstance instance : world) modelBatch.render(instance, environment);
        modelBatch.end();

        hudBatch.begin();
        font.setColor(Color.WHITE);
        font.draw(hudBatch, "KOMARO ISLAND  |  NATIVE 3D TEST", 22f, Gdx.graphics.getHeight() - 22f);
        font.draw(hudBatch, "Left side: move     Right side: look", 22f, 42f);
        hudBatch.end();
    }

    @Override public void resize(int w, int h) {
        width = w; height = h;
        if (camera != null) {
            camera.viewportWidth = w;
            camera.viewportHeight = h;
            camera.update();
        }
    }

    @Override public void dispose() {
        if (modelBatch != null) modelBatch.dispose();
        if (hudBatch != null) hudBatch.dispose();
        if (font != null) font.dispose();
        if (groundModel != null) groundModel.dispose();
        if (waterModel != null) waterModel.dispose();
        if (trunkModel != null) trunkModel.dispose();
        if (crownModel != null) crownModel.dispose();
        if (rockModel != null) rockModel.dispose();
    }
}
